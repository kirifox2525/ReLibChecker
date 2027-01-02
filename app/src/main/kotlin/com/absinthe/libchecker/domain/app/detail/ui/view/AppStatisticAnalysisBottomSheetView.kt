package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.statistics.AppStatisticAnalysisState
import com.absinthe.libchecker.domain.app.detail.statistics.AppStatisticRuleAnalysis
import com.absinthe.libchecker.domain.statistics.chart.model.StatisticCalculationKind
import com.absinthe.libchecker.domain.statistics.chart.model.StatisticIconTintRole
import com.absinthe.libchecker.ui.statistics.drawableRes
import com.absinthe.libchecker.ui.statistics.monochromeTintRole
import com.absinthe.libchecker.ui.statistics.resolve
import com.absinthe.libchecker.ui.statistics.summaryTitle
import com.absinthe.libchecker.view.app.ComposeSheetBody
import java.io.File
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
              val spec = analysis.definition.icon
              val colors = MiuixTheme.colorScheme
              val tint = when (spec.monochromeTintRole) {
                null -> null
                StatisticIconTintRole.PRIMARY -> colors.primary
                StatisticIconTintRole.SECONDARY -> colors.secondary
                StatisticIconTintRole.TERTIARY -> colors.onSurfaceSecondary
                StatisticIconTintRole.ON_SURFACE -> colors.onSurface
                StatisticIconTintRole.ON_SURFACE_VARIANT -> colors.onSurfaceVariantSummary
              }
              val filter = when {
                tint != null && analysis.matched && spec.asset != null -> ColorFilter.tint(colors.primary)
                tint != null -> ColorFilter.tint(tint)
                !analysis.matched -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                else -> null
              }
              AsyncImage(
                model = spec.drawable?.drawableRes ?: spec.localPath?.let(::File) ?: spec.asset?.let { "file:///android_asset/$it" },
                contentDescription = null,
                error = painterResource(R.drawable.ic_chart),
                fallback = painterResource(R.drawable.ic_chart),
                colorFilter = filter,
                modifier = Modifier.size(40.dp).padding(if (spec.drawable == null) 8.dp else 0.dp)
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
