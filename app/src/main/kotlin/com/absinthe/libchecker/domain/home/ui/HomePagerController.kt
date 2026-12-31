package com.absinthe.libchecker.domain.home.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.RenderNode
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.IdRes
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.view.ViewCompat
import androidx.core.view.doOnAttach
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.commitNow
import androidx.lifecycle.Lifecycle
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.list.ui.AppListFragment
import com.absinthe.libchecker.domain.home.presentation.HomeDestination
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.domain.settings.ui.SettingsContainerFragment
import com.absinthe.libchecker.domain.snapshot.comparison.ui.ComparisonFragment
import com.absinthe.libchecker.domain.snapshot.list.ui.SnapshotFragment
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackFragment
import com.absinthe.libchecker.domain.statistics.reference.ui.LibReferenceFragment
import com.absinthe.libchecker.ui.base.BaseListControllerFragment
import com.absinthe.libchecker.ui.navigation.LibCheckerNavigation
import com.absinthe.libchecker.ui.navigation.LibCheckerRoute
import com.absinthe.libchecker.ui.navigation.NavigationFragment
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.core.NavController
import top.yukonga.miuix.kmp.nav.core.rememberNavController
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerInterceptionMode
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride
import top.yukonga.miuix.kmp.utils.springAnimateToPage

@Stable
internal class HomeMainPagerState(
  val pagerState: PagerState,
  private val coroutineScope: CoroutineScope
) {
  var selectedPage by mutableIntStateOf(pagerState.currentPage)
    private set

  var isNavigating by mutableStateOf(false)
    private set

  private var navJob: Job? = null

  fun animateToPage(targetIndex: Int) {
    if (targetIndex !in 0 until pagerState.pageCount) return
    if (targetIndex == selectedPage && !isNavigating) return

    navJob?.cancel()
    selectedPage = targetIndex
    isNavigating = true

    navJob = coroutineScope.launch {
      val myJob = coroutineContext.job
      try {
        pagerState.springAnimateToPage(targetIndex)
      } finally {
        if (navJob == myJob) {
          isNavigating = false
          if (pagerState.currentPage != targetIndex) {
            selectedPage = pagerState.currentPage
          }
        }
      }
    }
  }

  fun jumpToPage(targetIndex: Int) {
    if (targetIndex !in 0 until pagerState.pageCount) return
    navJob?.cancel()
    isNavigating = false
    selectedPage = targetIndex
    pagerState.requestScrollToPage(targetIndex)
  }

  fun syncPage() {
    if (!isNavigating && selectedPage != pagerState.currentPage) {
      selectedPage = pagerState.currentPage
    }
  }

  fun cancel() {
    navJob?.cancel()
    navJob = null
    isNavigating = false
  }
}

