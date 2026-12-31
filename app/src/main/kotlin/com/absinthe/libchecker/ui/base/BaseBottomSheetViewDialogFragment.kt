package com.absinthe.libchecker.ui.base

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isGone
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.components.LibCheckerOverlayScaffold
import com.absinthe.libchecker.ui.theme.LocalAppearance
import com.absinthe.libchecker.ui.theme.isDarkTheme
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.view.app.IHeaderView
import org.koin.android.ext.android.inject
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet as MiuixBottomSheet

/** FragmentManager owns restoration and results. Miuix owns the sheet, gestures and scrim. */
abstract class BaseBottomSheetViewDialogFragment<T> : DialogFragment() where T : View, T : IHeaderView {
  private val appearance: AppearanceSettingsRepository by inject()
  private var contentView: T? = null
  private var dismissible by mutableStateOf(true)
  val root get() = checkNotNull(contentView)

  protected var nestedBackAction by mutableStateOf<(() -> Unit)?>(null)

  abstract fun initRootView(): T
  abstract fun init()

  override fun setCancelable(cancelable: Boolean) {
    super.setCancelable(cancelable)
    dismissible = cancelable
  }

  @Suppress("DEPRECATION")
  override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
    ComponentDialog(requireContext(), android.R.style.Theme_Translucent_NoTitleBar).apply {
      requestWindowFeature(Window.FEATURE_NO_TITLE)
      window?.let { window ->
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.setDimAmount(0f)
        window.setWindowAnimations(0)
        WindowCompat.setDecorFitsSystemWindows(window, false)
      }
    }

  override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
    val body = initRootView()
    contentView = body
    init()
    dismissible = isCancelable
    val header = body.getHeaderView()
    val label = header.title
    header.isGone = true
    body.isNestedScrollingEnabled = true
    return ComposeView(requireContext()).apply {
      setLibCheckerContent(appearance) {
        val window = requireDialog().window!!
        val dark = LocalAppearance.current.isDarkTheme()
        val blur = LocalAppearance.current.effectiveBlurEnabled
        DisposableEffect(window, dark, blur) {
          WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
          }
          if (blur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val controller = WindowBlurCompatController(requireActivity(), window)
            controller.start()
            controller.animateBlurRadius(80f, 250L)
            onDispose { controller.stop() }
          } else {
            onDispose {}
          }
        }
        var visible by remember { mutableStateOf(true) }
        var title by remember { mutableStateOf(label.text.toString()) }
        DisposableEffect(label) {
          val watcher = label.doAfterTextChanged { title = it.toString() }
          onDispose { label.removeTextChangedListener(watcher) }
        }
        LibCheckerOverlayScaffold {
          MiuixBottomSheet(
            show = visible,
            title = title.takeIf { label.visibility == View.VISIBLE && it.isNotBlank() },
            insideMargin = DpSize.Zero,
            allowDismiss = dismissible,
            onDismissRequest = { if (dismissible) visible = false },
            onDismissFinished = { if (!visible) dialog?.cancel() }
          ) {
            // Register within the sheet so a nested detail can pop before Miuix dismisses it.
            BackHandler(enabled = nestedBackAction != null) { nestedBackAction?.invoke() }
            AndroidView(factory = { body }, modifier = Modifier.fillMaxWidth().navigationBarsPadding())
          }
        }
      }
    }
  }

  override fun onDestroyView() {
    super.onDestroyView()
    nestedBackAction = null
    contentView = null
  }
}
