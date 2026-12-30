package com.absinthe.libchecker.domain.settings.repository

import java.util.Locale
import kotlinx.coroutines.flow.Flow

interface AppearanceSettingsRepository {
  var darkMode: String
  var localeTag: String?
  val currentLocale: Locale
  var isAmoledTheme: Boolean
  var isBlurDesign: Boolean
  var useMaterialColors: Boolean
  var navigationEffect: NavigationEffect?
  var isFloatingNavBar: Boolean
  var isPadSidebarExpanded: Boolean
    get() = false
    set(_) = Unit
  var colorfulRuleIcon: Boolean
  val appearance: AppearanceSettings
  val appearanceValues: Flow<AppearanceSettings>
}

data class AppearanceSettings(
  val darkMode: String,
  val localeTag: String?,
  val isAmoledTheme: Boolean,
  val isBlurDesign: Boolean,
  val isFloatingNavBar: Boolean,
  val colorfulRuleIcon: Boolean,
  val useMaterialColors: Boolean = false,
  val navigationEffect: NavigationEffect? = null
) {
  // Older installations have just the global blur toggle. Do not write a migration
  // default when reading it, or discard a glass preference while using the classic bar.
  val effectiveNavigationEffect: NavigationEffect
    get() = when (navigationEffect) {
      null,
      NavigationEffect.GLASS -> if (isFloatingNavBar) NavigationEffect.GLASS else NavigationEffect.BLUR

      else -> navigationEffect
    }

  val effectiveBlurEnabled: Boolean
    get() = when (navigationEffect) {
      NavigationEffect.OFF -> false

      NavigationEffect.BLUR,
      NavigationEffect.GLASS -> true

      null -> isBlurDesign || isFloatingNavBar
    }
}

enum class NavigationEffect(val key: String) {
  OFF("off"),
  BLUR("blur"),
  GLASS("glass");

  companion object {
    fun fromKey(key: String?) = entries.firstOrNull { it.key == key }
  }
}
