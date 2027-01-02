package com.absinthe.libchecker.domain.snapshot.detail.ui

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.SimpleItemAnimator
import com.absinthe.libchecker.R
import com.absinthe.libchecker.annotation.ACTIVITY
import com.absinthe.libchecker.annotation.DEX
import com.absinthe.libchecker.annotation.LibType
import com.absinthe.libchecker.annotation.METADATA
import com.absinthe.libchecker.annotation.NATIVE
import com.absinthe.libchecker.annotation.PERMISSION
import com.absinthe.libchecker.annotation.PROVIDER
import com.absinthe.libchecker.annotation.RECEIVER
import com.absinthe.libchecker.annotation.SERVICE
import com.absinthe.libchecker.compat.IntentCompat
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.constant.options.SnapshotOptions
import com.absinthe.libchecker.databinding.ActivitySnapshotDetailBinding
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailDiffTextStyle
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailItemDisplayData
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotReportExportTarget
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotTitleDisplayData
import com.absinthe.libchecker.domain.snapshot.detail.model.buildSnapshotDetailReportHeader
import com.absinthe.libchecker.domain.snapshot.detail.model.chooseSnapshotReportExportTarget
import com.absinthe.libchecker.domain.snapshot.detail.presentation.SnapshotDetailViewModel
import com.absinthe.libchecker.domain.snapshot.detail.ui.adapter.SnapshotDetailAdapter
import com.absinthe.libchecker.domain.snapshot.detail.ui.adapter.SnapshotDetailRow
import com.absinthe.libchecker.domain.snapshot.detail.ui.adapter.interactionPolicy
import com.absinthe.libchecker.domain.snapshot.detail.usecase.BuildSnapshotTitleDisplayDataUseCase
import com.absinthe.libchecker.domain.snapshot.detail.usecase.CreateSnapshotReportShareUriUseCase
import com.absinthe.libchecker.domain.snapshot.display.incompleteMessage
import com.absinthe.libchecker.domain.snapshot.model.SnapshotDiffItem
import com.absinthe.libchecker.domain.snapshot.model.SnapshotPackageIconSource
import com.absinthe.libchecker.ui.app.CheckPackageOnResumingActivity
import com.absinthe.libchecker.ui.components.DetailPage
import com.absinthe.libchecker.ui.components.EmptyState
import com.absinthe.libchecker.ui.home.HomeTopBarAction
import com.absinthe.libchecker.ui.home.HomeTopBarPageConfig
import com.absinthe.libchecker.ui.navigation.launchDetailPage
import com.absinthe.libchecker.ui.navigation.launchLibReferencePage
import com.absinthe.libchecker.ui.navigation.showLibraryDetail
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.utils.Telemetry
import com.absinthe.libchecker.utils.extensions.applySystemBarsPadding
import com.absinthe.libchecker.utils.extensions.copyToClipboard
import com.absinthe.libchecker.utils.extensions.unsafeLazy
import com.absinthe.libchecker.utils.showToast
import com.absinthe.libraries.utils.utils.AntiShakeUtils
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import timber.log.Timber
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

const val EXTRA_ICON = "EXTRA_ICON"

class SnapshotDetailActivity : CheckPackageOnResumingActivity<ActivitySnapshotDetailBinding>() {
  private val detailPage = DetailPage()

  override fun inflateBinding(inflater: LayoutInflater) = ActivitySnapshotDetailBinding.inflate(inflater)

  private lateinit var entity: SnapshotDiffItem
  private lateinit var snapshotTitleDisplayData: SnapshotTitleDisplayData
  private val createSnapshotReportShareUri: CreateSnapshotReportShareUriUseCase by inject()

  private val legacyDetail by lazy { viewModel.legacyDetail }
  private val adapter by lazy {
    SnapshotDetailAdapter(::showSnapshotDetailLibraryDialog, legacyDetail)
  }
  private val viewModel: SnapshotDetailViewModel by viewModel()
  private val buildSnapshotTitleDisplayData: BuildSnapshotTitleDisplayDataUseCase by inject()
  private val _icon by unsafeLazy {
    IntentCompat.getParcelableExtra<Bitmap>(
      intent,
      EXTRA_ICON
    )
  }

