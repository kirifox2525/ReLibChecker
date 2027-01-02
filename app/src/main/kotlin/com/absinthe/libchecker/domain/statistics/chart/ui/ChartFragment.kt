package com.absinthe.libchecker.domain.statistics.chart.ui

import android.graphics.Color
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.absinthe.libchecker.R
import com.absinthe.libchecker.api.ApiManager
import com.absinthe.libchecker.constant.AndroidVersions
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.databinding.FragmentPieChartBinding
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.domain.statistics.chart.model.StatisticDashboard
import com.absinthe.libchecker.domain.statistics.chart.presentation.ChartRenderRequest
import com.absinthe.libchecker.domain.statistics.chart.presentation.ChartRenderRequestKey
import com.absinthe.libchecker.domain.statistics.chart.presentation.ChartViewModel
import com.absinthe.libchecker.domain.statistics.chart.source.BaseChartDataSource
import com.absinthe.libchecker.domain.statistics.chart.source.ChartDataSourcePlan
import com.absinthe.libchecker.domain.statistics.chart.source.IAndroidSDKChart
import com.absinthe.libchecker.domain.statistics.chart.source.IChartDataSource
import com.absinthe.libchecker.domain.statistics.chart.source.IntegerFormatter
import com.absinthe.libchecker.domain.statistics.chart.source.impl.MarketDistributionChartDataSource
import com.absinthe.libchecker.domain.statistics.chart.ui.view.AsymmetricBarChartRenderer
import com.absinthe.libchecker.ui.base.BaseFragment
import com.absinthe.libchecker.ui.statistics.resolve
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.utils.OsUtils
import com.absinthe.libchecker.utils.Telemetry
import com.absinthe.libchecker.utils.extensions.copyToClipboard
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.Chart
import com.github.mikephil.charting.charts.HorizontalBarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import timber.log.Timber
import top.yukonga.miuix.kmp.theme.MiuixTheme

