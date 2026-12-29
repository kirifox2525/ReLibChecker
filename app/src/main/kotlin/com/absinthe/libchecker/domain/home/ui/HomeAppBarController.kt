package com.absinthe.libchecker.domain.home.ui

import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.RecyclerView
import com.absinthe.libchecker.databinding.ActivityMainBinding
import com.absinthe.libchecker.view.app.BlurCoordinatorLayout
import java.util.WeakHashMap
import top.yukonga.miuix.kmp.basic.TopAppBarState

private data class RecyclerViewScreenAnchor(
  val recyclerView: RecyclerView,
  val adapterPosition: Int,
  val screenTop: Int
)

internal class HomeAppBarController(
  private val binding: ActivityMainBinding,
  private val backdrop: () -> BlurCoordinatorLayout?
) {
  private val blurContainer get() = backdrop()
  private val initialListTopPaddings = WeakHashMap<View, Int>()
  private var appbarScrollTarget: RecyclerView? = null
  private var appbarReturnTopRunning = false
  private val appbarLocation = IntArray(2)
  private val appbarScrollTargetLocation = IntArray(2)
  private var pendingAnchorRestoreObserver: ViewTreeObserver? = null
  private var pendingAnchorRestoreListener: ViewTreeObserver.OnPreDrawListener? = null
  private var expandedAppbarBottom = 0

  val topAppBarState = TopAppBarState(
    initialHeightOffsetLimit = -Float.MAX_VALUE,
    initialHeightOffset = 0f,
    initialContentOffset = 0f
  )
  var isLifted by mutableStateOf(false)
    private set
  var isContentScrolled by mutableStateOf(false)
    private set
  var blurActive by mutableStateOf(false)
    private set

  private val appbarScrollListener = object : RecyclerView.OnScrollListener() {
    override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
      if (!appbarReturnTopRunning && dy != 0) {
        topAppBarState.contentOffset = (topAppBarState.contentOffset - dy).coerceAtMost(0f)
        val limit = topAppBarState.heightOffsetLimit
        if (limit < 0f && limit > -Float.MAX_VALUE / 2f) {
          if (dy > 0) {
            topAppBarState.heightOffset = (topAppBarState.heightOffset - dy).coerceIn(limit, 0f)
          } else if (!recyclerView.canScrollVertically(-1) || recyclerView.computeVerticalScrollOffset() <= -limit) {
            topAppBarState.heightOffset = (topAppBarState.heightOffset - dy).coerceIn(limit, 0f)
          }
        }
      }
      if (!recyclerView.canScrollVertically(-1)) {
        topAppBarState.heightOffset = 0f
        topAppBarState.contentOffset = 0f
      }
      blurContainer?.notifyBackdropChanged()
      updateAppbarContentUnderlap()
    }

    override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
      if (newState != RecyclerView.SCROLL_STATE_IDLE) return
      val limit = topAppBarState.heightOffsetLimit
      if (limit >= 0f || limit <= -Float.MAX_VALUE / 2f) return
      val fraction = topAppBarState.collapsedFraction
      if (fraction > 0.01f && fraction < 0.99f) {
        topAppBarState.heightOffset = if (!recyclerView.canScrollVertically(-1) || fraction < 0.5f) 0f else limit
      }
    }
  }

  init {
    binding.appbar.addOnLayoutChangeListener { appbar, _, _, _, _, _, _, _, _ ->
      if (topAppBarState.collapsedFraction < 0.01f || expandedAppbarBottom == 0) {
        expandedAppbarBottom = appbar.bottom
      }
      syncViewPagerTopMargin(appbar.bottom)
      applyHomeListTopPaddings(if (expandedAppbarBottom > 0) expandedAppbarBottom else appbar.bottom)
    }
  }

  fun dispose() {
    appbarScrollTarget?.removeOnScrollListener(appbarScrollListener)
    appbarScrollTarget = null
    cancelPendingAnchorRestore()
  }

  fun prepareBlurTransition(): (Boolean) -> Unit {
    val scrollAnchor = captureAppbarScrollAnchor()
    val appbarInset = resolveCurrentAppbarInset()
    return { progressiveBlurActive ->
      blurActive = progressiveBlurActive
      syncViewPagerTopMargin(binding.appbar.bottom)
      applyHomeListTopPaddings(appbarInset)
      restoreAppbarScrollAnchorAfterLayout(scrollAnchor, progressiveBlurActive)
    }
  }

  fun resetScrollCollapse() {
    topAppBarState.heightOffset = 0f
    topAppBarState.contentOffset = 0f
  }

  fun setAppbarReturnTopRunning(running: Boolean) {
    appbarReturnTopRunning = running
    if (running) resetScrollCollapse()
    updateAppbarContentUnderlap()
  }

  fun setLiftOnScrollTargetView(targetView: View) {
    val recyclerView = targetView as? RecyclerView
    if (appbarScrollTarget !== recyclerView) {
      appbarScrollTarget?.removeOnScrollListener(appbarScrollListener)
      appbarScrollTarget = recyclerView
      recyclerView?.addOnScrollListener(appbarScrollListener)
    }
    if (recyclerView?.canScrollVertically(-1) != true) {
      resetScrollCollapse()
    } else {
      val scrollOffset = recyclerView.computeVerticalScrollOffset().toFloat()
      topAppBarState.contentOffset = -scrollOffset
      val limit = topAppBarState.heightOffsetLimit
      if (limit < 0f && limit > -Float.MAX_VALUE / 2f) {
        topAppBarState.heightOffset = (-scrollOffset).coerceIn(limit, 0f)
      }
    }
    targetView.doOnLayout { updateAppbarContentUnderlap() }
    updateAppbarContentUnderlap()
  }

  fun updateAppbarContentUnderlap(isLiftedHint: Boolean = false) {
    val contentUnderlaps = !appbarReturnTopRunning && (isLiftedHint || isListItemUnderAppbar())
    blurContainer?.setAppbarContentUnderlap(contentUnderlaps)
    if (isContentScrolled != contentUnderlaps) {
      isContentScrolled = contentUnderlaps
      blurContainer?.notifyBackdropChanged()
    }
    isLifted = !blurActive && contentUnderlaps
  }

  private fun syncViewPagerTopMargin(appbarBottom: Int) {
    val lp = binding.viewpager.layoutParams as? ViewGroup.MarginLayoutParams ?: return
    val targetMargin = if (blurActive) 0 else appbarBottom.coerceAtLeast(0)
    if (lp.topMargin != targetMargin) {
      lp.topMargin = targetMargin
      binding.viewpager.layoutParams = lp
    }
  }

  private fun captureAppbarScrollAnchor(): RecyclerViewScreenAnchor? {
    val recyclerView = appbarScrollTarget ?: return null
    val anchorView = recyclerView.findTopmostChild() ?: return null
    val adapterPosition = recyclerView.getChildAdapterPosition(anchorView)
    if (adapterPosition == RecyclerView.NO_POSITION) return null
    val recyclerLocation = IntArray(2)
    recyclerView.getLocationOnScreen(recyclerLocation)
    val anchorScreenTop = recyclerLocation[1] + anchorView.top
    return RecyclerViewScreenAnchor(
      recyclerView = recyclerView,
      adapterPosition = adapterPosition,
      screenTop = anchorScreenTop
    )
  }

  private fun restoreAppbarScrollAnchorAfterLayout(
    anchor: RecyclerViewScreenAnchor?,
    progressiveBlurActive: Boolean
  ) {
    cancelPendingAnchorRestore()
    if (anchor == null) return
    val recyclerView = anchor.recyclerView
    val observer = recyclerView.viewTreeObserver
    val rootLocation = IntArray(2)
    binding.root.getLocationOnScreen(rootLocation)
    binding.appbar.getLocationOnScreen(appbarLocation)
    val expectedRecyclerScreenTop = expectedAppbarScrollTargetScreenTop(
      rootScreenTop = rootLocation[1],
      appbarScreenTop = appbarLocation[1],
      appbarHeight = binding.appbar.height,
      progressiveBlurActive = progressiveBlurActive
    )
    var remainingSettleAttempts = MAX_APPBAR_LAYOUT_SETTLE_PREDRAWS
    val listener = object : ViewTreeObserver.OnPreDrawListener {
      override fun onPreDraw(): Boolean {
        val recyclerLocation = IntArray(2)
        recyclerView.getLocationOnScreen(recyclerLocation)
        if (
          recyclerLocation[1] != expectedRecyclerScreenTop &&
          remainingSettleAttempts > 0
        ) {
          remainingSettleAttempts--
          binding.viewpager.requestLayout()
          recyclerView.postInvalidateOnAnimation()
          return false
        }
        cancelPendingAnchorRestore()
        val anchorView = recyclerView.layoutManager
          ?.findViewByPosition(anchor.adapterPosition)
          ?: return true
        val currentScreenTop = recyclerLocation[1] + anchorView.top
        val correction = recyclerAnchorScrollCorrection(
          previousScreenTop = anchor.screenTop,
          currentScreenTop = currentScreenTop
        )
        if (correction != 0) {
          recyclerView.scrollBy(0, correction)
        }
        updateAppbarContentUnderlap()
        return true
      }
    }
    pendingAnchorRestoreObserver = observer
    pendingAnchorRestoreListener = listener
    observer.addOnPreDrawListener(listener)
  }

  private fun cancelPendingAnchorRestore() {
    val observer = pendingAnchorRestoreObserver
    val listener = pendingAnchorRestoreListener
    if (observer?.isAlive == true && listener != null) {
      observer.removeOnPreDrawListener(listener)
    }
    pendingAnchorRestoreObserver = null
    pendingAnchorRestoreListener = null
  }

  fun isListItemUnderAppbar(): Boolean {
    val recyclerView = appbarScrollTarget ?: return false
    if (recyclerView.canScrollVertically(-1)) return true
    if (!blurActive) return false
    val firstListItem = recyclerView.findTopmostChild() ?: return false
    binding.appbar.getLocationOnScreen(appbarLocation)
    recyclerView.getLocationOnScreen(appbarScrollTargetLocation)
    val appbarBottom = appbarLocation[1] + binding.appbar.height
    return isListItemUnderAppbar(
      appbarBottom = appbarBottom,
      firstListItemTop = appbarScrollTargetLocation[1] + firstListItem.top
    )
  }

  fun prepareAppbarContentInset(targetView: View) {
    val initialPaddingTop = initialListTopPaddings.getOrPut(targetView) {
      targetView.paddingTop
    }
    applyHomeListTopPadding(
      targetView = targetView,
      initialPaddingTop = initialPaddingTop,
      appbarBottom = resolveCurrentAppbarInset()
    )
  }

  private fun applyHomeListTopPaddings(appbarBottom: Int) {
    initialListTopPaddings.entries.toList().forEach { (targetView, initialPaddingTop) ->
      applyHomeListTopPadding(
        targetView = targetView,
        initialPaddingTop = initialPaddingTop,
        appbarBottom = appbarBottom
      )
    }
  }

  private fun applyHomeListTopPadding(
    targetView: View,
    initialPaddingTop: Int,
    appbarBottom: Int
  ) {
    val progressiveBlurActive = blurActive
    val targetPaddingTop = calculateHomeListTopPadding(
      initialPaddingTop = initialPaddingTop,
      appbarBottom = appbarBottom,
      progressiveBlurActive = progressiveBlurActive
    )
    val oldPaddingTop = targetView.paddingTop
    if (oldPaddingTop == targetPaddingTop) return
    val wasAtTop = targetView is RecyclerView && !targetView.canScrollVertically(-1)
    targetView.updatePadding(top = targetPaddingTop)
    if (wasAtTop && targetPaddingTop > oldPaddingTop) {
      targetView.scrollBy(0, oldPaddingTop - targetPaddingTop)
    }
  }

  private fun resolveActionBarHeight(): Int {
    val typedValue = TypedValue()
    if (!binding.root.context.theme.resolveAttribute(androidx.appcompat.R.attr.actionBarSize, typedValue, true)) {
      return 0
    }
    return TypedValue.complexToDimensionPixelSize(typedValue.data, binding.root.resources.displayMetrics)
  }

  private fun resolveCurrentAppbarInset(): Int {
    val currentBottom = if (expandedAppbarBottom > 0) expandedAppbarBottom else binding.appbar.bottom
    return resolveHomeListAppbarInset(
      appbarBottom = currentBottom,
      actionBarHeight = resolveActionBarHeight(),
      systemBarTopInset = ViewCompat.getRootWindowInsets(binding.root)
        ?.getInsets(WindowInsetsCompat.Type.systemBars())
        ?.top ?: 0
    )
  }
}

