package com.absinthe.libchecker.domain.app.detail.ui.dialog

import android.app.Dialog
import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import coil3.compose.AsyncImage
import com.absinthe.libchecker.R
import com.absinthe.libchecker.ui.components.glassDialogWindow
import com.absinthe.libchecker.ui.components.toStyledAnnotatedString
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.utils.extensions.openUrlInBrowser
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun FragmentActivity.detailMessage(
  title: String,
  message: CharSequence,
  icon: Drawable?,
  link: String? = null,
  extra: @Composable () -> Unit = {}
): Dialog = glassDialogWindow(title) { close ->
  if (icon != null) {
    AsyncImage(icon, null, Modifier.size(LcSize.listIcon))
  }
  if (message.isNotEmpty()) {
    Text(message.toStyledAnnotatedString(), modifier = Modifier.fillMaxWidth(), style = MiuixTheme.textStyles.body1)
  }
  extra()
  Row(horizontalArrangement = Arrangement.spacedBy(LcSize.groupGap)) {
    if (link != null) {
      GlassDialogButton(onClick = {
        close()
        openUrlInBrowser(link)
      }, modifier = Modifier.weight(1f)) {
        Text(stringResource(R.string.lib_detail_app_props_tip), style = MiuixTheme.textStyles.button)
      }
    }
    GlassDialogButton(onClick = close, modifier = Modifier.weight(1f), role = GlassDialogButtonRole.Primary) {
      Text(stringResource(android.R.string.ok), style = MiuixTheme.textStyles.button)
    }
  }
}.also { it.show() }
