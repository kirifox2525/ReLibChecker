package com.absinthe.libchecker.ui.base

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Canvas
import android.graphics.RenderNode
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.theme.LocalAppearance
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal interface RootOverlayHost {
  fun registerOverlay(key: Any, content: @Composable () -> Unit)
  fun unregisterOverlay(key: Any)
}

internal fun Context.findRootOverlayHost(): RootOverlayHost? {
  var current: Context? = this
  while (current is ContextWrapper) {
    if (current is RootOverlayHost) return current
    if (current is Activity) break
    current = current.baseContext
  }
  return current as? RootOverlayHost
}

@Composable
internal fun RootOverlay(content: @Composable () -> Unit) {
  val host = LocalContext.current.findRootOverlayHost()
  if (host == null) {
    content()
    return
  }
  val key = remember { Any() }
  val latest by rememberUpdatedState(content)
  DisposableEffect(host, key) {
    host.registerOverlay(key) { latest() }
    onDispose {
      host.unregisterOverlay(key)
    }
  }
}

internal class RootOverlayHostView(
  context: Context,
  appearance: AppearanceSettingsRepository,
  private val backdropSource: () -> View?
) : FrameLayout(context),
  RootOverlayHost {

  private data class Entry(
    val key: Any,
    val content: @Composable () -> Unit
  )

  private val entries = mutableStateListOf<Entry>()
  private var surfaceArgb: Int = android.graphics.Color.TRANSPARENT
  private var contentNode: RenderNode? = null
  private var backdropEpoch by mutableIntStateOf(0)
  private var activePopupCount = 0
  private val overlay = ComposeView(context)

  private val backdrop: Backdrop? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    createRenderNodeBackdrop()
  } else {
    null
  }

  init {
    clipChildren = false
    clipToPadding = false
    translationZ = 100f
    addView(overlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    overlay.setLibCheckerContent(appearance) {
      val surface = MiuixTheme.colorScheme.surface
      val argb = surface.toArgb()
      val blurEnabled = LocalAppearance.current.effectiveBlurEnabled
      SideEffect {
        surfaceArgb = argb
      }
      CompositionLocalProvider(
        LocalThemedListBackdrop provides if (blurEnabled) backdrop else null,
        LocalThemedListPopupTracker provides ::onPopupExpandedChange
      ) {
        Scaffold(
          modifier = Modifier.fillMaxSize(),
          containerColor = Color.Transparent,
          contentWindowInsets = WindowInsets(0)
        ) {
          entries.forEach { entry ->
            key(entry.key) {
              entry.content()
            }
          }
        }
      }
    }
  }

  override fun registerOverlay(key: Any, content: @Composable () -> Unit) {
    val index = entries.indexOfFirst { it.key === key }
    if (index >= 0) {
      entries[index] = Entry(key, content)
    } else {
      entries.add(Entry(key, content))
    }
  }

  override fun unregisterOverlay(key: Any) {
    entries.removeAll { it.key === key }
  }

  override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
    if (activePopupCount <= 0) return false
    parent?.requestDisallowInterceptTouchEvent(true)
    return super.dispatchTouchEvent(ev)
  }

  private fun onPopupExpandedChange(expanded: Boolean) {
    if (expanded) {
      activePopupCount++
      backdropEpoch++
      invalidate()
    } else {
      activePopupCount = (activePopupCount - 1).coerceAtLeast(0)
      if (activePopupCount == 0) {
        contentNode = null
      }
    }
  }

  override fun dispatchDraw(canvas: Canvas) {
    if (
      activePopupCount > 0 &&
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      canvas.isHardwareAccelerated &&
      width > 0 &&
      height > 0
    ) {
      val source = backdropSource()
      if (source != null && source.width > 0 && source.height > 0) {
        val node = obtainContentNode(source.width, source.height)
        val recordCanvas = node.beginRecording(node.width, node.height)
        recordCanvas.drawColor(surfaceArgb or 0xFF000000.toInt())
        source.draw(recordCanvas)
        node.endRecording()
      }
    }
    super.dispatchDraw(canvas)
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

  @RequiresApi(Build.VERSION_CODES.TIRAMISU)
  private fun obtainContentNode(targetW: Int, targetH: Int): RenderNode {
    contentNode?.let { node ->
      if (node.width != targetW || node.height != targetH) {
        node.setPosition(0, 0, targetW, targetH)
      }
      return node
    }
    return RenderNode("LC.RootOverlayHost.content").also { node ->
      node.setPosition(0, 0, targetW, targetH)
      contentNode = node
    }
  }

  override fun onDetachedFromWindow() {
    activePopupCount = 0
    contentNode = null
    super.onDetachedFromWindow()
  }
}
