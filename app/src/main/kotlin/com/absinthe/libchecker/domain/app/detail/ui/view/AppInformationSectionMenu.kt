package com.absinthe.libchecker.domain.app.detail.ui.view

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.ui.base.LocalThemedListBackdrop
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AppInformationSectionMenu(@StringRes currentSection: Int, fontsAvailable: Boolean, onSelect: (Int) -> Unit) {
  val sections = buildList {
    add(R.string.lib_detail_app_props_title)
    add(R.string.language_resources)
    if (fontsAvailable) add(R.string.string_bundled_fonts)
  }
  val icon = when (currentSection) {
    R.string.language_resources -> R.drawable.ic_language
    R.string.string_bundled_fonts -> R.drawable.ic_feature_bundled_fonts
    else -> R.drawable.ic_app_prop
  }
  GlassCard(Modifier.fillMaxWidth()) {
    GlassDropdownPreference(
      title = stringResource(currentSection),
      showValue = false,
      items = sections.map { stringResource(it) },
      selectedIndex = sections.indexOf(currentSection).coerceAtLeast(0),
      onSelectedIndexChange = { index -> sections.getOrNull(index)?.let(onSelect) },
      backdrop = LocalThemedListBackdrop.current,
      modifier = Modifier.testTag("info_section").semantics { heading() },
      startAction = {
        Icon(
          painterResource(icon),
          contentDescription = null,
          modifier = Modifier.size(24.dp).testTag("info_icon_$currentSection"),
          tint = MiuixTheme.colorScheme.primary
        )
      }
    )
  }
}
