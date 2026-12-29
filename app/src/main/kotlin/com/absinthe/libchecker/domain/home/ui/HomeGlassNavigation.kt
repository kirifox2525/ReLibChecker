package com.absinthe.libchecker.domain.home.ui

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.home.presentation.HomeDestination
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.material.GlassDefaults

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
internal fun HomeGlassNavigation(
  destination: HomeDestination,
  mini: Boolean,
  backdrop: Backdrop?,
  refract: Boolean,
  onSelect: (HomeDestination) -> Unit,
  onRecent: (HomeDestination) -> Unit
) {
  val baseStyle = GlassDefaults.Style
  val resolvedStyle = remember(baseStyle, refract) {
    if (refract) {
      baseStyle
    } else {
      baseStyle.copy(
        refract = baseStyle.refract.copy(ior = 1f),
        reflect = baseStyle.reflect.copy(strength = 0f, lighten = 0f)
      )
    }
  }
  val labels = HomeDestination.entries.map { it.label() }
  val icons = HomeDestination.entries.map { it.icon() }
  val items = remember(labels, icons, mini) {
    HomeDestination.entries.mapIndexed { index, _ ->
      val label = labels[index]
      GlassNavigationItem(icon = icons[index], label = label.takeUnless { mini }, contentDescription = label)
    }
  }
  GlassNavigationBar(
    items = items,
    selectedIndex = destination.ordinal,
    onSelect = { onSelect(HomeDestination.entries[it]) },
    backdrop = backdrop,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("home_floating")
      .recentRegions(GlassNavigationBarDefaults.ContentPaddingHorizontal, onRecent),
    defaultWindowInsetsPadding = false,
    height = if (mini) 56.dp else 64.dp,
    style = resolvedStyle
  )
}

@Composable
internal fun HomeGlassRail(
  destination: HomeDestination,
  backdrop: Backdrop?,
  state: GlassNavigationRailState,
  onSelect: (HomeDestination) -> Unit
) {
  val labels = HomeDestination.entries.map { it.label() }
  val icons = HomeDestination.entries.map { it.icon() }
  val items = remember(labels, icons) {
    HomeDestination.entries.mapIndexed { index, _ ->
      val label = labels[index]
      GlassNavigationItem(icon = icons[index], label = label, contentDescription = label)
    }
  }
  GlassNavigationRail(
    items = items,
    selectedIndex = destination.ordinal,
    onSelect = { onSelect(HomeDestination.entries[it]) },
    backdrop = backdrop,
    modifier = Modifier.fillMaxSize().testTag("home_glass_rail"),
    state = state,
    expandContentDescription = stringResource(R.string.expand_home_sidebar),
    collapseContentDescription = stringResource(R.string.collapse_home_sidebar)
  )
}
