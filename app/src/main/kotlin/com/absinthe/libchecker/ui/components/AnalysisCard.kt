package com.absinthe.libchecker.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.ui.theme.LcSize
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Keep the interaction inside the Miuix shape; the space between recycled rows is not a target. */
@Composable
internal fun AnalysisCard(
  interaction: Modifier,
  located: Boolean = false,
  content: @Composable ColumnScope.() -> Unit
) {
  val colors = MiuixTheme.colorScheme
  Card(
    modifier = Modifier.fillMaxWidth().padding(horizontal = LcSize.pageInset, vertical = 4.dp),
    cornerRadius = LcSize.cardRadius,
    colors = CardDefaults.defaultColors(color = if (located) colors.secondaryContainer else colors.surfaceContainer)
  ) {
    Column(Modifier.fillMaxWidth().then(interaction).padding(horizontal = LcSize.pageInset, vertical = 10.dp), content = content)
  }
}