  override fun requirePackageName() = if (::entity.isInitialized) {
    entity.packageName.takeIf { it.contains("/").not() }
  } else {
    null
  }

  override fun onApplyContentWindowInsets() {
    binding.root.applySystemBarsPadding(left = true, top = false, right = true)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    lifecycleScope.launch {
      val loaded = viewModel.loadPayload(intent.getStringExtra(EXTRA_PAYLOAD_ID))
      if (loaded == null) {
        showToast(R.string.toast_cant_open_app)
        finish()
        return@launch
      }
      entity = loaded
      val diffTextStyle = buildDiffTextStyle()
      val sectionStyle = if (legacyDetail) {
        diffTextStyle.copy(
          highlightColor = null,
          emphasizeDiffs = false,
          arrowColor = diffTextStyle.arrowColor,
          metricDeltaColor = diffTextStyle.metricDeltaColor
        )
      } else {
        diffTextStyle
      }
      viewModel.show(entity, sectionStyle)
      initView(diffTextStyle)
    }
  }

  private fun initView(diffTextStyle: SnapshotDetailDiffTextStyle) {
    detailPage.install(
      root = binding.root,
      header = binding.snapshotTitle,
      body = binding.detailBody,
      appearance = appearanceSettings,
      onBack = ::finish,
      config = {
        HomeTopBarPageConfig(
          actions = listOf(
            HomeTopBarAction(
              id = R.id.report_generate,
              symbol = MiuixIcons.Symbol.Document,
              contentDescriptionRes = R.string.snapshot_generate_text_report,
              testTag = "snapshot_generate_report",
              onClick = ::generateReport
            )
          )
        )
      }
    )
    binding.apply {
      list.apply {
        adapter = this@SnapshotDetailActivity.adapter
        applySystemBarsPadding(bottom = true)
        (itemAnimator as SimpleItemAnimator).supportsChangeAnimations = false
      }

      snapshotTitleDisplayData = buildSnapshotTitleDisplayData(
        BuildSnapshotTitleDisplayDataUseCase.Request(
          item = entity,
          formatSplitPackageName = true,
          diffTextStyle = diffTextStyle
        )
      )
      bindSnapshotIcon()
      snapshotTitle.setLibCheckerContent(appearanceSettings) {
        SnapshotDetailHeader(snapshotTitleDisplayData, detailPage.icon, legacyDetail) {
          lifecycleScope.launch {
            val lcItem = viewModel.getAppListItem(entity.packageName) ?: return@launch
            launchDetailPage(lcItem)
          }
        }
      }
      detailPage.title = snapshotTitleDisplayData.appName.toString()
    }

    val warning = entity.incompleteMessage
    if (warning != null) {
      binding.activitiesIncomplete.setLibCheckerContent(appearanceSettings) {
        Text(
          stringResource(warning),
          modifier = Modifier.padding(horizontal = LcSize.pageInset, vertical = 8.dp),
          color = MiuixTheme.colorScheme.onSurfaceSecondary,
          style = MiuixTheme.textStyles.body2
        )
      }
    }
    adapter.stateView = ComposeView(this).apply {
      layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
      setLibCheckerContent(appearanceSettings) {
        val change = when {
          entity.newInstalled -> R.string.snapshot_detail_new_install_title
          entity.deleted -> R.string.snapshot_detail_deleted_title
          else -> null
        }
        val fallback = if (entity.otherDetailsIncomplete) R.string.snapshot_no_visible_changes else R.string.snapshot_empty_list_title
        val message = listOfNotNull(change, warning).ifEmpty { listOf(fallback) }.joinToString("\n") { context.getString(it) }
        EmptyState(message = message)
      }
    }
    adapter.isStateViewEnable = entity.newInstalled || entity.deleted
    adapter.setOnItemClickListener { _, view, position ->
      when (val row = adapter.itemAt(position)) {
        is SnapshotDetailRow.Header -> {
          adapter.toggleSectionAt(position)
          return@setOnItemClickListener
        }

        is SnapshotDetailRow.Item -> {
          if (!row.interactionPolicy(entity.packageName).opensDetail) {
            return@setOnItemClickListener
          }
          if (AntiShakeUtils.isInvalidClick(view)) {
            return@setOnItemClickListener
          }
          val item = row.displayData.item
          lifecycleScope.launch {
            val lcItem = viewModel.getAppListItem(entity.packageName) ?: return@launch
            launchDetailPage(
              item = lcItem,
              refName = item.name,
              refType = item.itemType
            )
          }
        }

        null -> return@setOnItemClickListener
      }
    }
    adapter.setOnItemLongClickListener { _, _, position ->
      when (val row = adapter.itemAt(position)) {
        is SnapshotDetailRow.Item -> {
          val policy = row.interactionPolicy(entity.packageName)
          if (!policy.opensReference) {
            return@setOnItemLongClickListener false
          }
          val item = row.displayData.item
          launchLibReferencePage(item.name, policy.referenceLabel, item.itemType, null)
          true
        }

        else -> false
      }
    }

    viewModel.sections.filterNotNull().onEach { content ->
      content.forEach { section ->
        recordDetailComponentCount(section.type, section.items.size)
      }
      binding.activitiesIncomplete.isVisible = warning != null && content.isNotEmpty()
      adapter.isStateViewEnable = content.isEmpty()
      adapter.submitSections(content)
    }.launchIn(lifecycleScope)
  }

