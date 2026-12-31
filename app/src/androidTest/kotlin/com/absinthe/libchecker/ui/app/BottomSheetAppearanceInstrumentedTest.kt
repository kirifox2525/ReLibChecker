package com.absinthe.libchecker.ui.app

import android.os.SystemClock
import androidx.compose.ui.platform.ComposeView
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.absinthe.libchecker.domain.app.list.ui.AdvancedMenuBSDFragment
import com.absinthe.libchecker.domain.home.ui.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomSheetAppearanceInstrumentedTest {
  @Test
  fun miuixSheetHostsOneHeaderAndDismissesOnBack() {
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      val tag = "appearance-test"
      scenario.onActivity { AdvancedMenuBSDFragment().showNow(it.supportFragmentManager, tag) }
      fun awaitState(condition: (MainActivity) -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + 5000
        var ready = false
        while (!ready && SystemClock.uptimeMillis() < deadline) {
          scenario.onActivity { ready = condition(it) }
          if (!ready) SystemClock.sleep(50)
        }
        assertTrue(ready)
      }
      awaitState {
        val sheet = it.supportFragmentManager.findFragmentByTag(tag) as? AdvancedMenuBSDFragment
        sheet?.view is ComposeView && sheet.root.isShown && sheet.root.height > 0 &&
          !sheet.root.getHeaderView().isShown && sheet.root.isNestedScrollingEnabled
      }
      InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
      awaitState { it.supportFragmentManager.findFragmentByTag(tag) == null }
    }
  }
}
