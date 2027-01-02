package com.absinthe.libchecker.domain.statistics.reference.ui.view

import android.view.View
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import com.absinthe.libchecker.domain.statistics.reference.model.LibReferenceLoadingState
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibReferenceLoadingViewInstrumentedTest {
  @get:org.junit.Rule val compose = createAndroidComposeRule<TrackActivity>()

  private fun attach(): LibReferenceLoadingView {
    lateinit var view: LibReferenceLoadingView
    compose.activityRule.scenario.onActivity {
      view = LibReferenceLoadingView(it)
      it.setContentView(view)
    }
    return view
  }

  @Test
  fun inactiveProgressStaysHiddenWhileItsStateChanges() {
    val view = attach()
    val indicator = compose.onNodeWithTag("loading_indicator")
    indicator.assertIsDisplayed()
    compose.runOnIdle {
      view.stop()
      view.bind(LibReferenceLoadingState.Scanning(50))
      view.bind(LibReferenceLoadingState.Preparing)
      assertEquals(View.VISIBLE, view.visibility)
    }
    indicator.assertDoesNotExist()
    compose.runOnIdle { view.start() }
    indicator.assertIsDisplayed().assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
  }

  @Test
  fun postScanStagesNeverReturnToIndeterminateModeOrMoveBackwards() {
    val view = attach()
    val indicator = compose.onNodeWithTag("loading_indicator")
    indicator.assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
    val stages = listOf(
      LibReferenceLoadingState.Scanning(0) to 0,
      LibReferenceLoadingState.Scanning(50) to 40,
      LibReferenceLoadingState.Scanning(100) to 80,
      LibReferenceLoadingState.Matching() to 80,
      LibReferenceLoadingState.Matching(50) to 87,
      LibReferenceLoadingState.Matching(100) to 95,
      LibReferenceLoadingState.Organizing() to 95,
      LibReferenceLoadingState.Organizing(50) to 97,
      LibReferenceLoadingState.Organizing(100) to 99
    )
    stages.forEach { (state, percent) ->
      compose.runOnIdle { view.bind(state) }
      indicator.assertRangeInfoEquals(ProgressBarRangeInfo(percent / 100f, 0f..1f))
    }
    compose.runOnIdle {
      view.bind(LibReferenceLoadingState.Preparing)
      assertEquals(view.context.getString(R.string.loading), view.contentDescription)
    }
    indicator.assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
  }
}
