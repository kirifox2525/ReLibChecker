package com.absinthe.libchecker.domain.snapshot.list.ui

import androidx.compose.ui.graphics.Color
import com.absinthe.libchecker.ui.components.toStyledAnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Test

class SnapshotListRowTest {
  @Test
  fun toStyledAnnotatedStringPreservesSourceTextAndHighlightsMatches() {
    val result = "Re:LibChecker".toStyledAnnotatedString(
      highlightText = "lib",
      highlightColor = Color.Blue
    )

    assertEquals("Re:LibChecker", result.text)
    assertEquals(1, result.spanStyles.size)
    assertEquals(3, result.spanStyles.single().start)
    assertEquals(6, result.spanStyles.single().end)
    assertEquals(Color.Blue, result.spanStyles.single().item.color)
  }
}
