package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import android.widget.ImageView
import androidx.compose.foundation.Image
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
import androidx.compose.ui.viewinterop.AndroidView
import coil3.load
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.domain.app.detail.model.OverlayDetailAction
import com.absinthe.libchecker.domain.app.detail.model.OverlayDetailBottomSheetDisplay
import com.absinthe.libchecker.domain.app.detail.model.OverlayTargetPackageDisplay
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.utils.extensions.copyToClipboard
import com.absinthe.libchecker.view.app.ComposeSheetBody
import me.zhanghai.android.appiconloader.AppIconLoader
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassCard

class OverlayDetailBottomSheetView(context: Context) : ComposeSheetBody(context, R.string.detail) {
  private var state by mutableStateOf<OverlayDetailBottomSheetDisplay?>(null)
  private var dispatch: (OverlayDetailAction) -> Unit = {}

  init {
    header.title.text = Constants.OVERLAY_STRING
  }

  fun bind(display: OverlayDetailBottomSheetDisplay, onAction: (OverlayDetailAction) -> Unit) {
    state = display
    dispatch = onAction
  }

  @Composable
  override fun ColumnScope.Body() {
    val display = state ?: return
    val extra = display.extraInfo
    GlassCard(Modifier.fillMaxWidth()) {
      BasicComponent(
        title = display.appName ?: display.packageName,
        summary = listOf(display.packageName, display.versionInfo, extra.type).joinToString("\n"),
        startAction = {
          AndroidView(
            factory = {
              ImageView(it).apply {
                setOnLongClickListener {
                  copyToClipboard()
                  true
                }
              }
            },
            modifier = Modifier.size(48.dp),
            update = { icon ->
              val loader = AppIconLoader(resources.getDimensionPixelSize(R.dimen.lib_detail_icon_size), false, context)
              icon.load(display.applicationInfo?.let { loader.loadIcon(it) })
              icon.contentDescription = display.appName
            }
          )
        }
      )
      BasicComponent(
        title = stringResource(R.string.snapshot_detail_sdk_label),
        summary = "Target: ${extra.targetSdkInfo}  Min: ${extra.minSdkInfo}  Compile: ${extra.compileSdkInfo}"
      )
      BasicComponent(title = stringResource(R.string.snapshot_detail_size_label), summary = extra.sizeInfo)
    }
    when (val target = display.target) {
      is OverlayTargetPackageDisplay.RelatedApp -> GlassCard(Modifier.fillMaxWidth()) {
        val data = target.data
        BasicComponent(
          title = data.label,
          summary = listOf(data.packageName, data.versionInfo, data.abiInfo).joinToString("\n"),
          startAction = { AppIcon(data.packageInfo) },
          endActions = {
            if (target.showHarmonyBadge) Image(painterResource(R.drawable.ic_harmony_badge), null, Modifier.size(20.dp))
          },
          onClick = { dispatch(OverlayDetailAction.OpenApp(data.item, forceDetail = false)) }
        )
      }

      is OverlayTargetPackageDisplay.PackageName -> GlassCard(Modifier.fillMaxWidth()) {
        BasicComponent(title = stringResource(R.string.overlay_target_package), summary = target.value)
      }

      OverlayTargetPackageDisplay.Empty -> Unit
    }
    TextButton(
      text = stringResource(R.string.lib_detail_elf_info),
      modifier = Modifier.fillMaxWidth(),
      onClick = { dispatch(OverlayDetailAction.OpenApp(display.item, forceDetail = true)) }
    )
  }
}
