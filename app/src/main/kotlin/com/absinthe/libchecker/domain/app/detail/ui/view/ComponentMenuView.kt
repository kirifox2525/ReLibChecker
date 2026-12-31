package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.absinthe.libchecker.R
import com.absinthe.libchecker.annotation.ACTIVITY
import com.absinthe.libchecker.domain.app.detail.model.ComponentMenuState
import com.absinthe.libchecker.domain.app.detail.model.LibStringComponentItemDisplay
import com.absinthe.libchecker.ui.app.MenuOptionItem
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.preference.SwitchPreference

class ComponentMenuView(context: Context) : ComposeSheetBody(context, R.string.advanced_menu) {
  private var state by mutableStateOf<ComponentMenuState?>(null)
  private var onChanged: (MenuOptionItem, Boolean) -> Unit = { _, _ -> }

  @Composable
  override fun ColumnScope.Body() {
    val current = state ?: return
    GlassCard(Modifier.fillMaxWidth()) {
      current.componentDemoItems.forEach { item ->
        val display = LibStringComponentItemDisplay.create(item, ACTIVITY, current.itemDisplayOptions, false)
        DetailRowContent(DetailRowView.Render(display, "", current.colorfulRuleIcon, false))
      }
    }
    GlassCard(Modifier.fillMaxWidth()) {
      current.componentOptions.forEach { option ->
        SwitchPreference(
          title = stringResource(option.labelRes),
          checked = option.isChecked,
          onCheckedChange = { onChanged(option, it) }
        )
      }
    }
  }

  fun bind(state: ComponentMenuState, onChanged: (MenuOptionItem, Boolean) -> Unit) {
    this.onChanged = onChanged
    this.state = state
  }
}
