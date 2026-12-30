package com.absinthe.libchecker.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.ui.theme.LcSize
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.TopAppBarState
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SubpageTopBar(
  title: String,
  showBack: Boolean,
  expandable: Boolean,
  blurActive: Boolean,
  isContentScrolled: Boolean,
  backdrop: Backdrop?,
  topAppBarState: TopAppBarState,
  onNavigateUp: () -> Unit,
  modifier: Modifier = Modifier,
  scrollBehavior: ScrollBehavior = MiuixScrollBehavior(state = topAppBarState),
  titleAlpha: () -> Float = { 1f },
  backgroundAlpha: () -> Float = { 1f },
  centerObstructionStart: Dp = Dp.Unspecified
) {
  val useGlassTopBar = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && backdrop != null && blurActive
  val barColor = if (useGlassTopBar || blurActive) Color.Transparent else MiuixTheme.colorScheme.surface

  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(barColor)
      .testTag("home_top_bar")
  ) {
    if (useGlassTopBar) {
      GlassTopAppBar(
        title = title,
        isContentScrolled = isContentScrolled || topAppBarState.contentOffset < -1f,
        modifier = Modifier.testTag("home_title_bar").semantics { heading() },
        contentModifier = Modifier.statusBarsPadding(),
        expandable = expandable,
        progressiveBlur = blurActive,
        backdrop = backdrop,
        scrollBehavior = scrollBehavior,
        defaultWindowInsetsPadding = false,
        titleAlpha = titleAlpha,
        backgroundAlpha = backgroundAlpha,
        centerObstructionStart = centerObstructionStart,
        navigationIcon = {
          if (showBack) {
            SubpageBackButton(glass = true, onClick = onNavigateUp)
          }
        }
      )
    } else {
      TopAppBar(
        title = title,
        modifier = Modifier.statusBarsPadding().testTag("home_title_bar").semantics { heading() },
        expandable = expandable,
        color = Color.Transparent,
        titleColor = MiuixTheme.colorScheme.onSurface,
        largeTitle = title,
        largeTitleColor = MiuixTheme.colorScheme.onSurface,
        scrollBehavior = scrollBehavior,
        defaultWindowInsetsPadding = false,
        titlePadding = LcSize.pageInset,
        navigationIconPadding = 4.dp,
        actionIconPadding = 8.dp,
        centerObstructionStart = centerObstructionStart,
        navigationIcon = {
          if (showBack) {
            SubpageBackButton(glass = false, onClick = onNavigateUp)
          }
        }
      )
    }

    if (!useGlassTopBar && !blurActive && isContentScrolled) {
      HorizontalDivider()
    }
  }
}

@Composable
private fun SubpageBackButton(glass: Boolean, onClick: () -> Unit) {
  val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
  val content = @Composable {
    Icon(
      painter = rememberSymbolPainter(MiuixIcons.Symbol.Back),
      contentDescription = stringResource(androidx.appcompat.R.string.abc_action_bar_up_description),
      modifier = Modifier.size(24.dp).scale(if (rtl) -1f else 1f, 1f),
      tint = MiuixTheme.colorScheme.onSurface
    )
  }
  if (glass) {
    GlassIconButton(onClick = onClick, modifier = Modifier.testTag("home_nav_back"), content = content)
  } else {
    IconButton(onClick = onClick, modifier = Modifier.size(LcSize.minTouch).testTag("home_nav_back"), content = content)
  }
}
