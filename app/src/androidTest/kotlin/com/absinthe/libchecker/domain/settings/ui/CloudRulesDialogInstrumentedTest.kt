package com.absinthe.libchecker.domain.settings.ui

import android.app.Activity
import android.content.Intent
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.fragment.app.Fragment
import androidx.preference.ListPreference
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.domain.home.ui.MainActivity
import com.absinthe.libchecker.domain.rules.CloudRulesRepository
import com.absinthe.libchecker.domain.rules.CloudRulesUpdatePlan
import com.absinthe.libchecker.domain.rules.RuleBundleManifest
import com.absinthe.libchecker.domain.rules.RuleSettingsRepository
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackActivity
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class CloudRulesDialogInstrumentedTest {
  @get:Rule val compose = createEmptyComposeRule()

  @Test
  fun rulesRowShowsUpdateUntilTheNewCatalogIsActive() = withRepository { repository ->
    val koin = GlobalContext.get()
    val original = koin.get<RuleSettingsRepository>()
    val active = MutableStateFlow<Int?>(48)
    koin.declare<RuleSettingsRepository>(object : RuleSettingsRepository by original {
      override val activeRuleVersion = active
      override fun selectRemoteRepository(repository: String) = Unit
    })
    try {
      val context = InstrumentationRegistry.getInstrumentation().targetContext
      val intent = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_APPLICATION_PREFERENCES)
      val update = context.getString(R.string.settings_update_available)
      fun MainActivity.settings(): SettingsFragment {
        val container = supportFragmentManager.fragments.filterIsInstance<SettingsContainerFragment>().single()
        return container.childFragmentManager.fragments.filterIsInstance<SettingsFragment>().single()
      }

      fun awaitBadge(visible: Boolean) {
        val row = hasTestTag(Constants.PREF_CLOUD_RULES)
        val badge = hasContentDescription(update) and hasAnyAncestor(row)
        compose.waitUntil(10_000L) {
          compose.onAllNodes(row).fetchSemanticsNodes().isNotEmpty() &&
            compose.onAllNodes(badge, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() == visible
        }
      }

      ActivityScenario.launch<MainActivity>(intent).use { scenario ->
        compose.waitUntil(15_000) {
          var ready = false
          scenario.onActivity { activity ->
            ready = activity.supportFragmentManager.fragments.filterIsInstance<SettingsContainerFragment>()
              .any { host -> host.childFragmentManager.fragments.any { it is SettingsFragment && it.isResumed } }
          }
          ready
        }
        val background = repository.nextRequest()
        val dialog = CloudRulesDialogFragment()
        scenario.onActivity { activity ->
          dialog.showNow(activity.settings().childFragmentManager, "rules")
        }
        compose.onNodeWithTag("cloud_rules_loading").assertIsDisplayed()
        scenario.onActivity { dialog.dismissNow() }
        val reopened = CloudRulesDialogFragment()
        scenario.onActivity { activity ->
          reopened.showNow(activity.settings().childFragmentManager, "rules")
        }
        compose.onNodeWithTag("cloud_rules_loading").assertIsDisplayed()
        background.complete(repository.plan)
        action(R.string.rules_btn_update)
        scenario.onActivity { activity ->
          reopened.dismissNow()
          activity.settings().scrollToPreference(Constants.PREF_CLOUD_RULES)
        }
        awaitBadge(true)
        assertEquals(1, repository.calls.get())
        assertEquals(0, repository.cancellations.get())
        active.value = 49
        awaitBadge(false)
        active.value = 48
        awaitBadge(true)
        scenario.onActivity { activity ->
          requireNotNull(activity.settings().findPreference<ListPreference>(Constants.PREF_RULES_REPO))
            .callChangeListener(Constants.REPO_GITHUB)
        }
        val obsolete = repository.nextRequest()
        awaitBadge(false)
        scenario.onActivity { activity ->
          requireNotNull(activity.settings().findPreference<ListPreference>(Constants.PREF_RULES_REPO))
            .callChangeListener(Constants.REPO_GITLAB)
        }
        repository.nextRequest().completeExceptionally(IOException("Offline"))
        scenario.await { repository.cancellations.get() == 1 }
        obsolete.complete(repository.plan)
        awaitBadge(false)
      }
    } finally {
      koin.declare<RuleSettingsRepository>(original)
    }
  }

  @Test
  fun retryShowsOneLoadingIndicator() = withRepository { repository ->
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      val dialog = scenario.showCloudRules()
      repository.nextRequest().complete(null)
      action(R.string.toast_cloud_rules_update_error).performClick()
      repository.nextRequest()
      compose.onNodeWithTag("cloud_rules_loading").assertIsDisplayed()
      compose.onNodeWithText(label(R.string.toast_cloud_rules_update_error)).assertDoesNotExist()
      scenario.onActivity { dialog.dismissNow() }
    }
  }

  @Test
  fun failedAndEmptyResponsesCanRetryAndRecover() = withRepository { repository ->
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      val dialog = scenario.showCloudRules()
      repository.nextRequest().completeExceptionally(IOException("Offline"))
      val retryButton = action(R.string.toast_cloud_rules_update_error)
      verifyVersions("48", "?")
      retryButton.performClick()
      val retry = repository.nextRequest()
      compose.onNodeWithTag("cloud_rules_loading").assertIsDisplayed()
      retry.complete(null)
      action(R.string.toast_cloud_rules_update_error).performClick()
      repository.nextRequest().complete(repository.plan)
      action(R.string.rules_btn_update)
      verifyVersions("48", "49")
      compose.onNodeWithText(label(R.string.toast_cloud_rules_update_error)).assertDoesNotExist()
      scenario.onActivity { dialog.dismissNow() }
      assertEquals(3, repository.calls.get())
    }
  }

  @Test
  fun dismissCancelsPendingVersionRequest() = withRepository { repository ->
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      val dialog = scenario.showCloudRules()
      repository.nextRequest()
      scenario.onActivity { dialog.dismissNow() }
      scenario.await { repository.cancellations.get() == 1 }
      assertEquals(1, repository.calls.get())
    }
  }

  @Test
  fun reopenedDialogWaitsForUpdateAndQueriesCurrentSource() = withRepository { repository ->
    ActivityScenario.launch(TrackActivity::class.java).use { scenario ->
      val dialog = scenario.showCloudRules()
      repository.nextRequest().complete(repository.plan)
      action(R.string.rules_btn_update).performClick()
      scenario.onActivity { dialog.dismissNow() }
      val reopened = CloudRulesDialogFragment()
      scenario.onActivity { activity ->
        val parent = activity.supportFragmentManager.findFragmentByTag("cloud-rules-test")!!
        reopened.showNow(parent.childFragmentManager, "cloud-rules")
      }
      repository.updated.complete(49)
      repository.nextRequest().complete(
        repository.plan.copy(
          localVersion = 49,
          url = "https://other.invalid/archive",
          manifest = repository.plan.manifest.copy(dataVersion = 50)
        )
      )
      action(R.string.rules_btn_update)
      verifyVersions("49", "50")
      assertEquals(2, repository.calls.get())
    }
  }

  private fun label(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

  private fun action(id: Int): SemanticsNodeInteraction {
    val text = label(id)
    compose.waitUntil(5000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    return compose.onNodeWithText(text).assertIsDisplayed().assertIsEnabled()
  }

  private fun verifyVersions(local: String, remote: String) {
    compose.onNodeWithTag("cloud_rules_loading").assertDoesNotExist()
    compose.onNodeWithText(local, useUnmergedTree = true).assertIsDisplayed()
    compose.onNodeWithText(remote, useUnmergedTree = true).assertIsDisplayed()
  }

  private fun ActivityScenario<TrackActivity>.showCloudRules(): CloudRulesDialogFragment {
    val dialog = CloudRulesDialogFragment()
    onActivity { activity ->
      val parent = Fragment()
      activity.supportFragmentManager.beginTransaction().add(parent, "cloud-rules-test").commitNow()
      dialog.showNow(parent.childFragmentManager, "cloud-rules")
    }
    return dialog
  }

  private fun <T : Activity> ActivityScenario<T>.await(condition: (T) -> Boolean) {
    val deadline = System.nanoTime() + 5_000_000_000L
    while (System.nanoTime() < deadline) {
      var matched = false
      onActivity { matched = condition(it) }
      if (matched) return
      Thread.sleep(25)
    }
    throw AssertionError("Cloud rules UI did not reach the expected state")
  }

  private fun withRepository(block: (PendingCloudRulesRepository) -> Unit) {
    val koin = GlobalContext.get()
    val original = koin.get<CloudRulesRepository>()
    val repository = PendingCloudRulesRepository(original)
    koin.declare<CloudRulesRepository>(repository)
    try {
      block(repository)
    } finally {
      InstrumentationRegistry.getInstrumentation().waitForIdleSync()
      koin.declare<CloudRulesRepository>(original)
    }
  }

  private class PendingCloudRulesRepository(original: CloudRulesRepository) : CloudRulesRepository by original {
    val plan = CloudRulesUpdatePlan(48, "https://example.invalid/archive", RuleBundleManifest(5, 49, "", "", "", 1, emptyMap(), emptyMap()))
    val updated = CompletableDeferred<Int>()

    override suspend fun update(plan: CloudRulesUpdatePlan): Int {
      assertEquals(this.plan, plan)
      return updated.await()
    }

    val calls = AtomicInteger()
    val cancellations = AtomicInteger()
    private val requests = Channel<CompletableDeferred<CloudRulesUpdatePlan?>>(Channel.UNLIMITED)

    override suspend fun getLocalVersion(): Int = 48

    override suspend fun getVersionInfo(): CloudRulesUpdatePlan? {
      calls.incrementAndGet()
      val result = CompletableDeferred<CloudRulesUpdatePlan?>()
      requests.send(result)
      return runCatching {
        result.await()
      }.getOrElse { e ->
        if (e !is CancellationException) throw e
        cancellations.incrementAndGet()
        throw e
      }
    }

    fun nextRequest(): CompletableDeferred<CloudRulesUpdatePlan?> = runBlocking {
      withTimeout(5_000) { requests.receive() }
    }
  }
}
