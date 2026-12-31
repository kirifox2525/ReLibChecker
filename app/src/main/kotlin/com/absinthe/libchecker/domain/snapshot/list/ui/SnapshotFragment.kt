package com.absinthe.libchecker.domain.snapshot.list.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.view.marginBottom
import androidx.core.view.marginTop
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.RecyclerView
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.databinding.FragmentSnapshotBinding
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.domain.snapshot.backup.ui.SnapshotBackupBottomSheetDialogFragment
import com.absinthe.libchecker.domain.snapshot.comparison.ui.ComparisonActivity
import com.absinthe.libchecker.domain.snapshot.detail.ui.launchSnapshotDetail
import com.absinthe.libchecker.domain.snapshot.detail.ui.model.shouldShowSnapshotNoDiffPopup
import com.absinthe.libchecker.domain.snapshot.detail.ui.saveSnapshotDetail
import com.absinthe.libchecker.domain.snapshot.detail.ui.whileSnapshotNavigationResumed
import com.absinthe.libchecker.domain.snapshot.display.BuildSnapshotItemDisplayDataUseCase
import com.absinthe.libchecker.domain.snapshot.list.model.SnapshotCapturePlan
import com.absinthe.libchecker.domain.snapshot.list.model.SnapshotDashboardAction
import com.absinthe.libchecker.domain.snapshot.list.model.SnapshotDashboardDisplayData
import com.absinthe.libchecker.domain.snapshot.list.model.SnapshotSystemPropDisplayData
import com.absinthe.libchecker.domain.snapshot.list.model.buildSnapshotDashboardDescription
import com.absinthe.libchecker.domain.snapshot.list.model.buildSnapshotDashboardTimestampDescription
import com.absinthe.libchecker.domain.snapshot.list.presentation.SnapshotListViewModel
import com.absinthe.libchecker.domain.snapshot.list.presentation.SnapshotUiState
import com.absinthe.libchecker.domain.snapshot.model.SnapshotPackageIconSource
import com.absinthe.libchecker.domain.snapshot.sync.SnapshotDropTarget
import com.absinthe.libchecker.domain.snapshot.timenode.model.DayContribution
import com.absinthe.libchecker.domain.snapshot.timenode.model.SnapshotUpdatedAppItem
import com.absinthe.libchecker.domain.snapshot.timenode.presentation.TimeNodeViewModel
import com.absinthe.libchecker.domain.snapshot.timenode.ui.TimeNodeGlassSheet
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import com.absinthe.libchecker.services.ShootService
import com.absinthe.libchecker.ui.base.BaseActivity
import com.absinthe.libchecker.ui.base.BaseListControllerFragment
import com.absinthe.libchecker.ui.base.ThemedListHost
import com.absinthe.libchecker.ui.components.EmptyState
import com.absinthe.libchecker.ui.home.HomeTopBarAction
import com.absinthe.libchecker.ui.home.INavViewContainer
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.ui.theme.LocalAppearance
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.utils.OsUtils
import com.absinthe.libchecker.utils.Telemetry
import com.absinthe.libchecker.utils.Toasty
import com.absinthe.libchecker.utils.extensions.copyToClipboard
import com.absinthe.libchecker.utils.extensions.dp
import com.absinthe.libchecker.utils.extensions.getOrElseRecoverable
import com.absinthe.libchecker.utils.extensions.setSpaceFooterView
import com.absinthe.libraries.utils.utils.AntiShakeUtils
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import timber.log.Timber
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Menu
import top.yukonga.miuix.kmp.icon.symbol.Save
import top.yukonga.miuix.kmp.theme.MiuixTheme

const val VF_LOADING = 0
const val VF_LIST = 1

internal fun resolveSnapshotDisplayedChild(
  isListReady: Boolean,
  isComparingActive: Boolean
): Int {
  return if (isListReady && !isComparingActive) VF_LIST else VF_LOADING
}

class SnapshotFragment : BaseListControllerFragment<FragmentSnapshotBinding>() {

  override fun inflateBinding(inflater: LayoutInflater) = FragmentSnapshotBinding.inflate(inflater)

