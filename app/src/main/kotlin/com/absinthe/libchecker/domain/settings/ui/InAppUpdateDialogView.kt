package com.absinthe.libchecker.domain.settings.ui

import android.content.Context
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.update.AppUpdateChannel
import com.absinthe.libchecker.domain.settings.model.InAppUpdateDialogAction
import com.absinthe.libchecker.domain.settings.model.InAppUpdateDialogContent
import com.absinthe.libchecker.domain.settings.model.InAppUpdateDialogState
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.view.app.ComposeSheetBody
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.preference.RadioButtonPreference

class InAppUpdateDialogView(context: Context) : ComposeSheetBody(context, R.string.settings_get_updates) {
  private var display by mutableStateOf<InAppUpdateDialogState?>(null)
  private var dispatch: (InAppUpdateDialogAction) -> Unit = {}

  fun bind(state: InAppUpdateDialogState, onAction: (InAppUpdateDialogAction) -> Unit) {
    display = state
    dispatch = onAction
  }

  @Composable
  override fun ColumnScope.Body() {
    val state = display ?: return
    GlassCard(Modifier.fillMaxWidth()) {
      AppUpdateChannel.entries.forEach { channel ->
        val stable = channel == AppUpdateChannel.STABLE
        RadioButtonPreference(
          title = stringResource(if (stable) R.string.settings_get_updates_in_app_chip_stable else R.string.settings_get_updates_in_app_chip_ci),
          selected = state.selectedChannel == channel,
          enabled = state.isChannelSelectionEnabled,
          onClick = { if (channel != state.selectedChannel) dispatch(InAppUpdateDialogAction.SelectChannel(channel)) }
        )
      }
    }
    val item = when (val content = state.content) {
      is InAppUpdateDialogContent.Ready -> content.item
      is InAppUpdateDialogContent.Loading -> content.retainedItem
    }
    if (item != null) {
      GlassCard(Modifier.fillMaxWidth()) {
        val abi = item.abi
        val summary = listOfNotNull(
          item.packageName,
          item.versionInfo,
          item.packageSize?.text,
          item.apiText,
          buildString {
            append(abi.abiDisplayData.old.text)
            if (abi.showChangedAbi) abi.abiDisplayData.new?.let { append(" → ").append(it.text) }
          },
          item.stateIndicator.stateDescription
        ).filter { it.isNotBlank() }.joinToString("\n")
        BasicComponent(
          title = item.appName.text.toString(),
          summary = summary,
          startAction = {
            AppIcon(if (state.selectedChannel == AppUpdateChannel.STABLE) R.mipmap.ic_launcher else R.mipmap.ic_launcher_blueprint)
          }
        )
      }
    }
    val loading = state.content as? InAppUpdateDialogContent.Loading
    if (loading != null) {
      var show by remember(loading) { mutableStateOf(!loading.delayIndicator) }
      LaunchedEffect(loading) {
        if (loading.delayIndicator) delay(250)
        show = true
      }
      if (show) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
    TextButton(
      text = stringResource(R.string.rules_btn_update),
      modifier = Modifier.fillMaxWidth(),
      enabled = state.isUpdateEnabled,
      onClick = { dispatch(InAppUpdateDialogAction.Update) }
    )
  }
}
