package com.absinthe.libchecker.domain.app.detail.ui.dialog

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.ComponentDialog
import androidx.activity.addCallback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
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
import com.absinthe.libchecker.utils.extensions.openUrlInBrowser
import org.koin.core.context.GlobalContext
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** A window is needed above an already open sheet. The activity owns cancellation, Miuix owns the surface. */
@Suppress("DEPRECATION")
internal fun FragmentActivity.detailDialog(
  title: String? = null,
  dismissible: Boolean = true,
  cancelOnBack: Boolean = dismissible,
  body: @Composable (close: () -> Unit) -> Unit
): Dialog {
  val activity = this
  val dialog = ComponentDialog(activity, android.R.style.Theme_Translucent_NoTitleBar)
  dialog.setOwnerActivity(activity)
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
      onDismissRequest = { if (dismissible) visible = false },
      onDismissFinished = { if (!visible) dialog.dismiss() }
    ) {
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

internal fun FragmentActivity.detailLoadingDialog(cancelOnBack: Boolean = false) = detailDialog(dismissible = false, cancelOnBack = cancelOnBack) {
  LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
}

internal fun FragmentActivity.detailMessage(
  title: String,
  message: CharSequence,
  icon: Drawable?,
  link: String? = null,
  extra: @Composable () -> Unit = {}
): Dialog = detailDialog(title) { close ->
  if (icon != null) {
    AndroidView(factory = { ImageView(it).apply { setImageDrawable(icon) } }, modifier = Modifier.size(LcSize.listIcon))
  }
  if (message.isNotEmpty()) {
    // Preserve HTML, bold labels and inline image spans from the feature analysis.
    val color = MiuixTheme.colorScheme.onSurface.toArgb()
    AndroidView(
      factory = { TextView(it).apply { text = message } },
      update = { it.setTextColor(color) },
      modifier = Modifier.fillMaxWidth()
    )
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
