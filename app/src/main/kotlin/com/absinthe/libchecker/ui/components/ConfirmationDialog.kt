package com.absinthe.libchecker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import com.absinthe.libchecker.ui.base.LocalThemedListBackdrop
import com.absinthe.libchecker.ui.base.LocalThemedListPopupTracker
import com.absinthe.libchecker.ui.theme.LcSize
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Keep mounted while hidden for the exit animation. The caller closes on either event. */
@Composable
internal fun ConfirmationDialog(
  visible: Boolean,
  title: String,
  message: String,
  confirmLabel: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
  destructive: Boolean = false,
  backdrop: Backdrop? = LocalThemedListBackdrop.current
) {
  val popupTracker = LocalThemedListPopupTracker.current
  DisposableEffect(popupTracker, visible) {
    if (visible && popupTracker != null) {
      popupTracker(true)
      onDispose { popupTracker(false) }
    } else {
      onDispose {}
    }
  }

  GlassDialog(
    show = visible,
    backdrop = backdrop,
    title = title,
    summary = message,
    onDismissRequest = onDismiss
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).semantics { paneTitle = title },
      verticalArrangement = Arrangement.spacedBy(LcSize.groupGap)
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(LcSize.groupGap)) {
        GlassDialogButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f),
          minHeight = LcSize.minTouch
        ) {
          Text(
            text = stringResource(android.R.string.cancel),
            style = MiuixTheme.textStyles.button
          )
        }
        GlassDialogButton(
          onClick = onConfirm,
          modifier = Modifier.weight(1f),
          minHeight = LcSize.minTouch,
          role = if (destructive) GlassDialogButtonRole.Destructive else GlassDialogButtonRole.Primary
        ) {
          Text(
            text = confirmLabel,
            style = MiuixTheme.textStyles.button
          )
        }
      }
    }
  }
}
