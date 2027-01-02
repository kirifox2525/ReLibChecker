package com.absinthe.libchecker.domain.app.detail.ui.view

import android.graphics.Typeface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.model.BundledFontPreview
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.utils.apk.font.BundledFontEntry
import com.absinthe.libchecker.utils.apk.font.FontCategory
import com.absinthe.libchecker.utils.apk.font.FontFaceMetadata
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class BundledFontsBottomSheetInstrumentedTest {
  @get:org.junit.Rule val compose = createEmptyComposeRule()

  @Test
  fun rowsUseTheirOwnTypefaceAndDiscardPreviewsWhenTheSourceChanges() {
    val first = BundledFontEntry("one.apk", "res/font/icon.ttf", 0)
    val second = BundledFontEntry("two.apk", first.entryName, 0)
    val source = mutableStateOf(first)
    val pending = CompletableDeferred<BundledFontPreview>()
    val face = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
    val icons = FontFaceMetadata("Icons", "ABC", isIconSample = true)
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      scenario.onActivity { activity ->
        val host = ComposeView(activity)
        activity.setContentView(host)
        host.setLibCheckerContent(GlobalContext.get().get()) {
          BundledFonts(listOf(source.value)) { entry ->
            if (entry == first) BundledFontPreview(icons, face) else pending.await()
          }
        }
      }
      compose.onNodeWithText("ABC").assertIsDisplayed()
      fun sampleStyle() = compose.onNodeWithTag("font_sample").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text].single().text
      assertEquals("ABC", sampleStyle())
      compose.runOnIdle { source.value = second }
      compose.onNodeWithTag("font_sample").assertDoesNotExist()
      val metadata = FontFaceMetadata("Variable Sans", "Aa 0123", weight = 400f, category = FontCategory.SANS_SERIF, weightRange = 100f..900f, isVariable = true)
      pending.complete(BundledFontPreview(metadata, Typeface.MONOSPACE))
      compose.waitUntil(5000) { compose.onAllNodes(hasText("Aa 0123")).fetchSemanticsNodes().isNotEmpty() }
      compose.onNodeWithText("Icons").assertDoesNotExist()
      compose.onNodeWithText("Variable Sans").assertIsDisplayed()
      compose.onNodeWithText("900", substring = true).assertIsDisplayed()
      assertEquals("Aa 0123", sampleStyle())
    }
  }

  @Test
  fun leavingFontPageCancelsPendingPreviewAndShowsUnavailableOnNextSource() {
    val source = mutableStateOf(BundledFontEntry("one.apk", "res/font/icon.ttf", 0))
    val cancelled = CompletableDeferred<Unit>()
    val started = CompletableDeferred<Unit>()
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      scenario.onActivity { activity ->
        val host = ComposeView(activity)
        activity.setContentView(host)
        host.setLibCheckerContent(GlobalContext.get().get()) {
          BundledFonts(listOf(source.value)) { entry ->
            if (entry.faceIndex == 0) {
              started.complete(Unit)
              try {
                kotlinx.coroutines.awaitCancellation()
              } finally {
                cancelled.complete(Unit)
              }
            }
            BundledFontPreview(null, null)
          }
        }
      }
      compose.waitUntil(5000) { started.isCompleted }
      compose.runOnIdle { source.value = source.value.copy(faceIndex = 1) }
      compose.waitUntil(5000) { cancelled.isCompleted }
      compose.onNodeWithText("icon.ttf #2").assertIsDisplayed()
      compose.onNodeWithText(InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.bundled_font_preview_unavailable)).assertIsDisplayed()
      compose.onNodeWithTag("font_sample").assertDoesNotExist()
    }
  }
}
