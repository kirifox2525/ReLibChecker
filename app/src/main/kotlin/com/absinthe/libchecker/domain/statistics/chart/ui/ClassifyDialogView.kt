package com.absinthe.libchecker.domain.statistics.chart.ui

import android.content.Context
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.statistics.chart.model.ClassifyDialogAction
import com.absinthe.libchecker.domain.statistics.chart.model.ClassifyDialogState
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.SmallTitle

class ClassifyDialogView(context: Context) : ComposeSheetBody(context, R.string.tab_chart, scrollBody = false) {
  private var current by mutableStateOf<ClassifyDialogState?>(null)
  private var onAction: (ClassifyDialogAction) -> Unit = {}

  fun bind(state: ClassifyDialogState, onAction: (ClassifyDialogAction) -> Unit) {
    this.onAction = onAction
    header.title.text = state.title
    current = state
  }

  @Composable
  override fun ColumnScope.Body() {
    val state = current ?: return
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.72f)) {
      state.subtitle?.let { item { SmallTitle(text = it) } }
      state.androidVersion?.let { version ->
        item {
          BasicComponent(
            title = version.text,
            startAction = {
              AsyncImage(
                model = version.iconRes ?: com.absinthe.lc.rulesbundle.R.drawable.ic_lib_android,
                contentDescription = version.contentDescription,
                modifier = Modifier.size(32.dp)
              )
            }
          )
        }
      }
      if (state.items.isEmpty()) item { BasicComponent(title = stringResource(R.string.empty_list)) }
      items(state.items, key = { it.packageName }) { app ->
        val info = state.itemViewStates[app.packageName]
        val summary = listOfNotNull(
          app.packageName,
          info?.versionInfo ?: app.versionName,
          info?.accessibilityAbiInfo?.toString(),
          state.itemChips[app.packageName]?.joinToString(" · ")
        ).filter { it.isNotBlank() }.joinToString("\n")
        BasicComponent(
          title = app.label,
          summary = summary,
          startAction = { AppIcon(model = info?.icon?.packageInfo) },
          onClick = { onAction(ClassifyDialogAction.OpenApp(app)) }
        )
      }
    }
  }
}
