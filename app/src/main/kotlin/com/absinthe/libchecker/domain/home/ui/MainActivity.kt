package com.absinthe.libchecker.domain.home.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.PointF
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.view.ViewGroupCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.databinding.ActivityMainBinding
import com.absinthe.libchecker.domain.app.detail.navigation.EXTRA_PACKAGE_NAME
import com.absinthe.libchecker.domain.app.detail.ui.AppDetailActivity
import com.absinthe.libchecker.domain.app.list.presentation.AppListViewModel
import com.absinthe.libchecker.domain.app.sync.AppListSyncCoordinator
import com.absinthe.libchecker.domain.home.presentation.HomeDestination
import com.absinthe.libchecker.domain.home.presentation.HomeNavigationState
import com.absinthe.libchecker.domain.home.presentation.HomeViewModel
import com.absinthe.libchecker.domain.home.presentation.RecentVisitsViewModel
import com.absinthe.libchecker.domain.snapshot.backup.ui.SnapshotBackupBottomSheetDialogFragment
import com.absinthe.libchecker.domain.statistics.reference.repository.LibReferenceSettingsRepository
import com.absinthe.libchecker.ui.base.BaseActivity
import com.absinthe.libchecker.ui.base.IAppBarContainer
import com.absinthe.libchecker.ui.base.ListInsetsHost
import com.absinthe.libchecker.ui.base.RootOverlayHost
import com.absinthe.libchecker.ui.base.RootOverlayHostView
import com.absinthe.libchecker.ui.home.AppListHost
import com.absinthe.libchecker.ui.home.HomeTopBar
import com.absinthe.libchecker.ui.home.HomeTopBarHost
import com.absinthe.libchecker.ui.home.HomeTopBarPageConfig
import com.absinthe.libchecker.ui.home.INavViewContainer
import com.absinthe.libchecker.ui.home.RecentVisitItem
import com.absinthe.libchecker.ui.home.StatisticsHost
import com.absinthe.libchecker.ui.navigation.LibCheckerRoute
import com.absinthe.libchecker.ui.navigation.SnapshotToolHost
import com.absinthe.libchecker.ui.navigation.launchDetailPage
import com.absinthe.libchecker.ui.navigation.launchLibReferencePage
import com.absinthe.libchecker.utils.LCAppUtils
import com.absinthe.libchecker.utils.Telemetry
import com.absinthe.libchecker.utils.extensions.addBackStateHandler
import com.absinthe.libchecker.utils.extensions.applySystemBarsPadding
import com.absinthe.libchecker.utils.extensions.isKeyboardShowing
import com.absinthe.libchecker.view.app.FloatingBottomNavigationView
import com.absinthe.libchecker.view.app.FloatingNavigationBar
import com.absinthe.libchecker.view.app.HomeNavigationHost
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import timber.log.Timber
import top.yukonga.miuix.kmp.blur.Backdrop

