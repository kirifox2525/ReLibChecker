package com.absinthe.libchecker.domain.app.detail.ui.view

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.domain.app.detail.header.AppDetailHeaderExtraInfo
import com.absinthe.libchecker.domain.app.detail.header.AppDetailHeaderTitleData
import com.absinthe.libchecker.domain.app.detail.header.DetailHeaderExtraInfoState
import com.absinthe.libchecker.domain.app.detail.header.DetailHeaderRenderState
import com.absinthe.libchecker.domain.app.detail.ui.DetailHeaderBinder
import com.absinthe.libchecker.domain.app.detail.ui.adapter.node.AbiLabelNode
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class DetailsTitleAccessibilityInstrumentedTest {
  @get:Rule val compose = createEmptyComposeRule()

  @Test
  fun onlyTheSplitSizeOpensTheSheetEvenAfterRebinding() {
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      lateinit var title: DetailHeaderView
      lateinit var binder: DetailHeaderBinder
      var opened = 0
      val appearance = GlobalContext.get().get<AppearanceSettingsRepository>()
      scenario.onActivity { activity ->
        title = DetailHeaderView(activity)
        activity.setContentView(title)
        binder = DetailHeaderBinder(title, { _, _ -> }, appearance, {}, { opened++ })
      }
      val info = AppDetailHeaderExtraInfo("37", "32", "37", "125 MB", hasSplits = true, sharedUserId = "com.example")
      val state = DetailHeaderRenderState(
        renderId = 0,
        title = AppDetailHeaderTitleData("com.example", "Example", "Example", "1.0", false),
        extraInfo = DetailHeaderExtraInfoState.Android(info)
      )
      for (direction in listOf(View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL)) {
        compose.runOnIdle {
          title.layoutDirection = direction
          binder.bind(state, null)
        }
        val before = compose.runOnIdle { opened }
        compose.onNodeWithText("Target: 37").assertIsDisplayed().assertHasNoClickAction()
        compose.onNodeWithText("sharedUserId = com.example").assertIsDisplayed().assertHasNoClickAction()
        compose.onNodeWithTag("detail_bundle").assertIsDisplayed().performClick().performSemanticsAction(SemanticsActions.OnLongClick)
        compose.runOnIdle { assertEquals(before + 1, opened) }
        compose.runOnIdle { binder.bind(state.copy(extraInfo = DetailHeaderExtraInfoState.Android(info.copy(hasSplits = false))), null) }
        compose.onNodeWithTag("detail_bundle").assertDoesNotExist()
        compose.onNodeWithText("Size: 125 MB").assertIsDisplayed().assertHasNoClickAction()
      }
      compose.runOnIdle { binder.bind(state.copy(extraInfo = DetailHeaderExtraInfoState.Harmony("12", "10", "com.example")), null) }
      compose.onNodeWithText("Target: 12").assertIsDisplayed()
      compose.onNodeWithText("Min: 10").assertIsDisplayed()
      compose.onNodeWithText("jointUserId = com.example").assertIsDisplayed()
    }
  }

  @Test
  fun badgesAreSeparateSpeakingNodesWithScreenBoundsInBothDirections() {
    val direction = mutableStateOf(LayoutDirection.Ltr)
    val width = mutableStateOf(240.dp)
    var clicks = 0
    val abis = listOf(Constants.ARMV8, Constants.ARMV7, Constants.X86, Constants.MULTI_ARCH)
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      scenario.onActivity { activity ->
        val host = ComposeView(activity)
        activity.setContentView(host)
        host.setLibCheckerContent(GlobalContext.get().get()) {
          CompositionLocalProvider(LocalLayoutDirection provides direction.value) {
            Box {
              Box(Modifier.width(width.value)) {
                AbiBadges(
                  abis.map { abi ->
                    AbiLabelNode(abi, true, "ABI $abi", abi == Constants.ARMV8, if (abi == Constants.MULTI_ARCH) ({ clicks++ }) else null)
                  },
                  direction.value == LayoutDirection.Ltr
                )
              }
            }
          }
        }
      }
      for (dir in listOf(LayoutDirection.Ltr, LayoutDirection.Rtl)) {
        compose.runOnIdle { direction.value = dir }
        val bounds = abis.map { compose.onNodeWithContentDescription("ABI $it").assertIsDisplayed().fetchSemanticsNode().boundsInWindow }
        assertEquals(abis.size, bounds.distinct().size)
        assertEquals(dir == LayoutDirection.Ltr, bounds.first().left < bounds[1].left)
        compose.onNodeWithContentDescription("ABI ${Constants.MULTI_ARCH}").performClick()
      }
      compose.runOnIdle { width.value = 32.dp }
      compose.onNodeWithContentDescription("ABI ${Constants.ARMV8}").assertIsDisplayed()
      assertEquals(2, clicks)
    }
  }
}
