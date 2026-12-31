package com.absinthe.libchecker.domain.settings.ui

import android.content.Context
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.settings.model.CloudRulesDialogAction
import com.absinthe.libchecker.domain.settings.model.CloudRulesDialogState
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.glass.GlassCard

class CloudRulesDialogView(context: Context) : ComposeSheetBody(context, R.string.cloud_rules) {
  private var display by mutableStateOf<CloudRulesDialogState>(CloudRulesDialogState.Loading)
  private var dispatch: (CloudRulesDialogAction) -> Unit = {}

  fun bind(state: CloudRulesDialogState, onAction: (CloudRulesDialogAction) -> Unit) {
    display = state
    dispatch = onAction
  }

  @Composable
  override fun ColumnScope.Body() {
    GlassCard(Modifier.fillMaxWidth()) {
      CloudRulesContent(
        state = display,
        onUpdate = { dispatch(CloudRulesDialogAction.Update) },
        onRetry = { dispatch(CloudRulesDialogAction.Retry) }
      )
    }
  }
}