internal fun calculateHomeListTopPadding(
  initialPaddingTop: Int,
  appbarBottom: Int,
  progressiveBlurActive: Boolean
): Int {
  return initialPaddingTop + if (progressiveBlurActive) appbarBottom.coerceAtLeast(0) else 0
}

internal fun resolveHomeListAppbarInset(
  appbarBottom: Int,
  actionBarHeight: Int,
  systemBarTopInset: Int
): Int {
  return if (appbarBottom > 0) {
    appbarBottom
  } else {
    actionBarHeight.coerceAtLeast(0) + systemBarTopInset.coerceAtLeast(0)
  }
}

internal fun isListItemUnderAppbar(appbarBottom: Int, firstListItemTop: Int?): Boolean {
  return appbarBottom > 0 && firstListItemTop != null && firstListItemTop < appbarBottom
}

internal fun recyclerAnchorScrollCorrection(
  previousScreenTop: Int,
  currentScreenTop: Int
): Int = currentScreenTop - previousScreenTop

internal fun expectedAppbarScrollTargetScreenTop(
  rootScreenTop: Int,
  appbarScreenTop: Int,
  appbarHeight: Int,
  progressiveBlurActive: Boolean
): Int {
  return if (progressiveBlurActive) {
    rootScreenTop
  } else {
    appbarScreenTop + appbarHeight.coerceAtLeast(0)
  }
}

private const val MAX_APPBAR_LAYOUT_SETTLE_PREDRAWS = 4

private fun RecyclerView.findTopmostChild(): View? {
  var topmostChild: View? = null
  for (index in 0 until childCount) {
    val child = getChildAt(index)
    if (topmostChild == null || child.top < topmostChild.top) {
      topmostChild = child
    }
  }
  return topmostChild
}
