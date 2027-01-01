package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.model.AppInstallSourceAction
import com.absinthe.libchecker.domain.app.detail.model.AppInstallSourceBottomSheetDisplay
import com.absinthe.libchecker.domain.app.detail.model.AppInstallSourceItemContent
import com.absinthe.libchecker.domain.app.detail.model.AppInstallSourceItemDisplay
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.ui.components.copyOnHold
import com.absinthe.libchecker.view.app.AppIconPlaceholder
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

class AppInstallSourceBottomSheetView(context: Context) : ComposeSheetBody(context, R.string.lib_detail_app_install_source_title) {
  private var display by mutableStateOf<AppInstallSourceBottomSheetDisplay?>(null)
  private var dispatch: (AppInstallSourceAction) -> Unit = {}

  fun bind(display: AppInstallSourceBottomSheetDisplay, onAction: (AppInstallSourceAction) -> Unit) {
    dispatch = onAction
    this.display = display
  }

  fun clearSource() {
    display = null
    dispatch = {}
  }

  @Composable
  override fun ColumnScope.Body() {
    val data = display ?: return
    data.originatingApp?.let { Source(it, "requester") }
    data.installingApp?.let { Source(it, "installer") }
    data.installedTime?.let {
      val first = stringResource(R.string.lib_detail_app_first_installed_time)
      val last = stringResource(R.string.lib_detail_app_last_updated_time)
      val copy = listOf(first, it.firstInstalledTime, last, it.lastUpdatedTime).joinToString(System.lineSeparator())
      SmallTitle(stringResource(R.string.lib_detail_app_installed_time))
      GlassCard(Modifier.fillMaxWidth().testTag("install_time").copyOnHold(copy)) {
        BasicComponent(title = first, summary = it.firstInstalledTime.toString())
        BasicComponent(title = last, summary = it.lastUpdatedTime.toString())
      }
    }
    data.dexoptInfo?.let {
      val status = stringResource(R.string.lib_detail_app_dexopt_status)
      val reason = stringResource(R.string.lib_detail_app_dexopt_reason)
      val copy = "$status${it.status}${System.lineSeparator()}$reason${it.reason}"
      SmallTitle(stringResource(R.string.lib_detail_app_dexopt_title))
      GlassCard(Modifier.fillMaxWidth().testTag("dexopt").copyOnHold(copy)) {
        BasicComponent(title = status, summary = it.status)
        BasicComponent(title = reason, summary = it.reason)
      }
    }
  }

  @Composable
  private fun Source(item: AppInstallSourceItemDisplay, tag: String) {
    val click: (() -> Unit)? = item.action?.let { action -> { dispatch(action) } }
    SmallTitle(item.title)
    GlassCard(Modifier.fillMaxWidth()) {
      val row = Modifier.testTag(tag).semantics { contentDescription = item.contentDescription }
      when (val value = item.content) {
        is AppInstallSourceItemContent.Status -> BasicComponent(
          modifier = row,
          title = value.label,
          summary = value.description,
          onClick = click,
          startAction = {
            val icon = value.iconRes ?: AppIconPlaceholder.resourceId
            val modifier = Modifier.size(40.dp).testTag("source_icon_$icon")
            if (icon == R.drawable.ic_install_source_unknown) {
              Icon(painterResource(icon), null, modifier, tint = MiuixTheme.colorScheme.primary)
            } else {
              AppIcon(icon, modifier)
            }
          }
        )

        is AppInstallSourceItemContent.ShizukuPrompt -> BasicComponent(
          modifier = row,
          title = value.name,
          summary = value.usage + "\n" + value.detail,
          startAction = { AppIcon(com.absinthe.lc.rulesbundle.R.drawable.ic_lib_shizuku) },
          onClick = click
        )

        is AppInstallSourceItemContent.RelatedApp -> {
          val app = value.data
          BasicComponent(
            modifier = row,
            title = app.label,
            summary = listOf(app.packageName, app.versionInfo, app.abiInfo).filter(String::isNotBlank).joinToString("\n"),
            startAction = { AppIcon(app.packageInfo) },
            endActions = {
              app.abiBadgeRes?.let { Image(painterResource(it), null, Modifier.size(20.dp)) }
              if (app.isHarmony) Image(painterResource(R.drawable.ic_harmony_badge), null, Modifier.size(20.dp))
            },
            onClick = click
          )
        }
      }
    }
  }
}