  private fun buildDiffTextStyle(): SnapshotDetailDiffTextStyle {
    val colors = if (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES) darkColorScheme() else lightColorScheme()
    return SnapshotDetailDiffTextStyle(
      highlightColor = if ((viewModel.options and SnapshotOptions.DIFF_HIGHLIGHT) > 0) {
        colors.primary.toArgb()
      } else {
        null
      },
      emphasizeDiffs = (viewModel.options and SnapshotOptions.DIFF_EMPHASIS) > 0,
      arrowColor = colors.onSurface.toArgb(),
      metricDeltaColor = colors.onSurface.toArgb()
    )
  }

  private fun recordDetailComponentCount(@LibType type: Int, count: Int) {
    Telemetry.recordEvent(
      Constants.Event.SNAPSHOT_DETAIL_COMPONENT_COUNT,
      mapOf(getTelemetryComponentName(type) to count.toLong())
    )
  }

  private fun getTelemetryComponentName(@LibType type: Int): String {
    return when (type) {
      NATIVE -> "Native"
      SERVICE -> "Service"
      ACTIVITY -> "Activity"
      RECEIVER -> "Receiver"
      PROVIDER -> "Provider"
      PERMISSION -> "Permission"
      METADATA -> "Metadata"
      DEX -> "Package"
      else -> "Unknown"
    }
  }

  private fun bindSnapshotIcon() {
    val snapshotIcon = _icon?.takeIf { entity.packageName.contains("/") }
    if (snapshotIcon != null) {
      detailPage.icon = snapshotIcon
      return
    }
    lifecycleScope.launch {
      val source = viewModel.iconSource(entity.packageName)
      detailPage.icon = (source as? SnapshotPackageIconSource.InstalledPackage)?.packageInfo
    }
  }

  private fun generateReport() {
    val sb = StringBuilder()
    sb.append(buildSnapshotDetailReportHeader(snapshotTitleDisplayData))
    entity.incompleteMessage?.let { sb.appendLine(getString(it)) }
    sb.appendLine()
    sb.append(adapter.reportText())
    val report = sb.toString()
    when (chooseSnapshotReportExportTarget(report)) {
      SnapshotReportExportTarget.CLIPBOARD -> {
        copyToClipboard(report)
      }

      SnapshotReportExportTarget.TEXT_FILE -> shareReportFile(report)
    }
  }

  private fun shareReportFile(report: String) {
    lifecycleScope.launch {
      val reportUriResult = createSnapshotReportShareUri(report)

      reportUriResult.onSuccess { reportUri ->
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_STREAM, reportUri)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.app_info_share)))
      }.onFailure {
        Timber.e(it, "Failed to share snapshot report")
        showToast(R.string.snapshot_report_share_failed)
      }
    }
  }
}

private fun SnapshotDetailActivity.showSnapshotDetailLibraryDialog(
  displayData: SnapshotDetailItemDisplayData
) {
  val item = displayData.item
  supportFragmentManager.showLibraryDetail(item.name, item.itemType, displayData.ruleChip?.regexName)
}