internal class HomePagerController(
  private val host: MainActivity,
  private val pager: ComposeView,
  appearanceSettings: AppearanceSettingsRepository,
  private val appearance: HomeAppearanceController,
  initialPage: Int,
  private val selected: (HomeDestination) -> Unit,
  private val preview: (HomeDestination) -> Unit
) {
  private var snapshotPage by mutableStateOf<SnapshotFragment?>(null)
  private var mainPagerState: HomeMainPagerState? = null
  private var pendingImmediatePage: Int? = null
  private var lastTap: Long? = null

  var currentItem: Int = initialPage.coerceIn(0, HomeDestination.pageCount - 1)
    private set

  val isIdle: Boolean
    get() = mainPagerState?.let { !it.isNavigating && !it.pagerState.isScrollInProgress } ?: true

  init {
    ViewCompat.setOnApplyWindowInsetsListener(pager) { _, insets -> insets }
    pager.setLibCheckerContent(appearanceSettings) {
      HomePagerContent(initialPage = currentItem)
    }
  }

  fun syncSelection() {
    lastTap = null
    val index = mainPagerState?.pagerState?.currentPage ?: currentItem
    currentItem = index
    selected(HomeDestination.requirePageIndex(index))
  }

  fun selectImmediately(page: HomeDestination) {
    lastTap = null
    val index = page.pageIndex
    currentItem = index
    val state = mainPagerState
    if (state != null) {
      state.jumpToPage(index)
      syncFragmentLifecycles(index)
    } else {
      pendingImmediatePage = index
    }
    selected(page)
    appearance.appBar.updateAppbarContentUnderlap()
  }

  fun tap(page: HomeDestination, animate: Boolean = true) {
    val index = page.pageIndex
    val state = mainPagerState
    val current = state?.selectedPage ?: currentItem
    if (state?.isNavigating == true || current != index) {
      lastTap = null
      currentItem = index
      if (!animate) {
        selectImmediately(page)
        return
      }
      preview(page)
      if (state != null) {
        state.animateToPage(index)
      } else {
        pendingImmediatePage = index
      }
      return
    }
    val now = SystemClock.uptimeMillis()
    val previous = lastTap
    if (previous != null && now - previous <= 200L) {
      lastTap = null
      host.supportFragmentManager.fragments.filterIsInstance<BaseListControllerFragment<*>>()
        .singleOrNull { it.isResumed }?.returnToTop()
    } else {
      lastTap = now
    }
  }

  fun dispose() {
    mainPagerState?.cancel()
    mainPagerState = null
    snapshotPage = null
  }

  @Composable
  private fun HomePagerContent(initialPage: Int) {
    val surfaceColor = MiuixTheme.colorScheme.surface.toArgb()
    SideEffect {
      host.binding.root.setBackgroundColor(surfaceColor)
    }
    val density = LocalDensity.current
    val pagerState = rememberPagerState(
      initialPage = initialPage,
      pageCount = { HomeDestination.pageCount }
    )
    val scope = rememberCoroutineScope()
    val state = remember(pagerState, scope) { HomeMainPagerState(pagerState, scope) }
    mainPagerState = state

    LaunchedEffect(state) {
      pendingImmediatePage?.let { target ->
        pendingImmediatePage = null
        state.jumpToPage(target)
        syncFragmentLifecycles(target)
      }
    }

    LaunchedEffect(state) {
      snapshotFlow { pagerState.currentPage }.collect { page ->
        state.syncPage()
        currentItem = page
        if (!state.isNavigating) {
          selected(HomeDestination.requirePageIndex(page))
        }
      }
    }

    LaunchedEffect(state) {
      snapshotFlow { pagerState.settledPage }.collect { settled ->
        currentItem = settled
        syncFragmentLifecycles(settled)
        selected(HomeDestination.requirePageIndex(settled))
        appearance.appBar.updateAppbarContentUnderlap()
        appearance.invalidateBackdrop()
      }
    }

    LaunchedEffect(state) {
      snapshotFlow { state.isNavigating }.collect { navigating ->
        if (!navigating) {
          val settled = pagerState.settledPage
          currentItem = settled
          syncFragmentLifecycles(settled)
          selected(HomeDestination.requirePageIndex(settled))
          appearance.appBar.updateAppbarContentUnderlap()
          appearance.invalidateBackdrop()
        }
      }
    }

    LaunchedEffect(pagerState) {
      snapshotFlow { pagerState.currentPage + pagerState.currentPageOffsetFraction }.collect {
        appearance.invalidateBackdrop()
      }
    }

    val flingBehavior = PagerDefaults.flingBehavior(
      state = pagerState,
      snapAnimationSpec = PagerNavigationSpringSpec
    )
    val pagerSwipeEnabled = !host.showsTopBarBack
    HorizontalPager(
      state = pagerState,
      modifier = Modifier
        .fillMaxSize()
        // Paint the rail gutter inside the blur capture, above the platform window background.
        .background(MiuixTheme.colorScheme.surface)
        .testTag("home_pager")
        .pagerGestureOverride(
          pagerState = pagerState,
          flingBehavior = flingBehavior,
          mode = PagerInterceptionMode.CrossAxis.ordinal,
          enabled = pagerSwipeEnabled
        ),
      userScrollEnabled = false,
      pageNestedScrollConnection = PagerGestureNestedScrollConnection,
      verticalAlignment = Alignment.Top,
      flingBehavior = flingBehavior,
      beyondViewportPageCount = HomeDestination.pageCount - 1
    ) { page ->
      val destination = HomeDestination.requirePageIndex(page)
      val pageAppBarState = appearance.appBar.pageState(destination)
      val padStartInset = appearance.navigation.padContentStartInset
      val backdropHost = remember(page) {
        HomePageBackdropHost(host, destination == HomeDestination.SNAPSHOT).apply {
          // AndroidView checks its direct child's flag before forwarding nested scroll to Compose.
          isNestedScrollingEnabled = followsPullHeader
        }
      }
      SideEffect {
        backdropHost.surfaceArgb = surfaceColor
      }
      DisposableEffect(destination, backdropHost) {
        appearance.appBar.bindPageBackdropInvalidator(destination) {
          backdropHost.notifyBackdropChanged()
        }
        onDispose {
          appearance.appBar.bindPageBackdropInvalidator(destination, null)
        }
      }
      var mounted by rememberSaveable(page) { mutableStateOf(page == pagerState.currentPage) }
      LaunchedEffect(pagerState, state, page) {
        if (mounted) return@LaunchedEffect
        snapshotFlow {
          abs(page - pagerState.currentPage - pagerState.currentPageOffsetFraction) < 1f ||
            pagerState.targetPage == page ||
            state.selectedPage == page
        }.collect { visible ->
          if (visible) mounted = true
        }
      }
      val nonBlurTopPadding = if (appearance.appBar.blurActive || destination == HomeDestination.SETTINGS) {
        0.dp
      } else {
        with(density) { pageAppBarState.currentTopBarHeight.toDp() }
      }
      // Capture the translated list. The Android View's RenderNode excludes Compose overscroll.
      val snapshotBackdrop = if (destination == HomeDestination.SNAPSHOT && appearance.appBar.blurActive &&
        backdropHost.backdrop != null
      ) {
        rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
      } else {
        null
      }
      val hostStartPadding = if (destination == HomeDestination.SETTINGS) 0.dp else padStartInset
      PageNavigation(destination, page == pagerState.currentPage) {
        if (mounted) {
          val pageModifier = Modifier.fillMaxSize().padding(start = hostStartPadding, top = nonBlurTopPadding)
          if (destination == HomeDestination.SNAPSHOT) {
            val top = with(density) { pageAppBarState.currentTopBarHeight.toDp() }
            BoxWithConstraints(
              modifier = pageModifier.then(if (snapshotBackdrop != null) Modifier.layerBackdrop(snapshotBackdrop) else Modifier)
            ) {
              val viewportHeight = maxHeight
              PullToRefresh(
                isRefreshing = snapshotPage?.pullRefreshing == true,
                onRefresh = { snapshotPage?.refreshFromPull() },
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = top - nonBlurTopPadding)
              ) {
                // Miuix offsets the header into the list's top inset. Keep the opaque View
                // behind it and move the full viewport without resizing RecyclerView each frame.
                HomePageFragmentHost(
                  page,
                  backdropHost,
                  Modifier
                    .zIndex(-1f)
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .height(viewportHeight)
                    .fillMaxSize()
                )
              }
            }
          } else {
            HomePageFragmentHost(page, backdropHost, pageModifier)
          }
        }
        if (destination != HomeDestination.SETTINGS) {
          host.RenderPageTopBar(
            destination = destination,
            pageAppBarState = pageAppBarState,
            backdrop = snapshotBackdrop ?: backdropHost.backdrop,
            isActivePage = page == pagerState.currentPage,
            modifier = Modifier
              .align(Alignment.TopCenter)
              .padding(start = padStartInset)
              .onSizeChanged { size ->
                appearance.appBar.onTopBarHeightChanged(destination, size.height)
              }
          )
        }
      }
    }
  }

  private var snapshotNav: NavController? = null

  fun openSnapshotTool(route: LibCheckerRoute) {
    val nav = snapshotNav ?: return
    if (nav.backStack.lastOrNull() == LibCheckerRoute.Snapshots && !host.supportFragmentManager.isStateSaved) {
      nav.push(route)
    }
  }

  @Composable
  private fun PageNavigation(destination: HomeDestination, active: Boolean, root: @Composable BoxScope.() -> Unit) {
    if (destination != HomeDestination.SNAPSHOT) {
      Box(Modifier.fillMaxSize(), content = root)
      return
    }
    val nav = rememberNavController<LibCheckerRoute>(LibCheckerRoute.Snapshots)
    DisposableEffect(nav) {
      snapshotNav = nav
      onDispose { snapshotNav = null }
    }
    val current = nav.backStack.lastOrNull()
    LaunchedEffect(active, current) {
      if (!active) {
        nav.popUntil { it == LibCheckerRoute.Snapshots }
        host.setSnapshotToolVisible(false)
      } else if (current != LibCheckerRoute.Snapshots) {
        host.setSnapshotToolVisible(true)
      }
    }
    LibCheckerNavigation(nav) {
      entry<LibCheckerRoute.Snapshots> {
        val settled = !LocalNavTransitionScope.current.isRunning && nav.backStack.lastOrNull() == LibCheckerRoute.Snapshots
        LaunchedEffect(active, settled) {
          if (active && settled) host.setSnapshotToolVisible(false)
        }
        Box(Modifier.fillMaxSize(), content = root)
      }
      entry<LibCheckerRoute.Track> { NavigationFragment<TrackFragment>() }
      entry<LibCheckerRoute.Comparison> { NavigationFragment<ComparisonFragment>() }
    }
  }

  @Composable
  private fun HomePageFragmentHost(
    page: Int,
    backdropHost: HomePageBackdropHost,
    modifier: Modifier = Modifier
  ) {
    val containerId = containerIdFor(page)
    val tag = fragmentTagFor(page)
    AndroidView(
      modifier = modifier,
      factory = { context ->
        (backdropHost.parent as? ViewGroup)?.removeView(backdropHost)
        if (backdropHost.childCount == 0) {
          val container = FragmentContainerView(context).apply {
            id = containerId
            doOnAttach {
              attachPageFragment(page, containerId, tag)
            }
          }
          backdropHost.addView(
            container,
            FrameLayout.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT
            )
          )
        }
        backdropHost
      }
    )
  }

  private fun attachPageFragment(
    page: Int,
    @IdRes containerId: Int,
    tag: String
  ) {
    val fm = host.supportFragmentManager
    if (host.isDestroyed || fm.isStateSaved) return
    val activePage = mainPagerState?.pagerState?.settledPage ?: currentItem
    val targetState = if (page == activePage) Lifecycle.State.RESUMED else Lifecycle.State.STARTED
    val existing = fm.findFragmentByTag(tag)
    fm.commitNow(allowStateLoss = true) {
      setReorderingAllowed(true)
      if (existing == null) {
        val fragment = createFragment(page)
        add(containerId, fragment, tag)
        setMaxLifecycle(fragment, targetState)
      } else {
        if (existing.isDetached) {
          attach(existing)
        }
        setMaxLifecycle(existing, targetState)
      }
    }
    if (page == HomeDestination.SNAPSHOT.pageIndex) {
      snapshotPage = fm.findFragmentByTag(tag) as? SnapshotFragment
    }
    syncFragmentLifecycles(activePage)
  }

  private fun syncFragmentLifecycles(activePage: Int) {
    val fm = host.supportFragmentManager
    if (host.isDestroyed || fm.isStateSaved) return
    val homeFragments = HomeDestination.entries.mapNotNull { destination ->
      fm.findFragmentByTag(fragmentTagFor(destination.pageIndex))?.let { destination.pageIndex to it }
    }
    if (homeFragments.isEmpty()) return
    fm.commitNow(allowStateLoss = true) {
      setReorderingAllowed(true)
      homeFragments.forEach { (index, fragment) ->
        if (!fragment.isDetached) {
          setMaxLifecycle(
            fragment,
            if (index == activePage) Lifecycle.State.RESUMED else Lifecycle.State.STARTED
          )
        }
      }
    }
  }

  private fun createFragment(position: Int): Fragment = when (HomeDestination.requirePageIndex(position)) {
    HomeDestination.APP_LIST -> AppListFragment()
    HomeDestination.STATISTICS -> LibReferenceFragment()
    HomeDestination.SNAPSHOT -> SnapshotFragment()
    HomeDestination.SETTINGS -> SettingsContainerFragment()
  }

  @IdRes
  private fun containerIdFor(position: Int): Int = when (HomeDestination.requirePageIndex(position)) {
    HomeDestination.APP_LIST -> R.id.home_page_app_list
    HomeDestination.STATISTICS -> R.id.home_page_statistics
    HomeDestination.SNAPSHOT -> R.id.home_page_snapshot
    HomeDestination.SETTINGS -> R.id.home_page_settings
  }

  companion object {
    private const val TAG_PREFIX = "home_page_"

    private fun fragmentTagFor(position: Int): String = "$TAG_PREFIX$position"

    fun detachRestoredHomeFragments(fragmentManager: FragmentManager) {
      if (fragmentManager.isStateSaved) return
      val restored = HomeDestination.entries.mapNotNull { destination ->
        fragmentManager.findFragmentByTag(fragmentTagFor(destination.pageIndex))
          ?.takeUnless { it.isDetached }
      }
      if (restored.isEmpty()) return
      fragmentManager.commitNow(allowStateLoss = true) {
        restored.forEach(::detach)
      }
    }
  }
}

