package com.absinthe.libchecker.ui.base

import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import com.absinthe.libchecker.ui.components.glassPrompt
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class GlassDialogWindowInstrumentedTest {
  @get:Rule val compose = createAndroidComposeRule<TrackActivity>()

  @Test
  fun longMessageScrollsToActionsAndDoesNotRespondToTextClicks() {
    var answer = 0
    compose.activityRule.scenario.onActivity { activity ->
      activity.glassPrompt(
        title = "Title",
        message = "Long message ".repeat(160),
        onConfirm = { answer++ },
        onCancel = { answer-- }
      ).show()
    }
    compose.onNodeWithTag("prompt_message").assertHasNoClickAction()
    compose.onNodeWithTag("prompt_confirm").performScrollTo().assertIsDisplayed().performClick()
    compose.runOnIdle { assertEquals(1, answer) }
  }

  @Test
  fun backCancelsOnceButHostDismissDoesNotAnswer() {
    var cancelled = 0
    compose.activityRule.scenario.onActivity { activity ->
      activity.glassPrompt(message = "Abandoned", onCancel = { cancelled++ }).apply {
        show()
        dismiss()
      }
      activity.glassPrompt(message = "Pending", onCancel = { cancelled++ }).show()
    }
    compose.onNodeWithTag("prompt_message").assertIsDisplayed()
    compose.runOnIdle { assertEquals(0, cancelled) }
    androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
    compose.waitUntil(5000) { cancelled == 1 }
    compose.runOnIdle { assertEquals(1, cancelled) }
  }
}
