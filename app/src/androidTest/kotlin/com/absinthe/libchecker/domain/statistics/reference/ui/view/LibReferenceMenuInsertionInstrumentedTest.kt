package com.absinthe.libchecker.domain.statistics.reference.ui.view

import android.view.ViewGroup
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.options.LibReferenceOptions
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import com.absinthe.libchecker.domain.statistics.reference.model.buildLibReferenceMenuBottomSheetState
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class LibReferenceMenuInsertionInstrumentedTest {
  @get:org.junit.Rule val compose = createAndroidComposeRule<TrackActivity>()

  private fun attach(): LibReferenceMenuBSDView = compose.runOnIdle {
    val activity = compose.activity
    val view = LibReferenceMenuBSDView(activity)
    val host = ComposeView(activity)
    host.setLibCheckerContent(GlobalContext.get().get()) { view.Content(Modifier) }
    activity.addContentView(host, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    view.bind(buildLibReferenceMenuBottomSheetState(LibReferenceOptions.SERVICES)) {}
    view
  }

  @Test
  fun firstInsertionStaysAtTopWhileExpanding() {
    val view = attach()
    val service = "com.google.firebase.messaging.FirebaseMessagingService"
    compose.waitUntil(5000) { compose.onAllNodesWithText(service, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    compose.runOnIdle {
      view.bind(buildLibReferenceMenuBottomSheetState(LibReferenceOptions.SERVICES or LibReferenceOptions.NATIVE_LIBS)) {}
    }
    compose.waitUntil(5000) { compose.onAllNodesWithText("libflutter.so", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    val first = compose.onNodeWithText("libflutter.so", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode()
    val second = compose.onNodeWithText(service, useUnmergedTree = true).fetchSemanticsNode()
    assertTrue(first.boundsInWindow.top < second.boundsInWindow.top)
    compose.runOnIdle {
      view.bind(buildLibReferenceMenuBottomSheetState(LibReferenceOptions.NATIVE_LIBS)) {}
      view.bind(buildLibReferenceMenuBottomSheetState(LibReferenceOptions.SERVICES)) {}
    }
    compose.waitUntil(5000) { compose.onAllNodesWithText("libflutter.so", useUnmergedTree = true).fetchSemanticsNodes().isEmpty() }
    compose.onNodeWithText(service, useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun menuToggleKeepsOptionsAndDispatchesOncePerClick() {
    val view = attach()
    var toggles = 0
    var changes = 0
    fun bindMode(tree: Boolean) {
      view.bindDisplayMode(tree) {
        toggles++
        bindMode(!tree)
      }
    }
    compose.runOnIdle {
      bindMode(false)
      view.bind(buildLibReferenceMenuBottomSheetState(LibReferenceOptions.SERVICES)) { changes++ }
    }
    repeat(4) { index ->
      val tree = index % 2 == 0
      val action = if (tree) R.string.lib_reference_switch_to_treemap else R.string.lib_reference_switch_to_list
      compose.onNodeWithText(compose.activity.getString(action)).performClick()
      compose.onNodeWithTag(if (tree) "reference_tree_preview" else "reference_list_preview").assertIsDisplayed()
      compose.onNodeWithText(compose.activity.getString(R.string.ref_category_native)).performScrollTo().performClick()
      compose.runOnIdle {
        assertEquals(index + 1, toggles)
        assertEquals(index + 1, changes)
      }
    }
  }
}