class ChartFragment :
  BaseFragment<FragmentPieChartBinding>(),
  OnChartValueSelectedListener {

  override fun inflateBinding(inflater: LayoutInflater) = FragmentPieChartBinding.inflate(inflater)

  private val viewModel: ChartViewModel by activityViewModel()
  private lateinit var chartView: ViewGroup
  private var dataSource: IChartDataSource<*>? = null
  private var dialog: ClassifyBottomSheetDialogFragment? = null
  private var showClassifyDialogJob: Job? = null
  private lateinit var chartDataRenderer: ChartDataRenderer
  private var currentChartRequestKey: ChartRenderRequestKey? = null
  private var committedChartRequestKey: ChartRenderRequestKey? = null
  private val appearance: AppearanceSettingsRepository by inject()
  private var dashboard by mutableStateOf<List<DashboardEntry>>(emptyList())
  private var barCount by mutableStateOf(0)
  private var market by mutableStateOf(false)
  private var foreground = Color.GRAY
  private var muted = Color.GRAY

  override fun init() {
    val host = FrameLayout(requireContext())
    chartDataRenderer = ChartDataRenderer(viewLifecycleOwner.lifecycleScope, host, viewModel::setLoadingProgress)
    chartView = generatePieChartView()
    committedChartRequestKey = null
    chartDataRenderer.showInitialChart(chartView)
    binding.root.setLibCheckerContent(appearance) {
      val selector by viewModel.statisticSelectorPlan.collectAsStateWithLifecycle()
      val detail by viewModel.detailAbiSwitch.collectAsStateWithLifecycle()
      val showDetail by viewModel.detailAbiSwitchVisibility.collectAsStateWithLifecycle()
      val progress by viewModel.loadingProgress.collectAsStateWithLifecycle()
      val time by viewModel.distributionLastUpdateTime.collectAsStateWithLifecycle()
      val colors = MiuixTheme.colorScheme
      LaunchedEffect(colors.onSurface, colors.onSurfaceSecondary) {
        updateChartColors(colors.onSurface.toArgb(), colors.onSurfaceSecondary.toArgb())
      }
      ChartPage(
        host = host,
        barCount = barCount,
        selector = selector,
        detail = detail.takeIf { showDetail },
        progress = remember(progress) { viewModel.createProgressPlan() },
        dashboard = dashboard,
        distribution = if (market) time.takeIf { it.isNotEmpty() }?.let(::getDistDashboardSubtitle).orEmpty() else null,
        onBack = { requireActivity().onBackPressedDispatcher.onBackPressed() },
        onSelect = viewModel::selectStatistic,
        onDetail = viewModel::setDetailAbiSwitch,
        onClassify = ::applyItemSelect,
        onCopy = { requireContext().copyToClipboard(ApiManager.ANDROID_VERSION_DISTRIBUTION_URL) },
        onEdit = {
          StatisticCatalogEditorBottomSheetDialogFragment().show(
            childFragmentManager,
            StatisticCatalogEditorBottomSheetDialogFragment::class.java.name
          )
        }
      )
    }
    viewLifecycleOwner.lifecycleScope.launch {
      viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.CREATED) {
        viewModel.chartRenderRequests.collect(::renderChart)
      }
    }
  }

  private fun updateChartColors(text: Int, secondary: Int) {
    foreground = text
    muted = secondary
    (chartView as? Chart<*>)?.apply {
      configureEmptyState()
      legend.textColor = text
      data?.setValueTextColor(text)
      if (this is PieChart) entryLabelColor = text
      if (this is BarChart) {
        xAxis.textColor = text
        axisLeft.textColor = text
        axisRight.textColor = text
      }
      invalidate()
    }
  }

  override fun onDestroyView() {
    (chartView as? Chart<*>)?.stopAnimations()
    dataSource = null
    dashboard = emptyList()
    market = false
    super.onDestroyView()
  }

  private fun renderChart(request: ChartRenderRequest) {
    context ?: return
    val plan = viewModel.createChartDataSourcePlan(request)
    val canContinueLoadingProgress = currentChartRequestKey
      ?.canContinueLoadingProgress(request.key) == true
    val shouldResetLoadingProgress = !canContinueLoadingProgress || !viewModel.isChartLoading
    currentChartRequestKey = request.key

    when (plan) {
      is ChartDataSourcePlan.Pie -> setChartData(::generatePieChartView, plan, request.key, shouldResetLoadingProgress)
      is ChartDataSourcePlan.Bar -> setChartData(::generateBarChartView, plan, request.key, shouldResetLoadingProgress)
    }
    Telemetry.recordEvent(
      Constants.Event.CHART,
      mapOf(Telemetry.Param.ITEM_ID to request.statistic.id)
    )
  }

  private fun setChartData(
    generateChartView: () -> PieChart,
    plan: ChartDataSourcePlan.Pie,
    requestKey: ChartRenderRequestKey,
    shouldResetLoadingProgress: Boolean
  ) {
    val newChartView = generateChartView()
    viewModel.setLoadingProgress(plan.initialLoadingProgress, allowDecrease = shouldResetLoadingProgress)
    val source = plan.dataSource
    chartDataRenderer.render(
      newChartView = newChartView,
      fillChart = source::fillChartView,
      commitChart = { preparedChart ->
        val currentChart = chartView as? PieChart
        if (currentChart != null && committedChartRequestKey?.statisticKey == requestKey.statisticKey) {
          currentChart.apply { updateFrom(preparedChart) }
        } else {
          preparedChart
        }
      }
    ) { committedChartView ->
      if (chartView !== committedChartView) committedChartView.animateEntrance()
      chartView = committedChartView
      committedChartRequestKey = requestKey
      dataSource = source
      completeChartRender(source)
    }
  }

  private fun setChartData(
    generateChartView: () -> BarChart,
    plan: ChartDataSourcePlan.Bar,
    requestKey: ChartRenderRequestKey,
    shouldResetLoadingProgress: Boolean
  ) {
    val newChartView = generateChartView()
    viewModel.setLoadingProgress(plan.initialLoadingProgress, allowDecrease = shouldResetLoadingProgress)
    val source = plan.dataSource
    chartDataRenderer.render(
      newChartView = newChartView,
      fillChart = source::fillChartView,
      commitChart = { preparedChart ->
        val currentChart = chartView as? BarChart
        if (currentChart != null && committedChartRequestKey?.statisticKey == requestKey.statisticKey) {
          currentChart.apply { updateFrom(preparedChart) }
        } else {
          preparedChart
        }
      }
    ) { committedChartView ->
      if (chartView !== committedChartView) committedChartView.animateEntrance()
      chartView = committedChartView
      committedChartRequestKey = requestKey
      dataSource = source
      completeChartRender(source)
    }
  }

  private fun completeChartRender(source: IChartDataSource<*>) {
    if (source is MarketDistributionChartDataSource) {
      viewModel.setDistributionLastUpdateTime(source.lastUpdateTime)
    }
    updateChartColors(foreground, muted)
    applyDashboardView()
  }

  override fun onNothingSelected() {
    Timber.d("Nothing selected")
  }

  override fun onValueSelected(e: Entry<*>, h: Highlight) {
    if (dialog != null || showClassifyDialogJob?.isActive == true) return
    if (dataSource is MarketDistributionChartDataSource) {
      (chartView as? Chart<*>)?.highlightValue(null)
      return
    }

    applyItemSelect(h.x.toInt())
  }

  private fun generatePieChartView(): PieChart {
    val colorOnSurface = foreground
    return PieChart(requireContext()).apply {
      layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT
      )
      dragDecelerationFrictionCoef = 0.95f
      description.isEnabled = false
      legend.apply {
        verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
        horizontalAlignment = Legend.LegendHorizontalAlignment.LEFT
        orientation = Legend.LegendOrientation.HORIZONTAL
        textColor = colorOnSurface
        xEntrySpace = 7f
        yEntrySpace = 0f
        isWordWrapEnabled = true
      }
      isUsePercentValuesEnabled = true
      setExtraOffsets(32f, 0f, 32f, 0f)
      entryLabelColor = colorOnSurface
      entryLabelTextSize = 11f
      configureEmptyState()
      onChartValueSelectedListener = this@ChartFragment
      holeColor = Color.TRANSPARENT
    }
  }

  private fun generateBarChartView(): HorizontalBarChart {
    val colorOnSurface = foreground
    return HorizontalBarChart(requireContext()).apply {
      renderer = AsymmetricBarChartRenderer(this)
      layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT
      )
      description.isEnabled = false
      legend.isEnabled = false
      isDragEnabled = true
      isDrawBordersEnabled = false
      isDrawGridBackgroundEnabled = false
      isFitBarsEnabled = true
      xAxis.apply {
        position = XAxis.XAxisPosition.BOTTOM
        isDrawGridLinesEnabled = false
        granularity = 1f
        textSize = 10f
        textColor = colorOnSurface
        isDrawLabelsEnabled = true
      }
      axisLeft.apply {
        valueFormatter = IntegerFormatter()
        isDrawGridLinesEnabled = false
        isDrawZeroLineEnabled = false
        textColor = colorOnSurface
      }
      axisRight.apply {
        valueFormatter = IntegerFormatter()
        isDrawGridLinesEnabled = false
        isDrawZeroLineEnabled = false
        textColor = colorOnSurface
      }
      maxVisibleCount = 50
      isDrawGridBackgroundEnabled = false
      isDrawBordersEnabled = false
      isDrawMarkersEnabled = false
      setExtraOffsets(12f, 0f, 24f, 0f)
      configureEmptyState()
      onChartValueSelectedListener = this@ChartFragment
    }
  }

  private fun Chart<*>.configureEmptyState() {
    val color = muted
    noDataText = getString(R.string.chart_no_data)
    loadingText = getString(R.string.loading)
    noDataTextColor = color
    noDataIconColor = ColorUtils.setAlphaComponent(color, 84)
  }

  private fun applyDashboardView() {
    barCount = (chartView as? BarChart)?.data?.entryCount ?: 0
    market = viewModel.currentStatistic?.dashboard == StatisticDashboard.ANDROID_DISTRIBUTION
    val source = dataSource as? BaseChartDataSource
    dashboard = if (!market && source != null && chartView is PieChart) {
      source.getChartSourceItems().map { (key, value) ->
        DashboardEntry(key, source.getLabelByXValue(requireContext(), key), value)
      }
    } else {
      emptyList()
    }
  }

  private fun applyItemSelect(x: Int) {
    if (dialog != null || showClassifyDialogJob?.isActive == true || viewModel.isChartLoading) return
    if (OsUtils.atLeastR()) {
      chartView.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }

    val source = dataSource ?: return
    val itemLabel = source.getLabelByXValue(requireContext(), x)
    val hasAndroidVersionSubtitle = source is IAndroidSDKChart
    val title = if (!hasAndroidVersionSubtitle) {
      viewModel.currentStatistic?.title?.resolve(requireContext()) ?: itemLabel
    } else {
      itemLabel
    }
    val subtitle = itemLabel.takeIf { !hasAndroidVersionSubtitle }

    showClassifyDialogJob = viewLifecycleOwner.lifecycleScope.launch {
      val state = viewModel.buildClassifyDialogState(source, x, title, subtitle)
      val hostActivity = activity
      if (!isAdded || hostActivity == null || dialog != null || source !== dataSource || hostActivity.supportFragmentManager.isStateSaved) {
        return@launch
      }

      viewModel.classifyDialogState = state
      dialog = ClassifyBottomSheetDialogFragment().also {
        it.setOnDismiss {
          this@ChartFragment.dialog = null
          (chartView as? Chart<*>)?.highlightValue(null)
        }
        it.show(
          hostActivity.supportFragmentManager,
          ClassifyBottomSheetDialogFragment::class.java.name
        )
      }
    }
  }

  private fun getDistDashboardSubtitle(time: String): String {
    var androidVersion = AndroidVersions.simpleVersions[Build.VERSION.SDK_INT] ?: Build.VERSION.RELEASE
    if (OsUtils.atLeastBaklava()) {
      val minor = Build.getMinorSdkVersion(Build.VERSION.SDK_INT_FULL)
      if (minor > 0) {
        androidVersion = androidVersion.plus(", minor $minor")
      }
    }
    return getString(R.string.android_dist_subtitle_format, time) + System.lineSeparator() + "API ${Build.VERSION.SDK_INT} (Android $androidVersion)"
  }
}