class MainActivity :
  BaseActivity<ActivityMainBinding>(),
  AppListHost,
  StatisticsHost,
  INavViewContainer,
  ListInsetsHost,
  IAppBarContainer,
  SnapshotToolHost,
  HomeTopBarHost,
  RootOverlayHost {

  private val rootOverlayHost by lazy(LazyThreadSafetyMode.NONE) {
    RootOverlayHostView(
      context = this,
      appearance = appearanceSettings,
      backdropSource = { binding.root.findViewById(R.id.container) }
    )
  }

  override fun registerOverlay(key: Any, content: @Composable () -> Unit) {
    rootOverlayHost.registerOverlay(key, content)
  }

  override fun unregisterOverlay(key: Any) {
    rootOverlayHost.unregisterOverlay(key)
  }

  private var pendingRestoreUri: Uri? = null
  private val fragmentLifecycleCallbacks =
    object : FragmentManager.FragmentLifecycleCallbacks() {
      override fun onFragmentDetached(fragmentManager: FragmentManager, fragment: Fragment) {
        if (fragment is SnapshotBackupBottomSheetDialogFragment) {
          binding.root.post(::dispatchPendingRestoreUri)
        }
      }
    }

  override fun inflateBinding(inflater: LayoutInflater) = ActivityMainBinding.inflate(inflater)

  private val appListViewModel: AppListViewModel by viewModel()
  private val appSync: AppListSyncCoordinator by viewModel()
  private val referenceSettings: LibReferenceSettingsRepository by inject()
  private val homeViewModel: HomeViewModel by viewModel()
  private val recentVisitsViewModel: RecentVisitsViewModel by viewModel()
  private val appearance by lazy {
    HomeAppearanceController(
      binding,
      appearanceSettings.appearance,
      initialSidebarExpanded = appearanceSettings.isPadSidebarExpanded
    )
  }
  private val recentVisits by lazy {
    HomeRecentVisitsController(binding, lifecycleScope, recentVisitsViewModel, appearance::revealNavigation, ::openRecentVisit)
  }
  internal val recentVisitsPopup get() = recentVisits.popup
  private lateinit var pages: HomePagerController
  private val imeController get() = appearance.imeController
  override val keyboardNavigationOffset: Float get() = imeController?.navigationOffset ?: 0f

  override fun registerHomeListInsets(view: View, owner: LifecycleOwner) {
    imeController?.registerList(view, owner)
  }

  override fun observeKeyboardInsets(owner: LifecycleOwner, frame: (WindowInsetsCompat) -> Unit, end: () -> Unit) {
    imeController?.observe(owner, frame, end)
  }

  private var previewDestination by mutableStateOf<HomeDestination?>(null)
  internal var statisticsIcon by mutableStateOf(R.drawable.ic_reference_list)
    private set
  private var loading by mutableStateOf(false)
  private var snapshotToolVisible by mutableStateOf(false)

  override fun openTrack() = pages.openSnapshotTool(LibCheckerRoute.Track)

  override fun openComparison() = pages.openSnapshotTool(LibCheckerRoute.Comparison)

  internal fun setSnapshotToolVisible(visible: Boolean) {
    snapshotToolVisible = visible
    renderNavigation(homeViewModel.navigation.value)
  }

  private var hasSettingsSubpage by mutableStateOf(false)
  private val pageTopBarConfigs = mutableStateMapOf<HomeDestination, HomeTopBarPageConfig>()
  private val appTitle by lazy(LazyThreadSafetyMode.NONE) {
    LCAppUtils.buildAppTitle(this).toString().trimEnd()
  }
  internal val topBarPageConfig: HomeTopBarPageConfig
    get() = pageTopBarConfigs[homeViewModel.navigation.value.destination] ?: HomeTopBarPageConfig()
  internal val isAppbarLifted: Boolean get() = appearance.appBar.isLifted
  internal val isSearchExpanded: Boolean get() = topBarPageConfig.search?.let { it.visible && it.expanded } == true
  internal val showsTopBarBack: Boolean get() = snapshotToolVisible || hasSettingsSubpage || homeViewModel.navigation.value.subpage != null

  override fun updateTopBarPage(config: HomeTopBarPageConfig) {
    pageTopBarConfigs[HomeDestination.requirePageIndex(currentPageIndex)] = config
  }

  override fun clearTopBarPage() {
    pageTopBarConfigs.remove(HomeDestination.requirePageIndex(currentPageIndex))
  }

  internal fun collapseTopBarSearch() {
    val search = topBarPageConfig.search ?: return
    if (!search.expanded) return
    if (search.query.isNotEmpty()) {
      search.onQueryChange("")
    }
    search.onExpandedChange(false)
  }

  override fun onApplyContentWindowInsets() {
    binding.root.applySystemBarsPadding(left = true, right = true)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (savedInstanceState != null) {
      HomePagerController.detachRestoredHomeFragments(supportFragmentManager)
    }

    // Before Android 11 an inset consumer in the pager can starve sibling overlays.
    ViewGroupCompat.installCompatInsetsDispatch(findViewById(android.R.id.content))
    supportFragmentManager.registerFragmentLifecycleCallbacks(fragmentLifecycleCallbacks, false)
    if (savedInstanceState?.containsKey("sidebarExpanded") == true) {
      appearance.navigation.showSidebar(savedInstanceState.getBoolean("sidebarExpanded"))
    }
    initView(savedInstanceState?.getInt("homeCurrentPage") ?: homeViewModel.navigation.value.destination.pageIndex)
    initObserver()
    homeViewModel.clearApkCache()
    if (savedInstanceState == null) {
      handleIntent(intent)
    } else {
      pendingRestoreUri = savedInstanceState.getString("pendingSnapshotRestore")?.let(Uri::parse)
    }
  }

  override fun onPostCreate(savedInstanceState: Bundle?) {
    super.onPostCreate(savedInstanceState)
    // ViewPager restores its selected item with the view hierarchy.
    pages.syncSelection()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIntent(intent)
  }

  override fun onSaveInstanceState(outState: Bundle) {
    pendingRestoreUri?.let { outState.putString("pendingSnapshotRestore", it.toString()) }
    outState.putBoolean("sidebarExpanded", appearance.navigation.sidebarExpanded)
    if (::pages.isInitialized) {
      outState.putInt("homeCurrentPage", pages.currentItem)
    }
    super.onSaveInstanceState(outState)
  }

  override fun onResumeFragments() {
    super.onResumeFragments()
    dispatchPendingRestoreUri()
  }

  private fun dispatchPendingRestoreUri() {
    val restoreUri = pendingRestoreUri ?: return
    if (supportFragmentManager.isStateSaved) {
      return
    }
    val tag = SnapshotBackupBottomSheetDialogFragment::class.java.name
    val currentSheet =
      supportFragmentManager.findFragmentByTag(tag) as? SnapshotBackupBottomSheetDialogFragment
    if (currentSheet?.isRemoving == true) {
      return
    }
    if (currentSheet != null) {
      currentSheet.restoreFromLaunchUri(restoreUri)
      pendingRestoreUri = null
    } else if (showBackupBottomSheet(restoreUri)) {
      pendingRestoreUri = null
    }
  }

  private fun showBackupBottomSheet(restoreUri: Uri? = null): Boolean {
    val tag = SnapshotBackupBottomSheetDialogFragment::class.java.name
    if (supportFragmentManager.findFragmentByTag(tag) != null) {
      return false
    }
    return runCatching {
      SnapshotBackupBottomSheetDialogFragment
        .newInstance(restoreUri)
        .showNow(supportFragmentManager, tag)
    }.onFailure(Timber::e).isSuccess
  }

  override fun onDestroy() {
    supportFragmentManager.unregisterFragmentLifecycleCallbacks(fragmentLifecycleCallbacks)
    pages.dispose()
    appearance.dispose()
    recentVisits.dismiss()
    super.onDestroy()
  }

  override fun onPause() {
    recentVisits.dismiss()
    if (isBindingInitialized()) {
      homeViewModel.saveSearch(isSearchExpanded)
    }
    super.onPause()
  }

  override fun showNavigationView() = appearance.showNavigationView()

  override fun hideNavigationView() = appearance.hideNavigationView()

  override fun showProgressBar() {
    Timber.d("showProgressBar")
    loading = true
  }

  override fun hideProgressBar() {
    Timber.d("hideProgressBar")
    loading = false
  }

  override fun scheduleAppbarLiftingStatus(isLifted: Boolean) = appearance.appBar.updateAppbarContentUnderlap(isLifted)

  override fun setAppbarReturnTopRunning(running: Boolean) = appearance.appBar.setAppbarReturnTopRunning(running)

  override fun setBlurDesignEnabled(enabled: Boolean) = appearance.setBlurDesignEnabled(enabled)

  override fun setFloatingNavBarEnabled(enabled: Boolean) = appearance.navigation.setFloatingNavBarEnabled(enabled)

  override fun appListVisibleBottom(list: View): Int = appearance.appListVisibleBottom(list)

  override fun showAppListLight(color: Int, bottom: Boolean) = appearance.showAppListLight(color, bottom)

  override fun clearAppListLight() = appearance.clearAppListLight()

  override fun setLiftOnScrollTargetView(targetView: View) = appearance.appBar.setLiftOnScrollTargetView(targetView)

  override fun prepareAppbarContentInset(targetView: View) = appearance.appBar.prepareAppbarContentInset(targetView)

  override val padContentStartInsetDp: Dp
    get() = appearance.navigation.padContentStartInset

  override val isCompactHomeLayout: Boolean
    get() = binding.navView is FloatingBottomNavigationView

  override val isBlurDesignActive: Boolean
    get() = appearance.appBar.blurActive

  override val homeTopBarTitleAlpha: () -> Float
    get() {
      val glassRailState = appearance.navigation.glassRailState
      val useGlassSidebar = appearance.navigation.pad && appearance.navigation.useFloatingItems && glassRailState != null
      return if (useGlassSidebar) {
        { glassRailState.progress }
      } else {
        { 1f }
      }
    }

  override val homeTopBarCenterObstructionStart: Dp
    get() {
      val glassRailState = appearance.navigation.glassRailState
      val useGlassSidebar = appearance.navigation.pad && appearance.navigation.useFloatingItems && glassRailState != null
      return if (useGlassSidebar && !glassRailState.expanded && glassRailState.collapsedWidth > 0.dp) {
        glassRailState.collapsedStart
      } else {
        Dp.Unspecified
      }
    }

  override fun updateStatisticsIcon(treemap: Boolean) {
    statisticsIcon = if (treemap) R.drawable.ic_reference_treemap else R.drawable.ic_reference_list
  }

  private fun selectPage(page: HomeDestination) {
    homeViewModel.select(page)
    val navigation = binding.navView as HomeNavigationHost
    navigation.reflectSelection(page.navigationItemId)
    previewDestination = null
    appearance.appBar.setActiveDestination(page)
  }

  internal val currentPageIndex: Int
    get() = if (::pages.isInitialized) pages.currentItem else 0

  internal val isPagerIdle: Boolean
    get() = if (::pages.isInitialized) pages.isIdle else true

  internal fun selectPageImmediately(index: Int) {
    pages.selectImmediately(HomeDestination.requirePageIndex(index))
  }

  private fun tapPage(page: HomeDestination) {
    if (page.pageIndex != pages.currentItem && imeController?.miniActive == true) {
      imeController?.hideKeyboard(window)
    }
    pages.tap(page, animate = !appearance.navigation.shouldSnapSidebarNavigation)
  }

  private fun initView(initialPage: Int) {
    val navView = binding.navView as HomeNavigationHost
    updateStatisticsIcon(referenceSettings.treemapEnabled)

    binding.apply {
      (container as ViewGroup).apply {
        clipChildren = false
        clipToPadding = false
        bringChildToFront(binding.appbar)
      }
      binding.appbar.clipChildren = false
      binding.appbar.clipToPadding = false
      pages = HomePagerController(
        host = this@MainActivity,
        pager = viewpager,
        appearanceSettings = appearanceSettings,
        appearance = appearance,
        initialPage = initialPage,
        selected = ::selectPage
      ) { page ->
        navView.reflectSelection(page.navigationItemId)
        previewDestination = page
      }

      navView.apply {
        if (this is FloatingBottomNavigationView) {
          appearance.attachBehavior(this)
        }
        requestLayout()
        onSelect = { id -> HomeDestination.fromNavigationItemId(id)?.let(::tapPage) }
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
      }
    }

    recentVisits.bind(navView)
    navView.installHomeNavigation(appearanceSettings) {
      val state by homeViewModel.navigation.collectAsStateWithLifecycle()
      val railState = appearance.navigation.glassRailState
      if (railState != null) {
        LaunchedEffect(railState, appearance.navigation.useFloatingItems) {
          snapshotFlow { railState.progress }.collect { progress ->
            appearance.navigation.updatePadContentReservedWidth(progress)
          }
        }
        LaunchedEffect(railState) {
          snapshotFlow { railState.expanded }.collect { expanded ->
            if (appearanceSettings.isPadSidebarExpanded != expanded) {
              appearanceSettings.isPadSidebarExpanded = expanded
            }
          }
        }
      }
      HomeNavigation(
        destination = previewDestination ?: state.destination,
        backdrop = appearance.navigation.stockBackdrop,
        refract = appearance.navigation.useRefraction,
        rail = navView !is FloatingBottomNavigationView,
        floating = appearance.navigation.useFloatingItems,
        mini = (navView as? FloatingBottomNavigationView)?.mini == true,
        padSidebar = appearance.navigation.pad && appearance.navigation.useFloatingItems,
        glassRailState = railState,
        searching = pageTopBarConfigs[state.destination]?.search?.let { it.visible && it.expanded } == true,
        onSelect = ::tapPage,
        onRecent = { page ->
          (navView as FloatingNavigationBar).suppressDragUntilRelease()
          recentVisits.showRecentVisits(navView.findViewById(page.navigationItemId), page == HomeDestination.STATISTICS)
        }
      )
    }

    onBackPressedDispatcher.addBackStateHandler(
      lifecycleOwner = this,
      enabledState = { isSearchExpanded && !isKeyboardShowing() },
      handler = ::collapseTopBarSearch
    )
    appearance.bind(navView)
    setupTopBar()
    if (rootOverlayHost.parent == null) {
      binding.root.addView(
        rootOverlayHost,
        ConstraintLayout.LayoutParams(
          ConstraintLayout.LayoutParams.MATCH_PARENT,
          ConstraintLayout.LayoutParams.MATCH_PARENT
        )
      )
    }
    lifecycleScope.launch {
      repeatOnLifecycle(Lifecycle.State.STARTED) {
        appearanceSettings.appearanceValues.collectLatest { settings ->
          appearance.applySettings(settings)
        }
      }
    }
  }

  override fun pinListItem(source: View, touch: PointF?, item: RecentVisitItem): Boolean = recentVisits.pinListItem(source, touch, item)

  private fun openRecentVisit(item: RecentVisitItem) {
    val visit = item.visit
    if (visit.type != null) {
      launchLibReferencePage(visit.name, item.label, visit.type, visit.referredList?.toTypedArray())
    } else if (item.app != null) {
      launchDetailPage(item.app)
    } else {
      startActivity(Intent(this, AppDetailActivity::class.java).putExtra(EXTRA_PACKAGE_NAME, visit.name))
    }
  }

  private fun setupTopBar() {
    binding.appbar.isVisible = false
  }

  @Composable
  internal fun RenderPageTopBar(
    destination: HomeDestination,
    pageAppBarState: HomePageAppBarState,
    backdrop: Backdrop?,
    isActivePage: Boolean,
    modifier: Modifier = Modifier
  ) {
    val compactLayout = binding.navView is FloatingBottomNavigationView
    val navigation by homeViewModel.navigation.collectAsStateWithLifecycle()
    val toolbarLoading by appSync.toolbarLoading.collectAsStateWithLifecycle(initialValue = false)
    val subpage = if (destination == HomeDestination.SETTINGS) navigation.subpage else null
    val glassRailState = appearance.navigation.glassRailState
    val useGlassSidebar = appearance.navigation.pad && appearance.navigation.useFloatingItems && glassRailState != null
    val titleAlpha: () -> Float = remember(useGlassSidebar, subpage, glassRailState) {
      if (useGlassSidebar && subpage == null) {
        { glassRailState.progress }
      } else {
        { 1f }
      }
    }
    val centerObstructionStart by remember(useGlassSidebar, glassRailState) {
      derivedStateOf {
        if (useGlassSidebar && !glassRailState.expanded && glassRailState.collapsedWidth > 0.dp) {
          glassRailState.collapsedStart
        } else {
          Dp.Unspecified
        }
      }
    }
    val pageTitle = when (destination) {
      HomeDestination.APP_LIST -> appTitle
      HomeDestination.STATISTICS -> getString(R.string.title_statistics)
      HomeDestination.SNAPSHOT -> getString(R.string.title_snapshot)
      HomeDestination.SETTINGS -> subpage?.let { getString(it.title) } ?: getString(R.string.title_settings)
    }
    val config = if (destination == HomeDestination.SETTINGS) {
      HomeTopBarPageConfig()
    } else {
      pageTopBarConfigs[destination] ?: HomeTopBarPageConfig()
    }
    HomeTopBar(
      title = pageTitle,
      toolbarLoading = destination == HomeDestination.APP_LIST && toolbarLoading,
      progressLoading = isActivePage && loading,
      showBack = subpage != null,
      expandable = compactLayout && subpage == null,
      blurActive = appearance.appBar.blurActive,
      isLifted = pageAppBarState.isLifted,
      isContentScrolled = pageAppBarState.isContentScrolled,
      backdrop = backdrop,
      titleAlpha = titleAlpha,
      centerObstructionStart = centerObstructionStart,
      topAppBarState = pageAppBarState.topAppBarState,
      pageConfig = config,
      onNavigateUp = { onBackPressedDispatcher.onBackPressed() },
      modifier = modifier,
      isActivePage = isActivePage,
      tagSuffix = destination.name
    )
  }

  private fun renderNavigation(state: HomeNavigationState) {
    hasSettingsSubpage = state.subpage != null
    val bottomNav = binding.navView as? FloatingBottomNavigationView
    if (bottomNav != null) {
      val show = state.showBottomNavigation && !snapshotToolVisible
      if (show && !bottomNav.isVisible) appearance.revealNavigation()
      bottomNav.isVisible = show
    }
  }

  override fun onResume() {
    super.onResume()
    if (appListViewModel.permissionCheckPending) {
      val granted =
        ContextCompat.checkSelfPermission(
          this,
          Constants.GET_INSTALLED_APPS
        ) == PackageManager.PERMISSION_GRANTED
      if (granted) {
        appListViewModel.permissionCheckPending = false
        appSync.initItems()
      }
    }
  }

  private fun handleIntent(intent: Intent) {
    val destination = if (intent.action == Intent.ACTION_VIEW && intent.data?.scheme == "content") {
      pendingRestoreUri = intent.data
      dispatchPendingRestoreUri()
      HomeDestination.SNAPSHOT
    } else {
      HomeDestination.fromLaunchAction(intent.action)
    }
    destination?.let(pages::selectImmediately)
    Telemetry.recordEvent(
      Constants.Event.LAUNCH_ACTION,
      mapOf(Telemetry.Param.VALUE to intent.action.toString())
    )
  }

  private fun initObserver() {
    homeViewModel.navigation.distinctUntilChanged { old, new ->
      old.destination == new.destination && old.subpage == new.subpage
    }.onEach(::renderNavigation).launchIn(lifecycleScope)
    appSync.apply {
      effect.onEach {
        if (it == AppListSyncCoordinator.Effect.ShowApps) {
          pages.selectImmediately(HomeDestination.APP_LIST)
        }
      }.launchIn(lifecycleScope)

      initializeIfNeeded()
    }
  }
}
