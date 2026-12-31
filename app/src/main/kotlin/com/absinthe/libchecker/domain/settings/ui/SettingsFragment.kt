package com.absinthe.libchecker.domain.settings.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.Html
import android.view.View
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.TwoStatePreference
import com.absinthe.libchecker.BuildConfig
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.constant.URLManager
import com.absinthe.libchecker.domain.app.sync.AppListSyncCoordinator
import com.absinthe.libchecker.domain.rules.CloudRulesChecks
import com.absinthe.libchecker.domain.rules.CloudRulesUpdatePlan
import com.absinthe.libchecker.domain.settings.model.CloudRulesDialogState
import com.absinthe.libchecker.domain.settings.model.LocalePreferenceSummary
import com.absinthe.libchecker.domain.settings.model.cloudRulesDialogState
import com.absinthe.libchecker.domain.settings.repository.MonitorIntroPreferences
import com.absinthe.libchecker.services.BadgeTouch
import com.absinthe.libchecker.services.ComponentMonitorService
import com.absinthe.libchecker.ui.base.BaseAlertDialogBuilder
import com.absinthe.libchecker.ui.base.IAppBarContainer
import com.absinthe.libchecker.ui.components.ConfirmationDialog
import com.absinthe.libchecker.utils.OsUtils
import com.absinthe.libchecker.utils.ShizukuManager
import com.absinthe.libchecker.utils.Toasty
import com.absinthe.libchecker.utils.extensions.getOrElseRecoverable
import com.absinthe.libchecker.utils.extensions.openUrlInBrowser
import com.absinthe.libchecker.utils.showToast
import com.absinthe.libraries.utils.extensions.getBoolean
import com.absinthe.libraries.utils.utils.AntiShakeUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import timber.log.Timber

class SettingsFragment : BaseSettingsFragment() {
  override val preferencesResource = R.xml.settings
  override val topBarTitleRes = R.string.title_settings
  private val appSync: AppListSyncCoordinator by activityViewModel()

