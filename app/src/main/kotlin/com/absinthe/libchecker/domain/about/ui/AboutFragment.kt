package com.absinthe.libchecker.domain.about.ui

import android.animation.Animator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.absinthe.libchecker.R
import com.absinthe.libchecker.api.ApiManager
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.constant.URLManager
import com.absinthe.libchecker.domain.about.model.CachedDeveloperInfo
import com.absinthe.libchecker.domain.about.model.DeveloperInfo
import com.absinthe.libchecker.domain.about.model.DevelopersDialogState
import com.absinthe.libchecker.domain.about.repository.AboutLibrariesRepository
import com.absinthe.libchecker.domain.about.repository.GitHubContributorsRepository
import com.absinthe.libchecker.domain.settings.presentation.SettingsViewModel
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.domain.settings.repository.GitHubCredentialsRepository
import com.absinthe.libchecker.ui.base.IAppBarContainer
import com.absinthe.libchecker.ui.base.createMiuixNavAnimator
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.utils.JsonUtil
import com.absinthe.libchecker.utils.SPUtils
import com.absinthe.libchecker.utils.Telemetry
import com.absinthe.libchecker.utils.extensions.openUrlInBrowser
import com.mikepenz.aboutlibraries.entity.Library
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import retrofit2.HttpException
import timber.log.Timber

