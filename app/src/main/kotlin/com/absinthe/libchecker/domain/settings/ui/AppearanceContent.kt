package com.absinthe.libchecker.domain.settings.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.domain.settings.appearance.NightModeResolver
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettings
import com.absinthe.libchecker.ui.components.SubpageTopBar
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.utils.OsUtils
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBarState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AppearanceScreen(
  appearance: AppearanceSettings,
  legacySnapshotDetail: Boolean,
  startInset: Dp = 0.dp,
  blurActive: Boolean = true,
  centerObstructionStart: Dp = Dp.Unspecified,
  scrollState: ScrollState = rememberScrollState(),
  onBack: () -> Unit,
  onSelectDarkMode: (String) -> Unit,
  onMaterialColorsChange: (Boolean) -> Unit,
  onBlurChange: (Boolean) -> Unit,
  onColorfulIconChange: (Boolean) -> Unit,
  onLegacySnapshotDetailChange: (Boolean) -> Unit
) {
  val colors = MiuixTheme.colorScheme
  val density = LocalDensity.current
  val shaderSupported = isRuntimeShaderSupported()
  val backdrop = if (shaderSupported) rememberLayerBackdrop(backgroundColor = colors.surface) else null
  var topBarHeightPx by remember { mutableIntStateOf(0) }
  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
  val topInset = if (topBarHeightPx > 0) with(density) { topBarHeightPx.toDp() } else statusBarTop + 56.dp
  val topAppBarState = remember { TopAppBarState(-Float.MAX_VALUE, 0f, 0f) }

  val systemDark = isSystemInDarkTheme()
  val followSystem = appearance.darkMode == Constants.DARK_MODE_FOLLOW_SYSTEM
  val effectiveDark = when (NightModeResolver.resolve(appearance.darkMode)) {
    AppCompatDelegate.MODE_NIGHT_YES -> true
    AppCompatDelegate.MODE_NIGHT_NO -> false
    else -> systemDark
  }
  val rowPadding = PaddingValues(horizontal = LcSize.pageInset, vertical = 14.dp)

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = colors.surface,
    contentWindowInsets = WindowInsets(0)
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .then(if (backdrop != null && blurActive) Modifier.layerBackdrop(backdrop) else Modifier)
          .verticalScroll(scrollState)
          .padding(
            start = startInset + LcSize.pageInset,
            end = LcSize.pageInset,
            top = topInset + 8.dp,
            bottom = navBottom + 24.dp
          )
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          ThemeModePreviewCard(
            label = stringResource(R.string.appearance_theme_light),
            isDarkPreview = false,
            selected = !effectiveDark,
            monetEnabled = appearance.useMaterialColors && OsUtils.atLeastS(),
            onClick = { onSelectDarkMode(Constants.DARK_MODE_OFF) },
            modifier = Modifier
              .weight(1f)
              .testTag("appearance_theme_light")
          )
          ThemeModePreviewCard(
            label = stringResource(R.string.appearance_theme_dark),
            isDarkPreview = true,
            selected = effectiveDark,
            monetEnabled = appearance.useMaterialColors && OsUtils.atLeastS(),
            onClick = { onSelectDarkMode(Constants.DARK_MODE_ON) },
            modifier = Modifier
              .weight(1f)
              .testTag("appearance_theme_dark")
          )
        }

        Spacer(Modifier.height(16.dp))

        Card(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = LcSize.cardRadius,
          colors = CardDefaults.defaultColors(color = colors.surfaceContainer)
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
            insideMargin = rowPadding,
            modifier = Modifier
              .testTag(Constants.PREF_DARK_MODE)
              .semantics { toggleableState = ToggleableState(followSystem) }
          )
          if (OsUtils.atLeastS()) {
            SwitchPreference(
              title = stringResource(R.string.appearance_monet_colors),
              checked = appearance.useMaterialColors,
              onCheckedChange = onMaterialColorsChange,
              insideMargin = rowPadding,
              modifier = Modifier
                .testTag(Constants.PREF_MATERIAL_COLORS)
                .semantics { toggleableState = ToggleableState(appearance.useMaterialColors) }
            )
          }
        }

        SmallTitle(
          text = stringResource(R.string.appearance_category_interface),
          modifier = Modifier.semantics { heading() },
          textColor = colors.onSurfaceSecondary,
          insideMargin = PaddingValues(start = LcSize.pageInset, top = 16.dp, bottom = 8.dp)
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = LcSize.cardRadius,
          colors = CardDefaults.defaultColors(color = colors.surfaceContainer)
        ) {
          if (OsUtils.atLeastT()) {
            SwitchPreference(
              title = stringResource(R.string.appearance_blur),
              summary = stringResource(R.string.appearance_blur_summary),
              checked = appearance.effectiveBlurEnabled,
              onCheckedChange = onBlurChange,
              insideMargin = rowPadding,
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
            insideMargin = rowPadding,
            modifier = Modifier
              .testTag(Constants.PREF_COLORFUL_ICON)
              .semantics { toggleableState = ToggleableState(appearance.colorfulRuleIcon) }
          )
          SwitchPreference(
            title = stringResource(R.string.legacy_snapshot_detail),
            summary = stringResource(R.string.legacy_snapshot_detail_summary),
            checked = legacySnapshotDetail,
            onCheckedChange = onLegacySnapshotDetailChange,
            insideMargin = rowPadding,
            modifier = Modifier
              .testTag(Constants.PREF_LEGACY_SNAPSHOT_DETAIL)
              .semantics { toggleableState = ToggleableState(legacySnapshotDetail) }
          )
        }
      }

      SubpageTopBar(
        title = stringResource(R.string.pref_group_appearance),
        showBack = true,
        expandable = false,
        blurActive = blurActive,
        isContentScrolled = scrollState.value > 0,
        backdrop = if (blurActive) backdrop else null,
        topAppBarState = topAppBarState,
        centerObstructionStart = centerObstructionStart,
        onNavigateUp = onBack,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(start = startInset)
          .onSizeChanged { size ->
            if (size.height > 0 && topBarHeightPx != size.height) {
              topBarHeightPx = size.height
            }
          }
      )
    }
  }
}

