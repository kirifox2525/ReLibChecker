package com.absinthe.libchecker.domain.settings.ui

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.ui.base.LocalThemedListBackdrop
import com.absinthe.libchecker.ui.base.LocalThemedListPopupTracker
import com.absinthe.libchecker.ui.theme.LcSize
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val PasswordMaskTransformation = OutputTransformation {
  for (index in 0 until length) {
    replace(index, index + 1, "\u2022")
  }
}

/** Keep the draft out of saved instance state, screen capture and ordinary settings state. */
@Composable
internal fun GitHubTokenDialog(
  visible: Boolean,
  readToken: () -> String,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
  backdrop: Backdrop? = LocalThemedListBackdrop.current
) {
  val textFieldState = remember { TextFieldState() }
  LaunchedEffect(visible) {
    if (visible) {
      textFieldState.setTextAndPlaceCursorAtEnd(readToken())
    }
  }
  val popupTracker = LocalThemedListPopupTracker.current
  DisposableEffect(popupTracker, visible) {
    if (visible && popupTracker != null) {
      popupTracker(true)
      onDispose { popupTracker(false) }
    } else {
      onDispose {}
    }
  }
  val window = LocalActivity.current?.window
  DisposableEffect(window, visible) {
    if (visible && window != null) {
      val flag = WindowManager.LayoutParams.FLAG_SECURE
      val wasSecure = window.attributes?.flags?.and(flag) == flag
      window.addFlags(flag)
      onDispose {
        if (!wasSecure) window.clearFlags(flag)
      }
    } else {
      onDispose {}
    }
  }

  GlassDialog(
    show = visible,
    backdrop = backdrop,
    title = stringResource(R.string.settings_github_token_dialog_title),
    summary = stringResource(R.string.settings_github_token_dialog_message),
    onDismissRequest = onDismiss
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      GlassTextField(
        state = textFieldState,
        modifier = Modifier.fillMaxWidth(),
        label = stringResource(R.string.settings_github_token_dialog_hint),
        keyboardOptions = KeyboardOptions(
          keyboardType = KeyboardType.Password,
          autoCorrectEnabled = false,
          imeAction = ImeAction.Done
        ),
        lineLimits = TextFieldLineLimits.SingleLine,
        outputTransformation = PasswordMaskTransformation
      )
      GlassDialogButton(
        onClick = {
          onSave("")
          onDismiss()
        },
        modifier = Modifier.fillMaxWidth(),
        minHeight = LcSize.minTouch
      ) {
        Text(
          text = stringResource(R.string.settings_github_token_clear),
          style = MiuixTheme.textStyles.button
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
          onClick = {
            onSave(textFieldState.text.toString().trim())
            onDismiss()
          },
          modifier = Modifier.weight(1f),
          minHeight = LcSize.minTouch,
          role = GlassDialogButtonRole.Primary
        ) {
          Text(
            text = stringResource(android.R.string.ok),
            style = MiuixTheme.textStyles.button
          )
        }
      }
    }
  }
}
