package com.absinthe.libchecker.domain.snapshot.detail.ui.view

import android.content.Context
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.snapshot.SnapshotAppIcon
import com.absinthe.libchecker.domain.snapshot.detail.ui.model.SnapshotNoDiffMode
import com.absinthe.libchecker.domain.snapshot.detail.ui.model.SnapshotNoDiffRenderState
import com.absinthe.libchecker.domain.snapshot.detail.ui.model.SnapshotNoDiffTitleIconRenderState
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.Remove2
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter

class SnapshotNoDiffBSView(context: Context) : ComposeSheetBody(context, R.string.detail) {
  internal var display by mutableStateOf<SnapshotNoDiffRenderState?>(null)
    private set
  private var icon by mutableStateOf<SnapshotNoDiffTitleIconRenderState>(SnapshotNoDiffTitleIconRenderState.Fallback)
  private var open by mutableStateOf<View.OnClickListener?>(null)

  fun render(state: SnapshotNoDiffRenderState) {
    display = state
  }

  fun renderTitleIcon(state: SnapshotNoDiffTitleIconRenderState, onClickListener: View.OnClickListener? = null) {
    icon = state
    open = onClickListener.takeIf { state.opensDetailOnClick }
  }

  @Composable
  override fun ColumnScope.Body() {
    val state = display ?: return
    val info = state.title
    val message = when (state.mode) {
      SnapshotNoDiffMode.New -> R.string.snapshot_detail_new_install_title
      SnapshotNoDiffMode.Deleted -> R.string.snapshot_detail_deleted_title
      SnapshotNoDiffMode.NothingChanged -> R.string.snapshot_empty_list_title
    }
    GlassCard(Modifier.fillMaxWidth()) {
      BasicComponent(
        title = info.appName.toString(),
        summary = info.packageName.toString(),
        startAction = {
          SnapshotAppIcon(icon.iconSource, Modifier.alpha(if (state.mode == SnapshotNoDiffMode.Deleted) 0.65f else 1f))
        },
        onClick = open?.let { listener -> { listener.onClick(this@SnapshotNoDiffBSView) } }
      )
      BasicComponent(
        title = stringResource(message),
        summary = state.incompleteMessage?.let { stringResource(it) },
        startAction = {
          Box(Modifier.width(LcSize.listIcon), contentAlignment = Alignment.Center) {
            when (state.mode) {
              SnapshotNoDiffMode.New -> Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.AddCircle),
                contentDescription = null,
                tint = colorResource(R.color.snapshot_status_added),
                modifier = Modifier.size(40.dp)
              )

              SnapshotNoDiffMode.Deleted -> Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.Remove2),
                contentDescription = null,
                tint = colorResource(R.color.snapshot_status_removed),
                modifier = Modifier.size(40.dp)
              )

              SnapshotNoDiffMode.NothingChanged -> Image(painterResource(R.drawable.ic_notebook), null, Modifier.size(32.dp))
            }
          }
        }
      )
    }
    GlassCard(Modifier.fillMaxWidth()) {
      SelectionContainer {
        Column {
          BasicComponent(title = stringResource(R.string.signature_version), summary = info.versionInfo.toString())
          if (info.apis.isNotBlank()) {
            BasicComponent(title = stringResource(R.string.snapshot_detail_sdk_label), summary = info.apis.toString())
          }
          info.packageSize?.let {
            BasicComponent(title = stringResource(R.string.snapshot_detail_size_label), summary = it.text.toString())
          }
        }
      }
    }
  }
}
