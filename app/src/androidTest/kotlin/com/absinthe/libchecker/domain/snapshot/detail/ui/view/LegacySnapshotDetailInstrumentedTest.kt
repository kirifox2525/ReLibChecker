package com.absinthe.libchecker.domain.snapshot.detail.ui.view

import android.content.res.Configuration
import android.widget.FrameLayout
import androidx.appcompat.view.ContextThemeWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.absinthe.libchecker.R
import com.absinthe.libchecker.annotation.DEX
import com.absinthe.libchecker.annotation.METADATA
import com.absinthe.libchecker.annotation.NATIVE
import com.absinthe.libchecker.annotation.SERVICE
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailItemDisplayData
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailItemStatusDisplayData
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailSection
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailStatusCount
import com.absinthe.libchecker.domain.snapshot.detail.ui.adapter.SnapshotDetailAdapter
import com.absinthe.libchecker.domain.snapshot.model.ADDED
import com.absinthe.libchecker.domain.snapshot.model.CHANGED
import com.absinthe.libchecker.domain.snapshot.model.MOVED
import com.absinthe.libchecker.domain.snapshot.model.REMOVED
import com.absinthe.libchecker.domain.snapshot.model.SnapshotDetailItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegacySnapshotDetailInstrumentedTest {
  @Test
  fun bothStylesPreserveAllRowsReportsAndExpansion() = onMain { context ->
    val sections = listOf(NATIVE, SERVICE, METADATA, DEX).map { type ->
      val items = listOf(ADDED, REMOVED, CHANGED, MOVED).map { status -> display(type, status) }
      SnapshotDetailSection(type, "Section", "[Section]\n", "Expanded", "Collapsed", items, items.map { SnapshotDetailStatusCount(it.item.diffType, 1, "1", "Status", it.status) })
    }
    val modern = SnapshotDetailAdapter()
    val legacy = SnapshotDetailAdapter(legacyDetail = true)
    listOf(modern, legacy).forEach { it.submitSections(sections) }
    assertEquals(modern.data, legacy.data)
    assertEquals(modern.reportText(), legacy.reportText())
    val parent = FrameLayout(context)
    listOf(modern, legacy).forEach { adapter ->
      adapter.data.indices.forEach { position ->
        val holder = adapter.createViewHolder(parent, adapter.getItemViewType(position))
        adapter.bindViewHolder(holder, position)
        assertTrue(holder.itemView.contentDescription.isNotBlank())
      }
      adapter.toggleSectionAt(0)
    }
    assertEquals(modern.data, legacy.data)
    assertEquals(modern.reportText(), legacy.reportText())
    listOf(modern, legacy).forEach { it.toggleSectionAt(0) }
    assertEquals(modern.data, legacy.data)
  }

  private fun onMain(block: (ContextThemeWrapper) -> Unit) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    instrumentation.runOnMainSync {
      listOf(Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES).forEach { nightMode ->
        val config = Configuration(instrumentation.targetContext.resources.configuration).apply {
          uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
          fontScale = 1.3f
        }
        block(ContextThemeWrapper(instrumentation.targetContext.createConfigurationContext(config), R.style.AppTheme))
      }
    }
  }

  private fun display(type: Int, status: Int): SnapshotDetailItemDisplayData {
    val item = SnapshotDetailItem("entry", "old.entry → new.entry", "10 → 20", status, type)
    return SnapshotDetailItemDisplayData(
      item,
      item.title,
      item.extra,
      "Description",
      "Report $type $status\n",
      SnapshotDetailItemStatusDisplayData(R.drawable.ic_changed, R.color.snapshot_status_changed, R.string.snapshot_indicator_changed),
      null
    )
  }
}
