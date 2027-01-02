package com.absinthe.libchecker.domain.snapshot.detail.ui.view

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.absinthe.libchecker.R
import com.absinthe.libchecker.annotation.SERVICE
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailItemStatusDisplayData
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailSection
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailStatusCount
import com.absinthe.libchecker.domain.snapshot.detail.ui.adapter.SnapshotDetailRow
import com.absinthe.libchecker.domain.snapshot.model.ADDED
import com.absinthe.libchecker.domain.snapshot.model.MOVED
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SnapshotDetailTitleViewInstrumentedTest {
  @get:org.junit.Rule val compose = createEmptyComposeRule()

  @Test
  fun rendersCountsExpansionAndClearsRecycledHeader() {
    val section = SnapshotDetailSection(
      type = SERVICE,
      title = "Services",
      reportText = "[Services]\n",
      expandedDescription = "Services, Added 2, Moved 3, Expanded",
      collapsedDescription = "Services, Added 2, Moved 3, Collapsed",
      items = emptyList(),
      statusCounts = listOf(
        SnapshotDetailStatusCount(
          ADDED,
          2,
          "2",
          "Added",
          SnapshotDetailItemStatusDisplayData(R.drawable.ic_add, R.color.snapshot_status_added, R.string.snapshot_indicator_added)
        ),
        SnapshotDetailStatusCount(
          MOVED,
          3,
          "3",
          "Moved",
          SnapshotDetailItemStatusDisplayData(R.drawable.ic_move, R.color.snapshot_status_moved, R.string.snapshot_indicator_moved)
        )
      )
    )

    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      lateinit var row: SnapshotAnalysisRow
      scenario.onActivity { activity ->
        row = SnapshotAnalysisRow(activity, false) {}
        activity.setContentView(row)
        row.bind(SnapshotDetailRow.Header(section, true))
      }
      val title = compose.onNodeWithText("Services", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInWindow
      val count = compose.onNodeWithText("2", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInWindow
      assertEquals(false, title.overlaps(count))
      compose.onNodeWithText("3", useUnmergedTree = true).assertIsDisplayed()
      assertEquals(section.expandedDescription, row.contentDescription)
      compose.runOnIdle { row.bind(SnapshotDetailRow.Header(section.copy(statusCounts = emptyList()), false)) }
      compose.onNodeWithText("2", useUnmergedTree = true).assertDoesNotExist()
      assertEquals(section.collapsedDescription, row.contentDescription)
    }
  }
}
