package com.absinthe.libchecker.ui.base

import android.graphics.Canvas
import android.graphics.RenderNode
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.theme.LocalAppearance
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalThemedListBackdrop = compositionLocalOf<Backdrop?> { null }
internal val LocalThemedListPopupTracker = compositionLocalOf<((Boolean) -> Unit)?> { null }

/** One lifecycle-bound theme and overlay above the existing scroll host. The pooled
 * ComposeViews inherit this context instead of registering a settings listener per row. */
internal class ThemedListHost(
  private val content: View,
  appearance: AppearanceSettingsRepository,
  private val maxWidthDp: Int? = null,
  private val useSurfaceBackground: Boolean = maxWidthDp != null,
  private val enableGlassBackdrop: Boolean = false,
  topBar: (@Composable (Backdrop?) -> Unit)? = null,
  dialogs: @Composable () -> Unit = {}
) : FrameLayout(content.context) {
  var rowContext: CompositionContext? = null
    private set

  private var surfaceArgb: Int = android.graphics.Color.TRANSPARENT
  private var contentNode: RenderNode? = null
  private var backdropEpoch by mutableIntStateOf(0)
  private var backdropInvalidationPending = false
  private var activePopupCount = 0
  private val rootOverlayKey = Any()
  private val rootDialogs: @Composable () -> Unit = dialogs
  private val rootOverlayHost: RootOverlayHost? = context.findRootOverlayHost()
  private val topBarView: ComposeView? = topBar?.let { ComposeView(context) }
  private val overlay = ComposeView(context)
  private val overlayContainer = object : FrameLayout(context) {
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
      if (enableGlassBackdrop && activePopupCount <= 0) return false
      if (activePopupCount > 0) parent?.requestDisallowInterceptTouchEvent(true)
      return super.dispatchTouchEvent(ev)
    }
  }.apply {
    addView(this@ThemedListHost.overlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
  }

  private val backdrop: Backdrop? = if (enableGlassBackdrop && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    createRenderNodeBackdrop()
  } else {
    null
  }

  fun notifyBackdropChanged() {
    invalidate()
    if (!backdropInvalidationPending) {
      backdropInvalidationPending = true
      backdropEpoch++
      postOnAnimation {
        backdropInvalidationPending = false
      }
    }
  }

  private fun onPopupExpandedChange(expanded: Boolean) {
    if (expanded) {
      activePopupCount++
      backdropEpoch++
      invalidate()
    } else {
      activePopupCount = (activePopupCount - 1).coerceAtLeast(0)
    }
  }

  @RequiresApi(Build.VERSION_CODES.TIRAMISU)
  private fun createRenderNodeBackdrop(): Backdrop = object : Backdrop {
    override val isCoordinatesDependent = true
    private val location = IntArray(2)

    override fun DrawScope.drawBackdrop(
      density: Density,
      coordinates: LayoutCoordinates?,
      layerBlock: (GraphicsLayerScope.() -> Unit)?,
      downscaleFactor: Float
    ) {
      @Suppress("UNUSED_VARIABLE")
      val epoch = backdropEpoch
      val source = contentNode?.takeIf { it.hasDisplayList() }
      if (source == null || coordinates?.isAttached != true) {
        drawRect(Color(surfaceArgb or 0xFF000000.toInt()))
        return
      }
      val position = coordinates.positionInWindow()
      getLocationInWindow(location)
      val dx = position.x - location[0]
      val dy = position.y - location[1]
      val scale = 1f / downscaleFactor.coerceAtLeast(1f)
      drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        if (!native.isHardwareAccelerated) return@drawIntoCanvas
        val save = native.save()
        try {
          native.scale(scale, scale)
          native.translate(-dx, -dy)
          native.drawRenderNode(source)
        } finally {
          native.restoreToCount(save)
        }
      }
    }
  }

  init {
    clipChildren = false
    clipToPadding = false
    addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL))
    topBarView?.let { bar ->
      bar.clipChildren = false
      bar.clipToPadding = false
      addView(bar, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP))
      bar.setLibCheckerContent(appearance) {
        Box(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
          topBar?.invoke(backdrop)
        }
      }
    }
    addView(overlayContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    overlay.setLibCheckerContent(appearance) {
      val surface = if (useSurfaceBackground) MiuixTheme.colorScheme.surface else MiuixTheme.colorScheme.background
      val argb = surface.toArgb()
      if (enableGlassBackdrop) {
        val blurEnabled = LocalAppearance.current.effectiveBlurEnabled
        CompositionLocalProvider(
          LocalThemedListBackdrop provides if (blurEnabled) backdrop else null,
          LocalThemedListPopupTracker provides ::onPopupExpandedChange
        ) {
          Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0)
          ) {
            val parent = rememberCompositionContext()
            SideEffect {
              rowContext = parent
              surfaceArgb = argb
              setBackgroundColor(argb)
            }
            if (rootOverlayHost == null) {
              dialogs()
            }
          }
        }
      } else {
        val parent = rememberCompositionContext()
        SideEffect {
          rowContext = parent
          surfaceArgb = argb
          setBackgroundColor(argb)
        }
        if (rootOverlayHost == null) {
          dialogs()
        }
      }
    }
  }

  override fun dispatchDraw(canvas: Canvas) {
    if (
      enableGlassBackdrop &&
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      canvas.isHardwareAccelerated &&
      width > 0 &&
      height > 0
    ) {
      val wasEmpty = contentNode?.hasDisplayList() != true
      val node = obtainContentNode()
      val recordCanvas = node.beginRecording(node.width, node.height)
      recordCanvas.drawColor(surfaceArgb or 0xFF000000.toInt())
      drawChild(recordCanvas, content, drawingTime)
      node.endRecording()
      canvas.drawRenderNode(node)
      topBarView?.let { drawChild(canvas, it, drawingTime) }
      drawChild(canvas, overlayContainer, drawingTime)
      if (wasEmpty) post { notifyBackdropChanged() }
      return
    }
    super.dispatchDraw(canvas)
  }

  @RequiresApi(Build.VERSION_CODES.TIRAMISU)
  private fun obtainContentNode(): RenderNode {
    val targetW = width.coerceAtLeast(1)
    val targetH = height.coerceAtLeast(1)
    contentNode?.let { node ->
      if (node.width != targetW || node.height != targetH) {
        node.setPosition(0, 0, targetW, targetH)
      }
      return node
    }
    return RenderNode("LC.ThemedListHost.content").also { node ->
      node.setPosition(0, 0, targetW, targetH)
      contentNode = node
    }
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    rootOverlayHost?.registerOverlay(rootOverlayKey, rootDialogs)
  }

  override fun onDetachedFromWindow() {
    rootOverlayHost?.unregisterOverlay(rootOverlayKey)
    super.onDetachedFromWindow()
    activePopupCount = 0
    contentNode = null
  }

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    if (enableGlassBackdrop && rowContext == null && overlayContainer.isAttachedToWindow) {
      measureChildWithMargins(overlayContainer, widthMeasureSpec, 0, heightMeasureSpec, 0)
    }
    // Limit the distance between labels and controls on tablets, not the dialog overlay.
    maxWidthDp?.let {
      val maxWidth = (it * resources.displayMetrics.density).toInt()
      content.layoutParams.width = if (MeasureSpec.getSize(widthMeasureSpec) > maxWidth) maxWidth else LayoutParams.MATCH_PARENT
    }
    super.onMeasure(widthMeasureSpec, heightMeasureSpec)
  }
}
