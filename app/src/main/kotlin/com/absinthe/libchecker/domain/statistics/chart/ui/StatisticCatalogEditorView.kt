package com.absinthe.libchecker.domain.statistics.chart.ui

import android.content.Context
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.statistics.chart.model.StatisticCatalogEditorState
import com.absinthe.libchecker.domain.statistics.chart.model.StatisticDefinition
import com.absinthe.libchecker.domain.statistics.chart.model.StatisticSource
import com.absinthe.libchecker.ui.statistics.resolve
import com.absinthe.libchecker.view.app.ComposeSheetBody
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.Remove2
import top.yukonga.miuix.kmp.icon.symbol.Sort2
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

class StatisticCatalogEditorView(context: Context) : ComposeSheetBody(context, R.string.chart_statistics_edit, scrollBody = false) {
  private var current by mutableStateOf(StatisticCatalogEditorState())
  private var onAction: (StatisticCatalogEditorAction) -> Unit = {}

  fun bind(state: StatisticCatalogEditorState, onAction: (StatisticCatalogEditorAction) -> Unit) {
    this.onAction = onAction
    current = state
  }

  @Composable
  override fun ColumnScope.Body() {
    val state = current
    val selected = state.selectedStatistics
    val list = rememberLazyListState()
    var draft by remember(selected) { mutableStateOf(selected) }
    val scope = rememberCoroutineScope()
    LazyColumn(
      modifier = Modifier.fillMaxWidth().heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.72f),
      state = list
    ) {
      item { SmallTitle(text = stringResource(R.string.chart_statistics_added)) }
      items(draft, key = { it.id }) { statistic ->
        val title = statistic.title.resolve(context)
        BasicComponent(
          modifier = Modifier.animateItem(),
          title = title,
          summary = sourceLabel(statistic),
          startAction = { StatisticIcon(statistic.icon) },
          endActions = {
            if (selected.size > 1) {
              IconButton(onClick = { onAction(StatisticCatalogEditorAction.Remove(statistic.id)) }) {
                Icon(
                  rememberSymbolPainter(MiuixIcons.Symbol.Remove2),
                  stringResource(R.string.chart_statistics_remove_description, title),
                  Modifier.size(24.dp),
                  tint = MiuixTheme.colorScheme.error
                )
              }
              Icon(
                rememberSymbolPainter(MiuixIcons.Symbol.Sort2),
                stringResource(R.string.chart_statistics_drag),
                Modifier.size(48.dp).pointerInput(statistic.id, selected) {
                  var center = 0f
                  detectDragGestures(
                    onDragStart = {
                      val row = list.layoutInfo.visibleItemsInfo.first { it.key == statistic.id }
                      center = row.offset + row.size / 2f
                    },
                    onDragCancel = { draft = selected },
                    onDragEnd = {
                      val from = selected.indexOf(statistic)
                      val to = draft.indexOf(statistic)
                      if (from != to) onAction(StatisticCatalogEditorAction.Move(from, to))
                    }
                  ) { change, delta ->
                    change.consume()
                    center += delta.y
                    val layout = list.layoutInfo
                    val target = layout.visibleItemsInfo.firstOrNull { center >= it.offset && center < it.offset + it.size }
                    val to = draft.indexOfFirst { it.id == target?.key }
                    if (to >= 0) draft = moveStatisticPreview(draft, draft.indexOf(statistic), to)
                    val edge = 40.dp.toPx()
                    if (center < edge || center > layout.viewportEndOffset - edge) {
                      scope.launch { list.scrollBy(delta.y) }
                    }
                  }
                }.padding(12.dp)
              )
            }
          }
        )
      }
      item { SmallTitle(text = stringResource(R.string.chart_statistics_available)) }
      items(state.addableStatistics, key = { it.id }) { statistic ->
        val title = statistic.title.resolve(context)
        BasicComponent(
          title = title,
          summary = sourceLabel(statistic),
          startAction = { StatisticIcon(statistic.icon) },
          endActions = {
            Icon(
              rememberSymbolPainter(MiuixIcons.Symbol.AddCircle),
              stringResource(R.string.chart_statistics_add_description, title),
              Modifier.size(24.dp),
              tint = MiuixTheme.colorScheme.primary
            )
          },
          onClick = { onAction(StatisticCatalogEditorAction.Add(statistic)) }
        )
      }
      item {
        when {
          state.isRefreshing -> BasicComponent(
            title = stringResource(R.string.chart_statistics_loading_online),
            startAction = { CircularProgressIndicator() }
          )

          state.refreshFailed -> BasicComponent(title = stringResource(R.string.chart_statistics_online_error))

          state.addableStatistics.isEmpty() -> BasicComponent(title = stringResource(R.string.chart_statistics_no_available))
        }
      }
    }
  }

  @Composable
  private fun sourceLabel(statistic: StatisticDefinition) = stringResource(
    if (statistic.source == StatisticSource.BUILTIN) R.string.chart_statistics_source_builtin else R.string.chart_statistics_source_online
  )
}

internal fun <T> moveStatisticPreview(rows: List<T>, from: Int, to: Int): List<T> {
  if (from == to || from !in rows.indices || to !in rows.indices) return rows
  return rows.toMutableList().apply { add(to, removeAt(from)) }
}

sealed interface StatisticCatalogEditorAction {
  data class Add(val statistic: StatisticDefinition) : StatisticCatalogEditorAction

  data class Remove(val statisticId: String) : StatisticCatalogEditorAction

  data class Move(val fromIndex: Int, val toIndex: Int) : StatisticCatalogEditorAction
}
