package com.absinthe.libchecker.ui.components

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.activity.addCallback
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.absinthe.libchecker.R
import com.absinthe.libchecker.ui.base.LocalThemedListBackdrop
import com.absinthe.libchecker.ui.base.LocalThemedListPopupTracker
import com.absinthe.libchecker.ui.base.RootOverlayHostView
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.ui.theme.LocalAppearance
import com.absinthe.libchecker.ui.theme.isDarkTheme
import org.koin.core.context.GlobalContext
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** A window is needed above an already open sheet. The activity owns cancellation, Miuix owns the surface. */
@Suppress("DEPRECATION")
internal fun FragmentActivity.glassDialogWindow(
  title: String? = null,
  dismissible: Boolean = true,
  cancelOnBack: Boolean = dismissible,
  onCancel: (() -> Unit)? = null,
  body: @Composable (close: () -> Unit) -> Unit
): Dialog {
  val activity = this
  val dialog = ComponentDialog(activity, android.R.style.Theme_Translucent_NoTitleBar)
  dialog.setOwnerActivity(activity)
  if (onCancel != null) dialog.setOnCancelListener { onCancel() }
  dialog.setCancelable(cancelOnBack)
  dialog.setCanceledOnTouchOutside(false)
  dialog.window?.let {
    it.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    it.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    it.statusBarColor = Color.TRANSPARENT
    it.navigationBarColor = Color.TRANSPARENT
    WindowCompat.setDecorFitsSystemWindows(it, false)
    it.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
    it.setWindowAnimations(0)
  }
  val host = RootOverlayHostView(activity, GlobalContext.get().get()) { activity.findViewById<View>(android.R.id.content) }
  host.registerOverlay(dialog) {
    val tracker = LocalThemedListPopupTracker.current
    var visible by remember { mutableStateOf(true) }
    val dark = LocalAppearance.current.isDarkTheme()
    DisposableEffect(dialog, dark, tracker) {
      dialog.window?.let { window ->
        WindowInsetsControllerCompat(window, window.decorView).apply {
          isAppearanceLightStatusBars = !dark
          isAppearanceLightNavigationBars = !dark
        }
      }
      val observer = object : DefaultLifecycleObserver {
        override fun onDestroy(owner: LifecycleOwner) = dialog.dismiss()
      }
      activity.lifecycle.addObserver(observer)
      tracker?.invoke(true)
      val back = dialog.onBackPressedDispatcher.addCallback {
        if (cancelOnBack) dialog.cancel()
      }
      onDispose {
        back.remove()
        tracker?.invoke(false)
        activity.lifecycle.removeObserver(observer)
      }
    }
    GlassDialog(
      show = visible,
      title = title,
      backdrop = LocalThemedListBackdrop.current,
      onDismissRequest = { if (dismissible && visible) dialog.cancel() },
      onDismissFinished = { if (!visible) dialog.dismiss() }
    ) {
      // The Miuix overlay handles back before the window. A scan can be cancelled by
      // back without also allowing an outside touch to interrupt it.
      if (!dismissible) {
        BackHandler { if (cancelOnBack) dialog.cancel() }
      }
      Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).testTag("detail_dialog"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LcSize.groupGap)
      ) {
        body { visible = false }
      }
    }
  }
  dialog.setContentView(host)
  return dialog
}

internal fun FragmentActivity.glassLoadingDialog(cancelOnBack: Boolean = false) = glassDialogWindow(dismissible = false, cancelOnBack = cancelOnBack) {
  LinearProgressIndicator(modifier = Modifier.fillMaxWidth().testTag("glass_loading"))
}

/** Dialogs shown over an existing sheet must not consume a pending choice on recreation. */
internal fun FragmentActivity.glassPrompt(
  title: String? = null,
  message: CharSequence,
  positive: Int = android.R.string.ok,
  onConfirm: (() -> Unit)? = null,
  onCancel: (() -> Unit)? = null,
  alternative: Int? = null,
  onAlternative: (() -> Unit)? = null,
  destructive: Boolean = false,
  dismissible: Boolean = true,
  content: @Composable () -> Unit = {}
): Dialog {
  var answered = false
  fun respond(action: (() -> Unit)?) {
    if (answered) return
    answered = true
    action?.invoke()
  }
  return glassDialogWindow(title, dismissible, onCancel = { respond(onCancel) }) { close ->
    Text(message.toStyledAnnotatedString(), modifier = Modifier.fillMaxWidth().testTag("prompt_message"), style = MiuixTheme.textStyles.body1)
    content()
    val buttonPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
    if (alternative != null) {
      GlassDialogButton(
        onClick = {
          close()
          respond(onAlternative)
        },
        modifier = Modifier.fillMaxWidth().testTag("prompt_alternative"),
        insideMargin = buttonPadding,
        minHeight = LcSize.minTouch
      ) {
        Text(stringResource(alternative), textAlign = TextAlign.Center, style = MiuixTheme.textStyles.button)
      }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LcSize.groupGap)) {
      if (onCancel != null) {
        GlassDialogButton(
          onClick = {
            close()
            respond(onCancel)
          },
          modifier = Modifier.weight(1f).testTag("prompt_cancel"),
          insideMargin = buttonPadding,
          minHeight = LcSize.minTouch
        ) {
          Text(stringResource(android.R.string.cancel), textAlign = TextAlign.Center, style = MiuixTheme.textStyles.button)
        }
      }
      GlassDialogButton(
        onClick = {
          close()
          respond(onConfirm)
        },
        modifier = Modifier.weight(1f).testTag("prompt_confirm"),
        insideMargin = buttonPadding,
        minHeight = LcSize.minTouch,
        role = if (destructive) GlassDialogButtonRole.Destructive else GlassDialogButtonRole.Primary
      ) {
        Text(stringResource(positive), textAlign = TextAlign.Center, style = MiuixTheme.textStyles.button)
      }
    }
  }
}
