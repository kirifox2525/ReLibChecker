package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.model.AppInfoBottomSheetAction
import com.absinthe.libchecker.domain.app.detail.model.AppInfoBottomSheetState
import com.absinthe.libchecker.domain.app.detail.model.externalActions
import com.absinthe.libchecker.domain.app.detail.model.launchAction
import com.absinthe.libchecker.domain.app.detail.model.launcherActivityCopyText
import com.absinthe.libchecker.domain.app.detail.model.settingsAction
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.utils.extensions.copyToClipboard
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.preference.ArrowPreference

class AppInfoBottomSheetView(context: Context) : ComposeSheetBody(context, R.string.further_operation) {
  private var display by mutableStateOf<AppInfoBottomSheetState?>(null)
  private var dispatch: (AppInfoBottomSheetAction) -> Unit = {}

  fun bind(state: AppInfoBottomSheetState, onAction: (AppInfoBottomSheetAction) -> Unit) {
    display = state
    dispatch = onAction
  }

  @Composable
  override fun ColumnScope.Body() {
    val state = display ?: return
    GlassCard(Modifier.fillMaxWidth()) {
      BasicComponent(
        title = stringResource(R.string.app_info_launch),
        startAction = { Icon(painterResource(R.drawable.ic_launch), null, Modifier.size(24.dp)) },
        modifier = Modifier.combinedClickable(
          onClick = { dispatch(state.launchAction()) },
          onLongClick = state.launcherActivityCopyText?.let { text -> { context.copyToClipboard(text) } }
        )
      )
      ArrowPreference(
        title = stringResource(R.string.app_info_settings),
        startAction = { Icon(painterResource(R.drawable.ic_settings), null, Modifier.size(24.dp)) },
        onClick = { dispatch(state.settingsAction()) }
      )
      BasicComponent(
        title = stringResource(R.string.app_info_share),
        startAction = { Icon(painterResource(R.drawable.ic_share), null, Modifier.size(24.dp)) },
        modifier = Modifier.combinedClickable(
          onClick = { dispatch(AppInfoBottomSheetAction.Share(state.packageName)) },
          onLongClick = { dispatch(AppInfoBottomSheetAction.Export(state.packageName)) }
        )
      )
    }
    if (state.externalActions.isNotEmpty()) {
      GlassCard(Modifier.fillMaxWidth()) {
        state.externalActions.forEach { item ->
          ArrowPreference(
            title = item.label.toString(),
            startAction = { AppIcon(item.icon, size = 32.dp) },
            onClick = { dispatch(AppInfoBottomSheetAction.OpenExternal(item)) }
          )
        }
      }
    }
  }
}
