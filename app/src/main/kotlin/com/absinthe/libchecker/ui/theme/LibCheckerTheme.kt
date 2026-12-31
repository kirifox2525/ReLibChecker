package com.absinthe.libchecker.ui.theme

import android.app.Activity
import android.content.ContextWrapper
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.absinthe.libchecker.domain.settings.appearance.NightModeResolver
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettings
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.utils.OsUtils
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

internal object LcSize {
  val pageInset = 16.dp
  val groupGap = 12.dp
  val cardRadius = 22.dp
  val minTouch = 48.dp
  val minRow = 68.dp
  val listIcon = 48.dp
  val detailIcon = 76.dp
}

internal val LocalAppearance = staticCompositionLocalOf<AppearanceSettings> {
  error("Missing LibCheckerTheme")
}

/** Bind once per Fragment view. The XML host and its siblings still need the original insets. */
internal fun ComposeView.setLibCheckerContent(
  repository: AppearanceSettingsRepository,
  content: @Composable () -> Unit
) {
  setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
  consumeWindowInsets = false
  val initial = repository.appearance
  setContent {
    val appearance by repository.appearanceValues.collectAsStateWithLifecycle(initial)
    LibCheckerTheme(appearance, content)
  }
}

@Composable
internal fun AppearanceSettings.isDarkTheme(): Boolean = when (NightModeResolver.resolve(darkMode)) {
  AppCompatDelegate.MODE_NIGHT_YES -> true
  AppCompatDelegate.MODE_NIGHT_NO -> false
  else -> isSystemInDarkTheme()
}

@Composable
internal fun LibCheckerTheme(appearance: AppearanceSettings, content: @Composable () -> Unit) {
  val dark = appearance.isDarkTheme()
  val controller = rememberAppearanceController(appearance, dark)
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      var ctx = view.context
      while (ctx is ContextWrapper && ctx !is Activity) {
        ctx = ctx.baseContext
      }
      (ctx as? Activity)?.window?.let { window ->
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = !dark
        insetsController.isAppearanceLightNavigationBars = !dark
      }
    }
  }
  // App names, package identifiers and fallback strings can run opposite to the page direction.
  val base = MiuixTheme.textStyles
  val typography = remember(base) {
    base.copy(
      main = base.main.copy(textDirection = TextDirection.Content),
      body1 = base.body1.copy(textDirection = TextDirection.Content),
      body2 = base.body2.copy(textDirection = TextDirection.Content),
      title4 = base.title4.copy(textDirection = TextDirection.Content)
    )
  }
  CompositionLocalProvider(LocalAppearance provides appearance) {
    MiuixTheme(controller = controller, textStyles = typography, content = content)
  }
}

@Composable
internal fun rememberAppearanceController(appearance: AppearanceSettings, dark: Boolean): ThemeController {
  val monet = appearance.useMaterialColors && OsUtils.atLeastS()
  return remember(dark, monet) {
    ThemeController(
      colorSchemeMode = when {
        monet && dark -> ColorSchemeMode.MonetDark
        monet -> ColorSchemeMode.MonetLight
        dark -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.Light
      },
      isDark = dark
    )
  }
}