class AboutFragment : Fragment() {
  private val repository: AboutLibrariesRepository by inject()
  private val appearance: AppearanceSettingsRepository by inject()
  private val credentials: GitHubCredentialsRepository by inject()
  private val gitHubContributorsRepository: GitHubContributorsRepository by inject()
  private val settingsViewModel: SettingsViewModel by viewModel()
  private var selectedLibraryId: String? = null
  private var libraries by mutableStateOf<List<Library>?>(null)
  private var showLicensesSheet by mutableStateOf(false)
  private var showDevelopersSheet by mutableStateOf(false)
  private var developersState by mutableStateOf<DevelopersDialogState>(DevelopersDialogState.Loading)
  private var developersLoadJob: Job? = null
  private var message by mutableStateOf<AboutMessage?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    selectedLibraryId = savedInstanceState?.getString(SELECTED_LIBRARY)
    showLicensesSheet = savedInstanceState?.getBoolean(SHOW_LICENSES_SHEET) == true
    showDevelopersSheet = savedInstanceState?.getBoolean(SHOW_DEVELOPERS_SHEET) == true
  }

  override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
    val host = ComposeView(requireContext()).apply {
      translationZ = 1f
    }
    host.setLibCheckerContent(appearance) {
      val containerHost = activity as? IAppBarContainer
      val startInset = containerHost?.padContentStartInsetDp ?: 0.dp
      val blurActive = containerHost?.isBlurDesignActive ?: true
      val centerObstructionStart = containerHost?.homeTopBarCenterObstructionStart ?: Dp.Unspecified
      val updateBadgeVisible by settingsViewModel.updateBadgeVisible.collectAsStateWithLifecycle(initialValue = false)
      AboutScreen(
        libraries = libraries,
        showLicensesSheet = showLicensesSheet,
        showDevelopersSheet = showDevelopersSheet,
        developersState = developersState,
        message = message,
        startInset = startInset,
        blurActive = blurActive,
        centerObstructionStart = centerObstructionStart,
        updateBadgeVisible = updateBadgeVisible,
        onBack = { activity?.onBackPressedDispatcher?.onBackPressed() },
        onCheckUpdates = {
          parentFragmentManager.setFragmentResult(REQUEST_CHECK_UPDATES, Bundle.EMPTY)
          Telemetry.recordEvent(
            Constants.Event.SETTINGS,
            mapOf(Telemetry.Param.VALUE to Constants.PREF_GET_UPDATES)
          )
        },
        onOpenUrl = { requireContext().openUrlInBrowser(it) },
        onDevelopers = {
          showDevelopersSheet = true
          loadDevelopers()
        },
        onShowDevelopers = { show -> showDevelopersSheet = show },
        onContributors = {
          message = AboutMessage(getString(R.string.about_contributors), getText(R.string.about_contributor_details))
        },
        onCredits = { message = requireContext().creditsMessage() },
        onShowLicenses = { show -> showLicensesSheet = show },
        onSelectLibrary = ::openLibrary,
        onDismissMessage = {
          selectedLibraryId = null
          message = null
        }
      )
    }
    return host
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)
    if (showDevelopersSheet) {
      loadDevelopers()
    }
    viewLifecycleOwner.lifecycleScope.launch {
      val loaded = repository.libraries()
      libraries = loaded
      loaded.firstOrNull { it.uniqueId == selectedLibraryId }?.let(::openLibrary)
    }
  }

  override fun onCreateAnimator(transit: Int, enter: Boolean, nextAnim: Int): Animator? = createMiuixNavAnimator(nextAnim) ?: super.onCreateAnimator(transit, enter, nextAnim)

  override fun onDestroyView() {
    developersLoadJob?.cancel()
    developersLoadJob = null
    message = null
    super.onDestroyView()
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    outState.putString(SELECTED_LIBRARY, selectedLibraryId)
    outState.putBoolean(SHOW_LICENSES_SHEET, showLicensesSheet)
    outState.putBoolean(SHOW_DEVELOPERS_SHEET, showDevelopersSheet)
  }

  private fun openLibrary(library: Library) {
    selectedLibraryId = library.uniqueId
    message = libraryMessage(library)
  }

  private fun loadDevelopers() {
    val authorization = credentials.authorizationHeaderFor(ApiManager.GITHUB_API_REPO_CONTRIBUTORS)
    val tokenCacheKey = credentials.version.toString()
    val cached = cachedDevelopers
    if (cached != null) {
      developersState = DevelopersDialogState.Content(cached.items)
      if (!cached.shouldRefresh(tokenCacheKey)) return
    }
    val diskCache = if (cached == null) {
      readCachedDevelopers()?.also {
        cachedDevelopers = it
        developersState = DevelopersDialogState.Content(it.items)
      }
    } else {
      null
    }
    if (diskCache != null && !diskCache.shouldRefresh(tokenCacheKey)) return
    if (developersLoadJob?.isActive == true) return

    developersLoadJob = viewLifecycleOwner.lifecycleScope.launch {
      val hasVisibleItems = cached != null || diskCache != null
      if (!hasVisibleItems) {
        developersState = DevelopersDialogState.Loading
      }
      runCatching {
        gitHubContributorsRepository.load(authorization)
      }.onSuccess { items ->
        if (items.isNotEmpty()) {
          cachedDevelopers = DeveloperCache(
            items = items,
            cachedAt = System.currentTimeMillis(),
            tokenCacheKey = tokenCacheKey
          )
          writeCachedDevelopers(items, tokenCacheKey)
          developersState = DevelopersDialogState.Content(items)
        } else if (!hasVisibleItems) {
          developersState = DevelopersDialogState.Content(fallbackDevelopers)
        }
      }.onFailure { error ->
        if (error is CancellationException) throw error
        if (error is HttpException) {
          Timber.e(error, "GitHub contributors request failed: code=%d", error.code())
        } else {
          Timber.e(error)
        }
        if (!hasVisibleItems) {
          developersState = DevelopersDialogState.Content(fallbackDevelopers)
        }
      }
    }
  }

  private fun readCachedDevelopers(): DeveloperCache? {
    val cacheVersion = SPUtils.getValue(PREF_DEVELOPERS_CACHE_VERSION, 0)
    if (cacheVersion != DEVELOPERS_CACHE_VERSION) return null
    val json = SPUtils.getValue(PREF_DEVELOPERS_CACHE, "")
    if (json.isEmpty()) return null
    val items = runCatching { developerCacheAdapter.fromJson(json) }
      .getOrNull()
      ?.map { DeveloperInfo(it.name, it.desc, it.github, it.avatarUrl) }
      ?.takeIf { it.isNotEmpty() }
      ?: return null
    val cachedAt = SPUtils.getValue(PREF_DEVELOPERS_CACHE_TIMESTAMP, 0L)
    val tokenCacheKey = SPUtils.getValue(PREF_DEVELOPERS_CACHE_TOKEN_KEY, "")
    return DeveloperCache(items, cachedAt, tokenCacheKey)
  }

  private fun writeCachedDevelopers(items: List<DeveloperInfo>, tokenCacheKey: String) {
    val json = developerCacheAdapter.toJson(
      items.map { CachedDeveloperInfo(it.name, it.desc, it.github, it.avatarUrl) }
    )
    SPUtils.putValue(PREF_DEVELOPERS_CACHE, json)
    SPUtils.putValue(PREF_DEVELOPERS_CACHE_TIMESTAMP, System.currentTimeMillis())
    SPUtils.putValue(PREF_DEVELOPERS_CACHE_TOKEN_KEY, tokenCacheKey)
    SPUtils.putValue(PREF_DEVELOPERS_CACHE_VERSION, DEVELOPERS_CACHE_VERSION)
  }

  private data class DeveloperCache(
    val items: List<DeveloperInfo>,
    val cachedAt: Long,
    val tokenCacheKey: String
  ) {
    fun shouldRefresh(currentTokenCacheKey: String): Boolean = cachedAt <= 0 ||
      System.currentTimeMillis() - cachedAt > DEVELOPERS_CACHE_VALID_DURATION ||
      tokenCacheKey != currentTokenCacheKey
  }

  companion object {
    const val REQUEST_CHECK_UPDATES = "about_check_updates"
    private const val SELECTED_LIBRARY = "selectedLibrary"
    private const val SHOW_LICENSES_SHEET = "showLicensesSheet"
    private const val SHOW_DEVELOPERS_SHEET = "showDevelopersSheet"
    private const val PREF_DEVELOPERS_CACHE = "developers_cache"
    private const val PREF_DEVELOPERS_CACHE_TIMESTAMP = "developers_cache_timestamp"
    private const val PREF_DEVELOPERS_CACHE_TOKEN_KEY = "developers_cache_token_key"
    private const val PREF_DEVELOPERS_CACHE_VERSION = "developers_cache_version"
    private const val DEVELOPERS_CACHE_VERSION = 5
    private const val DEVELOPERS_CACHE_VALID_DURATION = 24 * 60 * 60 * 1000L

    private var cachedDevelopers: DeveloperCache? = null
    private val developerCacheAdapter by lazy {
      JsonUtil.moshi.adapter<List<CachedDeveloperInfo>>(
        Types.newParameterizedType(List::class.java, CachedDeveloperInfo::class.java)
      )
    }

    private val fallbackDevelopers = listOf(
      DeveloperInfo(
        "kirifox2525",
        "Maintainer",
        "https://github.com/kirifox2525",
        "https://avatars.githubusercontent.com/u/116417672"
      ),
      DeveloperInfo(
        "Absinthe",
        "Upstream Maintainer",
        "https://github.com/zhaobozhen",
        "https://avatars.githubusercontent.com/u/25247117"
      ),
      DeveloperInfo(
        "Goooler",
        "Code Tidy & Optimize",
        "https://github.com/Goooler",
        "https://avatars.githubusercontent.com/u/10363352"
      ),
      DeveloperInfo(
        "qhy040404",
        "Developer",
        "https://github.com/qhy040404",
        "https://avatars.githubusercontent.com/u/45379733"
      ),
      DeveloperInfo(
        "Source Code",
        URLManager.GITHUB_REPO_PAGE,
        URLManager.GITHUB_REPO_PAGE,
        "https://avatars.githubusercontent.com/u/116417672"
      )
    )
  }
}
