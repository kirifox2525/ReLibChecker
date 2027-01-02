package com.absinthe.libchecker.domain.snapshot.detail.ui.view

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.absinthe.libchecker.R
import com.absinthe.libchecker.annotation.SERVICE
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailItemDisplayData
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailItemStatusDisplayData
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailRuleChipDisplayData
import com.absinthe.libchecker.domain.snapshot.detail.ui.adapter.SnapshotDetailRow
import com.absinthe.libchecker.domain.snapshot.model.MOVED
import com.absinthe.libchecker.domain.snapshot.model.SnapshotDetailItem
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SnapshotDetailItemViewInstrumentedTest {
  @get:org.junit.Rule val compose = createEmptyComposeRule()

  @Test
  fun rendersMovedPathAndChipStylesThenClearsRecycledState() {
    val item = SnapshotDetailItem("new.Service", "old.Service → new.Service", "Extra", MOVED, SERVICE, "old.Service")
    val display = SnapshotDetailItemDisplayData(
      item,
      item.title,
      item.extra,
      "Full accessible description",
      "Original report",
      SnapshotDetailItemStatusDisplayData(R.drawable.ic_move, R.color.snapshot_status_moved, R.string.snapshot_indicator_moved),
      null
    )
    for (compact in listOf(false, true)) {
      ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
        lateinit var row: SnapshotAnalysisRow
        var clicks = 0
        scenario.onActivity { activity ->
          row = SnapshotAnalysisRow(activity, compact) { clicks++ }
          activity.setContentView(row)
          row.bind(SnapshotDetailRow.Item(SERVICE, display.copy(ruleChip = SnapshotDetailRuleChipDisplayData("Rule", R.drawable.ic_add, "regex", true, false))))
        }
        compose.onNodeWithText("Rule").assertIsDisplayed().performClick()
        assertEquals(1, clicks)
        compose.runOnIdle { row.bind(SnapshotDetailRow.Item(SERVICE, display.copy(extra = ""))) }
        compose.onNodeWithText("Rule").assertDoesNotExist()
        compose.onNodeWithText("Extra").assertDoesNotExist()
        assertEquals(display.description, row.contentDescription)
      }
    }
  }
}