@Composable
private fun ThemeModePreviewCard(
  label: String,
  isDarkPreview: Boolean,
  selected: Boolean,
  monetEnabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = MiuixTheme.colorScheme
  val outerShape = RoundedCornerShape(18.dp)
  val innerShape = RoundedCornerShape(14.dp)
  val gradientTop = if (monetEnabled) {
    lerp(colors.primary, Color(0xFF427CFF), 0.35f)
  } else {
    Color(0xFF427CFF)
  }
  val gradientBottom = if (monetEnabled) {
    lerp(colors.primary, Color(0xFF5DC1FF), 0.65f)
  } else {
    Color(0xFF5DC1FF)
  }
  val cardFill = if (isDarkPreview) {
    Color(0xFF141D2E).copy(alpha = 0.42f)
  } else {
    Color.White.copy(alpha = 0.34f)
  }
  val primaryBarFill = if (isDarkPreview) {
    Color.White.copy(alpha = 0.32f)
  } else {
    Color(0xFF234375).copy(alpha = 0.22f)
  }
  val secondaryBarFill = if (isDarkPreview) {
    Color.White.copy(alpha = 0.22f)
  } else {
    Color(0xFF234375).copy(alpha = 0.16f)
  }

  Column(
    modifier = modifier
      .clip(outerShape)
      .clickable(role = Role.RadioButton, onClick = onClick)
      .semantics { this.selected = selected },
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(176.dp)
        .then(
          if (selected) {
            Modifier.border(width = 2.dp, color = colors.primary, shape = outerShape)
          } else {
            Modifier
          }
        )
        .padding(4.dp)
        .clip(innerShape)
        .background(Brush.verticalGradient(listOf(gradientTop, gradientBottom)))
        .padding(horizontal = 16.dp),
      contentAlignment = Alignment.Center
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        repeat(2) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(cardFill)
              .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(0.76f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(primaryBarFill)
            )
            Box(
              modifier = Modifier
                .fillMaxWidth(0.52f)
                .height(5.dp)
                .clip(RoundedCornerShape(2.5.dp))
                .background(secondaryBarFill)
            )
          }
        }
      }
    }
    Spacer(Modifier.height(8.dp))
    Text(
      text = label,
      style = MiuixTheme.textStyles.body2,
      fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
      color = if (selected) colors.primary else colors.onSurfaceSecondary
    )
  }
}
