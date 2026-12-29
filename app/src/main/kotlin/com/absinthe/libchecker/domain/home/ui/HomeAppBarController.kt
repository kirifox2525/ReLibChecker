package com.absinthe.libchecker.domain.home.ui

import android.util.TypedValue
import android.view.View
import android.view.ViewTreeObserver
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import androidx.core.view.doOnLayout
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.RecyclerView
import com.absinthe.libchecker.R
import com.absinthe.libchecker.databinding.ActivityMainBinding
import com.absinthe.libchecker.domain.home.presentation.HomeDestination
import com.absinthe.libchecker.view.app.BlurCoordinatorLayout
import java.util.WeakHashMap
import top.yukonga.miuix.kmp.basic.TopAppBarState

private data class RecyclerViewScreenAnchor(
  val recyclerView: RecyclerView,
  val adapterPosition: Int,
  val screenTop: Int
)

@Stable
internal class HomePageAppBarState(val destination: HomeDestination) {
  val topAppBarState = TopAppBarState(
    initialHeightOffsetLimit = -Float.MAX_VALUE,
    initialHeightOffset = 0f,
    initialContentOffset = 0f
  )
  var isLifted by mutableStateOf(false)
  var isContentScrolled by mutableStateOf(false)
  var expandedTopBarHeight: Int = 0
  var currentTopBarHeight by mutableIntStateOf(0)
  var scrollTarget: RecyclerView? = null
  var scrollListener: RecyclerView.OnScrollListener? = null
  var backdropInvalidator: (() -> Unit)? = null
}

