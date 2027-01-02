package com.absinthe.libchecker.domain.home.ui

import android.animation.ValueAnimator
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.core.animation.addListener
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.updatePadding
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.absinthe.libchecker.R
import com.absinthe.libchecker.databinding.ActivityMainBinding
import com.absinthe.libchecker.domain.settings.repository.NavigationEffect
import com.absinthe.libchecker.view.app.BlurCoordinatorLayout
import com.absinthe.libchecker.view.app.FloatingBottomNavigationView
import com.absinthe.libchecker.view.app.FloatingNavigationBar
import com.absinthe.libchecker.view.app.FloatingNavigationRailView
import com.absinthe.libchecker.view.app.HomeNavigationHost
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState

internal class HomeFloatingNavigationController(
  private val binding: ActivityMainBinding,
  initiallyFloating: Boolean,
  private val initiallyExpanded: Boolean = false,
  private val backdrop: () -> BlurCoordinatorLayout?,
  private val refreshIme: () -> Unit,
  private val updateUnderlap: () -> Unit
) {
  private val blurContainer get() = backdrop()
  private val resources get() = binding.root.resources
  var stockBackdrop by mutableStateOf<Backdrop?>(null)
    private set
  var topBarBackdrop by mutableStateOf<Backdrop?>(null)
    private set
  var useRefraction by mutableStateOf(true)
    private set

  fun updateBackdrop(effect: NavigationEffect? = null) {
    val container = blurContainer
    topBarBackdrop = container?.floatingNavigationBackdrop
    val allowGlass = container != null && effect != NavigationEffect.OFF
    stockBackdrop = container?.floatingNavigationBackdrop.takeIf { allowGlass }
    useRefraction = effect != NavigationEffect.BLUR
  }
  private var floatingNavBarAnimator: ValueAnimator? = null
  private var floatingNavProgress: Float = 0f
  var floatingNavEnabled = initiallyFloating
    private set
  private var systemBarBottomInset: Int = 0
  var useFloatingItems by mutableStateOf(initiallyFloating)
    private set

  val pad = binding.navView is FloatingNavigationRailView && resources.configuration.smallestScreenWidthDp >= 600
  val glassRailState = if (pad) GlassNavigationRailState(initialExpanded = initiallyExpanded) else null

  // Activity embedding temporarily narrows the home pane. A missing rail must not
  // overwrite the user's choice when MainActivity saves state for the next resize.
  val sidebarExpanded get() = glassRailState?.expanded ?: initiallyExpanded
  val compactPad get() = pad && useFloatingItems && !sidebarExpanded
  val shouldSnapSidebarNavigation get() = pad && (!useFloatingItems || sidebarExpanded)
  var padContentStartInset by mutableStateOf(
    if (pad && initiallyFloating && initiallyExpanded) {
      GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth
    } else {
      0.dp
    }
  )
    private set

  fun showSidebar(expanded: Boolean) {
    val state = glassRailState ?: return
    if (state.expanded == expanded) return
    state.expanded = expanded
    updatePadContentReservedWidth(if (expanded) 1f else 0f)
  }

  fun updatePadContentReservedWidth(progress: Float) {
    if (!pad || !useFloatingItems) {
      padContentStartInset = 0.dp
      return
    }
    val clamped = progress.coerceIn(0f, 1f)
    padContentStartInset = (GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * clamped
    (binding.navView as? FloatingNavigationRailView)?.sidebarWidthPx = (padContentStartInset.value * resources.displayMetrics.density).roundToInt()
    val container = blurContainer ?: binding.container
    if (container.paddingStart != 0) {
      container.setPaddingRelative(0, container.paddingTop, container.paddingEnd, container.paddingBottom)
    }
  }

  fun dispose() {
    floatingNavBarAnimator?.cancel()
  }

  fun prepareBlurChange(container: BlurCoordinatorLayout) {
    container.setFloatingNavProgress(floatingNavProgress)
  }

  fun setFloatingNavBarEnabled(enabled: Boolean) {
    floatingNavEnabled = enabled
    val navView = binding.navView as? HomeNavigationHost ?: return
    (navView as? FloatingNavigationBar)?.isFloating = enabled
    val targetProgress = if (enabled) 1f else 0f
    if (floatingNavProgress == targetProgress && floatingNavBarAnimator == null) return

    floatingNavBarAnimator?.cancel()
    val startProgress = floatingNavProgress
    var cancelled = false
    floatingNavBarAnimator = ValueAnimator.ofFloat(startProgress, targetProgress).apply {
      duration = 500L
      interpolator = FastOutSlowInInterpolator()
      addUpdateListener { animator ->
        val progress = animator.animatedValue as Float
        applyFloatingNavProgress(navView, progress)
      }
      addListener(
        onEnd = {
          if (!cancelled) {
            floatingNavBarAnimator = null
            navView.doOnLayout { updateUnderlap() }
          }
        },
        onCancel = {
          cancelled = true
          floatingNavBarAnimator = null
        }
      )
      start()
    }
  }

  fun initFloatingNavBar(navView: HomeNavigationHost) {
    when (navView) {
      is FloatingBottomNavigationView -> fixBottomNavigationViewInsets(navView)
      is FloatingNavigationRailView -> fixNavigationRailInsets(navView)
    }
    navView.elevation = 0f
    navView.bringToFront()
    (navView as? FloatingNavigationBar)?.isFloating = floatingNavEnabled
    val targetProgress = if (floatingNavEnabled) 1f else 0f
    if (navView is FloatingBottomNavigationView) {
      (navView.parent as View).addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
        if (right - left != oldRight - oldLeft) navView.updateFloatingMargins(floatingNavProgress)
      }
    }
    applyFloatingNavProgress(navView, targetProgress)
    if (navView is FloatingNavigationRailView) {
      navView.doOnLayout { applyFloatingNavProgress(navView, targetProgress) }
    }
  }

  private fun applyFloatingNavProgress(view: HomeNavigationHost, progress: Float) {
    floatingNavProgress = progress
    useFloatingItems = progress > 0.5f
    (view as? FloatingNavigationBar)?.setFloatingProgress(progress)
    blurContainer?.setFloatingNavProgress(progress)
    if (pad && view is FloatingNavigationRailView) {
      view.sidebar = useFloatingItems
      view.visibility = View.VISIBLE
      if (useFloatingItems) {
        layoutPadGlassOverlay(view)
        return
      }
    }
    val maxHorizontalMargin = resources.getDimensionPixelSize(R.dimen.floating_nav_bar_margin_horizontal)
    val density = resources.displayMetrics.density
    val lp = view.layoutParams as? ViewGroup.MarginLayoutParams

    if (view is FloatingBottomNavigationView) {
      ViewCompat.getRootWindowInsets(view)?.let {
        systemBarBottomInset = it.getInsets(WindowInsetsCompat.Type.systemBars()).bottom.coerceAtLeast(0)
      }
      val geometry = calculateFloatingNavGeometry(
        progress = progress,
        maxHorizontalMargin = maxHorizontalMargin,
        systemBarBottomInset = systemBarBottomInset,
        extraBottomSpacing = (8 * density).roundToInt()
      )
      if (lp != null) {
        view.updateFloatingMargins(progress)
        lp.bottomMargin = geometry.bottomMargin
      }
      view.updatePadding(bottom = geometry.bottomPadding)
    } else if (view is FloatingNavigationRailView && lp != null) {
      padContentStartInset = 0.dp
      val clampedProgress = progress.coerceIn(0f, 1f)
      val margin = (maxHorizontalMargin * clampedProgress).roundToInt()
      val normalWidth = (80 * resources.displayMetrics.density).roundToInt()
      val floatingWidth = resources.getDimensionPixelSize(R.dimen.floating_nav_rail_width)
      val parentHeight = (view.parent as? View)?.height ?: 0
      val insets = ViewCompat.getRootWindowInsets(view)?.getInsets(
        WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
      )
      val startInset = if (view.layoutDirection == View.LAYOUT_DIRECTION_RTL) insets?.right else insets?.left
      val attachedInset = ((startInset ?: 0) * (1f - clampedProgress)).roundToInt()
      lp.marginStart = margin + (startInset ?: 0) - attachedInset
      lp.topMargin = margin
      lp.bottomMargin = margin
      lp.width = normalWidth + ((floatingWidth - normalWidth) * clampedProgress).roundToInt() + attachedInset
      val container = blurContainer ?: binding.container
      container.setPaddingRelative(
        lp.marginStart + lp.width,
        container.paddingTop,
        container.paddingEnd,
        container.paddingBottom
      )
      if (parentHeight > 0) {
        val itemHeight = floatingNavigationRailItemHeight()
        val itemSpacing = (4 * resources.displayMetrics.density).roundToInt()
        val floatingHeight = calculateFloatingNavigationRailHeight(
          itemCount = view.destinations.size,
          itemHeight = itemHeight,
          itemSpacing = itemSpacing,
          railWidth = floatingWidth,
          maxHeight = parentHeight - maxHorizontalMargin * 2
        )
        lp.height = parentHeight + ((floatingHeight - parentHeight) * clampedProgress).roundToInt()
      }
      view.minimumWidth = 0
      insets?.let { insets ->
        applyNavigationRailPadding(view, insets, clampedProgress)
      }
      view.layoutParams = lp
    }
    view.requestLayout()

    refreshIme()
  }

  private fun fixBottomNavigationViewInsets(view: FloatingBottomNavigationView) {
    ViewCompat.setOnApplyWindowInsetsListener(view) { _, windowInsets ->
      // 这里不直接使用 windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
      // 因为它的结果可能受到 insets 传播链上层某环节的影响，出现了错误的 navigationBarsInsets
      // 使用 WindowInsetsCompat.Type.systemBars() 以适配如 HyperOS Freeform 之类的奇怪的东西
      val navigationBarsInsets =
        ViewCompat.getRootWindowInsets(view)!!.getInsets(WindowInsetsCompat.Type.systemBars())
      systemBarBottomInset = navigationBarsInsets.bottom
      applyFloatingNavProgress(view, floatingNavProgress)
      windowInsets
    }
  }

  private fun layoutPadGlassOverlay(view: FloatingNavigationRailView) {
    val lp = view.layoutParams as ViewGroup.MarginLayoutParams
    lp.marginStart = 0
    lp.topMargin = 0
    lp.bottomMargin = 0
    lp.width = ViewGroup.LayoutParams.MATCH_PARENT
    lp.height = ViewGroup.LayoutParams.MATCH_PARENT
    view.background = null
    view.elevation = 0f
    view.updatePadding(0, 0, 0, 0)
    view.layoutParams = lp
    updatePadContentReservedWidth(glassRailState?.progress ?: 0f)
  }

  private fun fixNavigationRailInsets(view: FloatingNavigationRailView) {
    ViewCompat.setOnApplyWindowInsetsListener(view) { _, windowInsets ->
      applyFloatingNavProgress(view, floatingNavProgress)
      windowInsets
    }
    view.requestApplyInsets()
  }

  private fun applyNavigationRailPadding(
    view: FloatingNavigationRailView,
    insets: androidx.core.graphics.Insets,
    progress: Float
  ) {
    val floatingProgress = progress.coerceIn(0f, 1f)
    val attachedProgress = 1f - floatingProgress
    val contentMarginTop = (8 * resources.displayMetrics.density).roundToInt()
    val floatingWidth = resources.getDimensionPixelSize(R.dimen.floating_nav_rail_width)
    val floatingContentPadding = ((floatingWidth - floatingNavigationRailItemHeight()) / 2).coerceAtLeast(0)
    view.updatePadding(
      left = if (view.layoutDirection == View.LAYOUT_DIRECTION_RTL) 0 else (insets.left * attachedProgress).roundToInt(),
      right = if (view.layoutDirection == View.LAYOUT_DIRECTION_RTL) (insets.right * attachedProgress).roundToInt() else 0,
      top = (
        (insets.top + contentMarginTop) * attachedProgress +
          floatingContentPadding * floatingProgress
        ).roundToInt(),
      bottom = (
        insets.bottom * attachedProgress +
          floatingContentPadding * floatingProgress
        ).roundToInt()
    )
  }

  private fun floatingNavigationRailItemHeight(): Int = (64 * resources.displayMetrics.density).roundToInt()
}

