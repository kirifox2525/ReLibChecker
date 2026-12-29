package com.absinthe.libchecker.domain.home.ui

import android.os.SystemClock
import androidx.annotation.IdRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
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
import com.absinthe.libchecker.domain.snapshot.list.ui.SnapshotFragment
import com.absinthe.libchecker.domain.statistics.reference.ui.LibReferenceFragment
import com.absinthe.libchecker.ui.base.BaseListControllerFragment
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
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
  private var mainPagerState: HomeMainPagerState? = null
  private var pendingImmediatePage: Int? = null
  private var lastTap: Long? = null

  var currentItem: Int = initialPage.coerceIn(0, HomeDestination.pageCount - 1)
    private set

  val isUserInputEnabled: Boolean = true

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

  fun tap(page: HomeDestination) {
    val index = page.pageIndex
    val state = mainPagerState
    val current = state?.selectedPage ?: currentItem
    if (state?.isNavigating == true || current != index) {
      lastTap = null
      currentItem = index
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
  }

  @Composable
  private fun HomePagerContent(initialPage: Int) {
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
    HorizontalPager(
      state = pagerState,
      modifier = Modifier
        .fillMaxSize()
        .testTag("home_pager")
        .pagerGestureOverride(
          pagerState = pagerState,
          flingBehavior = flingBehavior,
          mode = PagerInterceptionMode.CrossAxis.ordinal,
          enabled = true
        ),
      userScrollEnabled = false,
      pageNestedScrollConnection = PagerGestureNestedScrollConnection,
      verticalAlignment = Alignment.Top,
      flingBehavior = flingBehavior,
      beyondViewportPageCount = HomeDestination.pageCount - 1
    ) { page ->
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
      Box(modifier = Modifier.fillMaxSize()) {
        if (mounted) {
          HomePageFragmentHost(page = page)
        }
      }
    }
  }

  @Composable
  private fun HomePageFragmentHost(page: Int) {
    val containerId = containerIdFor(page)
    val tag = fragmentTagFor(page)
    AndroidView(
      modifier = Modifier.fillMaxSize(),
      factory = { context ->
        FragmentContainerView(context).apply {
          id = containerId
          doOnAttach {
            attachPageFragment(page, containerId, tag)
          }
        }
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
