package com.absinthe.libchecker.domain.statistics.reference.ui.view

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.statistics.reference.model.LibReferenceListRenderState
import com.absinthe.libchecker.domain.statistics.reference.model.LibReferenceMenuAction
import com.absinthe.libchecker.domain.statistics.reference.model.LibReferenceMenuBottomSheetState
import com.absinthe.libchecker.domain.statistics.reference.ui.adapter.LibReferenceAdapter
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Switch

class LibReferenceMenuBSDView(context: Context) : ComposeSheetBody(context, R.string.advanced_menu) {
  private var current by mutableStateOf<LibReferenceMenuBottomSheetState?>(null)
  private var treemap by mutableStateOf(false)
  private var toggleMode: () -> Unit = {}
  private var onAction: (LibReferenceMenuAction) -> Unit = {}

  fun bindDisplayMode(isTreemap: Boolean, onToggle: () -> Unit) {
    treemap = isTreemap
    toggleMode = onToggle
  }

  internal fun selectDisplayMode(showTreemap: Boolean) {
    if (treemap != showTreemap) toggleMode()
  }

  fun bind(state: LibReferenceMenuBottomSheetState, onAction: (LibReferenceMenuAction) -> Unit) {
    current = state
    this.onAction = onAction
  }

  @Composable
  override fun ColumnScope.Body() {
    val state = current ?: return
    val suffix = " " + stringResource(R.string.lib_reference_demo_example_suffix).trimStart()
    val preview = remember { LibReferenceAdapter(allowDetailAction = false, diffUpdates = true) {} }
    val mode = stringResource(if (treemap) R.string.lib_reference_switch_to_list else R.string.lib_reference_switch_to_treemap)
    BasicComponent(
      title = mode,
      startAction = {
        Icon(
          painterResource(if (treemap) R.drawable.ic_reference_list else R.drawable.ic_reference_treemap),
          contentDescription = null,
          modifier = Modifier.size(24.dp)
        )
      },
      onClick = { selectDisplayMode(!treemap) }
    )
    if (state.demoItems.isNotEmpty()) {
      if (treemap) {
        AndroidView(
          modifier = Modifier.fillMaxWidth().height(180.dp).testTag("reference_tree_preview"),
          factory = { LibReferenceTreemapView(it, zoomEnabled = false) },
          update = { tree ->
            tree.colorfulRuleIcon = state.colorfulRuleIcon
            tree.submitReferences(state.demoItems, animate = tree.isLaidOut)
          }
        )
      } else {
        AndroidView(
          modifier = Modifier.fillMaxWidth().animateContentSize().testTag("reference_list_preview"),
          factory = { context ->
            RecyclerView(context).apply {
              layoutManager = LinearLayoutManager(context)
              isNestedScrollingEnabled = false
              adapter = preview
            }
          },
          update = {
            preview.bind(LibReferenceListRenderState(colorfulRuleIcon = state.colorfulRuleIcon, labelSuffix = suffix))
            preview.submitList(state.demoItems)
          }
        )
      }
    }
    Card(modifier = Modifier.fillMaxWidth()) {
      state.options.forEach { option ->
        val change: (Boolean) -> Unit = { onAction(LibReferenceMenuAction.OptionChanged(option, it)) }
        BasicComponent(
          title = stringResource(option.labelRes),
          onClick = { change(!option.isChecked) },
          endActions = { Switch(checked = option.isChecked, onCheckedChange = change) }
        )
      }
    }
  }
}
