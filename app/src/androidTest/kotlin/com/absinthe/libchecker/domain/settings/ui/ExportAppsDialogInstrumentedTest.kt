package com.absinthe.libchecker.domain.settings.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import com.absinthe.libchecker.domain.app.detail.ui.view.XmlBottomSheetView
import com.absinthe.libchecker.domain.settings.model.ExportAppsDialogState as State
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.GlobalContext

class ExportAppsDialogInstrumentedTest {
  @get:Rule val compose = createEmptyComposeRule()

  @Test
  fun progressSurvivesCancellationAndRetry() {
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      lateinit var body: ExportAppsDialogView
      scenario.onActivity { activity ->
        body = ExportAppsDialogView(activity)
        activity.setContentView(
          ComposeView(activity).apply {
            setLibCheckerContent(GlobalContext.get().get<AppearanceSettingsRepository>()) { body.Content(Modifier) }
          }
        )
      }
      fun bind(state: State) = compose.runOnIdle { body.bind(state) {} }
      bind(State.Exporting(0))
      compose.onNodeWithTag("export_progress").assertIsDisplayed()
      bind(State.Cancelling)
      compose.onNodeWithTag("export_primary").assertIsNotEnabled()
      bind(State.Incomplete(null, empty = false))
      compose.onNodeWithTag("export_progress").assertDoesNotExist()
      bind(State.Exporting(42))
      compose.onNodeWithTag("export_progress").assertIsDisplayed()
      compose.onNodeWithTag("export_primary").assertIsEnabled()
      bind(State.Exporting(95, canCancel = false))
      compose.onNodeWithTag("export_primary").assertIsNotEnabled()
    }
  }

  @Test
  fun xmlSheetShowsManifestText() {
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      scenario.onActivity { activity ->
        val body = XmlBottomSheetView(activity).apply { setText("<manifest />") }
        activity.setContentView(
          ComposeView(activity).apply {
            setLibCheckerContent(GlobalContext.get().get<AppearanceSettingsRepository>()) { body.Content(Modifier) }
          }
        )
      }
      compose.onNodeWithText("<manifest />").assertIsDisplayed()
    }
  }
}
