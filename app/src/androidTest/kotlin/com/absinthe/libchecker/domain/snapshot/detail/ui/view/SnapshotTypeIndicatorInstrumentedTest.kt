package com.absinthe.libchecker.domain.snapshot.detail.ui.view

import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SnapshotTypeIndicatorInstrumentedTest {
  @get:org.junit.Rule val compose = createEmptyComposeRule()

  @Test
  fun indicatorRebindUpdatesTheVisibleAndSpokenStatus() {
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      lateinit var indicator: SnapshotTypeIndicatorView
      scenario.onActivity { activity ->
        indicator = SnapshotTypeIndicatorView(activity)
        indicator.setIndicatorInfo("Added", null, Color.GREEN)
        activity.setContentView(indicator)
      }
      compose.onNodeWithText("Added").assertIsDisplayed()
      compose.runOnIdle { indicator.setIndicatorInfo("Removed", null, Color.RED) }
      compose.onNodeWithText("Removed").assertIsDisplayed()
      compose.onNodeWithText("Added").assertDoesNotExist()
      assertEquals("Removed", indicator.contentDescription)
    }
  }
}
