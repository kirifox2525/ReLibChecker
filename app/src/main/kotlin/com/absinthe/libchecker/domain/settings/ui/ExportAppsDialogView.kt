package com.absinthe.libchecker.domain.settings.ui

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.URLManager
import com.absinthe.libchecker.domain.settings.model.ExportAppsDialogAction
import com.absinthe.libchecker.domain.settings.model.ExportAppsDialogState
import com.absinthe.libchecker.utils.extensions.openUrlInBrowser
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.preference.ArrowPreference

class ExportAppsDialogView(context: Context) : ComposeSheetBody(context, R.string.export_apps) {
  private var display by mutableStateOf<ExportAppsDialogState>(ExportAppsDialogState.Ready)
  private var dispatch: (ExportAppsDialogAction) -> Unit = {}

  fun bind(state: ExportAppsDialogState, onAction: (ExportAppsDialogAction) -> Unit) {
    display = state
    dispatch = onAction
  }

  @Composable
  override fun ColumnScope.Body() {
    val state = display
    val status = when (state) {
      is ExportAppsDialogState.Done -> if (state.partial > 0) {
        context.getString(R.string.export_apps_partial, state.count, state.partial)
      } else {
        context.getString(R.string.export_apps_success, state.count)
      }

      is ExportAppsDialogState.Incomplete -> {
        val reason = when {
          state.empty -> context.getString(R.string.export_apps_empty)
          state.reason != null -> context.getString(R.string.export_apps_failed, state.reason)
          else -> context.getString(R.string.export_apps_cancelled)
        }
        reason + "\n" + context.getString(R.string.export_apps_residual)
      }

      else -> ""
    }
    GlassCard(Modifier.fillMaxWidth()) {
      Image(painterResource(R.drawable.ic_webui_skeleton_preview), null, Modifier.fillMaxWidth().height(170.dp))
      ArrowPreference(title = stringResource(R.string.webui), onClick = { context.openUrlInBrowser(URLManager.WEBUI_PAGE) })
      if (status.isNotBlank()) BasicComponent(title = status)
    }
    val progress = Modifier.fillMaxWidth().testTag("export_progress")
    when {
      state is ExportAppsDialogState.Done -> LinearProgressIndicator(progress = 1f, modifier = progress)

      state is ExportAppsDialogState.Exporting && state.progress > 0 ->
        LinearProgressIndicator(progress = state.progress.coerceAtMost(100) / 100f, modifier = progress)

      state is ExportAppsDialogState.Exporting || state == ExportAppsDialogState.Cancelling ||
        state == ExportAppsDialogState.Preparing -> LinearProgressIndicator(modifier = progress)
    }
    val label = when (state) {
      is ExportAppsDialogState.Exporting -> android.R.string.cancel
      ExportAppsDialogState.Cancelling -> R.string.export_apps_cancelling
      is ExportAppsDialogState.Done -> android.R.string.ok
      else -> R.string.export_apps_start
    }
    TextButton(
      text = stringResource(label),
      modifier = Modifier.fillMaxWidth().testTag("export_primary"),
      enabled = when (state) {
        is ExportAppsDialogState.Exporting -> state.canCancel
        ExportAppsDialogState.Cancelling, ExportAppsDialogState.Preparing -> false
        else -> true
      },
      onClick = { dispatch(ExportAppsDialogAction.PrimaryButtonClick) }
    )
  }
}