  private val viewModel: SnapshotListViewModel by activityViewModel()
  private val timeNodeViewModel: TimeNodeViewModel by viewModel()
  private val appearanceSettings: AppearanceSettingsRepository by inject()
  private val buildSnapshotItemDisplayData: BuildSnapshotItemDisplayDataUseCase by inject()
  private var renderer: SnapshotListRenderer? = null
  private var rowAdapter: SnapshotListRowAdapter? = null

  private lateinit var requestPermissionLauncher: ActivityResultLauncher<String>
  private var actionsVisible = false
  private val advancedMenuTag = SnapshotMenuBSDFragment::class.java.name

  private var showToolsSheet by mutableStateOf(false)
  private var showTimeNodeSheet by mutableStateOf(false)
  private var timeNodeManageMode by mutableStateOf(false)
  private var showAutoRemoveDialog by mutableStateOf(false)
  private var pendingDeleteTarget by mutableStateOf<SnapshotDropTarget?>(null)
  private var selectedDayUpdates by mutableStateOf<DayContribution?>(null)
  private var selectedDayIconSources by mutableStateOf<Map<String, SnapshotPackageIconSource>>(emptyMap())
  private var dayUpdatesJob: Job? = null
  private val snapshotDecision = SnapshotDecision()
  private var dashboardData by mutableStateOf<SnapshotDashboardDisplayData?>(null)
  private var emptyMessageRes by mutableIntStateOf(R.string.snapshot_empty_list_title)
  private var loadingProgress by mutableIntStateOf(0)

