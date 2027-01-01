package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.isVisible
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.insight.LibraryInsightContent
import com.absinthe.libchecker.domain.app.detail.insight.LibraryInsightField
import com.absinthe.libchecker.domain.app.detail.insight.LibraryInsightUiState
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

class LibraryExtraInfoCardView(context: Context) : AbstractComposeView(context) {
  private var current by mutableStateOf<LibraryInsightUiState>(LibraryInsightUiState.Hidden)
  private var retry: () -> Unit = {}

  init {
    isVisible = false
  }

  fun render(state: LibraryInsightUiState, onRetry: () -> Unit) {
    retry = onRetry
    current = state
    isVisible = state != LibraryInsightUiState.Hidden
  }

  @Composable
  override fun Content() {
    val state = current
    if (state == LibraryInsightUiState.Hidden) return
    GlassCard(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
      when (state) {
        LibraryInsightUiState.Hidden -> Unit
        LibraryInsightUiState.Loading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        LibraryInsightUiState.Unavailable -> BasicComponent(title = stringResource(R.string.library_insight_unavailable), onClick = { retry() })
        is LibraryInsightUiState.Content -> Fields(state.content)
      }
    }
  }

  @Composable
  private fun Fields(content: LibraryInsightContent) {
    var expanded by remember(content) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.32f).dp).verticalScroll(rememberScrollState())) {
      content.summary.forEach { field ->
        val color = MiuixTheme.colorScheme.onSurface.toArgb()
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
          Text(field.label, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
          AndroidView(
            factory = { TextView(it).apply { setTextIsSelectable(true) } },
            update = {
              it.text = field.displayValue()
              it.setTextColor(color)
            }
          )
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
}
