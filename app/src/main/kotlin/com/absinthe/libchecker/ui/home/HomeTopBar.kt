package com.absinthe.libchecker.ui.home

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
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
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val SearchEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

@Composable
internal fun HomeTopBar(
  title: String,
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
  modifier: Modifier = Modifier,
  isActivePage: Boolean = true,
  navigationContent: (@Composable (Boolean) -> Unit)? = null,
  tagSuffix: String = ""
) {
  val search = pageConfig.search
  val searchExpanded = search != null && search.visible && search.expanded
  val barAlpha = rememberGlassSearchBarAlpha(searchExpanded)
  val useGlassTopBar = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && backdrop != null && blurActive
  val barColor = if (useGlassTopBar || blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
  val scrollBehavior = MiuixScrollBehavior(state = topAppBarState)
  fun tag(base: String) = if (isActivePage) base else "${base}_$tagSuffix"

  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(barColor)
      .testTag(tag("home_top_bar"))
  ) {
    val searchHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
      GlassSearchOverlayDefaults.BarHeight + GlassSearchOverlayDefaults.VerticalPadding * 2
    Box(Modifier.fillMaxWidth()) {
      AnimatedContent(
        targetState = searchExpanded,
        transitionSpec = {
          (EnterTransition.None togetherWith fadeOut(tween(150)))
            .using(SizeTransform(clip = false) { _, _ -> tween(400, easing = SearchEasing) })
        },
        label = "homeSearchHeight"
      ) { showSearch ->
        if (showSearch) {
          Spacer(Modifier.fillMaxWidth().height(searchHeight))
        } else if (useGlassTopBar) {
          GlassTopAppBar(
            title = title,
            isContentScrolled = isContentScrolled || topAppBarState.contentOffset < -1f ||
              topAppBarState.overscrollOffset < -1f,
            modifier = Modifier.testTag(tag("home_title_bar")).semantics { heading() },
            contentModifier = Modifier.statusBarsPadding().glassSearchBarTransition(searchExpanded) { barAlpha.value },
            expandable = expandable,
            progressiveBlur = blurActive,
            backdrop = backdrop,
            scrollBehavior = scrollBehavior,
            defaultWindowInsetsPadding = false,
            titleAlpha = titleAlpha,
            centerObstructionStart = centerObstructionStart,
            navigationIcon = {
              if (navigationContent != null) {
                navigationContent(true)
              } else if (showBack) {
                HomeBackButton(glass = true, testTag = tag("home_nav_back"), onClick = onNavigateUp)
              }
            },
            actions = {
              HomeTopBarActions(
                glass = true,
                toolbarLoading = toolbarLoading,
                search = search,
                actions = pageConfig.actions,
                tag = ::tag
              )
            }
          )
        } else {
          TopAppBar(
            title = title,
            modifier = Modifier
              .statusBarsPadding()
              .glassSearchBarTransition(searchExpanded, blurEnabled = false) { barAlpha.value }
              .testTag(tag("home_title_bar"))
              .semantics { heading() },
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
              if (navigationContent != null) {
                navigationContent(false)
              } else if (showBack) {
                HomeBackButton(glass = false, testTag = tag("home_nav_back"), onClick = onNavigateUp)
              }
            },
            actions = {
              HomeTopBarActions(
                glass = false,
                toolbarLoading = toolbarLoading,
                search = search,
                actions = pageConfig.actions,
                tag = ::tag
              )
            }
          )
        }
      }
      if (search != null && isActivePage) {
        HomeSearchOverlay(search, searchExpanded, blurActive, Modifier.fillMaxWidth().height(searchHeight))
      }
    }

    if (progressLoading) {
      LinearProgressIndicator(modifier = Modifier.fillMaxWidth().testTag(tag("home_progress")))
    } else if (!useGlassTopBar && !blurActive && isLifted) {
      HorizontalDivider()
    }
  }
}

@Composable
internal fun HomeBackButton(
  glass: Boolean,
  onClick: () -> Unit,
  testTag: String = "home_nav_back"
) {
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
    GlassIconButton(onClick = onClick, modifier = Modifier.testTag(testTag), content = content)
  } else {
    IconButton(onClick = onClick, modifier = Modifier.size(LcSize.minTouch).testTag(testTag), content = content)
  }
}

