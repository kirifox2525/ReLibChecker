package com.absinthe.libchecker.domain.settings.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.domain.settings.presentation.SettingsViewModel
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.base.IAppBarContainer
import com.absinthe.libchecker.ui.base.ThemeTransitionController
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.utils.Telemetry
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class AppearanceSettingsFragment : Fragment() {
  private val appearanceRepository: AppearanceSettingsRepository by inject()
  private val settingsViewModel: SettingsViewModel by viewModel()
  private var legacySnapshotDetail by mutableStateOf(false)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    legacySnapshotDetail = settingsViewModel.legacySnapshotDetail
  }

  override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
    val host = ComposeView(requireContext())
    host.setLibCheckerContent(appearanceRepository) {
      val containerHost = activity as? IAppBarContainer
      val startInset = containerHost?.padContentStartInsetDp ?: 0.dp
      val centerObstructionStart = containerHost?.homeTopBarCenterObstructionStart ?: Dp.Unspecified
      val currentAppearance by settingsViewModel.appearanceValues.collectAsStateWithLifecycle(
        initialValue = settingsViewModel.appearance
      )
      AppearanceScreen(
        appearance = currentAppearance,
        legacySnapshotDetail = legacySnapshotDetail,
        startInset = startInset,
        blurActive = currentAppearance.effectiveBlurEnabled,
        centerObstructionStart = centerObstructionStart,
        onBack = { activity?.onBackPressedDispatcher?.onBackPressed() },
        onSelectDarkMode = ::applyDarkMode,
        onMaterialColorsChange = { enabled ->
          settingsViewModel.setMaterialColors(enabled)
          recordPreferenceEvent(Constants.PREF_MATERIAL_COLORS, enabled)
        },
        onBlurChange = { enabled ->
          settingsViewModel.setBlurEnabled(enabled)
          recordPreferenceEvent(Constants.PREF_NAVIGATION_EFFECT, enabled)
        },
        onColorfulIconChange = { enabled ->
          settingsViewModel.setColorfulRuleIcon(enabled)
          recordPreferenceEvent(Constants.PREF_COLORFUL_ICON, enabled)
        },
        onLegacySnapshotDetailChange = { enabled ->
          legacySnapshotDetail = enabled
          settingsViewModel.setLegacySnapshotDetail(enabled)
          recordPreferenceEvent(Constants.PREF_LEGACY_SNAPSHOT_DETAIL, enabled)
        }
      )
    }
    return host
  }

  private fun applyDarkMode(selectedValue: String) {
    if (settingsViewModel.appearance.darkMode == selectedValue) return
    val nightMode = settingsViewModel.selectDarkMode(selectedValue)
    recordPreferenceEvent(Constants.PREF_DARK_MODE, selectedValue)
    val hostActivity = activity
    if (hostActivity is AppCompatActivity) {
      ThemeTransitionController.applyNightMode(
        activity = hostActivity,
        nightMode = nightMode
      )
    } else {
      AppCompatDelegate.setDefaultNightMode(nightMode)
    }
  }

  private fun recordPreferenceEvent(key: String, value: Any) {
    Telemetry.recordEvent(
      Constants.Event.SETTINGS,
      mapOf(Telemetry.Param.CONTENT to key, Telemetry.Param.VALUE to value)
    )
  }
}
