package com.absinthe.libchecker.domain.settings.ui

import android.app.Instrumentation
import android.app.UiAutomation
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Rect
import android.os.SystemClock
import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.fragment.app.Fragment
import androidx.preference.TwoStatePreference
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.home.homeTab
import com.absinthe.libchecker.domain.home.presentation.HomeDestination
import com.absinthe.libchecker.domain.home.ui.MainActivity
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.domain.settings.repository.NavigationEffect
import com.absinthe.libchecker.utils.OsUtils
import com.absinthe.libchecker.view.app.BlurCoordinatorLayout
import com.absinthe.libchecker.view.app.FloatingNavigationBar
import com.absinthe.libchecker.view.app.FloatingNavigationRailView
import com.absinthe.libchecker.view.app.HomeNavigationHost
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class FloatingNavigationPreferenceInstrumentedTest {
  @get:Rule val compose = createEmptyComposeRule()

  private val appearanceSettings: AppearanceSettingsRepository get() = GlobalContext.get().get()

  @Test
  fun componentMonitorEntryAndServiceRequireAndroid10() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val context = instrumentation.targetContext
    val supported = OsUtils.atLeastQ()
    val service = ComponentName(context, "com.absinthe.libchecker.services.ComponentMonitorService")
    val info = context.packageManager.getServiceInfo(service, PackageManager.MATCH_DISABLED_COMPONENTS)
    assertEquals(supported, info.enabled)
    assertEquals(context.packageName + ":monitor", info.processName)
    val intent = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_APPLICATION_PREFERENCES)
    ActivityScenario.launch<MainActivity>(intent).use { scenario ->
      scenario.onActivity { activity ->
        val settings = requireNotNull(activity.settingsFragment())
        val toggle = requireNotNull(settings.findPreference<TwoStatePreference>("componentMonitor"))
        assertEquals(supported, toggle.isVisible)
        assertEquals(supported, toggle.onPreferenceChangeListener != null)
      }
    }
  }

  @Test
  fun settingsIsCreatedOnDemandAndVisibleOnFirstSelection() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val monitor = instrumentation.addMonitor(MainActivity::class.java.name, null, false)
    var activity: MainActivity? = null
    try {
      instrumentation.targetContext.startActivity(
        Intent(instrumentation.targetContext, MainActivity::class.java)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
      )
      val host = instrumentation.waitForMonitorWithTimeout(monitor, 10_000L) as MainActivity
      activity = host
      assertTrue(
        waitUntil(instrumentation) {
          host.findViewById<HomeNavigationHost>(R.id.nav_view).isLaidOut
        }
      )
      instrumentation.waitForIdleSync()
      instrumentation.runOnMainSync {
        assertTrue(host.settingsFragment() == null)
        val nav = host.findViewById<HomeNavigationHost>(R.id.nav_view)
        assertEquals(R.id.navigation_app_list, nav.selectedItemId)
        nav.selectedItemId = R.id.navigation_settings
      }
      assertTrue(
        waitUntil(instrumentation) {
          val settings = host.settingsFragment()
          settings?.isResumed == true &&
            settings.listView.findViewHolderForAdapterPosition(1)?.itemView?.getGlobalVisibleRect(Rect()) == true
        }
      )
      instrumentation.runOnMainSync {
        val settings = requireNotNull(host.settingsFragment())
        val settingsView = settings.requireView()
        val visibleBounds = Rect()
        assertTrue(settingsView.getGlobalVisibleRect(visibleBounds))
        assertTrue(visibleBounds.width() > 0 && visibleBounds.height() > 0)
      }
      compose.onNodeWithText(host.getString(R.string.apk_analytics)).assertIsDisplayed()
    } finally {
      instrumentation.runOnMainSync { activity?.finish() }
      instrumentation.removeMonitor(monitor)
    }
  }

  @Test
  fun floatingLibraryBarShowsTheSameFourTabsAsClassic() {
    for (floating in listOf(false, true)) {
      withNavigation(floating) { _, _ ->
        compose.waitUntil(10_000) { HomeDestination.entries.all { compose.homeTab(it).isDisplayed() } }
        for (tab in HomeDestination.entries) {
          compose.homeTab(tab).assertIsDisplayed()
        }
        compose.homeTab(HomeDestination.SETTINGS).assertIsSelected()
      }
    }
  }

  @Test
  fun bottomNavigationDisableEndsAtItsNativeMeasuredHeight() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    instrumentation.runOnMainSync {
      val context = androidx.appcompat.view.ContextThemeWrapper(instrumentation.targetContext, R.style.AppTheme)
      val nav = com.absinthe.libchecker.view.app.FloatingBottomNavigationView(context)
      val density = context.resources.displayMetrics.density
      val widthSpec = View.MeasureSpec.makeMeasureSpec((400 * density).toInt(), View.MeasureSpec.EXACTLY)
      val heightSpec = View.MeasureSpec.makeMeasureSpec((200 * density).toInt(), View.MeasureSpec.AT_MOST)
      for (bottomInset in listOf(0, (24 * density).toInt())) {
        nav.setPadding(0, 0, 0, bottomInset)
        nav.setFloatingProgress(0f)
        nav.measure(widthSpec, heightSpec)
        val attachedHeight = nav.measuredHeight
        for (progress in listOf(1f, 0.001f, 0f, 0.001f, 0f)) {
          nav.setFloatingProgress(progress)
          nav.forceLayout()
          nav.measure(widthSpec, heightSpec)
          if (progress == 1f) {
            assertEquals((64 * density).toInt() + bottomInset, nav.measuredHeight)
          } else {
            assertTrue("Height jumped at the attached endpoint", kotlin.math.abs(nav.measuredHeight - attachedHeight) <= 1)
          }
        }
      }
    }
  }

  @Test
  fun floatingNavigationCancelsADragButCommitsOnRelease() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    withNavigation(true) { activity, _ ->
      fun drag(cancelled: Boolean) {
        compose.onNodeWithTag("home_floating").performTouchInput {
          down(Offset(width * 0.84f, centerY))
          moveTo(Offset(width * 0.62f, centerY), delayMillis = 180L)
          advanceEventTime(60L)
          if (cancelled) cancel() else up()
        }
      }
      drag(cancelled = true)
      compose.homeTab(HomeDestination.SETTINGS).assertIsSelected()
      drag(cancelled = false)
      assertTrue(waitUntil(instrumentation) { activity.currentPageIndex == 2 })
      compose.homeTab(HomeDestination.SNAPSHOT).assertIsSelected()
    }
  }

  @Test
  fun classicAndFloatingKeepSelectionWhenToggled() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    withNavigation(true) { activity, nav ->
      compose.homeTab(HomeDestination.SETTINGS).assertIsSelected()
      instrumentation.runOnMainSync { activity.setFloatingNavBarEnabled(false) }
      assertTrue(waitUntil(instrumentation) { (nav as FloatingNavigationBar).currentFloatingProgress == 0f })
      compose.homeTab(HomeDestination.SETTINGS).assertIsSelected()
      compose.waitUntil(10_000) { compose.homeTab(HomeDestination.APP_LIST).isDisplayed() }
      compose.homeTab(HomeDestination.APP_LIST).assertIsDisplayed().performTouchInput { click() }
      assertTrue(waitUntil(instrumentation) { activity.currentPageIndex == 0 })
      instrumentation.runOnMainSync { activity.setFloatingNavBarEnabled(true) }
      assertTrue(waitUntil(instrumentation) { (nav as FloatingNavigationBar).currentFloatingProgress == 1f })
      compose.homeTab(HomeDestination.APP_LIST).assertIsSelected()
    }
  }

  @Test
  @SdkSuppress(minSdkVersion = 33)
  fun stockTabsStayInteractiveWhenBlurAndGlassChange() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val original = appearanceSettings.navigationEffect
    try {
      withNavigation(true) { activity, _ ->
        val container = activity.findViewById<BlurCoordinatorLayout>(R.id.container)
        var selected = HomeDestination.SETTINGS
        for ((effect, tab, page) in listOf(
          Triple(NavigationEffect.OFF, HomeDestination.APP_LIST, 0),
          Triple(NavigationEffect.BLUR, HomeDestination.SNAPSHOT, 2),
          Triple(NavigationEffect.GLASS, HomeDestination.SETTINGS, 3)
        )) {
          appearanceSettings.navigationEffect = effect
          assertTrue(
            waitUntil(instrumentation) {
              container.navigationBlurEnabled == (effect != NavigationEffect.OFF) &&
                container.navigationGlassEnabled == (effect == NavigationEffect.GLASS)
            }
          )
          compose.waitUntil(10_000) { compose.homeTab(tab).isDisplayed() }
          compose.homeTab(selected).assertIsSelected()
          compose.homeTab(tab).assertIsDisplayed().performTouchInput { click() }
          assertTrue(waitUntil(instrumentation) { activity.currentPageIndex == page })
          compose.homeTab(tab).assertIsSelected()
          selected = tab
        }
      }
    } finally {
      appearanceSettings.navigationEffect = original
    }
  }

  private fun withNavigation(floating: Boolean, block: (MainActivity, HomeNavigationHost) -> Unit) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val original = appearanceSettings.isFloatingNavBar
    try {
      assertTrue(instrumentation.uiAutomation.setRotation(UiAutomation.ROTATION_FREEZE_0))
      appearanceSettings.isFloatingNavBar = floating
      val intent = Intent(instrumentation.targetContext, MainActivity::class.java).setAction(Intent.ACTION_APPLICATION_PREFERENCES)
      ActivityScenario.launch<MainActivity>(intent).use { scenario ->
        lateinit var activity: MainActivity
        lateinit var bar: HomeNavigationHost
        scenario.onActivity {
          activity = it
          bar = it.findViewById(R.id.nav_view)
        }
        assertTrue(
          waitUntil(instrumentation) {
            bar.isLaidOut && bar.isShown && bar.selectedItemId == R.id.navigation_settings &&
              (bar as FloatingNavigationBar).currentFloatingProgress == if (floating) 1f else 0f
          }
        )
        block(activity, bar)
      }
    } finally {
      appearanceSettings.isFloatingNavBar = original
      instrumentation.uiAutomation.setRotation(UiAutomation.ROTATION_UNFREEZE)
    }
  }

  @Test
  @SdkSuppress(minSdkVersion = 33)
  fun appbarLiftStateSurvivesAppearanceLayoutChanges() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val originalEffect = appearanceSettings.navigationEffect
    try {
      appearanceSettings.navigationEffect = NavigationEffect.OFF
      withNavigation(true) { activity, bar ->
        assertTrue(
          waitUntil(instrumentation) {
            activity.settingsFragment()?.let { it.isResumed && it.listView.isLaidOut } == true
          }
        )
        val container = activity.findViewById<BlurCoordinatorLayout>(R.id.container)
        instrumentation.runOnMainSync {
          val list = requireNotNull(activity.settingsFragment()).listView
          list.scrollBy(0, list.height)
        }
        assertTrue(waitUntil(instrumentation) { activity.settingsFragment()?.isContentScrolled == true })
        fun verify(blur: Boolean, floating: Boolean) {
          val target = if (floating) 1f else 0f
          assertTrue(
            "Settings top bar lost its scroll state or navigation did not settle: blur=$blur floating=$floating",
            waitUntil(instrumentation) {
              val settings = requireNotNull(activity.settingsFragment())
              assertTrue(settings.isContentScrolled && settings.listView.canScrollVertically(-1))
              container.blurEnabled == blur && (bar as FloatingNavigationBar).currentFloatingProgress == target
            }
          )
        }
        for (effect in listOf(NavigationEffect.OFF, NavigationEffect.GLASS)) {
          appearanceSettings.navigationEffect = effect
          val blur = effect != NavigationEffect.OFF
          verify(blur, true)
          appearanceSettings.isFloatingNavBar = false
          verify(blur, false)
          appearanceSettings.isFloatingNavBar = true
          verify(blur, true)
        }
        appearanceSettings.navigationEffect = NavigationEffect.OFF
        verify(false, true)
        assertSame(container, activity.findViewById<View>(R.id.container))
      }
    } finally {
      appearanceSettings.navigationEffect = originalEffect
    }
  }

  @Test
  fun preferenceRemainsVisibleWhenSettingsFragmentIsRestoredAfterRotation() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val intent = Intent(instrumentation.targetContext, MainActivity::class.java)
      .setAction(Intent.ACTION_APPLICATION_PREFERENCES)
    try {
      assertTrue(instrumentation.uiAutomation.setRotation(UiAutomation.ROTATION_FREEZE_0))
      ActivityScenario.launch<MainActivity>(intent).use { scenario ->
        lateinit var initial: MainActivity
        scenario.onActivity { initial = it }
        openAppearance(instrumentation, initial)
        compose.onNodeWithTag("appearance_list").assertIsDisplayed()
        val orientation = initial.resources.configuration.orientation
        assertTrue(instrumentation.uiAutomation.setRotation(UiAutomation.ROTATION_FREEZE_90))
        fun awaitRotatedAppearance() {
          compose.waitUntil(15_000) {
            var ready = false
            scenario.onActivity { ready = it.resources.configuration.orientation != orientation && it.appearanceVisible() }
            ready
          }
          compose.onNodeWithTag("appearance_list").assertIsDisplayed()
        }
        awaitRotatedAppearance()
        scenario.recreate()
        awaitRotatedAppearance()
      }
    } finally {
      instrumentation.uiAutomation.setRotation(UiAutomation.ROTATION_UNFREEZE)
    }
  }

  @Test
  @SdkSuppress(minSdkVersion = 33)
  fun landscapeBlurCanvasExtendsBehindFloatingRail() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val intent = Intent(instrumentation.targetContext, MainActivity::class.java)
      .setAction(Intent.ACTION_APPLICATION_PREFERENCES)
    val original = appearanceSettings.appearance
    try {
      appearanceSettings.isFloatingNavBar = true
      appearanceSettings.navigationEffect = NavigationEffect.GLASS
      assertTrue(instrumentation.uiAutomation.setRotation(UiAutomation.ROTATION_FREEZE_0))
      ActivityScenario.launch<MainActivity>(intent).use { scenario ->
        var landscape = false
        scenario.onActivity { landscape = it.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE }
        if (!landscape) {
          assertTrue(instrumentation.uiAutomation.setRotation(UiAutomation.ROTATION_FREEZE_90))
        }
        compose.waitUntil(15_000) {
          var covered = false
          scenario.onActivity { activity ->
            val container = activity.findViewById<BlurCoordinatorLayout>(R.id.container)
            val rail = activity.findViewById<View>(R.id.nav_view) as? FloatingNavigationRailView
            covered = activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
              rail != null && rail.isLaidOut && container.isLaidOut && container.navigationGlassEnabled &&
              container.left == 0 && container.paddingStart == if (rail.sidebar) 0 else rail.right
          }
          covered
        }
      }
    } finally {
      appearanceSettings.navigationEffect = original.navigationEffect
      appearanceSettings.isFloatingNavBar = original.isFloatingNavBar
      instrumentation.uiAutomation.setRotation(UiAutomation.ROTATION_UNFREEZE)
    }
  }

  private fun openAppearance(instrumentation: Instrumentation, activity: MainActivity) {
    assertTrue(waitUntil(instrumentation) { activity.settingsFragment()?.isResumed == true })
    instrumentation.runOnMainSync {
      val settings = requireNotNull(activity.settingsFragment())
      (settings.parentFragment as SettingsContainerFragment).openAppearance()
    }
    assertTrue(waitUntil(instrumentation) { activity.appearanceVisible() })
  }

  private fun MainActivity.appearanceVisible(): Boolean {
    val page = supportFragmentManager.fragments.filterIsInstance<SettingsContainerFragment>().firstOrNull()
      ?.childFragmentManager?.fragments?.lastOrNull { it.isResumed && it.view?.isShown == true }
    return page is AppearanceSettingsFragment && page.isResumed && page.view?.isShown == true
  }

  private fun MainActivity.settingsFragment(): BaseSettingsFragment? {
    return supportFragmentManager.fragments.firstNotNullOfOrNull { it.findSettingsFragment() }
  }

  private fun Fragment.findSettingsFragment(): BaseSettingsFragment? {
    if (!isAdded) return null
    if (this is BaseSettingsFragment && view != null) return this
    return childFragmentManager.fragments.firstNotNullOfOrNull { it.findSettingsFragment() }
  }

  private fun waitUntil(
    instrumentation: Instrumentation,
    condition: () -> Boolean
  ): Boolean {
    val conditionMet = AtomicBoolean(false)
    val deadline = SystemClock.uptimeMillis() + 10_000L
    while (!conditionMet.get() && SystemClock.uptimeMillis() < deadline) {
      compose.waitForIdle()
      instrumentation.runOnMainSync { conditionMet.set(condition()) }
      if (!conditionMet.get()) SystemClock.sleep(16L)
    }
    return conditionMet.get()
  }
}