  override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
    val content = super.onCreateView(inflater, container, savedInstanceState)
    return ThemedListHost(
      content = content,
      appearance = appearanceSettings,
      useSurfaceBackground = true,
      enableGlassBackdrop = true,
      dialogs = {
        val primaryArgb = MiuixTheme.colorScheme.primary.toArgb()
        val blurActive = LocalAppearance.current.effectiveBlurEnabled
        val timeNodeState by timeNodeViewModel.uiState.collectAsStateWithLifecycle()
        SideEffect {
          rowAdapter?.updateHighlightDiffColor(primaryArgb)
        }
        SnapshotToolsGlassSheet(
          visible = showToolsSheet,
          onSelect = { action -> handleDashboardAction(action) },
          onDismiss = { showToolsSheet = false }
        )
        TimeNodeGlassSheet(
          visible = showTimeNodeSheet,
          blurActive = blurActive,
          managementMode = timeNodeManageMode,
          state = timeNodeState,
          showAutoRemoveDialog = showAutoRemoveDialog,
          pendingDeleteTarget = pendingDeleteTarget,
          pendingDeleteTimestampText = pendingDeleteTarget?.let { timeNodeViewModel.formatTimestamp(it.timestamp) }.orEmpty(),
          selectedDayUpdates = selectedDayUpdates,
          selectedDayIconSources = selectedDayIconSources,
          onSelectItem = { item ->
            val timestamp = item.timestamp
            timeNodeViewModel.select(timestamp)
            if (timeNodeManageMode) {
              item.historyRevision?.let { rev ->
                pendingDeleteTarget = SnapshotDropTarget(timestamp, rev)
              }
            } else if (viewModel.selectedSnapshotTimestamp != timestamp) {
              viewModel.refreshSnapshotTimestamp(timestamp, shouldClearDiff = true)
            }
          },
          onSelectDay = { day ->
            timeNodeViewModel.selectTile(day)
            loadContributionDayUpdates(day)
          },
          onSetAutoRemoveEnabled = { enabled ->
            if (enabled) {
              showAutoRemoveDialog = true
            } else {
              timeNodeViewModel.disableRetention()
              recordAutoRemoveChanged(checked = false, threshold = -1)
            }
          },
          onConfirmAutoRemoveThreshold = { threshold ->
            recordAutoRemoveChanged(checked = true, threshold = threshold)
            timeNodeViewModel.retainLatest(threshold)
          },
          onDismissAutoRemoveDialog = { showAutoRemoveDialog = false },
          onConfirmDelete = { target -> timeNodeViewModel.delete(target) },
          onDismissDeleteDialog = { pendingDeleteTarget = null },
          onOpenUpdatedApp = ::openContributionUpdatedApp,
          onDismissDayUpdates = {
            selectedDayUpdates = null
            selectedDayIconSources = emptyMap()
          },
          onDismiss = { showTimeNodeSheet = false }
        )
        KeepPreviousSnapshotGlassDialog(
          bridgeUri = snapshotDecision.bridgeUri,
          onDecision = snapshotDecision::resolve,
          onCopyScheme = { uri -> context?.copyToClipboard(uri) },
          onDismiss = snapshotDecision::cancel
        )
      }
    )
  }

  override fun init() {
    val context = (this.context as? BaseActivity<*>) ?: return
    val dashboard = ComposeView(context).apply {
      layoutParams = ViewGroup.MarginLayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
      )
      setLibCheckerContent(appearanceSettings) {
        dashboardData?.let { data ->
          SnapshotDashboardCard(
            data = data,
            onOpenActions = { showToolsSheet = true },
            onChangeTimestamp = { changeTimeNode() }
          )
        }
      }
    }

    val adapter = SnapshotListRowAdapter(buildSnapshotItemDisplayData) { (view as? ThemedListHost)?.rowContext }
    rowAdapter = adapter
    val scope = viewLifecycleOwner.lifecycleScope
    scope.launch {
      viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
        viewModel.trackRevisions.collect(viewModel::onTrackRevision)
      }
    }
    timeNodeViewModel.uiState.onEach { state ->
      if (state.updateFailed) {
        Toasty.showLong(context, R.string.snapshot_history_update_failed)
        timeNodeViewModel.acknowledgeFailure()
      }
      if (state.closeRequested) {
        showTimeNodeSheet = false
      }
    }.launchIn(scope)
    fun renderDashboard(state: SnapshotUiState) {
      dashboardData = buildDashboardDisplayData(
        timestampText = if (state.timestamp == 0L) getString(R.string.snapshot_none) else viewModel.getFormatDateString(state.timestamp),
        appsCountText = state.count?.let { String.format(Locale.getDefault(), "%d / %d", it.snapshotCount, it.appCount) }.orEmpty(),
        systemProps = state.displaySystemProps(resources)
      )
    }

    emptyMessageRes = if (viewModel.selectedSnapshotTimestamp == 0L) {
      R.string.snapshot_no_snapshot
    } else {
      R.string.snapshot_empty_list_title
    }
    val emptyView = ComposeView(context).apply {
      layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.WRAP_CONTENT
      )
      setLibCheckerContent(appearanceSettings) {
        EmptyState(
          message = stringResource(emptyMessageRes),
          modifier = Modifier.testTag("snapshot_list_empty")
        )
      }
    }

    // The dashboard shares the RecyclerView with the empty state. Center the latter
    // in the remaining viewport instead of giving it another full screen of height.
    fun updateEmptyStateHeight() {
      val list = binding.list
      if (list.height == 0) return
      val availableHeight = (
        list.height - list.paddingTop - list.paddingBottom -
          dashboard.height - dashboard.marginTop - dashboard.marginBottom - 16.dp
        ).takeIf { it > 0 } ?: ViewGroup.LayoutParams.WRAP_CONTENT
      if (emptyView.layoutParams.height != availableHeight) {
        emptyView.layoutParams = emptyView.layoutParams.apply { height = availableHeight }
      }
      // BRVAH copies the state view size into its wrapper when creating the row.
      (emptyView.parent as? View)?.let { container ->
        if (container.layoutParams.height != availableHeight) {
          container.layoutParams = container.layoutParams.apply { height = availableHeight }
        }
      }
    }
    binding.list.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateEmptyStateHeight() }
    dashboard.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateEmptyStateHeight() }

    adapter.apply {
      setHeaderView(dashboard)
      stateView = emptyView
      isUseStateViewSize = true
      isStateViewEnable = true
      setOnItemClickListener { _, view, position ->
        if (AntiShakeUtils.isInvalidClick(view)) {
          return@setOnItemClickListener
        }

        val item = getItem(position)
        if (item.shouldShowSnapshotNoDiffPopup()) {
          viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
              whileSnapshotNavigationResumed(viewLifecycleOwner.lifecycle) {
                val id = context.saveSnapshotDetail(item)
                SnapshotNoDiffBSDFragment.newInstance(id)
                  .show(context.supportFragmentManager, SnapshotNoDiffBSDFragment::class.java.name)
              }
            }.getOrElseRecoverable { e ->
              Timber.e(e, "Failed to open snapshot popup")
              Toasty.showLong(context, R.string.toast_cant_open_app)
            }
          }
        } else {
          viewLifecycleOwner.lifecycleScope.launch {
            context.launchSnapshotDetail(viewLifecycleOwner, item)
          }
        }
      }
    }

    val listRenderer = SnapshotListRenderer(adapter, scope, ::renderDashboard) { rows ->
      emptyMessageRes = if (viewModel.uiState.value.timestamp == 0L) {
        R.string.snapshot_no_snapshot
      } else {
        R.string.snapshot_empty_list_title
      }
      renderControls(viewModel.uiState.value)
      onSearchResultsApplied(rows.renderState.highlightText, rows.items.isEmpty())
      scope.launch {
        delay(250)
        if (isResumed && !binding.list.canScrollVertically(-1)) {
          (activity as? INavViewContainer)?.showNavigationView()
        }
      }
    }
    renderer = listRenderer
    binding.apply {
      snapshotGroup.setLibCheckerContent(appearanceSettings) {
        SnapshotGroupCard(list)
      }
      list.apply {
        this.adapter = adapter
        itemAnimator = listRenderer.animator
        wireListScreenChrome(this)
        layoutManager = createListScreenLayoutManager(resources.configuration)

        scrollToPosition(0)
      }
      vfContainer.apply {
        setInAnimation(activity, R.anim.anim_fade_in)
        setOutAnimation(activity, R.anim.anim_fade_out)
        setOnDisplayedChildChangedListener {
          adapter.setSpaceFooterView()
        }
      }
      loading.setLibCheckerContent(appearanceSettings) {
        SnapshotLoadingView(progress = loadingProgress)
      }
    }

    viewModel.uiState.onEach { state ->
      listRenderer.render(state)
      renderControls(state)
    }.launchIn(scope)
    scope.launch {
      viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
        viewModel.effect.collect { failure ->
          when (failure) {
            SnapshotListViewModel.Failure.PackageList -> Toasty.showShort(context, R.string.package_list_load_failed)
            is SnapshotListViewModel.Failure.Capture -> Toasty.showShort(context, R.string.snapshot_history_update_failed)
          }
        }
      }
    }
  }

  private fun changeTimeNode(manage: Boolean = false) {
    timeNodeManageMode = manage
    if (!manage && viewModel.selectedSnapshotTimestamp > 0L) {
      timeNodeViewModel.select(viewModel.selectedSnapshotTimestamp)
    }
    timeNodeViewModel.bind(
      getString(if (manage) R.string.dialog_title_select_to_delete else R.string.dialog_title_change_timestamp)
    )
    showTimeNodeSheet = true
  }

  private fun loadContributionDayUpdates(day: DayContribution) {
    dayUpdatesJob?.cancel()
    if (day.updatedApps.isEmpty()) {
      selectedDayUpdates = null
      selectedDayIconSources = emptyMap()
      return
    }
    dayUpdatesJob = viewLifecycleOwner.lifecycleScope.launch {
      val icons = timeNodeViewModel.iconSources(day.updatedApps.map { it.packageName })
      selectedDayIconSources = icons
      selectedDayUpdates = day
    }
  }

  private fun openContributionUpdatedApp(app: SnapshotUpdatedAppItem) {
    val host = activity ?: return
    viewLifecycleOwner.lifecycleScope.launch {
      val diffItem = runCatching {
        timeNodeViewModel.diffFor(app)
      }.getOrElseRecoverable { e ->
        Timber.w(e, "Failed to open contribution detail")
        null
      }
      if (!isAdded || isStateSaved) return@launch
      if (diffItem != null) {
        host.launchSnapshotDetail(viewLifecycleOwner, diffItem)
      } else {
        Toasty.showLong(host, R.string.toast_cant_open_app)
      }
    }
  }

  private fun recordAutoRemoveChanged(checked: Boolean, threshold: Int) {
    val content = if (threshold <= 0) {
      getString(R.string.album_item_management_snapshot_auto_remove_default_title)
    } else {
      getString(R.string.album_item_management_snapshot_auto_remove_specific_title, threshold)
    }
    Telemetry.recordEvent(
      Constants.Event.SNAPSHOT_ADVANCED_MENU_ITEM_CHANGED,
      mapOf(
        Telemetry.Param.CONTENT to content,
        Telemetry.Param.VALUE to checked
      )
    )
  }

  private fun handleDashboardAction(action: SnapshotDashboardAction) {
    val activity = (this.context as? BaseActivity<*>) ?: return
    when (action) {
      SnapshotDashboardAction.Comparison -> startActivity(Intent(activity, ComparisonActivity::class.java))

      SnapshotDashboardAction.Track -> startActivity(Intent(activity, TrackActivity::class.java))

      SnapshotDashboardAction.Management -> changeTimeNode(manage = true)

      SnapshotDashboardAction.BackupRestore -> {
        val manager = activity.supportFragmentManager
        val tag = SnapshotBackupBottomSheetDialogFragment::class.java.name
        if (!manager.isStateSaved && manager.findFragmentByTag(tag) == null) {
          SnapshotBackupBottomSheetDialogFragment.newInstance().showNow(manager, tag)
        }
      }
    }
  }

  override fun onAttach(context: Context) {
    super.onAttach(context)

    if (OsUtils.atLeastT()) {
      requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
          Timber.d("Request post notification: $isGranted")
        }
    }
  }

  override fun onResume() {
    super.onResume()
    renderer?.adapter?.setSpaceFooterView()
    renderControls(viewModel.uiState.value)
  }

  override fun onPause() {
    super.onPause()
    showToolsSheet = false
    showTimeNodeSheet = false
    showAutoRemoveDialog = false
    pendingDeleteTarget = null
    selectedDayUpdates = null
    selectedDayIconSources = emptyMap()
    dayUpdatesJob?.cancel()
    dayUpdatesJob = null
    snapshotDecision.cancel()
    (parentFragmentManager.findFragmentByTag(advancedMenuTag) as? SnapshotMenuBSDFragment)?.dismissAllowingStateLoss()
  }

  override fun onDestroyView() {
    binding.list.adapter = null
    binding.list.itemAnimator = null
    renderer = null
    rowAdapter = null
    isListReady = false
    actionsVisible = false
    showToolsSheet = false
    showTimeNodeSheet = false
    showAutoRemoveDialog = false
    pendingDeleteTarget = null
    selectedDayUpdates = null
    selectedDayIconSources = emptyMap()
    dayUpdatesJob?.cancel()
    dayUpdatesJob = null
    snapshotDecision.cancel()
    super.onDestroyView()
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    binding.list.layoutManager = createListScreenLayoutManager(newConfig)
  }

  override val retainedSearchQuery: String
    get() = viewModel.uiState.value.query

  override fun buildTopBarActions(): List<HomeTopBarAction> = listOf(
    HomeTopBarAction(
      id = R.id.save,
      symbol = MiuixIcons.Symbol.Save,
      contentDescriptionRes = R.string.snapshot_btn_save_current,
      testTag = "home_action_save",
      visible = actionsVisible,
      onClick = ::onSaveSnapshotClick
    ),
    HomeTopBarAction(
      id = R.id.advanced,
      symbol = MiuixIcons.Symbol.Menu,
      contentDescriptionRes = R.string.advanced_menu,
      testTag = "home_action_advanced",
      visible = actionsVisible,
      onClick = ::onAdvancedSnapshotClick
    )
  )

  private fun onSaveSnapshotClick() {
    val context = (this.context as? BaseActivity<*>) ?: return
    if (!isListReady || viewModel.uiState.value.busy) {
      return
    }
    val previous = viewModel.uiState.value.dropTarget
    fun computeNewSnapshot(dropPrevious: Boolean = false) {
      (context as INavViewContainer).showNavigationView()
      ShootService.request(context, previous.takeIf { dropPrevious })

      if (OsUtils.atLeastT()) {
        if (ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
          ) != PackageManager.PERMISSION_GRANTED
        ) {
          if (!shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
          }
        }
      }

      Telemetry.recordEvent(
        Constants.Event.SNAPSHOT_CLICK,
        mapOf("Action" to "Click to Save")
      )
    }

    when (val plan = viewModel.buildSnapshotCapturePlan()) {
      is SnapshotCapturePlan.Capture -> computeNewSnapshot(plan.dropPrevious)

      is SnapshotCapturePlan.ConfirmKeepPrevious -> {
        snapshotDecision.request(plan.bridgeUri, ::computeNewSnapshot)
      }

      SnapshotCapturePlan.NoAction -> Unit
    }
  }

  private fun onAdvancedSnapshotClick() {
    val manager = parentFragmentManager
    if (isListReady && !viewModel.uiState.value.busy && !manager.isStateSaved && manager.findFragmentByTag(advancedMenuTag) == null) {
      SnapshotMenuBSDFragment().show(manager, advancedMenuTag)
    }
  }

  private fun renderControls(state: SnapshotUiState) {
    if (isDetached || !isBindingInitialized()) return
    isListReady = renderer?.hasCommitted(state) == true
    val child = resolveSnapshotDisplayedChild(isListReady, state.busy)
    val enabled = child == VF_LIST
    allowRefreshing = enabled
    actionsVisible = enabled
    setSearchVisible(enabled)
    publishTopBar()
    if (!enabled) loadingProgress = state.progress
    if (binding.vfContainer.displayedChild == child) return
    if (enabled) binding.list.scrollToPosition(0)
    binding.vfContainer.displayedChild = child
  }

  override fun refreshAtTop() {
    viewModel.refreshSelectedSnapshot()
  }

  override fun onListQueryChanged(query: String) {
    viewModel.updateSnapshotSearchKeyword(query)
  }

  private fun buildDashboardDisplayData(
    timestampText: CharSequence,
    appsCountText: CharSequence,
    systemProps: List<SnapshotSystemPropDisplayData>
  ): SnapshotDashboardDisplayData {
    return SnapshotDashboardDisplayData(
      timestampText = timestampText,
      appsCountText = appsCountText,
      systemProps = systemProps,
      contentDescription = buildSnapshotDashboardDescription(
        timestampTitle = getString(R.string.snapshot_current_timestamp),
        timestampText = timestampText,
        appsCountTitle = getString(R.string.snapshot_apps_count),
        appsCountText = appsCountText
      ),
      timestampContentDescription = buildSnapshotDashboardTimestampDescription(
        actionTitle = getString(R.string.dialog_title_change_timestamp),
        timestampText = timestampText
      )
    )
  }
}

