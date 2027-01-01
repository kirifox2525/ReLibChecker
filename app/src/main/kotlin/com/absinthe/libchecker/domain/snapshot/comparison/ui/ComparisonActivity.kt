package com.absinthe.libchecker.domain.snapshot.comparison.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.absinthe.libchecker.R
import com.absinthe.libchecker.databinding.ActivityComparisonBinding
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.domain.snapshot.SnapshotPage
import com.absinthe.libchecker.domain.snapshot.SnapshotRepository
import com.absinthe.libchecker.domain.snapshot.comparison.model.ComparisonDashboardLabels
import com.absinthe.libchecker.domain.snapshot.comparison.model.ComparisonDashboardSideState
import com.absinthe.libchecker.domain.snapshot.comparison.model.ComparisonDashboardState
import com.absinthe.libchecker.domain.snapshot.comparison.model.SnapshotComparisonSide
import com.absinthe.libchecker.domain.snapshot.comparison.presentation.ComparisonShareIntentParser
import com.absinthe.libchecker.domain.snapshot.comparison.presentation.SnapshotComparisonViewModel
import com.absinthe.libchecker.domain.snapshot.comparison.presentation.SnapshotComparisonViewModel.ComparisonResult
import com.absinthe.libchecker.domain.snapshot.detail.ui.launchSnapshotDetail
import com.absinthe.libchecker.domain.snapshot.display.BuildSnapshotItemDisplayDataUseCase
import com.absinthe.libchecker.domain.snapshot.display.SnapshotItemCardPresentation
import com.absinthe.libchecker.domain.snapshot.list.model.SnapshotTimeNodeListData
import com.absinthe.libchecker.domain.snapshot.list.ui.SnapshotListRow
import com.absinthe.libchecker.domain.snapshot.list.usecase.BuildSnapshotTimeNodeListDataUseCase
import com.absinthe.libchecker.domain.snapshot.list.usecase.GetSnapshotPackageIconSourcesUseCase
import com.absinthe.libchecker.domain.snapshot.model.SnapshotPackageIconSource
import com.absinthe.libchecker.ui.base.BaseActivity
import com.absinthe.libchecker.ui.home.HomeTopBarAction
import com.absinthe.libchecker.ui.home.HomeTopBarPageConfig
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.utils.extensions.getColorByAttr
import com.absinthe.libchecker.utils.extensions.launchDocument
import com.absinthe.libchecker.utils.showToast
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import timber.log.Timber
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.verticalScrollBar
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ConvertFile
import top.yukonga.miuix.kmp.icon.symbol.ExpandList
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

class ComparisonActivity : BaseActivity<ActivityComparisonBinding>() {
  override fun inflateBinding(inflater: LayoutInflater) = ActivityComparisonBinding.inflate(inflater)
}

