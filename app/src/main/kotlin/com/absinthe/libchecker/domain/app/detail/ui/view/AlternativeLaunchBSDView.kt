package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.model.AlternativeLaunchAction
import com.absinthe.libchecker.domain.app.detail.model.AlternativeLaunchItem
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.preference.ArrowPreference

class AlternativeLaunchBSDView(context: Context) : ComposeSheetBody(context, R.string.alternative_launch_method) {
  private var activities by mutableStateOf(emptyList<AlternativeLaunchItem>())
  private var dispatch: (AlternativeLaunchAction) -> Unit = {}

  fun bind(items: List<AlternativeLaunchItem>, onAction: (AlternativeLaunchAction) -> Unit) {
    activities = items
    dispatch = onAction
  }

  @Composable
  override fun ColumnScope.Body() {
    GlassCard(Modifier.fillMaxWidth()) {
      activities.forEach { item ->
        ArrowPreference(
          title = item.label,
          summary = item.className,
          onClick = { dispatch(AlternativeLaunchAction.OpenActivity(item)) }
        )
      }
    }
  }
}