internal data class FloatingNavGeometry(
  val horizontalMargin: Int,
  val bottomMargin: Int,
  val bottomPadding: Int
)

internal fun calculateFloatingNavGeometry(
  progress: Float,
  maxHorizontalMargin: Int,
  systemBarBottomInset: Int,
  extraBottomSpacing: Int
): FloatingNavGeometry {
  val clampedProgress = progress.coerceIn(0f, 1f)
  val hMargin = (maxHorizontalMargin * clampedProgress).roundToInt()
  val inset = systemBarBottomInset.coerceAtLeast(0)
  val bMargin = ((maxOf(inset, maxHorizontalMargin) + extraBottomSpacing) * clampedProgress).roundToInt()
  val bPadding = inset - (inset * clampedProgress).roundToInt()
  return FloatingNavGeometry(
    horizontalMargin = hMargin,
    bottomMargin = bMargin,
    bottomPadding = bPadding
  )
}

internal fun calculateFloatingNavigationRailHeight(
  itemCount: Int,
  itemHeight: Int,
  itemSpacing: Int,
  railWidth: Int,
  maxHeight: Int
): Int {
  val count = itemCount.coerceAtLeast(0)
  val endPadding = ((railWidth - itemHeight) / 2).coerceAtLeast(0)
  val contentHeight = itemHeight * count + itemSpacing * (count - 1).coerceAtLeast(0) + endPadding * 2
  return minOf(contentHeight, maxHeight.coerceAtLeast(0))
}
