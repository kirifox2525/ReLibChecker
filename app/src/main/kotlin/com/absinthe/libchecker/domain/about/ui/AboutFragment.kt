package com.absinthe.libchecker.domain.about.ui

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
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.domain.about.repository.AboutLibrariesRepository
import com.absinthe.libchecker.domain.settings.presentation.SettingsViewModel
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.base.IAppBarContainer
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.utils.Telemetry
import com.absinthe.libchecker.utils.extensions.openUrlInBrowser
import com.mikepenz.aboutlibraries.entity.Library
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class AboutFragment : Fragment() {
  private val repository: AboutLibrariesRepository by inject()
  private val appearance: AppearanceSettingsRepository by inject()
  private val settingsViewModel: SettingsViewModel by viewModel()
  private var selectedLibraryId: String? = null
  private var libraries by mutableStateOf<List<Library>?>(null)
  private var showLicensesSheet by mutableStateOf(false)
  private var message by mutableStateOf<AboutMessage?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    selectedLibraryId = savedInstanceState?.getString(SELECTED_LIBRARY)
    showLicensesSheet = savedInstanceState?.getBoolean(SHOW_LICENSES_SHEET) == true
  }

  override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
    val host = ComposeView(requireContext())
    host.setLibCheckerContent(appearance) {
      val containerHost = activity as? IAppBarContainer
      val startInset = containerHost?.padContentStartInsetDp ?: 0.dp
      val blurActive = containerHost?.isBlurDesignActive ?: true
      val centerObstructionStart = containerHost?.homeTopBarCenterObstructionStart ?: Dp.Unspecified
      val updateBadgeVisible by settingsViewModel.updateBadgeVisible.collectAsStateWithLifecycle(initialValue = false)
      AboutScreen(
        libraries = libraries,
        showLicensesSheet = showLicensesSheet,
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
          val tag = DevelopersDialogFragment::class.java.name
          if (!childFragmentManager.isStateSaved && childFragmentManager.findFragmentByTag(tag) == null) {
            DevelopersDialogFragment().showNow(childFragmentManager, tag)
          }
        },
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
    viewLifecycleOwner.lifecycleScope.launch {
      val loaded = repository.libraries()
      libraries = loaded
      loaded.firstOrNull { it.uniqueId == selectedLibraryId }?.let(::openLibrary)
    }
  }

  override fun onDestroyView() {
    message = null
    super.onDestroyView()
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    outState.putString(SELECTED_LIBRARY, selectedLibraryId)
    outState.putBoolean(SHOW_LICENSES_SHEET, showLicensesSheet)
  }

  private fun openLibrary(library: Library) {
    selectedLibraryId = library.uniqueId
    message = libraryMessage(library)
  }

  companion object {
    const val REQUEST_CHECK_UPDATES = "about_check_updates"
    private const val SELECTED_LIBRARY = "selectedLibrary"
    private const val SHOW_LICENSES_SHEET = "showLicensesSheet"
  }
}
