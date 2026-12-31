package com.absinthe.libchecker.domain.home.ui

import android.os.Build
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.home.presentation.HomeDestination
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.view.app.FloatingNavigationRailView
import com.absinthe.libchecker.view.app.HomeNavigationHost
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.LocalNavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.All
import top.yukonga.miuix.kmp.icon.symbol.AppData
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.Camera2
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun HomeNavigationHost.installHomeNavigation(
  appearance: AppearanceSettingsRepository,
  content: @Composable () -> Unit
) {
  val bar = ComposeView(context).apply {
    clipChildren = false
    clipToPadding = false
  }
  bar.setLibCheckerContent(appearance, content)
  addView(
    bar,
    FrameLayout.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      if (this is FloatingNavigationRailView) ViewGroup.LayoutParams.MATCH_PARENT else ViewGroup.LayoutParams.WRAP_CONTENT,
      Gravity.CENTER
    )
  )
}

@Composable
internal fun HomeNavigation(
  destination: HomeDestination,
  rail: Boolean,
  floating: Boolean,
  mini: Boolean,
  backdrop: Backdrop?,
  refract: Boolean,
  padSidebar: Boolean,
  glassRailState: GlassNavigationRailState?,
  searching: Boolean,
  onSelect: (HomeDestination) -> Unit,
  onRecent: (HomeDestination) -> Unit
) {
  if (rail && padSidebar && glassRailState != null) {
    // The collapsed capsule shares the search field's bounds. Keep the expanded sidebar available.
    AnimatedVisibility(
      visible = glassRailState.expanded || !searching,
      enter = fadeIn(tween(150, delayMillis = 100)),
      exit = fadeOut(tween(80))
    ) {
      HomeGlassRail(
        destination = destination,
        backdrop = backdrop,
        state = glassRailState,
        onSelect = onSelect
      )
    }
  } else if (rail) {
    NavigationRail(
      modifier = Modifier.fillMaxSize().then(if (floating) Modifier.clip(RoundedCornerShape(LcSize.cardRadius)) else Modifier),
      expanded = false,
      color = if (floating) MiuixTheme.colorScheme.surfaceContainer else MiuixTheme.colorScheme.surface,
      showDivider = !floating,
      defaultWindowInsetsPadding = false,
      minWidth = 0.dp
    ) {
      HomeDestination.entries.forEach { page ->
        key(page) {
          NavigationRailItem(
            selected = destination == page,
            onClick = { onSelect(page) },
            icon = page.icon(),
            label = page.label(),
            modifier = page.tabModifier(onRecent)
          )
        }
      }
    }
  } else if (floating && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    HomeGlassNavigation(destination, mini, backdrop, refract, onSelect, onRecent)
  } else if (floating) {
    FloatingNavigationBar(
      modifier = Modifier.fillMaxWidth().height(if (mini) 56.dp else 64.dp).testTag("home_floating"),
      defaultWindowInsetsPadding = false,
      showDivider = true
    ) {
      if (mini) {
        HomeDestination.entries.forEach { page ->
          key(page) {
            FloatingNavigationBarItem(
              selected = destination == page,
              onClick = { onSelect(page) },
              icon = page.icon(),
              label = page.label(),
              modifier = page.tabModifier(onRecent)
            )
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          CompositionLocalProvider(LocalNavigationBarDisplayMode provides NavigationBarDisplayMode.IconAndText) {
            HomeDestination.entries.forEach { page ->
              key(page) {
                NavigationBarItem(
                  selected = destination == page,
                  onClick = { onSelect(page) },
                  icon = page.icon(),
                  label = page.label(),
                  modifier = page.tabModifier(onRecent)
                )
              }
            }
          }
        }
      }
    }
  } else {
    HomeBarItems(destination, onSelect, onRecent, divider = backdrop == null)
  }
}

@Composable
private fun HomeBarItems(
  destination: HomeDestination,
  onSelect: (HomeDestination) -> Unit,
  onRecent: (HomeDestination) -> Unit,
  divider: Boolean,
  mini: Boolean = false
) {
  NavigationBar(
    color = if (divider) MiuixTheme.colorScheme.surface else Color.Transparent,
    showDivider = divider,
    defaultWindowInsetsPadding = false,
    mode = if (mini) NavigationBarDisplayMode.IconOnly else NavigationBarDisplayMode.IconAndText
  ) {
    HomeDestination.entries.forEach { page ->
      key(page) {
        NavigationBarItem(
          selected = destination == page,
          onClick = { onSelect(page) },
          icon = page.icon(),
          label = page.label(),
          modifier = page.tabModifier(onRecent)
        )
      }
    }
  }
}

@get:StringRes
internal val HomeDestination.labelRes get() = when (this) {
  HomeDestination.APP_LIST -> R.string.title_app_list
  HomeDestination.STATISTICS -> R.string.title_statistics
  HomeDestination.SNAPSHOT -> R.string.title_snapshot
  HomeDestination.SETTINGS -> R.string.title_settings
}

@Composable
internal fun HomeDestination.label() = stringResource(labelRes)

@Composable
internal fun HomeDestination.icon(): ImageVector = remember(this) {
  when (this) {
    HomeDestination.APP_LIST -> MiuixIcons.Symbol.All.toImageVector()
    HomeDestination.STATISTICS -> MiuixIcons.Symbol.AppData.toImageVector()
    HomeDestination.SNAPSHOT -> MiuixIcons.Symbol.Camera2.toImageVector()
    HomeDestination.SETTINGS -> MiuixIcons.Symbol.AppSettings.toImageVector()
  }
}

@Composable
private fun HomeDestination.tabModifier(onRecent: (HomeDestination) -> Unit): Modifier {
  val tab = Modifier.testTag("home_$name")
  val label = when (this) {
    HomeDestination.APP_LIST -> stringResource(R.string.recent_apps)
    HomeDestination.STATISTICS -> stringResource(R.string.recent_libraries)
    else -> return tab
  }
  val recent = rememberUpdatedState(onRecent)
  return tab.semantics {
    onLongClick(label) {
      recent.value(this@tabModifier)
      true
    }
  }.pointerInput(this) {
    awaitEachGesture {
      val down = awaitFirstDown(requireUnconsumed = false)
      if (awaitLongPressOrCancellation(down.id) != null) {
        recent.value(this@tabModifier)
        // Consume release before the selectable item can also switch pages.
        do {
          val event = awaitPointerEvent(PointerEventPass.Initial)
          event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
      }
    }
  }
}

@Composable
internal fun Modifier.recentRegions(inset: Dp, onRecent: (HomeDestination) -> Unit): Modifier {
  val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
  val recent = rememberUpdatedState(onRecent)
  val apps = stringResource(R.string.recent_apps)
  val libraries = stringResource(R.string.recent_libraries)
  return semantics {
    customActions = listOf(
      CustomAccessibilityAction(apps) {
        recent.value(HomeDestination.APP_LIST)
        true
      },
      CustomAccessibilityAction(libraries) {
        recent.value(HomeDestination.STATISTICS)
        true
      }
    )
  }.pointerInput(inset, isRtl) {
    awaitEachGesture {
      val down = awaitFirstDown(requireUnconsumed = false)
      val insetPx = inset.toPx()
      val width = size.width - 2 * insetPx
      if (width <= 0) return@awaitEachGesture
      val x = if (isRtl) size.width - down.position.x else down.position.x
      val fraction = (x - insetPx) / width
      val index = (fraction * HomeDestination.entries.size).toInt()
      if (fraction < 0f || index !in 0..1) return@awaitEachGesture
      if (awaitLongPressOrCancellation(down.id) != null) {
        recent.value(HomeDestination.entries[index])
        do {
          val event = awaitPointerEvent(PointerEventPass.Initial)
          event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
      }
    }
  }
}
