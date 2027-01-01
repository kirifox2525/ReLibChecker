package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.res.Configuration
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.view.ContextThemeWrapper
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.core.view.children
import androidx.core.view.descendants
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.action.AppInstalledTimeDisplayData
import com.absinthe.libchecker.domain.app.detail.model.AppBundleDisplayData
import com.absinthe.libchecker.domain.app.detail.model.AppBundleItem
import com.absinthe.libchecker.domain.app.detail.model.AppInstallSourceBottomSheetDisplay
import com.absinthe.libchecker.domain.app.detail.model.AppInstallSourceItemContent
import com.absinthe.libchecker.domain.app.detail.model.AppInstallSourceItemDisplay
import com.absinthe.libchecker.domain.app.detail.ui.DetailFeatureListController
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotTitleDisplayData
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotTitlePackageSizeData
import com.absinthe.libchecker.domain.snapshot.detail.ui.view.SnapshotPackageChangeView
import com.absinthe.libchecker.domain.snapshot.detail.ui.view.SnapshotTitleView
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import com.absinthe.libchecker.ui.app.BottomSheetRecyclerView
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.utils.dex.DexOptimizationReader.DexFileOptimizationInfo
import com.absinthe.libchecker.view.app.AppIconPlaceholder
import com.absinthe.libchecker.view.app.BottomSheetScaffoldView
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class SharedDetailViewsInstrumentedTest {
  @get:org.junit.Rule val compose = createEmptyComposeRule()
  private val instrumentation = InstrumentationRegistry.getInstrumentation()

  @Test
  fun rebindingFeaturesDoesNotLeaveDiscardedListsSubscribed() = instrumentation.runOnMainSync {
    val context = ContextThemeWrapper(instrumentation.targetContext, R.style.AppTheme)
    val header = FrameLayout(context).apply {
      layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }
    val features = DetailFeatureListController(header) {}
    features.attachWithAnimation()
    repeat(3) {
      val previous = header.children.filterIsInstance<RecyclerView>().single()
      features.reset()
      features.attachWithAnimation()
      val current = header.children.filterIsInstance<RecyclerView>().single()
      assertTrue("Discarded feature lists must unsubscribe from the shared adapter", previous === current || previous.adapter == null)
    }
  }

  @Test
  fun bundleTitleAndChartAreCenteredAcrossTheFullSheet() = withWindow { activity ->
    val context = ContextThemeWrapper(instrumentation.targetContext, R.style.AppTheme)
    var opened: AppBundleItem? = null
    val sheet = AppBundleBottomSheetView(context) { opened = it }
    val item = AppBundleItem("base.apk", "Base APK", "125 MB", 1.0, "100.0%", "base.apk, 125 MB", File(context.applicationInfo.sourceDir))
    activity.setContentView(sheet)
    sheet.bind(AppBundleDisplayData(listOf(item), "125 MB"))
    sheet.measureAndLayout(360.dp)
    val title = sheet.getHeaderView().title
    val sharedTitle = BottomSheetScaffoldView(context).getHeaderView().title
    assertEquals(sharedTitle.textSize, title.textSize, 0f)
    assertEquals(sharedTitle.typeface, title.typeface)
    assertEquals(sharedTitle.paint.isFakeBoldText, title.paint.isFakeBoldText)
    val titleBounds = Rect(0, 0, title.width, title.height)
    sheet.offsetDescendantRectToMyCoords(title, titleBounds)
    val titleLayout = title.layout
    val titleCenterX = titleBounds.left + title.totalPaddingLeft + (titleLayout.getLineLeft(0) + titleLayout.getLineRight(0)) / 2f
    assertEquals(sheet.width / 2f, titleCenterX, 1f)
    val chart = sheet.descendants.filterIsInstance<AppBundleSizeChart>().single()
    val bounds = Rect(0, 0, chart.width, chart.height)
    sheet.offsetDescendantRectToMyCoords(chart, bounds)
    assertTrue(bounds.width() > 0)
    assertEquals(sheet.width / 2f, bounds.exactCenterX(), 1f)
    assertTrue(sheet.descendants.filterIsInstance<AppBundleItemView>().single().performClick())
    assertEquals(item, opened)
  }

  @Test
  fun bundleSizesUseTheSheetDisplayDensity() = withWindow { activity ->
    val base = instrumentation.targetContext
    val config = Configuration(base.resources.configuration).apply {
      densityDpi = if (densityDpi >= 240) 160 else 320
      fontScale = 1f
    }
    val context = ContextThemeWrapper(base.createConfigurationContext(config), R.style.AppTheme)
    val sheet = AppBundleBottomSheetView(context) {}
    val item = AppBundleItem("base.apk", "Base APK", "1 MB", 1.0, "100%", "base.apk")
    activity.setContentView(sheet)
    sheet.bind(AppBundleDisplayData(listOf(item), "1 MB"))
    val density = context.resources.displayMetrics.density
    sheet.measureAndLayout((360 * density).toInt())
    val chart = sheet.descendants.filterIsInstance<AppBundleSizeChart>().single()
    val row = sheet.descendants.filterIsInstance<AppBundleItemView>().single()
    assertTrue(chart.height >= 32 * density)
    assertEquals(sheet.width - (32 * density).toInt(), chart.width)
    assertEquals(sheet.width, row.width)
  }

  @Test
  fun bundleSheetReflowsAtItsMeasuredWidthAndKeepsTheChartStillWhenFilesScroll() {
    val base = instrumentation.targetContext
    withWindow { activity ->
      val config = Configuration(base.resources.configuration).apply { fontScale = 1.5f }
      val context = ContextThemeWrapper(base.createConfigurationContext(config), R.style.AppTheme)
      var opened: AppBundleItem? = null
      val sheet = AppBundleBottomSheetView(context) { opened = it }.apply { layoutDirection = View.LAYOUT_DIRECTION_LTR }
      val items = List(20) { index ->
        val name = "split_dynamic_feature_navigation_and_downloads.config.language_$index.apk"
        AppBundleItem(name, "Resources", "12.5 MB", 0.05, "5.0%", "$name, 12.5 MB", File(context.cacheDir, name))
      }
      activity.setContentView(sheet)
      sheet.bind(AppBundleDisplayData(items, "250 MB"))
      fun layoutAt(width: Int) {
        sheet.measure(
          View.MeasureSpec.makeMeasureSpec(width.dp, View.MeasureSpec.EXACTLY),
          View.MeasureSpec.makeMeasureSpec(480.dp, View.MeasureSpec.AT_MOST)
        )
        sheet.layout(0, 0, sheet.measuredWidth, sheet.measuredHeight)
        val title = sheet.getHeaderView().title
        val lineCenter = (title.layout.getLineLeft(0) + title.layout.getLineRight(0)) / 2f
        assertEquals(sheet.width / 2f, sheet.boundsOf(title).left + title.totalPaddingLeft + lineCenter, 1f)
      }
      fun chartBounds() = sheet.boundsOf(sheet.descendants.filterIsInstance<AppBundleSizeChart>().single())
      fun fileRows() = sheet.descendants.filterIsInstance<AppBundleItemView>()
      fun assertStacked() {
        val chart = chartBounds()
        assertEquals(sheet.width / 2f, chart.exactCenterX(), 1f)
        assertTrue("The file list should follow the chart on a narrow sheet", chart.bottom <= sheet.boundsOf(fileRows().first()).top)
      }

      layoutAt(360)
      assertStacked()
      layoutAt(640)
      val chart = chartBounds()
      val files = sheet.descendants.filterIsInstance<BottomSheetRecyclerView>().single()
      val viewport = sheet.boundsOf(files)
      assertTrue("Chart and files must sit side by side", chart.right <= viewport.left && chart.top < viewport.bottom && viewport.top < chart.bottom)
      assertTrue(fileRows().first().height > 0)
      assertTrue(files.canScrollVertically(1))
      files.scrollBy(0, 20 * files.height)
      assertTrue(files.canScrollVertically(-1))
      assertEquals("Scrolling the file column must leave the chart in place", chart, chartBounds())
      val selected = items.last()
      assertTrue(fileRows().single { it.contentDescription == selected.contentDescription }.performClick())
      assertEquals(selected, opened)

      files.scrollBy(0, -20 * files.height)
      layoutAt(360)
      assertStacked()
    }
  }

  private fun withWindow(block: (TrackActivity) -> Unit) {
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      scenario.onActivity { block(it) }
    }
  }

  @Test
  fun bundleRowRebindKeepsSizeAndClickTargetInSync() {
    val opened = mutableListOf<AppBundleItem>()
    val item = AppBundleItem("base.apk", "Base APK", "75 MB", 0.75, "75%", "base.apk, 75 MB", File("base.apk"))
    val split = item.copy(nameText = "split_dynamic_feature_navigation_and_downloads.config.language_01.apk", sizeText = "25 MB", fraction = 0.25, percentText = "25%", sourceFile = File("split.apk"))
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      lateinit var row: AppBundleItemView
      scenario.onActivity { activity ->
        val config = Configuration(activity.resources.configuration).apply {
          fontScale = 1.5f
          uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
        }
        row = AppBundleItemView(activity.createConfigurationContext(config)) { opened.add(it) }
        activity.setContentView(row, ViewGroup.LayoutParams(272.dp, ViewGroup.LayoutParams.WRAP_CONTENT))
        row.bind(item)
      }
      compose.onNodeWithTag("bundle_file_base.apk").performClick()
      compose.runOnIdle { row.bind(split) }
      compose.onNodeWithText(item.nameText).assertDoesNotExist()
      val name = compose.onNodeWithText(split.nameText, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInWindow
      val size = compose.onNodeWithText("25 MB", substring = true, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInWindow
      assertTrue(name.bottom <= size.top)
      compose.onNodeWithTag("bundle_file_${split.nameText}").performClick()
      compose.runOnIdle { row.bind(split.copy(sourceFile = null)) }
      compose.onNodeWithTag("bundle_file_${split.nameText}").assertHasNoClickAction()
      assertEquals(listOf(item, split), opened)
    }
  }

  @Test
  fun snapshotMessagesKeepGeometryInPage() = instrumentation.runOnMainSync {
    val context = ContextThemeWrapper(instrumentation.targetContext, R.style.AppTheme)
    listOf(
      Pair(R.drawable.ic_yes, R.string.snapshot_detail_new_install_title),
      Pair(R.drawable.ic_no, R.string.snapshot_detail_deleted_title)
    ).forEach { (icon, message) ->
      val page = FrameLayout(context).apply { addView(SnapshotPackageChangeView(context, icon, message)) }
      page.let { parent ->
        parent.measureAndLayout()
        val state = parent.children.filterIsInstance<SnapshotPackageChangeView>().single()
        val image = state.getChildAt(0)
        val text = state.getChildAt(1) as TextView
        assertEquals(context.getString(message), text.text)
        assertEquals(150.dp, image.width)
        assertEquals(state.width / 8, state.paddingTop)
        assertEquals(state.width / 2f, image.left + image.width / 2f, 0.5f)
        assertEquals(image.bottom + 16.dp, text.top)
        assertEquals(text.bottom + state.paddingBottom, state.height)
      }
    }
  }

  @Test
  fun installSectionsKeepCardBoundsCopyAndHiddenHeight() = withSourceSheet { sheet ->
    compose.runOnIdle {
      sheet.bind(AppInstallSourceBottomSheetDisplay(null, null, AppInstalledTimeDisplayData("2024", "2026"), DexFileOptimizationInfo("speed", "install"))) {}
    }
    val time = compose.onNodeWithTag("install_time")
    val dex = compose.onNodeWithTag("dexopt")
    assertEquals(time.fetchSemanticsNode().size.width, dex.fetchSemanticsNode().size.width)
    time.performSemanticsAction(SemanticsActions.OnLongClick)
    dex.performScrollTo().performSemanticsAction(SemanticsActions.OnLongClick)
    compose.runOnIdle { sheet.clearSource() }
    time.assertDoesNotExist()
    dex.assertDoesNotExist()
  }

  @Test
  fun installSourceScrollsToDexoptWithFixedHeaderInShortWindows() = withSourceSheet { sheet ->
    val unknown = AppInstallSourceItemContent.Status(null, "Unknown", "Shell or uninstalled app")
    compose.runOnIdle {
      sheet.bind(
        AppInstallSourceBottomSheetDisplay(
          AppInstallSourceItemDisplay("Requester", unknown, "Requester, Unknown", null),
          AppInstallSourceItemDisplay("Installer", unknown, "Installer, Unknown", null),
          AppInstalledTimeDisplayData("2024", "2026"),
          DexFileOptimizationInfo("speed-profile", "bg-dexopt")
        )
      ) {}
    }
    val dex = compose.onNodeWithText("bg-dexopt")
    val initial = dex.fetchSemanticsNode().positionInRoot.y
    dex.performScrollTo().assertIsDisplayed()
    val after = dex.fetchSemanticsNode().positionInRoot.y
    assertTrue("Dexopt must scroll into view: $initial -> $after", after < initial)
    compose.onNodeWithTag("requester").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun installSourceDefaultIconUsesSystemIconPlaceholder() = withSourceSheet { sheet ->
    fun bind(content: AppInstallSourceItemContent) = compose.runOnIdle {
      sheet.bind(AppInstallSourceBottomSheetDisplay(null, AppInstallSourceItemDisplay("Title", content, "Description", null), null, null)) {}
    }
    val unknown = AppInstallSourceItemContent.Status(null, "Unknown", "Shell or uninstalled app")
    val placeholder = compose.onNodeWithTag("source_icon_${AppIconPlaceholder.resourceId}", useUnmergedTree = true)
    bind(unknown)
    placeholder.assertIsDisplayed()
    bind(AppInstallSourceItemContent.ShizukuPrompt("Shizuku", "Usage", "Grant permission"))
    placeholder.assertDoesNotExist()
    compose.onNodeWithText("Grant permission", substring = true).assertIsDisplayed()
    val logo = com.absinthe.lc.rulesbundle.R.drawable.ic_lib_android
    bind(AppInstallSourceItemContent.Status(logo, "Factory", "System image"))
    compose.onNodeWithTag("source_icon_$logo", useUnmergedTree = true).assertIsDisplayed()
    bind(unknown)
    placeholder.assertIsDisplayed()
    compose.onNodeWithText("Factory").assertDoesNotExist()
  }

  private fun withSourceSheet(check: (AppInstallSourceBottomSheetView) -> Unit) {
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      lateinit var sheet: AppInstallSourceBottomSheetView
      scenario.onActivity { activity ->
        sheet = AppInstallSourceBottomSheetView(activity)
        val host = ComposeView(activity)
        activity.setContentView(host, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 260.dp))
        host.setLibCheckerContent(GlobalContext.get().get()) {
          sheet.Content(Modifier.fillMaxWidth())
        }
      }
      check(sheet)
    }
  }

  @Test
  fun featureLabelViewUsesFitXyScaleType() = instrumentation.runOnMainSync {
    val context = ContextThemeWrapper(instrumentation.targetContext, R.style.AppTheme)
    val view = FeatureLabelView(context)
    assertEquals(ImageView.ScaleType.FIT_XY, view.scaleType)
  }

  @Test
  fun snapshotTitleKeepsTextAccessibilityAndCopyPolicyWhenRebound() = instrumentation.runOnMainSync {
    val context = ContextThemeWrapper(instrumentation.targetContext, R.style.AppTheme)
    val title = SnapshotTitleView(context)
    val data = SnapshotTitleDisplayData(
      "App",
      "com.example.app",
      "1 → 2",
      SnapshotTitlePackageSizeData("10 MB → 12 MB", 5),
      "Target: 35 → 37"
    )
    title.render(data)
    title.measureAndLayout()
    assertEquals(data.appName, title.appNameView.text.toString())
    assertEquals(data.packageName, title.packageNameView.text.toString())
    assertEquals(data.versionInfo, title.versionInfoView.text.toString())
    assertEquals(data.packageSize!!.text, title.packageSizeView.text.toString())
    assertEquals(data.apis, title.apisView.text.toString())
    assertEquals(data.appName, title.getChildAt(0).contentDescription)
    val primaryTextViews = listOf(title.appNameView, title.packageNameView, title.versionInfoView)
    assertTrue(primaryTextViews.all { it.isLongClickable })
    assertTrue(title.versionInfoView.bottom <= title.apisView.top)
    assertTrue(title.apisView.bottom <= title.packageSizeView.top)
    assertEquals(title.versionInfoView.left, title.apisView.left)
    assertEquals(title.apisView.left, title.packageSizeView.left)
    val icon = title.getChildAt(0)
    assertTrue(kotlin.math.abs(icon.top + icon.height / 2 - (title.appNameView.top + title.packageNameView.bottom) / 2) <= 1)
    title.render(data.copy(packageSize = null, apis = ""))
    assertEquals(View.GONE, title.packageSizeView.visibility)
    assertEquals(View.GONE, title.apisView.visibility)
    title.render(data)
    assertTrue(primaryTextViews.all { it.isLongClickable })
  }

  private val Int.dp: Int get() = (this * instrumentation.targetContext.resources.displayMetrics.density + 0.5f).toInt()

  private fun ViewGroup.boundsOf(child: View) = Rect(0, 0, child.width, child.height).also {
    offsetDescendantRectToMyCoords(child, it)
  }

  private fun View.measureAndLayout(width: Int = 1080) {
    measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
    layout(0, 0, measuredWidth, measuredHeight)
  }
}
