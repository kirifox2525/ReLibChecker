package com.absinthe.libchecker.domain.app.detail.ui.view

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.utils.apk.locale.PackagedLanguageCoverage
import com.absinthe.libchecker.utils.apk.locale.PackagedLanguageRow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class LanguageResourcesBottomSheetInstrumentedTest {
  @get:org.junit.Rule val compose = createEmptyComposeRule()

  @Test
  fun zeroHasAnEmptyTrackButMissingResourcesAndUncertainResultsHaveNoTrack() {
    val data = PackagedLanguageCoverage(
      defaultStringCount = 701,
      defaultOnlyStringCount = 32,
      languages = listOf(PackagedLanguageRow("de", 669), PackagedLanguageRow("pt-BR", 409), PackagedLanguageRow("fi", 0), PackagedLanguageRow("fr", null)),
      incomplete = false,
      declarationsIncomplete = false
    )
    val state = mutableStateOf<PackagedLanguageCoverage?>(null)
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      scenario.onActivity { activity ->
        val host = ComposeView(activity)
        activity.setContentView(host)
        host.setLibCheckerContent(GlobalContext.get().get()) { LanguageResources(state.value) }
      }
      compose.onNodeWithText(context.getString(R.string.loading)).assertIsDisplayed()
      compose.runOnIdle { state.value = data.copy(defaultLanguageTag = "en-US") }
      fun row(index: Int) {
        compose.onNodeWithTag("languages").performScrollToIndex(index)
      }
      fun progress(id: String) = compose.onNodeWithTag("coverage_$id").assertIsDisplayed().fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.ProgressBarRangeInfo].current
      row(1)
      compose.onNodeWithText("en-US").assertIsDisplayed()
      assertEquals(1f, progress("default"), 0.001f)
      row(3)
      assertEquals(409f / 669f, progress("pt-BR"), 0.001f)
      row(4)
      assertEquals(0f, progress("fi"), 0.001f)
      row(5)
      compose.onNodeWithTag("coverage_fr").assertDoesNotExist()
      compose.onNodeWithText(context.getString(R.string.language_resources_unavailable)).assertIsDisplayed()
      compose.runOnIdle { state.value = data.copy(incomplete = true) }
      row(0)
      compose.onNodeWithText(context.getString(R.string.language_resources_partial)).assertIsDisplayed()
      compose.onNodeWithTag("coverage_default").assertDoesNotExist()
      row(3)
      compose.onNodeWithTag("coverage_pt-BR").assertDoesNotExist()
      compose.runOnIdle { state.value = data.copy(defaultStringCount = 32, languages = listOf(PackagedLanguageRow("fi", 0))) }
      row(0)
      compose.onNodeWithText(context.getString(R.string.language_no_default_strings)).assertIsDisplayed()
      compose.onNodeWithTag("coverage_fi").assertDoesNotExist()
      compose.runOnIdle { state.value = data.copy(defaultStringCount = 80, defaultOnlyStringCount = 0, declarationsIncomplete = true, languages = listOf(PackagedLanguageRow("fr", 80))) }
      row(0)
      compose.onNodeWithText(context.getString(R.string.language_declarations_partial)).assertIsDisplayed()
      row(2)
      assertEquals(1f, progress("fr"), 0.001f)
    }
  }
}
