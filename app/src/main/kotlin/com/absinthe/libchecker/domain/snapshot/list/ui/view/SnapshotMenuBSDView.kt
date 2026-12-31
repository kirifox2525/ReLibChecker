package com.absinthe.libchecker.domain.snapshot.list.ui.view

import android.content.Context
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.snapshot.list.model.SnapshotMenuAction
import com.absinthe.libchecker.domain.snapshot.list.model.SnapshotMenuBottomSheetState
import com.absinthe.libchecker.view.app.AppChangeCardView
import com.absinthe.libchecker.view.app.AppIconPlaceholder
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.preference.SwitchPreference

class SnapshotMenuBSDView(context: Context) : ComposeSheetBody(context, R.string.advanced_menu) {
  private var display by mutableStateOf<SnapshotMenuBottomSheetState?>(null)
  private var dispatch: (SnapshotMenuAction) -> Unit = {}

  fun bind(state: SnapshotMenuBottomSheetState, onAction: (SnapshotMenuAction) -> Unit) {
    display = state
    dispatch = onAction
  }

  @Composable
  override fun ColumnScope.Body() {
    val state = display ?: return
    GlassCard(Modifier.fillMaxWidth()) {
      AndroidView(
        factory = { AppChangeCardView(it).apply { setPlaceholderIconDrawable(AppIconPlaceholder.newDrawable(it)) } },
        update = { it.render(state.demoDisplayData) },
        modifier = Modifier.fillMaxWidth()
      )
    }
    GlassCard(Modifier.fillMaxWidth()) {
      state.options.forEach { item ->
        SwitchPreference(
          title = stringResource(item.labelRes),
          checked = item.isChecked,
          onCheckedChange = { dispatch(SnapshotMenuAction.OptionChanged(item, it)) }
        )
      }
    }
  }
}
