package com.absinthe.libchecker.domain.app.detail.ui.view

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.absinthe.libchecker.domain.app.detail.model.XposedScopeAppDisplay
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class XposedScopeIconInstrumentedTest {
  @get:org.junit.Rule val compose = createEmptyComposeRule()

  @Test
  fun bindsInstalledAndMissingScopeAppsTogether() {
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      lateinit var packageName: String
      scenario.onActivity { activity ->
        val name = activity.packageName
        val installed = activity.packageManager.getPackageInfo(name, 0)
        val apps = listOf(
          XposedScopeAppDisplay(name, name, installed),
          XposedScopeAppDisplay("missing", "missing", null)
        )
        packageName = name
        val host = ComposeView(activity)
        activity.setContentView(host)
        host.setLibCheckerContent(GlobalContext.get().get()) {
          Row { apps.forEach { ScopeIcon(it) } }
        }
      }
      val installed = compose.onNodeWithContentDescription(packageName).assertIsDisplayed()
      val missing = compose.onNodeWithContentDescription("missing").assertIsDisplayed()
      assertTrue(!installed.fetchSemanticsNode().boundsInWindow.overlaps(missing.fetchSemanticsNode().boundsInWindow))
    }
  }
}
