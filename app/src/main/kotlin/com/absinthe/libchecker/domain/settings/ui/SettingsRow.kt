package com.absinthe.libchecker.domain.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.ui.base.LocalThemedListBackdrop
import com.absinthe.libchecker.ui.base.LocalThemedListPopupTracker
import com.absinthe.libchecker.ui.preference.model.PreferenceItemRenderState
import com.absinthe.libchecker.ui.theme.LcSize
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SettingsRow(
  title: String,
  state: PreferenceItemRenderState?,
  entries: List<String>,
  selected: Int,
  threshold: Int,
  onThreshold: (Int) -> Unit,
  onSelect: (Int) -> Unit,
  onToggle: (Boolean) -> Unit,
  onClick: () -> Unit
) {
  val colors = MiuixTheme.colorScheme
  if (state == null) {
    SmallTitle(
      text = title,
      modifier = Modifier.semantics { heading() },
      textColor = colors.onSurfaceSecondary,
      insideMargin = PaddingValues(start = LcSize.pageInset, top = 16.dp, bottom = 8.dp)
    )
    return
  }
  key(state.preferenceKey) {
    val top = if (state.groupPosition.usesOuterTopCorners) LcSize.cardRadius else 0.dp
    val bottom = if (state.groupPosition.usesOuterBottomCorners) LcSize.cardRadius else 0.dp
    val modifier = Modifier
      .testTag(state.preferenceKey.orEmpty())
      .clip(RoundedCornerShape(top, top, bottom, bottom))
      .background(colors.surfaceContainer)
      .heightIn(min = 56.dp)
    val padding = PaddingValues(horizontal = LcSize.pageInset, vertical = 14.dp)
    val checked = state.toggleChecked
    when {
      checked != null -> SwitchPreference(
        checked = checked,
        onCheckedChange = onToggle,
        title = title,
        summary = state.summary,
        insideMargin = padding,
        modifier = modifier.semantics { toggleableState = ToggleableState(checked) }
      )

      entries.isNotEmpty() -> {
        val trackPopup = LocalThemedListPopupTracker.current
        val resolvedIndex = selected.coerceAtLeast(0)
        val selectedLabel = entries.getOrNull(resolvedIndex)
        GlassDropdownPreference(
          items = entries,
          selectedIndex = resolvedIndex,
          title = title,
          summary = state.summary?.takeIf { it != selectedLabel },
          backdrop = LocalThemedListBackdrop.current,
          showValue = true,
          insideMargin = padding,
          modifier = modifier,
          onExpandedChange = { expanded -> trackPopup?.invoke(expanded) },
          onSelectedIndexChange = onSelect
        )
      }

      state.preferenceKey == Constants.PREF_LIB_REF_THRESHOLD -> {
        var value by remember(threshold) { mutableIntStateOf(threshold) }
        SliderPreference(
          value = value.toFloat(),
          valueRange = LIB_REFERENCE_THRESHOLD_MIN.toFloat()..LIB_REFERENCE_THRESHOLD_MAX.toFloat(),
          steps = LIB_REFERENCE_THRESHOLD_MAX - LIB_REFERENCE_THRESHOLD_MIN - 1,
          valueText = value.toString(),
          onValueChange = { value = it.roundToInt() },
          onValueChangeFinished = { onThreshold(value) },
          title = title,
          summary = state.summary,
          modifier = modifier,
          insideMargin = padding
        )
      }

      else -> {
        val isEndValueRow = state.preferenceKey == Constants.PREF_GITHUB_API_TOKEN
        val endValue = state.summary.takeIf { isEndValueRow }
        val badge = state.badgeDescription
        if (endValue != null || badge != null) {
          ArrowPreference(
            title = title,
            summary = state.summary.takeUnless { isEndValueRow },
            modifier = modifier,
            insideMargin = padding,
            onClick = onClick,
            endActions = {
              endValue?.let { value ->
                Text(
                  text = value,
                  fontSize = MiuixTheme.textStyles.body2.fontSize,
                  color = colors.onSurfaceVariantActions
                )
              }
              badge?.let { description ->
                Box(
                  Modifier
                    .size(9.dp)
                    .background(colors.error, CircleShape)
                    .semantics { contentDescription = description }
                )
              }
            }
          )
        } else {
          ArrowPreference(
            title = title,
            summary = state.summary,
            modifier = modifier,
            insideMargin = padding,
            onClick = onClick
          )
        }
      }
    }
  }
}
