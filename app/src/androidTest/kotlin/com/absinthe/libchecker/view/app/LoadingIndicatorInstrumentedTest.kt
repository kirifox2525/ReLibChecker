package com.absinthe.libchecker.view.app

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoadingIndicatorInstrumentedTest {
  @get:Rule val compose = createAndroidComposeRule<TrackActivity>()

  @Test
  fun progressClampsReturnsToIndeterminateAndStops() {
    lateinit var view: LoadingIndicatorView
    compose.activityRule.scenario.onActivity {
      view = LoadingIndicatorView(it)
      it.setContentView(view)
    }
    fun indicator() = compose.onNodeWithTag("loading_indicator").assertIsDisplayed()
    indicator().assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
    for (value in listOf(-1, 60, 101)) {
      compose.runOnIdle { view.setProgress(value, false) }
      indicator().assertRangeInfoEquals(ProgressBarRangeInfo(value.coerceIn(0, 100) / 100f, 0f..1f))
    }
    compose.runOnIdle { view.setProgress(null) }
    indicator().assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
    compose.runOnIdle { view.stop() }
    compose.onNodeWithTag("loading_indicator").assertDoesNotExist()
    compose.runOnIdle { view.start() }
    indicator().assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
  }

  @Test
  fun replacingTheIconSourceCancelsStaleWorkAndShowsTheNewIcon() {
    val started = AtomicBoolean()
    val cancelled = AtomicBoolean()
    lateinit var view: LoadingIndicatorView
    compose.activityRule.scenario.onActivity {
      view = LoadingIndicatorView(it)
      view.setAppIconHighlightProvider {
        started.set(true)
        try {
          awaitCancellation()
        } finally {
          cancelled.set(true)
        }
      }
      it.setContentView(view)
    }
    compose.waitUntil(5000) { started.get() }
    compose.runOnIdle { view.setAppIconHighlightProvider { ColorDrawable(Color.RED) } }
    compose.waitUntil(5000) { compose.onAllNodesWithTag("loading_icon").fetchSemanticsNodes().isNotEmpty() }
    assertTrue(cancelled.get())
    compose.onNodeWithTag("loading_icon").assertIsDisplayed()
    compose.runOnIdle { view.stop() }
    compose.onNodeWithTag("loading_icon").assertDoesNotExist()
  }
}
