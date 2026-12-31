package com.absinthe.libchecker.ui.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.list.ui.AdvancedMenuBSDFragment
import com.absinthe.libchecker.domain.home.ui.MainActivity
import org.junit.Rule
import org.junit.Test

class BottomSheetAppearanceInstrumentedTest {
  @get:Rule val compose = createEmptyComposeRule()

  @Test
  fun miuixSheetHostsOneHeaderAndDismissesOnBack() {
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      val tag = "appearance-test"
      scenario.onActivity { AdvancedMenuBSDFragment().showNow(it.supportFragmentManager, tag) }
      val context = InstrumentationRegistry.getInstrumentation().targetContext
      val title = context.getString(R.string.advanced_menu)
      val section = context.getString(R.string.adv_app_appearance)
      compose.waitUntil(5000) {
        compose.onAllNodesWithText(section, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
      }
      compose.onNodeWithText(title, useUnmergedTree = true).assertIsDisplayed()
      compose.onNodeWithText(section, useUnmergedTree = true).assertIsDisplayed()
      compose.waitForIdle()
      InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
      compose.waitUntil(5000) {
        var dismissed = false
        scenario.onActivity { dismissed = it.supportFragmentManager.findFragmentByTag(tag) == null }
        dismissed
      }
    }
  }
}
