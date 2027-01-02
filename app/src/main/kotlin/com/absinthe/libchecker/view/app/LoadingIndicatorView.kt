package com.absinthe.libchecker.view.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.findViewTreeLifecycleOwner
import coil3.compose.AsyncImage
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.theme.LibCheckerTheme
import com.absinthe.rulesbundle.IconResMap
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** XML and RecyclerView host. Miuix owns both determinate and indeterminate rendering. */
open class LoadingIndicatorView @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null,
  private val compact: Boolean = false
) : AbstractComposeView(context, attrs) {
  private companion object {
    const val RULE_ICON_COUNT = 100
    const val ICON_INTERVAL_MS = 1500L
  }

  private data class Icon(val model: Any, val tint: Boolean = false)
  private var nextIcon by mutableStateOf<(suspend () -> Icon?)?>(null)
  private var initialIcon by mutableStateOf<Icon?>(null)
  private var percent by mutableStateOf<Int?>(null)
  private var animate by mutableStateOf(false)
  private var requested = true
  internal var active by mutableStateOf(false)
    private set
  private var lifecycle: Lifecycle? = null
  private val lifecycleObserver = LifecycleEventObserver { _, _ -> updateActiveState() }

  init {
    consumeWindowInsets = false
    contentDescription = context.getString(R.string.loading)
  }

  fun setProgress(progress: Int?, animated: Boolean = true) {
    animate = animated
    percent = progress?.coerceIn(0, 100)
  }

  fun setAppIconHighlightProvider(loadIcon: suspend () -> Drawable?) {
    nextIcon = { loadAppHighlightBitmap(loadIcon)?.let { Icon(it) } }
  }

  fun setRuleIconHighlightProvider() {
    nextIcon = {
      val start = Random.nextInt(RULE_ICON_COUNT)
      (0 until RULE_ICON_COUNT).asSequence().map { (start + it) % RULE_ICON_COUNT }
        .firstOrNull { !IconResMap.isSingleColorIcon(it) }?.let { Icon(IconResMap.getIconRes(it)) }
    }
  }

  fun setInitialIcon(@DrawableRes iconRes: Int, isSingleColorIcon: Boolean) {
    initialIcon = Icon(iconRes, isSingleColorIcon)
    setRuleIconHighlightProvider()
  }

  fun start() {
    requested = true
    updateActiveState()
  }

  fun stop() {
    requested = false
    active = false
  }

  @Composable
  override fun Content() {
    val size = if (compact) 20.dp else 52.dp
    Box(Modifier.wrapContentSize().size(size), contentAlignment = Alignment.Center) {
      if (!active) return@Box
      val repository = remember { GlobalContext.get().get<AppearanceSettingsRepository>() }
      val appearance by repository.appearanceValues.collectAsStateWithLifecycle(repository.appearance)
      LibCheckerTheme(appearance) {
        val target = percent
        val modifier = Modifier.testTag("loading_indicator").semantics {
          progressBarRangeInfo = if (target == null) ProgressBarRangeInfo.Indeterminate else ProgressBarRangeInfo(target / 100f, 0f..1f)
        }
        val stroke = if (compact) 2.dp else 4.dp
        if (target == null) {
          CircularProgressIndicator(modifier = modifier, size = size, strokeWidth = stroke)
        } else {
          val progress by animateFloatAsState(target / 100f, if (animate) tween(200) else snap(), label = "loading progress")
          CircularProgressIndicator(progress = { progress }, modifier = modifier, size = size, strokeWidth = stroke)
        }
        val provider = nextIcon
        if (provider != null) {
          var icon by remember(provider, initialIcon) { mutableStateOf(initialIcon) }
          LaunchedEffect(provider, initialIcon) {
            if (icon != null) delay(ICON_INTERVAL_MS)
            while (true) {
              try {
                withContext(Dispatchers.IO) { provider() }?.let { icon = it }
              } catch (e: CancellationException) {
                throw e
              } catch (_: Exception) {
                // A disappearing package must not interrupt the analysis indicator.
              }
              delay(ICON_INTERVAL_MS)
            }
          }
          Crossfade(icon, label = "loading icon") { current ->
            if (current != null) {
              AsyncImage(
                model = current.model,
                contentDescription = null,
                modifier = Modifier.size(28.dp).testTag("loading_icon"),
                colorFilter = if (current.tint) ColorFilter.tint(MiuixTheme.colorScheme.onSurface) else null
              )
            }
          }
        }
      }
    }
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    lifecycle = findViewTreeLifecycleOwner()?.lifecycle
    lifecycle?.addObserver(lifecycleObserver)
    updateActiveState()
  }

  override fun onVisibilityAggregated(isVisible: Boolean) {
    super.onVisibilityAggregated(isVisible)
    updateActiveState()
  }

  override fun onDetachedFromWindow() {
    lifecycle?.removeObserver(lifecycleObserver)
    lifecycle = null
    active = false
    super.onDetachedFromWindow()
  }

  private fun updateActiveState() {
    active = requested && isAttachedToWindow && isShown && windowVisibility == VISIBLE &&
      (lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) ?: true)
  }

  private fun Drawable.toHighlightBitmap(): Bitmap {
    val width = intrinsicWidth.coerceAtLeast(1)
    val height = intrinsicHeight.coerceAtLeast(1)
    val scale = 28f * resources.displayMetrics.density / maxOf(width, height)
    return toBitmap((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1))
      .copy(Bitmap.Config.ARGB_8888, false)
  }

  internal suspend fun loadAppHighlightBitmap(loadIcon: suspend () -> Drawable?): Bitmap? {
    val defaultBitmap = context.packageManager.defaultActivityIcon.toHighlightBitmap()
    try {
      repeat(8) {
        currentCoroutineContext().ensureActive()
        val icon = loadIcon()
        if (icon == null) {
          delay(120L)
          return@repeat
        }
        val bitmap = icon.toHighlightBitmap()
        if (!bitmap.sameAs(defaultBitmap)) {
          return bitmap
        }
        bitmap.recycle()
      }
      delay(120L)
      return null
    } finally {
      defaultBitmap.recycle()
    }
  }
}
