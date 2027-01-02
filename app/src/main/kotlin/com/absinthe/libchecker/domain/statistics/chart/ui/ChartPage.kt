package com.absinthe.libchecker.domain.statistics.chart.ui

import android.graphics.drawable.Drawable
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.statistics.chart.model.ChartSourceItem
import com.absinthe.libchecker.domain.statistics.chart.model.StatisticDefinition
import com.absinthe.libchecker.domain.statistics.chart.model.StatisticIconSpec
import com.absinthe.libchecker.domain.statistics.chart.presentation.ChartProgressPlan
import com.absinthe.libchecker.domain.statistics.chart.presentation.StatisticSelectorPlan
import com.absinthe.libchecker.domain.statistics.chart.usecase.ResolveStatisticIconFileUseCase
import com.absinthe.libchecker.ui.components.LibCheckerScaffold
import com.absinthe.libchecker.ui.statistics.resolve
import com.absinthe.libchecker.ui.statistics.resolveDrawable
import com.absinthe.libchecker.ui.theme.LcSize
import org.koin.core.context.GlobalContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class DashboardEntry(val key: Int, val label: String, val item: ChartSourceItem)

@Composable
internal fun ChartPage(
  host: FrameLayout,
  barCount: Int,
  selector: StatisticSelectorPlan,
  detail: Boolean?,
  progress: ChartProgressPlan,
  dashboard: List<DashboardEntry>,
  distribution: String?,
  onBack: () -> Unit,
  onSelect: (String) -> Unit,
  onDetail: (Boolean) -> Unit,
  onClassify: (Int) -> Unit,
  onCopy: () -> Unit,
  onEdit: () -> Unit
) {
  LibCheckerScaffold(
    title = stringResource(R.string.tab_chart),
    edgeToEdge = true,
    onNavigateUp = onBack,
    actions = {
      IconButton(onClick = onEdit, modifier = Modifier.size(LcSize.minTouch)) {
        Icon(rememberSymbolPainter(MiuixIcons.Symbol.AddCircle), stringResource(R.string.chart_statistics_edit), Modifier.size(24.dp))
      }
    }
  ) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
      val wide = maxWidth >= 720.dp
      val chartHeight = if (barCount > 0) {
        val available = if (wide) maxHeight - 24.dp else maxHeight - 96.dp
        maxOf(available.coerceIn(300.dp, 620.dp), 24.dp * barCount + 56.dp)
      } else {
        (maxHeight * if (wide) 0.58f else 0.46f).coerceIn(280.dp, 480.dp)
      }
      val selectedId = selector.selectedStatistic?.id
      val selectorState = rememberLazyListState()
      val contentState = rememberLazyListState()
      LaunchedEffect(selectedId, selector.visibleStatistics, wide) {
        val index = selector.visibleStatistics.indexOfFirst { it.id == selectedId }
        val visible = selectorState.layoutInfo.visibleItemsInfo.any {
          it.index == index && it.offset >= 0 && it.offset + it.size <= selectorState.layoutInfo.viewportEndOffset
        }
        if (index >= 0 && !visible) selectorState.scrollToItem(index)
      }
      LaunchedEffect(selectedId) { contentState.scrollToItem(0) }
      Row(Modifier.fillMaxSize().padding(horizontal = LcSize.pageInset), horizontalArrangement = Arrangement.spacedBy(LcSize.groupGap)) {
        if (wide) {
          LazyColumn(Modifier.width(224.dp), state = selectorState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(selector.visibleStatistics, key = { it.id }) { statistic ->
              SelectorItem(statistic, selectedId == statistic.id, Modifier.fillMaxWidth(), onSelect)
            }
          }
        }
        LazyColumn(
          modifier = Modifier.weight(1f),
          state = contentState,
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(LcSize.groupGap)
        ) {
          if (!wide) {
            item("selector") {
              LazyRow(state = selectorState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(selector.visibleStatistics, key = { it.id }) { statistic ->
                  SelectorItem(statistic, selectedId == statistic.id, Modifier, onSelect)
                }
              }
            }
          }
          item("plot") {
            Card(Modifier.fillMaxWidth()) {
              if (detail != null) {
                BasicComponent(
                  title = stringResource(if (detail) R.string.chart_abi_detailed else R.string.chart_abi_concise),
                  endActions = { Switch(checked = detail, onCheckedChange = onDetail) },
                  onClick = { onDetail(!detail) }
                )
              }
              Box(Modifier.fillMaxWidth().height(chartHeight), contentAlignment = Alignment.Center) {
                AndroidView(factory = { host }, modifier = Modifier.fillMaxSize())
                if (progress.isVisible) {
                  if (progress.isIndeterminate) {
                    CircularProgressIndicator()
                  } else {
                    CircularProgressIndicator(progress = { progress.progress / 100f })
                  }
                }
              }
            }
          }
          if (!progress.isVisible && distribution != null) {
            item("market") {
              Card(Modifier.fillMaxWidth()) {
                BasicComponent(title = stringResource(R.string.android_dist_title), summary = distribution)
                TextButton(text = stringResource(R.string.android_dist_source), onClick = onCopy, modifier = Modifier.padding(12.dp))
              }
            }
          } else if (!progress.isVisible) {
            items(dashboard, key = { it.key }) { entry ->
              val item = entry.item
              Card(Modifier.fillMaxWidth()) {
                BasicComponent(
                  title = entry.label,
                  startAction = { StatisticIcon(item.statisticIcon, item.iconRes, item.isGrayIcon) },
                  endActions = { Text(item.data.size.toString()) },
                  onClick = if (item.data.isEmpty()) null else ({ onClassify(entry.key) })
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SelectorItem(statistic: StatisticDefinition, active: Boolean, modifier: Modifier, onSelect: (String) -> Unit) {
  Card(modifier = modifier.semantics { selected = active }, onClick = { onSelect(statistic.id) }) {
    Row(
      Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      StatisticIcon(statistic.icon)
      Text(
        statistic.title.resolve(LocalContext.current),
        color = if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface
      )
    }
  }
}

@Composable
internal fun StatisticIcon(spec: StatisticIconSpec?, fallback: Int = 0, gray: Boolean = false) {
  val context = LocalContext.current
  val resolver = remember { GlobalContext.get().get<ResolveStatisticIconFileUseCase>() }
  val image by produceState<Drawable?>(null, spec, context) {
    value = spec?.resolveDrawable(context, resolver)
  }
  AsyncImage(
    model = image ?: fallback.takeIf { it != 0 },
    contentDescription = null,
    modifier = Modifier.size(26.dp),
    colorFilter = if (gray) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
  )
}
