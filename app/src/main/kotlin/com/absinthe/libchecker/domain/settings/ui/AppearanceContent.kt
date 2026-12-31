package com.absinthe.libchecker.domain.settings.ui

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.domain.settings.appearance.NightModeResolver
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettings
import com.absinthe.libchecker.ui.components.SubpageTopBar
import com.absinthe.libchecker.utils.OsUtils
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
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
  val colors = MiuixTheme.colorScheme
  val density = LocalDensity.current
  val wide = shouldShowSplitPane()
  val shaderSupported = isRuntimeShaderSupported()
  val backdrop = if (shaderSupported && blurActive) rememberLayerBackdrop(backgroundColor = colors.surface) else null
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

  val systemDark = isSystemInDarkTheme()
  val followSystem = appearance.darkMode == Constants.DARK_MODE_FOLLOW_SYSTEM
  val effectiveDark = when (NightModeResolver.resolve(appearance.darkMode)) {
    AppCompatDelegate.MODE_NIGHT_YES -> true
    AppCompatDelegate.MODE_NIGHT_NO -> false
    else -> systemDark
  }
  val monetEnabled = appearance.useMaterialColors && OsUtils.atLeastS()

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = colors.surface,
    popupHost = {},
    contentWindowInsets = WindowInsets(0)
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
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
          item(key = "themePreviews") {
            ThemeModePreviews(
              effectiveDark = effectiveDark,
              monetEnabled = monetEnabled,
              wide = wide,
              onSelectDarkMode = onSelectDarkMode
            )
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
  }
}

@Composable
private fun shouldShowSplitPane(): Boolean {
  val windowInfo = LocalWindowInfo.current
  val density = LocalDensity.current
  return remember(windowInfo, density) {
    val containerSize = windowInfo.containerSize
    if (containerSize.width <= 0) {
      false
    } else {
      with(density) {
        val widthDp = containerSize.width.toDp()
        val heightDp = containerSize.height.toDp()
        val ratio = heightDp / widthDp
        widthDp >= 840.dp || (widthDp >= 600.dp && ratio < 1.2f)
      }
    }
  }
}

@Composable
private fun ThemeModePreviews(
  effectiveDark: Boolean,
  monetEnabled: Boolean,
  wide: Boolean,
  onSelectDarkMode: (String) -> Unit
) {
  val lightColors = previewMonetColors(monetEnabled = monetEnabled, dark = false)
  val darkColors = previewMonetColors(monetEnabled = monetEnabled, dark = true)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 12.dp)
      .selectableGroup(),
    horizontalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    ThemeModePreview(
      title = stringResource(R.string.appearance_theme_light),
      dark = false,
      wide = wide,
      colors = lightColors,
      selected = !effectiveDark,
      onClick = { onSelectDarkMode(Constants.DARK_MODE_OFF) },
      modifier = Modifier
        .weight(1f)
        .testTag("appearance_theme_light")
    )
    ThemeModePreview(
      title = stringResource(R.string.appearance_theme_dark),
      dark = true,
      wide = wide,
      colors = darkColors,
      selected = effectiveDark,
      onClick = { onSelectDarkMode(Constants.DARK_MODE_ON) },
      modifier = Modifier
        .weight(1f)
        .testTag("appearance_theme_dark")
    )
  }
}

@Composable
private fun previewMonetColors(monetEnabled: Boolean, dark: Boolean): Colors? {
  if (!monetEnabled) return null
  val controller = remember(dark) {
    ThemeController(colorSchemeMode = ColorSchemeMode.MonetSystem, isDark = dark)
  }
  return controller.currentColors()
}

@Composable
private fun ThemeModePreview(
  title: String,
  dark: Boolean,
  wide: Boolean,
  colors: Colors?,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val accent = MiuixTheme.colorScheme.primary
  Card(
    modifier = modifier.selectable(
      selected = selected,
      interactionSource = null,
      indication = null,
      role = Role.RadioButton,
      onClick = onClick
    ),
    cornerRadius = 26.dp,
    insideMargin = PaddingValues(bottom = 6.dp),
    colors = CardDefaults.defaultColors(color = Color.Transparent)
  ) {
    ThemeModeIllustration(
      dark = dark,
      wide = wide,
      colors = colors,
      modifier = Modifier
        .fillMaxWidth()
        .squircleBorder(3.dp, if (selected) accent else Color.Transparent, 26.dp)
        .padding(6.dp)
    )
    Text(
      text = title,
      modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
      color = if (selected) accent else MiuixTheme.colorScheme.onSurfaceSecondary,
      style = MiuixTheme.textStyles.body2,
      fontWeight = FontWeight.Medium,
      textAlign = TextAlign.Center
    )
  }
}

@Composable
private fun ThemeModeIllustration(
  dark: Boolean,
  wide: Boolean,
  colors: Colors?,
  modifier: Modifier = Modifier
) {
  val gradient = remember { Brush.verticalGradient(listOf(Color(0xFF406EFF), Color(0xFF55B9FA))) }
  val panelColor = if (dark) Color.Black.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.2f)
  val lineColor = if (dark) Color.White.copy(alpha = 0.35f) else Color(0xFF285ABC).copy(alpha = 0.6f)
  Canvas(
    modifier = modifier
      .aspectRatio(if (wide) 2f else 1f)
      .squircleClip(20.dp)
  ) {
    if (colors == null) drawRect(brush = gradient) else drawRect(color = colors.background)

    val illustrationWidth = size.width * if (wide) 0.7f else 1f
    val start = (size.width - illustrationWidth) / 2f
    val unitX = illustrationWidth / 680f
    val unitY = size.height / 680f
    val cornerUnit = minOf(unitX, unitY)
    repeat(2) { panel ->
      val top = 148f + 208f * panel
      val containerColor = if (panel == 0) colors?.secondaryContainerVariant else colors?.surfaceContainer
      val contentColor = if (panel == 0) colors?.onSecondaryContainerVariant else colors?.onSurfaceContainer
      drawRoundRect(
        color = containerColor ?: panelColor,
        topLeft = Offset(start + 48f * unitX, top * unitY),
        size = Size(584f * unitX, 176f * unitY),
        cornerRadius = CornerRadius(44f * cornerUnit)
      )
      repeat(2) { line ->
        drawRoundRect(
          color = contentColor ?: lineColor,
          topLeft = Offset(start + 112f * unitX, (top + 52f + 48f * line) * unitY),
          size = Size((if (line == 0) 460f else 312f) * unitX, 24f * unitY),
          cornerRadius = CornerRadius(12f * cornerUnit)
        )
      }
    }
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
