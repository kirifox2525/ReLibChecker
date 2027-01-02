package com.absinthe.libchecker.ui.app

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.absinthe.libchecker.domain.app.detail.model.AppPropItem
import com.absinthe.libchecker.domain.app.detail.ui.view.AppProperties
import com.absinthe.libchecker.domain.app.detail.ui.view.DetailFact
import com.absinthe.libchecker.domain.app.detail.ui.view.DetailFactRow
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class ReusableItemViewInstrumentedTest {

  @get:org.junit.Rule val compose = createEmptyComposeRule()

  @Test
  fun signatureRowRebindReplacesTheValue() {
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      val digest = mutableStateOf("first digest")
      scenario.onActivity { activity ->
        val host = ComposeView(activity)
        host.setLibCheckerContent(GlobalContext.get().get()) { DetailFactRow(DetailFact("SHA-256", digest.value)) }
        activity.setContentView(host)
      }
      compose.onNodeWithText("first digest", substring = true).assertIsDisplayed()
      compose.runOnIdle { digest.value = "second digest" }
      compose.onNodeWithText("second digest", substring = true).assertIsDisplayed()
      compose.onNodeWithText("first digest", substring = true).assertDoesNotExist()
    }
  }

  @Test
  fun appPropRowDoesNotReserveHeightForEmptyTextLines() {
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      scenario.onActivity { activity ->
        val host = ComposeView(activity)
        activity.setContentView(host)
        host.setLibCheckerContent(GlobalContext.get().get()) {
          AppProperties(listOf(AppPropItem("empty", "", null), AppPropItem("full", "value", null)), rememberLazyListState()) { _, _ -> }
        }
      }
      val empty = compose.onNodeWithTag("property_empty").fetchSemanticsNode()
      val full = compose.onNodeWithTag("property_full").fetchSemanticsNode()
      assertTrue(empty.size.height < full.size.height)
      compose.onNodeWithTag("detail_resource_preview").assertDoesNotExist()
    }
  }
}
