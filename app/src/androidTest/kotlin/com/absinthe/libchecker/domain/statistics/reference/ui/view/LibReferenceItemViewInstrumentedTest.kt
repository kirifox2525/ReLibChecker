package com.absinthe.libchecker.domain.statistics.reference.ui.view

import android.content.res.Configuration
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.view.ContextThemeWrapper
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import com.absinthe.libchecker.domain.statistics.reference.model.LibReferenceItemDisplay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibReferenceItemViewInstrumentedTest {

  @get:org.junit.Rule val compose = createAndroidComposeRule<TrackActivity>()

  @Test
  fun longAndShortIdentifiersKeepEqualRowHeightsAndFullText() {
    for (fontScale in listOf(1f, 1.5f, 2f)) {
      val row = compose.runOnIdle {
        val activity = compose.activity
        val configuration = Configuration(activity.resources.configuration).apply { this.fontScale = fontScale }
        val context = ContextThemeWrapper(activity, R.style.AppTheme).apply { applyOverrideConfiguration(configuration) }
        LibReferenceItemView(context).also {
          activity.addContentView(it, FrameLayout.LayoutParams(600, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
      }
      for (widthDp in listOf(280, 320, 360, 412)) {
        compose.runOnIdle {
          row.layoutParams = row.layoutParams.apply { width = (widthDp * row.resources.displayMetrics.density).toInt() }
          row.bind(display("libc.so"), "")
        }
        val shortHeight = compose.runOnIdle { row.height }
        for (name in listOf("androidx.room.MultiInstanceInvalidationService", "androidx.work.impl.background.systemjob.SystemJobService")) {
          compose.runOnIdle { row.bind(display(name), "Service") }
          val results = mutableListOf<TextLayoutResult>()
          compose.onNodeWithText(name, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
          val layout = results.single()
          assertEquals(1, layout.lineCount)
          assertEquals(name, layout.layoutInput.text.text)
          if (widthDp == 280) {
            assertTrue(layout.isLineEllipsized(0))
            assertEquals(androidx.compose.ui.text.style.TextOverflow.MiddleEllipsis, layout.layoutInput.overflow)
          }
          val span = layout.layoutInput.text.spanStyles.single()
          assertEquals("Service", name.substring(span.start, span.end))
          compose.runOnIdle { assertEquals("$name at $widthDp dp / $fontScale", shortHeight, row.height) }
        }
      }
      compose.runOnIdle { (row.parent as ViewGroup).removeView(row) }
    }
  }

  private fun display(name: String) = LibReferenceItemDisplay(
    label = if (name.length > 40) "Jetpack library with a very long display label" else "Jetpack",
    italicLabel = false,
    libName = name,
    count = "123",
    iconRes = R.drawable.ic_question,
    iconContentDescription = "Jetpack",
    desaturateIcon = false,
    canOpenDetail = true,
    contentDescription = name
  )
}
