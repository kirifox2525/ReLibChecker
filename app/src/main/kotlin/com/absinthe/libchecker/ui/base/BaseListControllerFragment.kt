package com.absinthe.libchecker.ui.base

import android.content.res.Configuration
import androidx.viewbinding.ViewBinding
import com.absinthe.libchecker.domain.home.presentation.HomeViewModel
import com.absinthe.libchecker.ui.home.HomeTopBarAction
import com.absinthe.libchecker.ui.home.HomeTopBarHost
import com.absinthe.libchecker.ui.home.HomeTopBarPageConfig
import com.absinthe.libchecker.ui.home.HomeTopBarSearch
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import rikka.widget.borderview.BorderRecyclerView

abstract class BaseListControllerFragment<T : ViewBinding> : BaseFragment<T>() {

  private val homeViewModel: HomeViewModel by activityViewModel()
  private val topBarHost get() = activity as? HomeTopBarHost
  internal var listScreen: ListScreenDelegate? = null
    private set
  protected var isListReady = false
  protected var allowRefreshing = false
  protected open val alternateScrollTarget: android.view.View? get() = null

  private var topBarSuppressed = false
  private var searchVisible = false
  private var searchQuery = ""
  private var searchSuppressIme = false
  private var emptyShakeToken = 0
  private var emptySearchQuery: String? = null
  protected var isSearchExpanded = false
    private set

  protected open val retainedSearchQuery: String get() = ""

  protected open fun consumeSuppressImeOnSearchRestore(): Boolean = false

  protected open fun buildTopBarActions(): List<HomeTopBarAction> = emptyList()

  // FragmentStateAdapter caps all non-selected pages at STARTED.
  override fun onResume() {
    super.onResume()
    listScreen?.show(alternateScrollTarget)
    val initial = initialListSearchState(retainedSearchQuery, homeViewModel.navigation.value.restoreSearch)
    searchQuery = initial.query
    isSearchExpanded = initial.shouldExpand
    searchSuppressIme = shouldSuppressImeAfterSearchRestore(consumeSuppressImeOnSearchRestore(), initial.shouldExpand)
    searchVisible = isListReady
    publishTopBar()
  }

  override fun onPause() {
    listScreen?.hide()
    emptySearchQuery = null
    super.onPause()
  }

  internal fun returnToTop() {
    if (allowRefreshing && listScreen?.animateReturnTop() != true) refreshAtTop()
  }

  protected open fun refreshAtTop() = Unit

  protected fun suppressTopBarPreservingSearch() {
    topBarSuppressed = true
    if (isResumed) topBarHost?.clearTopBarPage()
  }

  protected fun restoreTopBar() {
    topBarSuppressed = false
    publishTopBar()
  }

  protected fun setSearchVisible(visible: Boolean) {
    if (searchVisible == visible) return
    searchVisible = visible
    publishTopBar()
  }

  protected fun onSearchResultsApplied(query: String, isEmpty: Boolean) {
    if (!isResumed || searchQuery != query) return
    if (query.isBlank() || !isEmpty) {
      emptySearchQuery = null
      return
    }
    if (!isSearchExpanded || emptySearchQuery == query) return
    emptySearchQuery = query
    emptyShakeToken++
    publishTopBar()
  }

  protected fun publishTopBar() {
    if (!isResumed || view == null) return
    val host = topBarHost ?: return
    if (topBarSuppressed) {
      host.clearTopBarPage()
      return
    }
    host.updateTopBarPage(
      HomeTopBarPageConfig(
        search = HomeTopBarSearch(
          visible = searchVisible,
          query = searchQuery,
          expanded = isSearchExpanded,
          suppressIme = searchSuppressIme,
          emptyShakeToken = emptyShakeToken,
          onQueryChange = { value ->
            if (shouldHandleListSearchQueryChange(viewLifecycleOwnerLiveData.value?.lifecycle?.currentState)) {
              if (searchQuery != value) {
                searchQuery = value
                searchSuppressIme = false
                listScreen?.searchCleared = value.isEmpty()
                publishTopBar()
                onListQueryChanged(value)
              }
            }
          },
          onExpandedChange = { expanded ->
            if (isSearchExpanded != expanded) {
              isSearchExpanded = expanded
              searchSuppressIme = false
              if (!expanded) {
                emptySearchQuery = null
              }
              publishTopBar()
            }
          }
        ),
        actions = buildTopBarActions()
      )
    )
  }

  protected abstract fun onListQueryChanged(query: String)

  protected fun wireListScreenChrome(list: BorderRecyclerView) {
    listScreen = ListScreenDelegate(this, list)
  }

  protected fun createListScreenLayoutManager(configuration: Configuration) = ListScreenChrome.layoutManager(requireContext(), configuration)

  override fun onConfigurationChanged(newConfig: Configuration) {
    listScreen?.cancelReturnTop()
    super.onConfigurationChanged(newConfig)
  }

  override fun onDestroyView() {
    emptySearchQuery = null
    listScreen?.dispose()
    listScreen = null
    super.onDestroyView()
  }
}