@OptIn(ExperimentalScrollBarApi::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ComparisonFragment : Fragment(R.layout.fragment_snapshot_tool) {
  private val appearanceSettings: AppearanceSettingsRepository by inject()
  private val viewModel: SnapshotComparisonViewModel by viewModel()
  private val buildSnapshotItemDisplayData: BuildSnapshotItemDisplayDataUseCase by inject()
  private val getSnapshotPackageIconSources: GetSnapshotPackageIconSourcesUseCase by inject()
  private var archiveChoosingSide = SnapshotComparisonSide.LEFT
  private val repository: SnapshotRepository by inject()
  private val buildSources: BuildSnapshotTimeNodeListDataUseCase by inject()
  private val sources by lazy(LazyThreadSafetyMode.NONE) {
    repository.observeTimeStamps().mapLatest { buildSources(it) }.catch {
      Timber.e(it, "Failed to load comparison sources")
      requireContext().showToast(R.string.snapshot_history_update_failed)
      emit(SnapshotTimeNodeListData(emptyList(), emptyMap()))
    }
  }
  private var pickerSide by mutableStateOf<SnapshotComparisonSide?>(null)
  private val chooseApk = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) viewModel.selectArchive(archiveChoosingSide, uri)
  }

  private val dashboardLabels by lazy(LazyThreadSafetyMode.NONE) {
    ComparisonDashboardLabels(
      timestampTitle = getString(R.string.snapshot_current_timestamp),
      chooseTimestampText = getString(R.string.album_click_to_choose),
      appsCountTitle = getString(R.string.comparison_snapshot_apps_count),
      defaultAppsCountText = DEFAULT_DASHBOARD_APPS_COUNT
    )
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    archiveChoosingSide = SnapshotComparisonSide.fromIsLeft(savedInstanceState?.getBoolean("left", true) ?: true)
    if (activity is ComparisonActivity && viewModel.acceptInitialIntent()) parseIntent(requireActivity().intent)
  }

  override fun onSaveInstanceState(outState: Bundle) {
    outState.putBoolean("left", archiveChoosingSide == SnapshotComparisonSide.LEFT)
    super.onSaveInstanceState(outState)
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    (view as ComposeView).setLibCheckerContent(appearanceSettings) {
      val dashboard by remember { viewModel.dashboard(dashboardLabels) }.collectAsStateWithLifecycle(null)
      val inputs by viewModel.selections.collectAsStateWithLifecycle()
      val result by viewModel.comparison.collectAsStateWithLifecycle()
      val grid = rememberLazyGridState()
      val action = HomeTopBarAction(
        id = R.id.compare,
        symbol = MiuixIcons.Symbol.ConvertFile,
        contentDescriptionRes = R.string.comparison_start,
        testTag = "comparison_start",
        enabled = inputs.canCompare && result != ComparisonResult.Loading,
        onClick = ::compareSelectedItems
      )
      SnapshotPage(
        title = stringResource(R.string.album_item_comparison_title),
        config = HomeTopBarPageConfig(actions = listOf(action)),
        scrolled = grid.canScrollBackward,
        onBack = { requireActivity().onBackPressedDispatcher.onBackPressed() },
        modalVisible = pickerSide != null || (result as? ComparisonResult.PairReady)?.plan?.requiresDifferentPackageConfirmation == true,
        overlay = { backdrop ->
          val side = pickerSide
          ComparisonSourceSheet(
            visible = side != null,
            backdrop = backdrop,
            selectedTimestamp = if (side == SnapshotComparisonSide.LEFT) inputs.left.timestamp else inputs.right.timestamp,
            sources = sources,
            onDismiss = { pickerSide = null },
            onSnapshot = { timestamp ->
              if (side != null) viewModel.selectSnapshot(side, timestamp)
              pickerSide = null
            },
            onArchive = {
              if (side != null) {
                archiveChoosingSide = side
                pickerSide = null
                chooseApk.launchDocument(requireContext(), arrayOf("application/vnd.android.package-archive", "application/octet-stream"))
              }
            }
          )
          val pair = (result as? ComparisonResult.PairReady)?.takeIf { it.plan.requiresDifferentPackageConfirmation }
          val dismiss = { if (pair != null) viewModel.dismiss(pair) }
          GlassDialog(
            show = pair != null,
            title = stringResource(R.string.dialog_title_compare_diff_apk),
            summary = stringResource(R.string.dialog_message_compare_diff_apk),
            backdrop = backdrop,
            onDismissRequest = dismiss
          ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LcSize.groupGap)) {
              GlassDialogButton(onClick = dismiss, role = GlassDialogButtonRole.Normal, modifier = Modifier.weight(1f)) {
                Text(stringResource(android.R.string.cancel))
              }
              GlassDialogButton(
                onClick = { if (pair != null) viewModel.confirm(pair) },
                role = GlassDialogButtonRole.Primary,
                modifier = Modifier.weight(1f)
              ) { Text(stringResource(android.R.string.ok)) }
            }
          }
        }
      ) { top ->
        ComparisonList(top, grid, dashboard, result, inputs.canCompare)
      }
    }
    viewLifecycleOwner.lifecycleScope.launch {
      viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
        viewModel.comparison.collectLatest(::renderComparison)
      }
    }
  }

  @Composable
  private fun ComparisonList(
    top: Dp,
    grid: LazyGridState,
    dashboard: ComparisonDashboardState?,
    result: ComparisonResult,
    canCompare: Boolean
  ) {
    val rows = (result as? ComparisonResult.Rows)?.items.orEmpty()
    val icons by produceState<Map<String, SnapshotPackageIconSource>>(emptyMap(), rows) {
      value = if (rows.isEmpty()) emptyMap() else getSnapshotPackageIconSources(rows.map { it.packageName })
    }
    LaunchedEffect(result) { grid.scrollToItem(0) }
    LazyVerticalGrid(
      columns = GridCells.Adaptive(360.dp),
      state = grid,
      modifier = Modifier.fillMaxSize().verticalScrollBar(grid, trackPadding = PaddingValues(top = top)),
      contentPadding = PaddingValues(LcSize.pageInset, top + 8.dp, LcSize.pageInset, LcSize.pageInset),
      horizontalArrangement = Arrangement.spacedBy(LcSize.groupGap),
      verticalArrangement = Arrangement.spacedBy(LcSize.groupGap)
    ) {
      if (dashboard != null) {
        item(span = { GridItemSpan(maxLineSpan) }) {
          BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 540.dp) {
              Row(horizontalArrangement = Arrangement.spacedBy(LcSize.groupGap)) {
                SourceCard(SnapshotComparisonSide.LEFT, dashboard.left, Modifier.weight(1f))
                SourceCard(SnapshotComparisonSide.RIGHT, dashboard.right, Modifier.weight(1f))
              }
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(LcSize.groupGap)) {
                SourceCard(SnapshotComparisonSide.LEFT, dashboard.left, Modifier.fillMaxWidth())
                SourceCard(SnapshotComparisonSide.RIGHT, dashboard.right, Modifier.fillMaxWidth())
              }
            }
          }
        }
      }
      if (rows.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }) {
          Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), Alignment.Center) {
            if (result == ComparisonResult.Loading || dashboard == null) {
              CircularProgressIndicator()
            } else if (canCompare && result !is ComparisonResult.Rows) {
              TextButton(
                text = stringResource(R.string.comparison_start),
                onClick = ::compareSelectedItems,
                colors = ButtonDefaults.textButtonColorsPrimary()
              )
            } else {
              Text(
                stringResource(if (result is ComparisonResult.Rows) R.string.snapshot_empty_list_title else R.string.comparison_hint),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.body2
              )
            }
          }
        }
      }
      items(rows.size) { index ->
        val item = rows[index]
        val icon = icons[item.packageName]
        val data = remember(item, icon) {
          buildSnapshotItemDisplayData(
            BuildSnapshotItemDisplayDataUseCase.Request(
              item = item,
              cardPresentation = SnapshotItemCardPresentation.Normal,
              iconSource = icon,
              showUpdateTime = false,
              isApexPackage = false,
              animateStateIndicator = false,
              tintChangedAbiBadge = false,
              highlightDiffColor = null,
              emphasizeDiffs = false,
              highlightText = ""
            )
          )
        }
        Card(
          modifier = Modifier.fillMaxWidth().semantics { contentDescription = data.contentDescription },
          cornerRadius = LcSize.cardRadius,
          showIndication = true,
          onClick = {
            viewLifecycleOwner.lifecycleScope.launch { requireContext().launchSnapshotDetail(viewLifecycleOwner, item) }
          }
        ) { SnapshotListRow(data) }
      }
    }
  }

  @Composable
  private fun SourceCard(side: SnapshotComparisonSide, state: ComparisonDashboardSideState, modifier: Modifier) {
    val label = stringResource(if (side == SnapshotComparisonSide.LEFT) R.string.comparison_first else R.string.comparison_second)
    Card(
      modifier = modifier.testTag("comparison_" + side.name),
      cornerRadius = LcSize.cardRadius,
      showIndication = true,
      onClick = { pickerSide = side }
    ) {
      Column(Modifier.fillMaxWidth().padding(LcSize.pageInset), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          Text(label, modifier = Modifier.weight(1f), style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
          if (state.dashboardCountTimestamp != null) {
            val count = state.appsCountText.toIntOrNull() ?: 0
            Text(
              pluralStringResource(R.plurals.snapshot_time_node_apps_count, count, count),
              style = MiuixTheme.textStyles.footnote1,
              color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
          }
          Icon(rememberSymbolPainter(MiuixIcons.Symbol.ExpandList), null, modifier = Modifier.size(20.dp))
        }
        Text(state.timestampText, style = MiuixTheme.textStyles.main, color = MiuixTheme.colorScheme.primary)
      }
    }
  }

  private fun parseIntent(intent: Intent) {
    when (val result = ComparisonShareIntentParser.parse(intent)) {
      ComparisonShareIntentParser.Result.None -> Unit

      ComparisonShareIntentParser.Result.InvalidSharedItems -> {
        requireContext().showToast(R.string.album_item_comparison_invalid_shared_items)
      }

      is ComparisonShareIntentParser.Result.PackagePair -> {
        result.leftUri?.let {
          viewModel.selectArchive(SnapshotComparisonSide.LEFT, it)
        }
        result.rightUri?.let {
          viewModel.selectArchive(SnapshotComparisonSide.RIGHT, it)
        }
        repeat(result.invalidItemCount) {
          requireContext().showToast(R.string.album_item_comparison_invalid_shared_items)
        }
        compareSelectedItems()
      }
    }
  }

  private fun compareSelectedItems() {
    viewModel.compare(resources.getDimensionPixelSize(R.dimen.lib_detail_icon_size))
  }

  private suspend fun renderComparison(result: ComparisonResult) {
    when (result) {
      ComparisonResult.Loading, ComparisonResult.Idle, is ComparisonResult.Rows -> Unit

      is ComparisonResult.Failed -> {
        requireContext().showToast(if (result.insufficientSpace) R.string.toast_not_enough_storage_space else R.string.album_item_comparison_invalid_compare)
        viewModel.dismiss(result)
      }

      is ComparisonResult.PairReady -> {
        val plan = result.plan
        if (plan.requiresDifferentPackageConfirmation) return
        requireContext().launchSnapshotDetail(
          viewLifecycleOwner,
          viewModel.buildSnapshotPairDiff(plan.left.snapshotItem, plan.right.snapshotItem),
          getIconsCombo(plan.left.icon, plan.right.icon)
        )
        viewModel.dismiss(result)
      }
    }
  }

  private fun getIconsCombo(leftIconOrigin: Bitmap, rightIconOrigin: Bitmap): Bitmap {
    val iconSize = resources.getDimensionPixelSize(R.dimen.lib_detail_icon_size)
    val leftIcon = Bitmap.createBitmap(leftIconOrigin, 0, 0, leftIconOrigin.width / 2, leftIconOrigin.height)
    val rightIcon = Bitmap.createBitmap(rightIconOrigin, rightIconOrigin.width / 2, 0, rightIconOrigin.width / 2, rightIconOrigin.height)
    val comboIcon = createBitmap(iconSize, iconSize)
    val isSameIcon = leftIconOrigin.sameAs(rightIconOrigin)

    Canvas(comboIcon).apply {
      drawBitmap(leftIcon, 0f, 0f, null)
      drawBitmap(rightIcon, iconSize / 2f, 0f, null)
      if (!isSameIcon) {
        drawLine(
          iconSize / 2f,
          0f,
          iconSize / 2f,
          iconSize.toFloat(),
          Paint().apply {
            color = requireContext().getColorByAttr(android.R.attr.textColorPrimary)
            strokeWidth = 2f * resources.displayMetrics.density
          }
        )
      }
    }
    return comboIcon
  }
}

private const val DEFAULT_DASHBOARD_APPS_COUNT = "0"
