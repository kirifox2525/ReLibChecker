package com.absinthe.libchecker.domain.snapshot.track.ui

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.absinthe.libchecker.data.snapshot.GlobalSnapshotTrackChangeRepository
import com.absinthe.libchecker.database.entity.TrackItem
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.domain.settings.repository.NavigationEffect
import com.absinthe.libchecker.domain.snapshot.SnapshotRepository
import com.absinthe.libchecker.domain.snapshot.SnapshotSettingsRepository
import com.absinthe.libchecker.domain.snapshot.TrackOptions
import com.absinthe.libchecker.domain.snapshot.TrackSort
import com.absinthe.libchecker.domain.snapshot.track.model.TrackedAppListItem
import com.absinthe.libchecker.domain.snapshot.track.presentation.TrackViewModel
import com.absinthe.libchecker.domain.snapshot.track.presentation.TrackWorkflow
import com.absinthe.libchecker.domain.snapshot.track.presentation.filterTrackItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class TrackActivityInstrumentedTest {
  @get:Rule val compose = createEmptyComposeRule()

  @Test
  fun trackOptionsFilterWithoutChangingTrackingAndSortInBothDirections() {
    fun app(label: String, id: String, install: Long, update: Long, system: Boolean = false): TrackedAppListItem {
      val info = PackageInfo().apply {
        firstInstallTime = install
        lastUpdateTime = update
        applicationInfo = ApplicationInfo().apply { flags = if (system) ApplicationInfo.FLAG_SYSTEM else 0 }
      }
      return TrackedAppListItem(info, label, id, label, switchState = system)
    }
    val apps = listOf(
      app("Alpha", "org.z", 2, 3, system = true),
      app("Bravo", "org.a", 1, 2),
      app("Charlie", "org.c", 3, 1)
    )
    fun labels(options: TrackOptions, query: String = "") = filterTrackItems(apps, query, options).map { it.label }
    val defaults = TrackOptions()
    assertEquals(listOf("Alpha"), labels(defaults, "ORG.Z"))
    assertEquals(emptyList<String>(), labels(defaults.copy(searchPackageName = false), "org.z"))
    assertEquals(listOf("Bravo", "Charlie"), labels(defaults.copy(showSystemApps = false)))
    assertEquals(listOf("Bravo", "Charlie", "Alpha"), labels(defaults.copy(sort = TrackSort.PACKAGE_NAME)))
    assertEquals(listOf("Bravo", "Alpha", "Charlie"), labels(defaults.copy(sort = TrackSort.INSTALL_TIME)))
    assertEquals(listOf("Charlie", "Bravo", "Alpha"), labels(defaults.copy(sort = TrackSort.UPDATE_TIME)))
    assertEquals(listOf("Alpha", "Bravo", "Charlie"), labels(defaults.copy(sort = TrackSort.UPDATE_TIME, reverse = true)))
    assertTrue(apps.first().switchState)
  }

  @Test
  fun retainedSearchReflectsReplacementTrackedPackages() = runBlocking {
    val koin = GlobalContext.get()
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val changes = GlobalSnapshotTrackChangeRepository()
    var tracked = emptyList<TrackItem>()
    val snapshots = object : SnapshotRepository by koin.get<SnapshotRepository>() {
      override suspend fun getTrackItems() = tracked
    }
    val settings = object : SnapshotSettingsRepository by koin.get<SnapshotSettingsRepository>() {
      override var trackOptions = TrackOptions()
    }
    val store = ViewModelStore()
    try {
      withTimeout(30_000) {
        val model = withContext(Dispatchers.Main) {
          TrackViewModel(TrackWorkflow(context.packageManager, koin.get(), snapshots, changes), settings).also {
            store.put("track", it)
            it.loadTrackList()
          }
        }
        val name = model.uiState.first { it.items.isNotEmpty() }.items.first().packageName
        withContext(Dispatchers.Main) { model.setQuery(name) }
        val filtered = model.uiState.value.items.map { it.packageName }
        tracked = listOf(TrackItem(name))
        changes.markChanged()
        val updated = model.uiState.first { state -> state.items.any { it.packageName == name && it.switchState } }
        assertEquals(filtered, updated.items.map { it.packageName })
        tracked = emptyList()
        changes.markChanged()
        model.uiState.first { state -> state.items.none { it.switchState } }
        Unit
      }
    } finally {
      withContext(Dispatchers.Main) { store.clear() }
    }
  }

  @Test
  fun stateHolderIsDisabledBeforeInitialListRowsAreInserted() {
    withLoadedList {
      compose.onNodeWithTag("track_loading").assertDoesNotExist()
      compose.onNodeWithTag("track_empty").assertDoesNotExist()
      compose.onAllNodes(isToggleable())[0].assertIsDisplayed()
    }
  }

  @Test
  fun emptyHolderIsDisabledBeforeFilteredRowsAreRestored() {
    withLoadedList {
      compose.onNodeWithTag("home_action_search").performClick()
      val field = compose.onNode(hasSetTextAction())
      field.performTextReplacement("__codex_no_track_item_should_match_8f31c__")
      waitFor("track_empty")
      compose.onNodeWithTag("track_list").assertDoesNotExist()
      field.performTextReplacement("")
      waitFor("track_list")
      compose.onNodeWithTag("track_empty").assertDoesNotExist()
      compose.onAllNodes(isToggleable())[0].assertIsDisplayed()
    }
  }

  @Test
  fun titleStaysFixedAfterScrollingRelayoutAndBlurChanges() {
    val settings = GlobalContext.get().get<AppearanceSettingsRepository>()
    val original = settings.navigationEffect
    try {
      withLoadedList { scenario ->
        val list = compose.onNodeWithTag("track_list")
        val title = compose.onNodeWithTag("home_title_bar")
        // The glass container includes the status bar inset. Measure the visible action in both modes.
        val search = compose.onNodeWithTag("home_action_search")
        fun actionCenter() = search.getUnclippedBoundsInRoot().let { (it.top + it.bottom) / 2 }
        val center = actionCenter()
        for (effect in listOf(NavigationEffect.OFF, NavigationEffect.BLUR, NavigationEffect.OFF)) {
          compose.runOnIdle { settings.navigationEffect = effect }
          list.performScrollToIndex(8)
          scenario.onActivity { it.window.decorView.requestLayout() }
          title.assertIsDisplayed()
          assertEquals(center, actionCenter())
          val scroll = list.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
          compose.runOnIdle { assertTrue(scroll.value() > 0f) }
          list.performScrollToIndex(0)
          title.assertIsDisplayed()
        }
      }
    } finally {
      compose.runOnIdle { settings.navigationEffect = original }
    }
  }

  private fun waitFor(tag: String) {
    compose.waitUntil(20_000) { compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }
  }

  private fun withLoadedList(test: (ActivityScenario<TrackActivity>) -> Unit) {
    ActivityScenario.launch(TrackActivity::class.java).use {
      waitFor("track_list")
      test(it)
    }
  }
}