internal class HomeAppBarController(
  private val binding: ActivityMainBinding,
  private val backdrop: () -> BlurCoordinatorLayout?
) {
  private val blurContainer get() = backdrop()
  private val initialListTopPaddings = WeakHashMap<View, Int>()
  private val pageStates: Map<HomeDestination, HomePageAppBarState> =
    HomeDestination.entries.associateWith { HomePageAppBarState(it) }
  private var activeDestination: HomeDestination = HomeDestination.APP_LIST
  private var appbarReturnTopRunning = false
  private val rootLocation = IntArray(2)
  private val scrollTargetLocation = IntArray(2)
  private var pendingAnchorRestoreObserver: ViewTreeObserver? = null
  private var pendingAnchorRestoreListener: ViewTreeObserver.OnPreDrawListener? = null

  var blurActive by mutableStateOf(false)
    private set

  private val activePageState: HomePageAppBarState
    get() = pageState(activeDestination)

  val isLifted: Boolean
    get() = activePageState.isLifted

  val isContentScrolled: Boolean
    get() = activePageState.isContentScrolled

  fun pageState(destination: HomeDestination): HomePageAppBarState = pageStates.getValue(destination)

  fun setActiveDestination(destination: HomeDestination) {
    activeDestination = destination
    updateAppbarContentUnderlapForPage(destination)
  }

  fun bindPageBackdropInvalidator(destination: HomeDestination, invalidator: (() -> Unit)?) {
    pageState(destination).backdropInvalidator = invalidator
  }

  fun onTopBarHeightChanged(destination: HomeDestination, height: Int) {
    val state = pageState(destination)
    if (state.currentTopBarHeight != height) {
      state.currentTopBarHeight = height
    }
    if (height > 0 && (state.topAppBarState.collapsedFraction < 0.01f || state.expandedTopBarHeight == 0)) {
      if (state.expandedTopBarHeight != height) {
        state.expandedTopBarHeight = height
        applyHomeListTopPaddingsForPage(destination, height)
      }
    }
  }

  private fun createScrollListener(state: HomePageAppBarState) = object : RecyclerView.OnScrollListener() {
    override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
      if (!appbarReturnTopRunning && dy != 0) {
        state.topAppBarState.contentOffset = (state.topAppBarState.contentOffset - dy).coerceAtMost(0f)
        val limit = state.topAppBarState.heightOffsetLimit
        if (limit < 0f && limit > -Float.MAX_VALUE / 2f) {
          if (dy > 0) {
            state.topAppBarState.heightOffset = (state.topAppBarState.heightOffset - dy).coerceIn(limit, 0f)
          } else if (!recyclerView.canScrollVertically(-1) || recyclerView.computeVerticalScrollOffset() <= -limit) {
            state.topAppBarState.heightOffset = (state.topAppBarState.heightOffset - dy).coerceIn(limit, 0f)
          }
        }
      }
      if (!recyclerView.canScrollVertically(-1)) {
        state.topAppBarState.heightOffset = 0f
        state.topAppBarState.contentOffset = 0f
      }
      state.backdropInvalidator?.invoke()
      blurContainer?.notifyBackdropChanged()
      updateAppbarContentUnderlapForPage(state.destination)
    }

    override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
      if (newState != RecyclerView.SCROLL_STATE_IDLE) return
      val limit = state.topAppBarState.heightOffsetLimit
      if (limit >= 0f || limit <= -Float.MAX_VALUE / 2f) return
      val fraction = state.topAppBarState.collapsedFraction
      if (fraction > 0.01f && fraction < 0.99f) {
        state.topAppBarState.heightOffset = if (!recyclerView.canScrollVertically(-1) || fraction < 0.5f) 0f else limit
      }
    }
  }

  fun dispose() {
    pageStates.values.forEach { state ->
      state.scrollListener?.let { listener ->
        state.scrollTarget?.removeOnScrollListener(listener)
      }
      state.scrollTarget = null
      state.scrollListener = null
      state.backdropInvalidator = null
    }
    cancelPendingAnchorRestore()
  }

  fun prepareBlurTransition(): (Boolean) -> Unit {
    val scrollAnchor = captureAppbarScrollAnchor()
    return { progressiveBlurActive ->
      blurActive = progressiveBlurActive
      applyAllHomeListTopPaddings()
      restoreAppbarScrollAnchorAfterLayout(scrollAnchor, progressiveBlurActive)
    }
  }

  fun resetScrollCollapse(destination: HomeDestination = activeDestination) {
    val state = pageState(destination)
    state.topAppBarState.heightOffset = 0f
    state.topAppBarState.contentOffset = 0f
  }

  fun setAppbarReturnTopRunning(running: Boolean) {
    appbarReturnTopRunning = running
    if (running) resetScrollCollapse(activeDestination)
    updateAppbarContentUnderlapForPage(activeDestination)
  }

  fun setLiftOnScrollTargetView(targetView: View) {
    val destination = resolvePageForView(targetView) ?: activeDestination
    val state = pageState(destination)
    val recyclerView = targetView as? RecyclerView
    if (state.scrollTarget !== recyclerView) {
      state.scrollListener?.let { listener ->
        state.scrollTarget?.removeOnScrollListener(listener)
      }
      state.scrollTarget = recyclerView
      if (recyclerView != null) {
        val listener = createScrollListener(state)
        state.scrollListener = listener
        recyclerView.addOnScrollListener(listener)
      } else {
        state.scrollListener = null
      }
    }
    if (recyclerView?.canScrollVertically(-1) != true) {
      resetScrollCollapse(destination)
    } else {
      val scrollOffset = recyclerView.computeVerticalScrollOffset().toFloat()
      state.topAppBarState.contentOffset = -scrollOffset
      val limit = state.topAppBarState.heightOffsetLimit
      if (limit < 0f && limit > -Float.MAX_VALUE / 2f) {
        state.topAppBarState.heightOffset = (-scrollOffset).coerceIn(limit, 0f)
      }
    }
    targetView.doOnLayout {
      state.backdropInvalidator?.invoke()
      updateAppbarContentUnderlapForPage(destination)
    }
    updateAppbarContentUnderlapForPage(destination)
  }

  fun updateAppbarContentUnderlap(isLiftedHint: Boolean = false) {
    updateAppbarContentUnderlapForPage(activeDestination, isLiftedHint)
  }

  private fun updateAppbarContentUnderlapForPage(
    destination: HomeDestination,
    isLiftedHint: Boolean = false
  ) {
    val state = pageState(destination)
    val contentUnderlaps = !(appbarReturnTopRunning && destination == activeDestination) &&
      (isLiftedHint || isListItemUnderAppbarForPage(destination))
    if (destination == activeDestination) {
      blurContainer?.setAppbarContentUnderlap(contentUnderlaps)
    }
    if (state.isContentScrolled != contentUnderlaps) {
      state.isContentScrolled = contentUnderlaps
      state.backdropInvalidator?.invoke()
      blurContainer?.notifyBackdropChanged()
    }
    state.isLifted = !blurActive && contentUnderlaps
  }

  private fun captureAppbarScrollAnchor(): RecyclerViewScreenAnchor? {
    val recyclerView = activePageState.scrollTarget ?: return null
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
    val destination = resolvePageForView(recyclerView) ?: activeDestination
    val barHeight = pageState(destination).currentTopBarHeight
    binding.root.getLocationOnScreen(rootLocation)
    val expectedRecyclerScreenTop = expectedAppbarScrollTargetScreenTop(
      rootScreenTop = rootLocation[1],
      appbarScreenTop = rootLocation[1],
      appbarHeight = barHeight,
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
        updateAppbarContentUnderlapForPage(destination)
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

  fun isListItemUnderAppbar(): Boolean = isListItemUnderAppbarForPage(activeDestination)

  private fun isListItemUnderAppbarForPage(destination: HomeDestination): Boolean {
    val state = pageState(destination)
    val recyclerView = state.scrollTarget ?: return false
    if (recyclerView.canScrollVertically(-1)) return true
    if (!blurActive) return false
    val firstListItem = recyclerView.findTopmostChild() ?: return false
    val barHeight = state.currentTopBarHeight
    if (barHeight <= 0) return false
    binding.root.getLocationOnScreen(rootLocation)
    recyclerView.getLocationOnScreen(scrollTargetLocation)
    val appbarBottom = rootLocation[1] + barHeight
    return isListItemUnderAppbar(
      appbarBottom = appbarBottom,
      firstListItemTop = scrollTargetLocation[1] + firstListItem.top
    )
  }

  fun prepareAppbarContentInset(targetView: View) {
    val initialPaddingTop = initialListTopPaddings.getOrPut(targetView) {
      targetView.paddingTop
    }
    applyHomeListTopPadding(
      targetView = targetView,
      initialPaddingTop = initialPaddingTop,
      appbarBottom = resolveAppbarInsetForView(targetView)
    )
    if (resolvePageForView(targetView) == null) {
      targetView.doOnAttach { attached ->
        val savedInitial = initialListTopPaddings[attached] ?: return@doOnAttach
        applyHomeListTopPadding(
          targetView = attached,
          initialPaddingTop = savedInitial,
          appbarBottom = resolveAppbarInsetForView(attached)
        )
      }
    }
  }

  private fun applyAllHomeListTopPaddings() {
    initialListTopPaddings.entries.toList().forEach { (targetView, initialPaddingTop) ->
      applyHomeListTopPadding(
        targetView = targetView,
        initialPaddingTop = initialPaddingTop,
        appbarBottom = resolveAppbarInsetForView(targetView)
      )
    }
  }

  private fun applyHomeListTopPaddingsForPage(destination: HomeDestination, appbarBottom: Int) {
    initialListTopPaddings.entries.toList().forEach { (targetView, initialPaddingTop) ->
      val owner = resolvePageForView(targetView)
      if (owner == destination || (owner == null && destination == activeDestination)) {
        applyHomeListTopPadding(
          targetView = targetView,
          initialPaddingTop = initialPaddingTop,
          appbarBottom = appbarBottom
        )
      }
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

  private fun resolveAppbarInsetForView(targetView: View): Int {
    val page = resolvePageForView(targetView)
    val pageHeight = page?.let { pageState(it).expandedTopBarHeight } ?: 0
    val fallbackHeight = activePageState.expandedTopBarHeight
    val currentBottom = when {
      pageHeight > 0 -> pageHeight
      fallbackHeight > 0 -> fallbackHeight
      else -> pageStates.values.firstOrNull { it.expandedTopBarHeight > 0 }?.expandedTopBarHeight ?: 0
    }
    return resolveHomeListAppbarInset(
      appbarBottom = currentBottom,
      actionBarHeight = resolveActionBarHeight(),
      systemBarTopInset = ViewCompat.getRootWindowInsets(binding.root)
        ?.getInsets(WindowInsetsCompat.Type.systemBars())
        ?.top ?: 0
    )
  }

  private fun resolvePageForView(view: View): HomeDestination? {
    var current: View? = view
    while (current != null) {
      when (current.id) {
        R.id.home_page_app_list -> return HomeDestination.APP_LIST
        R.id.home_page_statistics -> return HomeDestination.STATISTICS
        R.id.home_page_snapshot -> return HomeDestination.SNAPSHOT
        R.id.home_page_settings -> return HomeDestination.SETTINGS
      }
      current = current.parent as? View
    }
    return null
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
