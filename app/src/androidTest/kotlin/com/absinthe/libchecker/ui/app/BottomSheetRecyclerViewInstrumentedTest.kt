package com.absinthe.libchecker.ui.app

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.view.ContextThemeWrapper
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.absinthe.libchecker.R
import com.absinthe.libchecker.database.entity.LCItem
import com.absinthe.libchecker.domain.app.detail.ui.view.AppBundleBottomSheetView
import com.absinthe.libchecker.domain.home.ui.MainActivity
import com.absinthe.libchecker.domain.statistics.chart.model.AndroidVersionLabelDisplayData
import com.absinthe.libchecker.domain.statistics.chart.model.ClassifyDialogAction
import com.absinthe.libchecker.domain.statistics.chart.model.ClassifyDialogState
import com.absinthe.libchecker.domain.statistics.chart.presentation.ChartViewModel
import com.absinthe.libchecker.domain.statistics.chart.ui.ChartActivity
import com.absinthe.libchecker.domain.statistics.chart.ui.ClassifyBottomSheetDialogFragment
import com.absinthe.libchecker.domain.statistics.chart.ui.ClassifyDialogView
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.view.app.BottomSheetScaffoldView
import com.absinthe.libchecker.view.app.TextColumnRowView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.androidx.viewmodel.ext.android.getViewModel
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class BottomSheetRecyclerViewInstrumentedTest {
  @get:org.junit.Rule val compose = createEmptyComposeRule()

  @Test
  fun sharedItemRowConsumesAvailableWidth() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()

    instrumentation.runOnMainSync {
      val context = ContextThemeWrapper(instrumentation.targetContext, R.style.AppTheme)
      val row = TextColumnRowView(context)
      row.measure(
        View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.AT_MOST),
        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
      )

      assertEquals(720, row.measuredWidth)
    }
  }

  @Test
  fun scaffoldKeepsHeaderBeforeContentAndExposesItThroughHeaderContract() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()

    instrumentation.runOnMainSync {
      val context = ContextThemeWrapper(instrumentation.targetContext, R.style.AppTheme)
      val scaffold = BottomSheetScaffoldView(context)
      val content = View(context)

      scaffold.addContentView(content)

      assertEquals(2, scaffold.childCount)
      assertSame(scaffold.getHeaderView(), scaffold.getChildAt(0))
      assertSame(content, scaffold.getChildAt(1))
    }
  }

  @Test
  fun downwardScrollMovesSheetOnlyAfterListReachesTop() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()

    instrumentation.runOnMainSync {
      val context = ContextThemeWrapper(instrumentation.targetContext, R.style.AppTheme)
      val coordinator = CoordinatorLayout(context)
      val sheet = FrameLayout(context)
      val behavior = BottomSheetBehavior<FrameLayout>().apply {
        peekHeight = 400
        state = BottomSheetBehavior.STATE_EXPANDED
      }
      coordinator.addView(
        sheet,
        CoordinatorLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          1200
        ).apply {
          this.behavior = behavior
        }
      )

      val list = BottomSheetRecyclerView(context).apply {
        layoutManager = LinearLayoutManager(context)
        adapter = FixedHeightAdapter()
      }
      sheet.addView(
        list,
        FrameLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.MATCH_PARENT
        )
      )

      val widthSpec = View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY)
      val heightSpec = View.MeasureSpec.makeMeasureSpec(1600, View.MeasureSpec.EXACTLY)
      coordinator.measure(widthSpec, heightSpec)
      coordinator.layout(0, 0, 720, 1600)
      list.scrollBy(0, 600)
      assertTrue(list.canScrollVertically(-1))

      val accepted = behavior.onStartNestedScroll(
        coordinator,
        sheet,
        list,
        list,
        ViewCompat.SCROLL_AXIS_VERTICAL,
        ViewCompat.TYPE_TOUCH
      )
      assertTrue(accepted)

      val expandedTop = sheet.top
      val consumedWhileScrolled = intArrayOf(0, 0)
      behavior.onNestedPreScroll(
        coordinator,
        sheet,
        list,
        0,
        -100,
        consumedWhileScrolled,
        ViewCompat.TYPE_TOUCH
      )
      assertEquals(0, consumedWhileScrolled[1])
      assertEquals(expandedTop, sheet.top)

      list.scrollBy(0, -10_000)
      assertFalse(list.canScrollVertically(-1))
      val topAtListStart = sheet.top
      val consumedAtListStart = intArrayOf(0, 0)
      behavior.onNestedPreScroll(
        coordinator,
        sheet,
        list,
        0,
        -100,
        consumedAtListStart,
        ViewCompat.TYPE_TOUCH
      )
      assertEquals(-100, consumedAtListStart[1])
      assertEquals(topAtListStart + 100, sheet.top)
    }
  }

  @Test
  fun scrollableBottomSheetContentParticipatesInNestedScrolling() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()

    instrumentation.runOnMainSync {
      val context = ContextThemeWrapper(instrumentation.targetContext, R.style.AppTheme)
      val hosts = listOf(
        AppBundleBottomSheetView(context) {}
      )

      hosts.forEach { host ->
        val lists = host.findBottomSheetRecyclerViews()
        assertFalse("${host.javaClass.simpleName} has no BottomSheetRecyclerView", lists.isEmpty())
        lists.forEach { list ->
          assertTrue(
            "${host.javaClass.simpleName} must participate in BottomSheetBehavior nested scrolling",
            list.isNestedScrollingEnabled
          )
        }
      }
    }
  }

  @Test
  fun classifyDialogKeepsContentAcrossActivityRecreation() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val item = LCItem("com.example.test", "Test App", "1.0", 1L, 0L, 0L, false, 0, 0, 37, 0)
    val state = ClassifyDialogState(
      title = "Target SDK 37",
      subtitle = "Test classification",
      items = listOf(item),
      itemViewStates = emptyMap(),
      itemChips = mapOf(item.packageName to listOf("Test chip")),
      androidVersion = AndroidVersionLabelDisplayData(null, "Android 17")
    )
    val tag = ClassifyBottomSheetDialogFragment::class.java.name
    ActivityScenario.launch(ChartActivity::class.java).use { scenario ->
      instrumentation.waitForIdleSync()
      scenario.onActivity { activity ->
        activity.getViewModel<ChartViewModel>().classifyDialogState = state
        ClassifyBottomSheetDialogFragment().apply {
          showNow(activity.supportFragmentManager, tag)
        }
      }
      repeat(2) {
        scenario.recreate()
        compose.waitUntil(5000) { compose.onAllNodesWithText(item.label).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(item.label).assertIsDisplayed()
        compose.onNodeWithText("Android 17").assertIsDisplayed()
        compose.onNodeWithText("Test chip", substring = true).assertIsDisplayed()
        scenario.onActivity { activity ->
          assertSame(state, activity.getViewModel<ChartViewModel>().classifyDialogState)
          val dialog = activity.supportFragmentManager.findFragmentByTag(tag) as ClassifyBottomSheetDialogFragment
          assertEquals(state.title, dialog.root.getHeaderView().title.text.toString())
        }
      }
      scenario.onActivity { activity ->
        val dialog = activity.supportFragmentManager.findFragmentByTag(tag) as ClassifyBottomSheetDialogFragment
        dialog.dismissNow()
        assertNull(activity.getViewModel<ChartViewModel>().classifyDialogState)
        ClassifyBottomSheetDialogFragment().showNow(activity.supportFragmentManager, tag)
        activity.supportFragmentManager.executePendingTransactions()
        assertNull("Without retained data the sheet must close instead of showing a false empty state", activity.supportFragmentManager.findFragmentByTag(tag))
      }
    }
  }

  @Test
  fun classifyListRemeasuresAfterAsyncRowsArrive() {
    val item = LCItem("com.example.test", "Test App", "1.0", 1L, 0L, 0L, false, 0, 0, 37, 0)
    val empty = ClassifyDialogState("Target SDK 37", null, emptyList(), emptyMap(), androidVersion = null)
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      for ((width, height) in listOf(720 to 1200, 1200 to 720)) {
        lateinit var host: FrameLayout
        lateinit var sheet: ComposeView
        lateinit var view: ClassifyDialogView
        var clicked: ClassifyDialogAction? = null
        scenario.onActivity { activity ->
          host = FrameLayout(activity)
          activity.addContentView(host, FrameLayout.LayoutParams(width, height))
          view = ClassifyDialogView(activity)
          view.bind(empty) {}
          sheet = ComposeView(activity)
          sheet.setLibCheckerContent(GlobalContext.get().get()) { view.Content(Modifier) }
          host.addView(sheet, FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        compose.waitForIdle()
        val initialHeight = compose.runOnIdle { sheet.height }
        scenario.onActivity {
          view.bind(empty.copy(items = listOf(item, item.copy(packageName = "another.test", label = "Second App")))) { clicked = it }
        }
        compose.onNodeWithText(item.label).assertIsDisplayed().performClick()
        compose.runOnIdle {
          assertEquals(ClassifyDialogAction.OpenApp(item), clicked)
          assertTrue("Rows must grow the sheet after its empty first layout ($width x $height)", sheet.height > initialHeight)
          (host.parent as ViewGroup).removeView(host)
        }
      }
    }
  }

  private fun View.findBottomSheetRecyclerViews(): List<BottomSheetRecyclerView> {
    val result = mutableListOf<BottomSheetRecyclerView>()
    if (this is BottomSheetRecyclerView) {
      result += this
    }
    if (this is ViewGroup) {
      for (index in 0 until childCount) {
        result += getChildAt(index).findBottomSheetRecyclerViews()
      }
    }
    return result
  }

  private class FixedHeightAdapter : RecyclerView.Adapter<FixedHeightViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FixedHeightViewHolder {
      return FixedHeightViewHolder(
        View(parent.context).apply {
          layoutParams = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            100
          )
        }
      )
    }

    override fun onBindViewHolder(holder: FixedHeightViewHolder, position: Int) = Unit

    override fun getItemCount(): Int = 100
  }

  private class FixedHeightViewHolder(view: View) : RecyclerView.ViewHolder(view)
}
