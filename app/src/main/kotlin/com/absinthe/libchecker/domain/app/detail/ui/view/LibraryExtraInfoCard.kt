package com.absinthe.libchecker.domain.app.detail.ui.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.insight.LibraryInsightContent
import com.absinthe.libchecker.domain.app.detail.insight.LibraryInsightField
import com.absinthe.libchecker.domain.app.detail.insight.LibraryInsightUiState
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LibraryExtraInfoCard(state: LibraryInsightUiState, retry: () -> Unit) {
  if (state == LibraryInsightUiState.Hidden) return
  GlassCard(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
    when (state) {
      LibraryInsightUiState.Hidden -> Unit
      LibraryInsightUiState.Loading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
      LibraryInsightUiState.Unavailable -> BasicComponent(title = stringResource(R.string.library_insight_unavailable), onClick = { retry() })
      is LibraryInsightUiState.Content -> InsightFields(state.content)
    }
  }
}

@Composable
private fun InsightFields(content: LibraryInsightContent) {
  var expanded by remember(content) { mutableStateOf(false) }
  Column(Modifier.fillMaxWidth()) {
    content.summary.forEach { field ->
      Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(field.label, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        SelectionContainer {
          Text(field.displayValue(), style = MiuixTheme.textStyles.body1)
        }
      }
    }
    if (content.details.isNotEmpty()) {
      val description = stringResource(if (expanded) R.string.a11y_state_expanded else R.string.a11y_state_collapsed)
      BasicComponent(
        modifier = Modifier.semantics { stateDescription = description },
        title = stringResource(if (expanded) R.string.library_insight_hide_details else R.string.library_insight_show_details),
        onClick = { expanded = !expanded }
      )
      AnimatedVisibility(expanded) {
        Column {
          content.details.forEach { BasicComponent(title = it.label, summary = it.displayValue()) }
        }
      }
    }
  }
}

private fun LibraryInsightField.displayValue(): String {
  val hiddenCount = (totalCount - values.size).coerceAtLeast(0)
  return buildString {
    append(values.joinToString(" / "))
    if (hiddenCount > 0) append(" +").append(hiddenCount)
  }
}
