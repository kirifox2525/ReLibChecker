package com.absinthe.libchecker.domain.statistics.chart.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class StatisticCatalogOrderTest {
  private val original = listOf("ABI", "API", "Kotlin", "16 KB")

  @Test
  fun dragThroughMultipleRowsCanReturnToTheOriginalOrder() {
    val moved = moveStatisticPreview(original, 0, 3)
    assertEquals(listOf("API", "Kotlin", "16 KB", "ABI"), moved)
    assertEquals(listOf("ABI", "API", "Kotlin", "16 KB"), original)
    assertEquals(original, moveStatisticPreview(moved, 3, 0))
  }

  @Test
  fun movingIntoASectionHeaderOrPastLastRowDoesNotChangeSelection() {
    assertSame(original, moveStatisticPreview(original, 1, -1))
    assertSame(original, moveStatisticPreview(original, 2, original.size))
  }
}