@Composable
private fun HomeTopBarActions(
  glass: Boolean,
  toolbarLoading: Boolean,
  search: HomeTopBarSearch?,
  actions: List<HomeTopBarAction>,
  tag: (String) -> String
) {
  if (toolbarLoading) {
    CircularProgressIndicator(
      modifier = Modifier.padding(end = 6.dp).testTag(tag("home_loading")),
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
        modifier = Modifier.testTag(tag("home_action_search")),
        content = searchIcon
      )
    } else {
      IconButton(
        onClick = { search.onExpandedChange(true) },
        modifier = Modifier.size(LcSize.minTouch).testTag(tag("home_action_search")),
        content = searchIcon
      )
    }
  }
  actions.forEach { action ->
    if (action.visible) {
      if (glass) Spacer(Modifier.width(8.dp))
      val anchor = action.popupAnchor
      val button = Modifier.testTag(tag(action.testTag))
      val anchored = if (anchor == null) button else button.glassPopupAnchor(anchor, LcSize.minTouch / 2)
      val actionIcon = @Composable {
        Icon(
          painter = rememberSymbolPainter(action.symbol),
          contentDescription = stringResource(action.contentDescriptionRes),
          modifier = Modifier.size(24.dp).then(if (anchor == null) Modifier else Modifier.glassPopupAnchorContent(anchor)),
          tint = MiuixTheme.colorScheme.onSurface
        )
      }
      if (glass) {
        GlassIconButton(
          onClick = { if (action.enabled) action.onClick() },
          modifier = anchored,
          content = actionIcon
        )
      } else {
        IconButton(
          onClick = action.onClick,
          enabled = action.enabled,
          modifier = anchored.size(LcSize.minTouch),
          content = actionIcon
        )
      }
    }
  }
}

@Composable
private fun HomeSearchOverlay(
  search: HomeTopBarSearch,
  expanded: Boolean,
  blurActive: Boolean,
  modifier: Modifier
) {
  val haptic = LocalHapticFeedback.current
  val dismiss = {
    if (search.query.isNotEmpty()) search.onQueryChange("")
    search.onExpandedChange(false)
  }
  val initialShakeToken = remember { search.emptyShakeToken }
  LaunchedEffect(search.emptyShakeToken) {
    if (expanded && search.emptyShakeToken > initialShakeToken) haptic.performHapticFeedback(HapticFeedbackType.Reject)
  }

  // rc06 owns and clears the overlay text. Only restored sessions need a controlled field.
  val restored = remember(expanded) { expanded && (search.suppressIme || search.query.isNotEmpty()) }
  val bar = modifier.consumeWindowInsets(WindowInsets.ime).testTag("home_search")
  val hint = stringResource(R.string.search_hint)
  val padding = GlassSearchOverlayDefaults.VerticalPadding
  if (restored) {
    val focus = LocalFocusManager.current
    var focused by remember { mutableStateOf(!search.suppressIme) }
    Row(
      modifier = bar
        .background(MiuixTheme.colorScheme.surface)
        .statusBarsPadding()
        .padding(horizontal = GlassSearchOverlayDefaults.HorizontalPadding, vertical = padding),
      verticalAlignment = Alignment.CenterVertically
    ) {
      InputField(
        query = search.query,
        onQueryChange = search.onQueryChange,
        onSearch = { focus.clearFocus() },
        expanded = focused,
        onExpandedChange = { focused = it },
        label = hint,
        modifier = Modifier.weight(1f).height(GlassSearchOverlayDefaults.BarHeight)
      )
      Spacer(Modifier.width(10.dp))
      IconButton(onClick = dismiss, modifier = Modifier.size(GlassSearchOverlayDefaults.BarHeight)) {
        Icon(
          painter = rememberSymbolPainter(MiuixIcons.Symbol.Close1),
          contentDescription = stringResource(android.R.string.cancel),
          modifier = Modifier.size(28.dp)
        )
      }
    }
    return
  }

  // The existing list stays mounted as the results pane below the toolbar.
  GlassSearchOverlay(
    expanded = expanded,
    onDismissRequest = dismiss,
    modifier = bar,
    label = hint,
    scrollMaterialThreshold = padding + 6.dp,
    blurEnabled = blurActive
  ) { text ->
    LaunchedEffect(text, expanded) {
      if (expanded && text != search.query) search.onQueryChange(text)
    }
  }
}
