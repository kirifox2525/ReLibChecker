package com.absinthe.libchecker.domain.home.ui

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.BuildConfig
import com.absinthe.libchecker.R
import com.absinthe.libchecker.ui.home.HomeTopBarAction
import com.absinthe.libchecker.ui.home.HomeTopBarPageConfig
import com.absinthe.libchecker.ui.home.HomeTopBarSearch
import com.absinthe.libchecker.ui.theme.LcSize
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.TopAppBarState
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun HomeTopBar(
  title: String,
  showBuildLabel: Boolean,
  toolbarLoading: Boolean,
  progressLoading: Boolean,
  showBack: Boolean,
  expandable: Boolean,
  blurActive: Boolean,
  isLifted: Boolean,
  isContentScrolled: Boolean = isLifted,
  backdrop: Backdrop?,
  titleAlpha: () -> Float,
  centerObstructionStart: Dp,
  topAppBarState: TopAppBarState,
  pageConfig: HomeTopBarPageConfig,
  onNavigateUp: () -> Unit,
  modifier: Modifier = Modifier
) {
  val search = pageConfig.search
  val searchExpanded = search != null && search.visible && search.expanded
  val useGlassTopBar = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && backdrop != null
  val barColor = if (useGlassTopBar || blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
  val scrollBehavior = MiuixScrollBehavior(state = topAppBarState)

  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(barColor)
      .testTag("home_top_bar")
  ) {
    if (searchExpanded) {
      HomeSearchTopBar(
        search = search,
        barColor = MiuixTheme.colorScheme.surface
      )
    } else if (useGlassTopBar) {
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
        centerObstructionStart = centerObstructionStart,
        navigationIcon = {
          if (showBack) {
            HomeBackButton(glass = true, onClick = onNavigateUp)
          }
        },
        actions = {
          HomeTopBarActions(
            glass = true,
            showBuildLabel = showBuildLabel,
            toolbarLoading = toolbarLoading,
            search = search,
            actions = pageConfig.actions
          )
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
            HomeBackButton(glass = false, onClick = onNavigateUp)
          }
        },
        actions = {
          HomeTopBarActions(
            glass = false,
            showBuildLabel = showBuildLabel,
            toolbarLoading = toolbarLoading,
            search = search,
            actions = pageConfig.actions
          )
        }
      )
    }

    if (progressLoading) {
      LinearProgressIndicator(modifier = Modifier.fillMaxWidth().testTag("home_progress"))
    } else if (!useGlassTopBar && !blurActive && isLifted) {
      HorizontalDivider()
    }
  }
}

@Composable
private fun HomeBackButton(glass: Boolean, onClick: () -> Unit) {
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

@Composable
private fun HomeTopBarActions(
  glass: Boolean,
  showBuildLabel: Boolean,
  toolbarLoading: Boolean,
  search: HomeTopBarSearch?,
  actions: List<HomeTopBarAction>
) {
  if (showBuildLabel && BuildConfig.IS_DEV_VERSION) {
    Image(
      painter = painterResource(R.drawable.ic_ci_label),
      contentDescription = null,
      modifier = Modifier.padding(end = 6.dp)
    )
  }
  if (toolbarLoading) {
    CircularProgressIndicator(
      modifier = Modifier.padding(end = 6.dp).testTag("home_loading"),
      size = 18.dp,
      strokeWidth = 2.dp
    )
  }
  if (search != null && search.visible) {
    val searchIcon = @Composable {
      Icon(
        painter = rememberSymbolPainter(MiuixIcons.Symbol.Search),
        contentDescription = stringResource(R.string.menu_search),
        modifier = Modifier.size(24.dp),
        tint = MiuixTheme.colorScheme.onSurface
      )
    }
    if (glass) {
      GlassIconButton(
        onClick = { search.onExpandedChange(true) },
        modifier = Modifier.testTag("home_action_search"),
        content = searchIcon
      )
    } else {
      IconButton(
        onClick = { search.onExpandedChange(true) },
        modifier = Modifier.size(LcSize.minTouch).testTag("home_action_search"),
        content = searchIcon
      )
    }
  }
  actions.forEach { action ->
    if (action.visible) {
      if (glass) Spacer(Modifier.width(8.dp))
      val actionIcon = @Composable {
        Icon(
          painter = painterResource(action.iconRes),
          contentDescription = stringResource(action.contentDescriptionRes),
          modifier = Modifier.size(24.dp),
          tint = MiuixTheme.colorScheme.onSurface
        )
      }
      if (glass) {
        GlassIconButton(
          onClick = { if (action.enabled) action.onClick() },
          modifier = Modifier.testTag(action.testTag),
          content = actionIcon
        )
      } else {
        IconButton(
          onClick = action.onClick,
          enabled = action.enabled,
          modifier = Modifier.size(LcSize.minTouch).testTag(action.testTag),
          content = actionIcon
        )
      }
    }
  }
}

@Composable
private fun HomeSearchTopBar(
  search: HomeTopBarSearch,
  barColor: Color
) {
  val focus = LocalFocusManager.current
  val haptic = LocalHapticFeedback.current
  var requestKeyboard by remember(search.suppressIme) { mutableStateOf(!search.suppressIme) }
  val iconRotation = remember { Animatable(0f) }

  LaunchedEffect(search.emptyShakeToken) {
    if (search.emptyShakeToken <= 0) return@LaunchedEffect
    haptic.performHapticFeedback(HapticFeedbackType.Reject)
    val keyframes = listOf(-10f, 10f, -6f, 6f, -3f, 3f, 0f)
    for (target in keyframes) {
      iconRotation.animateTo(target, animationSpec = tween(durationMillis = 60, easing = LinearEasing))
    }
  }

  LaunchedEffect(search.query) {
    if (search.query.isBlank() && iconRotation.value != 0f) {
      iconRotation.snapTo(0f)
    }
  }

  val hint = stringResource(R.string.search_hint)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(barColor)
      .statusBarsPadding()
      .heightIn(min = 56.dp)
      .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    HomeBackButton(
      glass = false,
      onClick = {
        focus.clearFocus()
        if (search.query.isNotEmpty()) {
          search.onQueryChange("")
        }
        search.onExpandedChange(false)
      }
    )
    Spacer(Modifier.width(4.dp))
    InputField(
      query = search.query,
      onQueryChange = search.onQueryChange,
      onSearch = { focus.clearFocus() },
      expanded = requestKeyboard,
      onExpandedChange = { if (it) requestKeyboard = true },
      label = hint,
      modifier = Modifier
        .weight(1f)
        .testTag("home_search")
        .semantics { contentDescription = hint },
      leadingIcon = {
        Icon(
          painter = rememberSymbolPainter(MiuixIcons.Symbol.Search),
          contentDescription = null,
          modifier = Modifier
            .padding(start = 14.dp, end = 8.dp)
            .size(20.dp)
            .testTag("home_search_icon")
            .graphicsLayer {
              rotationZ = iconRotation.value
              transformOrigin = TransformOrigin(19.75f / 24f, 19.75f / 24f)
            },
          tint = MiuixTheme.colorScheme.onSurfaceSecondary
        )
      }
    )
  }
}
