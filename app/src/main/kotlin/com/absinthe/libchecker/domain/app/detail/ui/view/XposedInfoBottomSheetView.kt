package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import android.widget.ImageView
import androidx.appcompat.widget.AppCompatImageView
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.load
import coil3.request.crossfade
import coil3.request.error as errorDrawable
import coil3.request.placeholder
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.model.XposedInfoAction
import com.absinthe.libchecker.domain.app.detail.model.XposedInfoBottomSheetDisplay
import com.absinthe.libchecker.domain.app.detail.model.XposedInfoItemDisplay
import com.absinthe.libchecker.domain.app.detail.model.XposedScopeAppDisplay
import com.absinthe.libchecker.view.app.AppIconPlaceholder
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.preference.ArrowPreference

class XposedInfoBottomSheetView(context: Context) : ComposeSheetBody(context, R.string.xposed_module) {
  private var state by mutableStateOf<XposedInfoBottomSheetDisplay?>(null)
  private var dispatch: (XposedInfoAction) -> Unit = {}

  fun bind(display: XposedInfoBottomSheetDisplay, onAction: (XposedInfoAction) -> Unit) {
    state = display
    dispatch = onAction
  }

  @Composable
  override fun ColumnScope.Body() {
    val display = state ?: return
    GlassCard(Modifier.fillMaxWidth()) {
      ArrowPreference(
        title = display.appName,
        startAction = { Icon(painterResource(R.drawable.ic_settings), null, Modifier.size(24.dp)) },
        onClick = { dispatch(display.settingsAction) }
      )
    }
    GlassCard(Modifier.fillMaxWidth()) {
      display.items.forEach { item ->
        val icon: @Composable () -> Unit = { Icon(painterResource(item.iconRes), null, Modifier.size(24.dp)) }
        when (item) {
          is XposedInfoItemDisplay.Text -> BasicComponent(title = item.tip, summary = item.text, startAction = icon)

          is XposedInfoItemDisplay.ScopeApps -> BasicComponent(
            title = "${item.tip} (${item.apps.size})",
            startAction = icon,
            bottomAction = {
              Row(Modifier.horizontalScroll(rememberScrollState())) {
                item.apps.forEach { app ->
                  AndroidView(
                    factory = { AppCompatImageView(it) },
                    modifier = Modifier.size(48.dp).padding(6.dp),
                    update = { it.bindScopeIcon(app) }
                  )
                }
              }
            }
          )
        }
      }
    }
  }
}

internal fun ImageView.bindScopeIcon(app: XposedScopeAppDisplay) {
  val label = if (app.label == app.packageName) app.packageName else "${app.label}\n${app.packageName}"
  contentDescription = label
  tooltipText = label
  load(app.packageInfo ?: AppIconPlaceholder.resourceId) {
    placeholder(AppIconPlaceholder.resourceId)
    errorDrawable(AppIconPlaceholder.resourceId)
    crossfade(false)
  }
}