private class HomePageBackdropHost(context: Context, val followsPullHeader: Boolean) : FrameLayout(context) {
  private var gestureOriginY = 0f

  override fun dispatchTouchEvent(event: MotionEvent): Boolean {
    if (!followsPullHeader) return super.dispatchTouchEvent(event)
    // The header moves this AndroidView between events. Keep RecyclerView's drag
    // deltas in the initial frame so header motion cannot feed back as reverse scroll.
    val originY = event.rawY - event.y
    if (event.actionMasked == MotionEvent.ACTION_DOWN) gestureOriginY = originY
    val shift = originY - gestureOriginY
    if (shift == 0f) return super.dispatchTouchEvent(event)
    event.offsetLocation(0f, shift)
    return try {
      super.dispatchTouchEvent(event)
    } finally {
      event.offsetLocation(0f, -shift)
    }
  }

  private var contentNode: RenderNode? = null
  private var backdropEpoch by mutableIntStateOf(0)
  private var invalidationPending = false
  var surfaceArgb: Int = android.graphics.Color.TRANSPARENT

  val backdrop: Backdrop? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    createBackdrop()
  } else {
    null
  }

  fun notifyBackdropChanged() {
    invalidate()
    if (!invalidationPending) {
      invalidationPending = true
      backdropEpoch++
      postOnAnimation {
        invalidationPending = false
      }
    }
  }

  override fun dispatchDraw(canvas: Canvas) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !canvas.isHardwareAccelerated || width <= 0 || height <= 0) {
      super.dispatchDraw(canvas)
      return
    }
    val wasEmpty = contentNode?.hasDisplayList() != true
    val node = contentNode ?: RenderNode("LC.HomePageBackdrop").also { contentNode = it }
    if (node.width != width || node.height != height) {
      node.setPosition(0, 0, width, height)
    }
    val recordCanvas = node.beginRecording(width, height)
    if (surfaceArgb != android.graphics.Color.TRANSPARENT) {
      recordCanvas.drawColor(surfaceArgb or 0xFF000000.toInt())
    }
    super.dispatchDraw(recordCanvas)
    node.endRecording()
    canvas.drawRenderNode(node)
    if (wasEmpty) {
      post { notifyBackdropChanged() }
    }
  }

  @RequiresApi(Build.VERSION_CODES.TIRAMISU)
  private fun createBackdrop(): Backdrop = object : Backdrop {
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
        if (surfaceArgb != android.graphics.Color.TRANSPARENT) {
          drawRect(Color(surfaceArgb or 0xFF000000.toInt()))
        }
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
}
