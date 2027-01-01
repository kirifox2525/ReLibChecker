package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import android.widget.ImageView
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.statistics.AppStatisticAnalysisState
import com.absinthe.libchecker.domain.app.detail.statistics.AppStatisticRuleAnalysis
import com.absinthe.libchecker.domain.statistics.chart.model.StatisticCalculationKind
import com.absinthe.libchecker.ui.statistics.loadStatisticIcon
import com.absinthe.libchecker.ui.statistics.resolve
import com.absinthe.libchecker.ui.statistics.summaryTitle
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.glass.GlassCard

class AppStatisticAnalysisBottomSheetView(
  context: Context,
  private val onAnalysisClick: (AppStatisticRuleAnalysis) -> Unit
) : ComposeSheetBody(context, R.string.app_detail_online_rules_title) {
  private var display by mutableStateOf<AppStatisticAnalysisState>(AppStatisticAnalysisState.Idle)

  fun bind(state: AppStatisticAnalysisState) {
    display = state
  }

  @Composable
  override fun ColumnScope.Body() {
    GlassCard(Modifier.fillMaxWidth()) {
      when (val state = display) {
        AppStatisticAnalysisState.Idle, is AppStatisticAnalysisState.Loading -> {
          val progress = (state as? AppStatisticAnalysisState.Loading)?.progress ?: 0
          BasicComponent(title = stringResource(R.string.app_detail_online_rules_loading, progress))
          LinearProgressIndicator(progress = progress.coerceIn(0, 100) / 100f, modifier = Modifier.fillMaxWidth())
        }

        AppStatisticAnalysisState.Empty -> BasicComponent(title = stringResource(R.string.app_detail_online_rules_empty))

        AppStatisticAnalysisState.Error -> BasicComponent(title = stringResource(R.string.app_detail_online_rules_error))

        is AppStatisticAnalysisState.Results -> state.analyses.forEach { analysis ->
          val status = stringResource(
            when {
              analysis.unknown -> R.string.unknown
              analysis.matched -> R.string.app_detail_online_rules_matched
              else -> R.string.app_detail_online_rules_unmatched
            }
          )
          BasicComponent(
            title = analysis.definition.title.resolve(context),
            summary = listOf(status, analysis.resolveDetail(context)).filter(String::isNotBlank).joinToString("\n"),
            startAction = {
              AndroidView(
                factory = { ImageView(it) },
                modifier = Modifier.size(40.dp),
                update = { it.loadStatisticIcon(icon = analysis.definition.icon, selected = analysis.matched, grayscale = !analysis.matched) }
              )
            },
            onClick = analysis.definition.details?.let { { onAnalysisClick(analysis) } }
          )
        }
      }
    }
  }

  private fun AppStatisticRuleAnalysis.resolveDetail(context: Context): String {
    if (unknown) return ""
    return when (definition.calculation.kind) {
      StatisticCalculationKind.PREDICATE -> definition.calculation.predicate?.let { predicate ->
        if (matched) predicate.matchedTitle.resolve(context) else predicate.unmatchedTitle.resolve(context)
      }.orEmpty()

      StatisticCalculationKind.FACETS -> definition.calculation.facets?.let { facets ->
        if (!matched) {
          facets.unmatchedTitle.resolve(context)
        } else {
          val matchedIds = matchedFacetIds.toSet()
          facets.items
            .filter { facet -> facet.id in matchedIds }
            .joinToString(" · ") { facet -> facet.summaryTitle.resolve(context) }
        }
      }.orEmpty()

      StatisticCalculationKind.NATIVE -> ""
    }
  }
}