// The dashboard and empty state share this RecyclerView. Only app rows belong to the card.
// Track attached rows so both staggered columns share one surface without composing offscreen items.
@Composable
private fun SnapshotGroupCard(list: RecyclerView) {
  val top = remember { mutableIntStateOf(0) }
  val bottom = remember { mutableIntStateOf(0) }
  DisposableEffect(list) {
    fun updateBounds() {
      var start = Int.MAX_VALUE
      var end = Int.MIN_VALUE
      for (index in 0 until list.childCount) {
        val row = list.getChildAt(index)
        if (row !is SnapshotListRowView) continue
        val y = row.top
        start = minOf(start, y)
        end = maxOf(end, y + row.height)
      }
      top.intValue = if (start < end) start else 0
      bottom.intValue = if (start < end) end else 0
    }

    // Keep tracking the same RecyclerView across pager detach/reattach and window changes.
    val layoutListener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateBounds() }
    val scrollListener = object : RecyclerView.OnScrollListener() {
      override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = updateBounds()
    }
    list.addOnLayoutChangeListener(layoutListener)
    list.addOnScrollListener(scrollListener)
    updateBounds()
    onDispose {
      list.removeOnLayoutChangeListener(layoutListener)
      list.removeOnScrollListener(scrollListener)
    }
  }
  Card(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = LcSize.pageInset)
      .layout { measurable, constraints ->
        val start = top.intValue
        val height = bottom.intValue - start
        val card = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
        layout(constraints.maxWidth, constraints.maxHeight) {
          card.placeRelative(0, start)
        }
      },
    cornerRadius = LcSize.cardRadius
  ) {}
}
