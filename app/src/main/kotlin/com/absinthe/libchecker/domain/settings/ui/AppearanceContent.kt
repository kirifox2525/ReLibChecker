package com.absinthe.libchecker.domain.settings.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettings
import com.absinthe.libchecker.ui.components.LibCheckerScaffold
import com.absinthe.libchecker.ui.components.SubpageTopBar
import com.absinthe.libchecker.ui.theme.isDarkTheme
import com.absinthe.libchecker.utils.OsUtils
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun AppearanceScreen(
  appearance: AppearanceSettings,
  legacySnapshotDetail: Boolean,
  startInset: Dp = 0.dp,
  blurActive: Boolean = true,
  centerObstructionStart: Dp = Dp.Unspecified,
  listState: LazyListState = rememberLazyListState(),
  onBack: () -> Unit,
  onSelectDarkMode: (String) -> Unit,
  onMaterialColorsChange: (Boolean) -> Unit,
  onBlurChange: (Boolean) -> Unit,
  onColorfulIconChange: (Boolean) -> Unit,
  onLegacySnapshotDetailChange: (Boolean) -> Unit
) {
  val density = LocalDensity.current
  val wide = shouldShowSplitPane()
  val scrollBehavior = MiuixScrollBehavior()
  var expandedTopBarHeightPx by remember { mutableIntStateOf(0) }
  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
  val captionBottom = WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
  val fallbackBarHeight = if (!wide) 108.dp else 56.dp
  val topInset = if (expandedTopBarHeightPx > 0) {
    with(density) { expandedTopBarHeightPx.toDp() }
  } else {
    statusBarTop + fallbackBarHeight
  }
  val isContentScrolled by remember(listState) {
    derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
  }

  val followSystem = appearance.darkMode == Constants.DARK_MODE_FOLLOW_SYSTEM
  val effectiveDark = appearance.isDarkTheme()

  LibCheckerScaffold(
    blurEnabled = blurActive,
    hostPopups = false,
    topBar = { backdrop ->
      SubpageTopBar(
        title = stringResource(R.string.pref_group_appearance),
        showBack = true,
        expandable = !wide,
        blurActive = blurActive,
        isContentScrolled = isContentScrolled,
        backdrop = backdrop,
        topAppBarState = scrollBehavior.state,
        scrollBehavior = scrollBehavior,
        centerObstructionStart = centerObstructionStart,
        onNavigateUp = onBack,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(start = startInset)
          .onSizeChanged { size ->
            if (size.height > 0 && (scrollBehavior.state.collapsedFraction < 0.01f || expandedTopBarHeightPx == 0)) {
              if (expandedTopBarHeightPx != size.height) {
                expandedTopBarHeightPx = size.height
              }
            }
          }
      )
    }
  ) {
    LazyColumn(
      state = listState,
      modifier = Modifier
        .testTag("appearance_list")
        .fillMaxSize()
        .scrollEndHaptic()
        .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
        .nestedScroll(scrollBehavior.nestedScrollConnection),
      contentPadding = PaddingValues(
        start = startInset,
        top = topInset,
        bottom = navBottom + captionBottom + 12.dp
      ),
      overscrollEffect = null
    ) {
      item(key = "themeModes") {
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).selectableGroup()) {
          RadioButtonPreference(
            title = stringResource(R.string.appearance_theme_light),
            selected = !effectiveDark,
            onClick = { onSelectDarkMode(Constants.DARK_MODE_OFF) },
            modifier = Modifier.testTag("appearance_theme_light")
          )
          RadioButtonPreference(
            title = stringResource(R.string.appearance_theme_dark),
            selected = effectiveDark,
            onClick = { onSelectDarkMode(Constants.DARK_MODE_ON) },
            modifier = Modifier.testTag("appearance_theme_dark")
          )
        }
      }
      item(key = "themePreferences") {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
        ) {
          SwitchPreference(
            title = stringResource(R.string.appearance_follow_system),
            checked = followSystem,
            onCheckedChange = { checked ->
              val nextMode = when {
                checked -> Constants.DARK_MODE_FOLLOW_SYSTEM
                effectiveDark -> Constants.DARK_MODE_ON
                else -> Constants.DARK_MODE_OFF
              }
              onSelectDarkMode(nextMode)
            },
            modifier = Modifier
              .testTag(Constants.PREF_DARK_MODE)
              .semantics { toggleableState = ToggleableState(followSystem) }
          )
          if (OsUtils.atLeastS()) {
            SwitchPreference(
              title = stringResource(R.string.appearance_monet_colors),
              checked = appearance.useMaterialColors,
              onCheckedChange = onMaterialColorsChange,
              modifier = Modifier
                .testTag(Constants.PREF_MATERIAL_COLORS)
                .semantics { toggleableState = ToggleableState(appearance.useMaterialColors) }
            )
          }
        }
      }
      item(key = "interface") {
        ThemeSettingsGroup(R.string.appearance_category_interface) {
          if (OsUtils.atLeastT()) {
            SwitchPreference(
              title = stringResource(R.string.appearance_blur),
              summary = stringResource(R.string.appearance_blur_summary),
              checked = appearance.effectiveBlurEnabled,
              onCheckedChange = onBlurChange,
              modifier = Modifier
                .testTag(Constants.PREF_NAVIGATION_EFFECT)
                .semantics { toggleableState = ToggleableState(appearance.effectiveBlurEnabled) }
            )
          }
          SwitchPreference(
            title = stringResource(R.string.colorful_icon),
            summary = stringResource(R.string.colorful_icon_summary),
            checked = appearance.colorfulRuleIcon,
            onCheckedChange = onColorfulIconChange,
            modifier = Modifier
              .testTag(Constants.PREF_COLORFUL_ICON)
              .semantics { toggleableState = ToggleableState(appearance.colorfulRuleIcon) }
          )
          SwitchPreference(
            title = stringResource(R.string.legacy_snapshot_detail),
            summary = stringResource(R.string.legacy_snapshot_detail_summary),
            checked = legacySnapshotDetail,
            onCheckedChange = onLegacySnapshotDetailChange,
            modifier = Modifier
              .testTag(Constants.PREF_LEGACY_SNAPSHOT_DETAIL)
              .semantics { toggleableState = ToggleableState(legacySnapshotDetail) }
          )
        }
      }
    }
  }
}

@Composable
private fun shouldShowSplitPane(): Boolean {
  val windowInfo = LocalWindowInfo.current
  val density = LocalDensity.current
  val size = windowInfo.containerSize
  return with(density) {
    val width = size.width.toDp()
    width >= 840.dp || (width >= 600.dp && size.height.toDp() < width * 1.2f)
  }
}

@Composable
private fun ThemeSettingsGroup(
  @StringRes title: Int,
  content: @Composable ColumnScope.() -> Unit
) {
  Column {
    SmallTitle(
      text = stringResource(title),
      modifier = Modifier.semantics { heading() }
    )
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
      content = content
    )
  }
}
