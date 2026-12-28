package com.absinthe.libchecker.ui.base

import android.os.SystemClock
import androidx.appcompat.widget.Toolbar
import androidx.test.core.app.ActivityScenario
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.home.ui.MainActivity
import com.absinthe.libchecker.view.app.HomeNavigationHost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmptySearchFeedbackInstrumentedTest {
  @Test
  fun restoringAndReplacingMenusOnlyForwardsEditsFromTheActiveSearch() {
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      scenario.onActivity { activity ->
        val page = activity.supportFragmentManager.findFragmentByTag("f0") as BaseListControllerFragment<*>
        val edits = mutableListOf<String>()
        val delegate = ListSearchDelegate(page) { edits.add(it) }
        fun restore(): ListSearchView {
          val toolbar = Toolbar(activity).apply { inflateMenu(R.menu.app_list_menu) }
          delegate.bind(toolbar.menu, "retained", toolbarExpanded = true, ready = true, suppressIme = false)
          assertTrue(delegate.expanded)
          return toolbar.menu.findItem(R.id.search).actionView as ListSearchView
        }

        val old = restore()
        val current = restore()
        assertEquals("retained", current.query.toString())
        old.edit("stale")
        current.edit("edited")
        current.edit("")
        delegate.unbind()
        current.edit("detached")
        assertEquals(listOf("edited", ""), edits)
      }
    }
  }

  @Test
  fun emptySearchTriggersFeedbackOnceAndClearingResetsOnAllHomeLists() {
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      for (destination in listOf(R.id.navigation_app_list, R.id.navigation_classify, R.id.navigation_snapshot)) {
        scenario.onActivity {
          it.findViewById<HomeNavigationHost>(R.id.nav_view).selectedItemId = destination
        }
        SystemClock.sleep(600)
        var ready = false
        val deadline = SystemClock.uptimeMillis() + 30_000
        while (!ready && SystemClock.uptimeMillis() < deadline) {
          scenario.onActivity {
            ready = it.topBarPageConfig.search?.visible == true
          }
          SystemClock.sleep(50)
        }
        assertTrue("Search must be ready on destination $destination", ready)
        var initialToken = 0
        scenario.onActivity {
          val search = requireNotNull(it.topBarPageConfig.search)
          initialToken = search.emptyShakeToken
          search.onExpandedChange(true)
          search.onQueryChange("lc_no_matching_result_7d529")
        }
        var shaken = false
        val shakeDeadline = SystemClock.uptimeMillis() + 5_000
        while (!shaken && SystemClock.uptimeMillis() < shakeDeadline) {
          scenario.onActivity {
            shaken = (it.topBarPageConfig.search?.emptyShakeToken ?: 0) > initialToken
          }
          SystemClock.sleep(50)
        }
        assertTrue("Empty search must trigger feedback on destination $destination", shaken)
        var tokenAfterShake = 0
        scenario.onActivity {
          val search = requireNotNull(it.topBarPageConfig.search)
          tokenAfterShake = search.emptyShakeToken
          search.onQueryChange("")
        }
        SystemClock.sleep(500)
        scenario.onActivity {
          val search = requireNotNull(it.topBarPageConfig.search)
          assertEquals("Clearing must not trigger shake", tokenAfterShake, search.emptyShakeToken)
          it.collapseTopBarSearch()
        }
      }
    }
  }
}