  @RequiresApi(Build.VERSION_CODES.Q)
  private fun bindComponentMonitor() {
    val toggle = requireNotNull(findPreference<TwoStatePreference>("componentMonitor"))
    val intro: MonitorIntroPreferences by inject()
    val tag = MonitorIntroDialogFragment::class.java.name
    childFragmentManager.setFragmentResultListener(tag, viewLifecycleOwner) { _, _ ->
      intro.confirmed = true
      runCatching { startMonitor() }.onFailure { Toasty.showShort(requireContext(), R.string.component_monitor_error) }
    }
    toggle.setOnPreferenceChangeListener { _, enabled ->
      runCatching {
        when {
          enabled != true -> requireContext().stopService(monitorIntent())

          intro.confirmed -> startMonitor()

          !childFragmentManager.isStateSaved && childFragmentManager.findFragmentByTag(tag) == null ->
            MonitorIntroDialogFragment().showNow(childFragmentManager, tag)

          else -> Unit
        }
      }.onFailure { Toasty.showShort(requireContext(), R.string.component_monitor_error) }
      false
    }
    viewLifecycleOwner.lifecycleScope.launch {
      viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        launch {
          val granted = settingsViewModel.monitorPermissionGranted
          granted.collect {
            if (!granted.compareAndSet(true, false)) return@collect
            runCatching { startMonitor() }.onFailure { Toasty.showShort(requireContext(), R.string.component_monitor_error) }
          }
        }
        ComponentMonitorService.status(requireContext()).collect { status ->
          toggle.isChecked = status != null
          toggle.summary = getText(status ?: R.string.component_monitor_summary)
          rebindVisiblePreference(toggle)
        }
      }
    }
  }

  @RequiresApi(Build.VERSION_CODES.Q)
  private fun monitorIntent() = Intent(requireContext(), ComponentMonitorService::class.java)

  @RequiresApi(Build.VERSION_CODES.Q)
  private fun startMonitor() {
    val context = requireContext()
    when (ShizukuManager.getAvailability(minVersion = 12)) {
      ShizukuManager.Availability.NotRunning -> {
        if (ShizukuManager.isManagerMissing()) {
          BaseAlertDialogBuilder(context)
            .setTitle(R.string.component_monitor)
            .setMessage(R.string.component_monitor_install_shizuku)
            .setPositiveButton(R.string.download_shizuku) { _, _ ->
              context.openUrlInBrowser(URLManager.SHIZUKU_DOWNLOAD)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
        } else {
          Toasty.showShort(context, R.string.lib_detail_app_install_source_shizuku_unavailable_detail)
        }
      }

      ShizukuManager.Availability.LowVersion -> Toasty.showShort(context, R.string.lib_detail_app_install_source_shizuku_api_too_old)

      ShizukuManager.Availability.PermissionDenied -> settingsViewModel.requestMonitorPermission(R.id.navigation_settings)

      ShizukuManager.Availability.Available -> {
        val intent = monitorIntent()
        if (OsUtils.atLeastR()) {
          val token = runCatching { BadgeTouch.hostToken(requireActivity().findViewById(android.R.id.content)) }.getOrNull()
          intent.putExtras(Bundle().apply { putBinder(ComponentMonitorService.HOST, token) })
        }
        context.startForegroundService(intent)
      }
    }
  }

  override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
    super.onCreatePreferences(savedInstanceState, rootKey)
    findPreference<ListPreference>(Constants.PREF_LOCALE)?.let(::bindLocalePreference)
    findPreference<Preference>(APPEARANCE_PREFERENCE_KEY)?.bindClick {
      (parentFragment as SettingsContainerFragment).openAppearance()
    }
    findPreference<TwoStatePreference>(Constants.PREF_APK_ANALYTICS)?.apply {
      setOnPreferenceChangeListener { _, newValue ->
        settingsViewModel.setApkAnalysisEnabled(newValue as Boolean).onFailure { e ->
          Timber.e(e)
          Toasty.showShort(requireContext(), e.toString())
        }
        recordPreferenceEvent(Constants.PREF_APK_ANALYTICS, newValue)
        true
      }
    }
    findPreference<ListPreference>(Constants.PREF_RULES_REPO)?.apply {
      summaryProvider = ListPreference.SimpleSummaryProvider.getInstance()
      setOnPreferenceChangeListener { _, newValue ->
        settingsViewModel.selectRemoteRulesRepository(newValue.toString())
        recordPreferenceEvent(Constants.PREF_RULES_REPO, newValue)
        true
      }
    }
    findPreference<ListPreference>(Constants.PREF_SNAPSHOT_KEEP)?.apply {
      summaryProvider = ListPreference.SimpleSummaryProvider.getInstance()
      setOnPreferenceChangeListener { _, newValue ->
        settingsViewModel.setSnapshotKeepRule(newValue.toString())
        true
      }
    }
    findPreference<Preference>(Constants.PREF_CLOUD_RULES)?.bindDebouncedClick {
      openCloudRulesSheet()
      recordPreferenceEvent(Constants.PREF_CLOUD_RULES)
    }
    findPreference<Preference>(Constants.PREF_RELOAD_APPS)?.bindDebouncedClick {
      dialog = Constants.PREF_RELOAD_APPS
    }

    findPreference<Preference>(Constants.PREF_EXPORT_LOG)?.bindDebouncedClick {
      lifecycleScope.launch {
        val logShareIntent = settingsViewModel.buildLogShareIntent().getOrElse { e ->
          Timber.e(e)
          Toasty.showShort(requireContext(), e.toString())
          recordPreferenceEvent(Constants.PREF_EXPORT_LOG)
          return@launch
        } ?: return@launch

        runCatching {
          startActivity(Intent.createChooser(logShareIntent, getString(R.string.export_log)))
        }.onFailure { e ->
          Timber.e(e)
          Toasty.showShort(requireContext(), e.toString())
        }
        recordPreferenceEvent(Constants.PREF_EXPORT_LOG)
      }
    }

    findPreference<Preference>(Constants.PREF_EXPORT_APPS)?.bindDebouncedClick {
      ExportAppsDialogFragment().show(
        childFragmentManager,
        ExportAppsDialogFragment::class.java.name
      )
      recordPreferenceEvent(Constants.PREF_EXPORT_APPS)
    }

    findPreference<Preference>(Constants.PREF_ABOUT)?.apply {
      summary = "${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE})"
      bindClick { (parentFragment as SettingsContainerFragment).openAbout() }
    }
    findPreference<Preference>(Constants.PREF_GITHUB_API_TOKEN)?.let(::bindGitHubTokenPreference)
    findPreference<TwoStatePreference>(Constants.PREF_ANONYMOUS_ANALYTICS)?.isVisible =
      getBoolean(R.bool.is_foss).not()
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)
    if (OsUtils.atLeastQ()) bindComponentMonitor()
    settingsViewModel.updateBadgeVisible.onEach { visible ->
      showUpdateBadge(Constants.PREF_ABOUT, visible)
    }.launchIn(viewLifecycleOwner.lifecycleScope)
    viewLifecycleOwner.lifecycleScope.launch {
      viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
        settingsViewModel.ruleChecks.collectLatest { checks ->
          checks.badgeVisible.collect { visible -> showUpdateBadge(Constants.PREF_CLOUD_RULES, visible) }
        }
      }
    }
  }

  private fun Preference.bindClick(action: () -> Unit) {
    setOnPreferenceClickListener { dispatchPreferenceClick(false, action) }
  }

  private fun Preference.bindDebouncedClick(action: () -> Unit) {
    setOnPreferenceClickListener {
      dispatchPreferenceClick(AntiShakeUtils.isInvalidClick(prefRecyclerView), action)
    }
  }

  private fun bindLocalePreference(languagePreference: ListPreference) {
    val currentTag = resolveCurrentLocaleTag(languagePreference)
    languagePreference.value = currentTag
    val displayData = settingsViewModel.buildLocalePreferenceData(
      entries = languagePreference.entries.toList(),
      entryValues = languagePreference.entryValues.toList(),
      selectedTag = currentTag
    )
    displayData.entries.forEach { entry ->
      languagePreference.entries[entry.index] = if (entry.selected) {
        entry.label
      } else {
        Html.fromHtml(entry.label, Html.FROM_HTML_MODE_LEGACY)
      }
    }
    when (val summary = displayData.summary) {
      LocalePreferenceSummary.FollowSystem -> {
        languagePreference.summary = getString(R.string.appearance_follow_system)
      }

      is LocalePreferenceSummary.LocaleName -> {
        languagePreference.summary = summary.name
      }

      LocalePreferenceSummary.Unchanged -> Unit
    }
    languagePreference.setOnPreferenceChangeListener { _, newValue ->
      if (newValue is String) {
        val locale = settingsViewModel.selectLocale(newValue)
        Timber.d("Locale = $locale")
        if (OsUtils.atLeastT()) {
          val locales = if (newValue == "SYSTEM") {
            LocaleListCompat.getEmptyLocaleList()
          } else {
            LocaleListCompat.forLanguageTags(newValue)
          }
          AppCompatDelegate.setApplicationLocales(locales)
        } else {
          activity?.recreate()
        }
      }
      true
    }
  }

  private fun resolveCurrentLocaleTag(languagePreference: ListPreference): String {
    if (OsUtils.atLeastT()) {
      val appLocales = AppCompatDelegate.getApplicationLocales()
      if (appLocales.isEmpty) return "SYSTEM"
      val tag = appLocales[0]?.toLanguageTag() ?: return "SYSTEM"
      val values = languagePreference.entryValues.map(CharSequence::toString)
      values.firstOrNull { it.equals(tag, ignoreCase = true) }?.let { return it }
      val language = appLocales[0]?.language.orEmpty()
      values.firstOrNull { it.startsWith("$language-", ignoreCase = true) }?.let { return it }
    }
    return settingsViewModel.appearance.localeTag ?: "SYSTEM"
  }

  private fun bindGitHubTokenPreference(preference: Preference) {
    updateGitHubTokenPreference(preference)
    preference.bindDebouncedClick {
      dialog = Constants.PREF_GITHUB_API_TOKEN
    }
  }

  private var dialog by mutableStateOf<String?>(null)
  private var cloudRulesState by mutableStateOf<CloudRulesDialogState>(CloudRulesDialogState.Loading)
  private var cloudRulesPlan: CloudRulesUpdatePlan? = null
  private val cloudRulesRequests = MutableSharedFlow<CloudRulesUpdatePlan?>(extraBufferCapacity = 1)
  private var cloudRulesJob: Job? = null

  private fun openCloudRulesSheet() {
    dialog = Constants.PREF_CLOUD_RULES
    cloudRulesState = CloudRulesDialogState.Loading
    cloudRulesPlan = null
    cloudRulesJob?.cancel()
    cloudRulesJob = viewLifecycleOwner.lifecycleScope.launch {
      viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
        settingsViewModel.ruleChecks.collectLatest { checks ->
          cloudRulesRequests.onStart { emit(null) }.collectLatest { submittedPlan ->
            loadCloudRulesVersionInfo(checks, submittedPlan)
          }
        }
      }
    }
  }

  private fun dismissCloudRulesSheet() {
    if (dialog == Constants.PREF_CLOUD_RULES) {
      dialog = null
    }
    cloudRulesJob?.cancel()
    cloudRulesJob = null
  }

  private suspend fun loadCloudRulesVersionInfo(
    checks: CloudRulesChecks,
    submittedPlan: CloudRulesUpdatePlan?
  ) {
    cloudRulesPlan = null
    cloudRulesState = CloudRulesDialogState.Loading
    val update = settingsViewModel.awaitRulesUpdate()
    val installed = update?.getOrElseRecoverable { failure ->
      Timber.w(failure)
      context?.showToast(R.string.toast_cloud_rules_update_error)
      null
    }
    cloudRulesPlan = if (submittedPlan != null && installed != null) {
      submittedPlan.copy(localVersion = installed)
    } else {
      checks.check()
    }
    cloudRulesState = cloudRulesPlan?.let { cloudRulesDialogState(it.localVersion, it.remoteVersion) }
      ?: CloudRulesDialogState.Error(
        runCatching { settingsViewModel.getCloudRulesLocalVersion() }.getOrElseRecoverable { e ->
          Timber.w(e)
          null
        }
      )
  }

  @Composable
  override fun Dialogs() {
    CloudRulesSheet(
      visible = dialog == Constants.PREF_CLOUD_RULES,
      blurActive = (activity as? IAppBarContainer)?.isBlurDesignActive ?: true,
      state = cloudRulesState,
      onUpdate = {
        val plan = cloudRulesPlan ?: return@CloudRulesSheet
        settingsViewModel.updateCloudRules(plan)
        cloudRulesRequests.tryEmit(plan)
      },
      onRetry = { cloudRulesRequests.tryEmit(null) },
      onDismiss = ::dismissCloudRulesSheet
    )
    GitHubTokenDialog(
      visible = dialog == Constants.PREF_GITHUB_API_TOKEN,
      readToken = { settingsViewModel.githubApiToken },
      onSave = {
        settingsViewModel.githubApiToken = it
        findPreference<Preference>(Constants.PREF_GITHUB_API_TOKEN)?.let(::updateGitHubTokenPreference)
        recordPreferenceEvent(Constants.PREF_GITHUB_API_TOKEN, settingsViewModel.githubApiToken.isNotEmpty())
      },
      onDismiss = { dialog = null }
    )
    ConfirmationDialog(
      visible = dialog == Constants.PREF_RELOAD_APPS,
      title = stringResource(R.string.dialog_title_reload_apps),
      message = stringResource(R.string.dialog_subtitle_reload_apps),
      confirmLabel = stringResource(android.R.string.ok),
      onConfirm = {
        dialog = null
        appSync.reloadApps()
        recordPreferenceEvent(Constants.PREF_RELOAD_APPS)
      },
      onDismiss = { dialog = null }
    )
  }

  override fun onDestroyView() {
    cloudRulesJob?.cancel()
    cloudRulesJob = null
    dialog = null
    super.onDestroyView()
  }

  private fun updateGitHubTokenPreference(preference: Preference) {
    preference.summary = getString(
      if (settingsViewModel.githubApiToken.isBlank()) {
        R.string.settings_github_token_summary_not_set
      } else {
        R.string.settings_github_token_summary_set
      }
    )
    rebindVisiblePreference(preference)
  }

  override fun onResume() {
    super.onResume()
    (parentFragment as? SettingsContainerFragment)?.restoreListAnchor(listView)
    settingsViewModel.checkForUpdates()
  }
}
