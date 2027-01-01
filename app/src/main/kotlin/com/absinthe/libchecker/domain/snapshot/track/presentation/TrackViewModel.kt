package com.absinthe.libchecker.domain.snapshot.track.presentation

import android.content.pm.ApplicationInfo
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.absinthe.libchecker.domain.app.repository.PackageListLoadException
import com.absinthe.libchecker.domain.snapshot.SnapshotSettingsRepository
import com.absinthe.libchecker.domain.snapshot.TrackOptions
import com.absinthe.libchecker.domain.snapshot.TrackSort
import com.absinthe.libchecker.domain.snapshot.track.model.TrackedAppListItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

class TrackViewModel(
  private val trackWorkflow: TrackWorkflow,
  private val settings: SnapshotSettingsRepository
) : ViewModel() {

  private val _uiState = MutableStateFlow(TrackListUiState(options = settings.trackOptions))
  val uiState = _uiState.asStateFlow()

  private var loadJob: Job? = null
  private var allItems = emptyList<TrackedAppListItem>()
  private val query get() = _uiState.value.query

  fun loadTrackList() {
    if (loadJob?.isActive == true) {
      return
    }

    loadJob = viewModelScope.launch {
      val apps = runCatching {
        withContext(Dispatchers.IO) { trackWorkflow.getItems() }
      }.getOrElse { e ->
        if (e !is PackageListLoadException) throw e
        Timber.w(e)
        _uiState.value = _uiState.value.copy(isLoading = false, loadFailed = true)
        return@launch
      }
      // A database restore can replace the entire tracked set while this screen is retained.
      // Keep the installed labels and the current search, and only read the changed switches.
      trackWorkflow.revisions.collectLatest {
        val tracked = trackWorkflow.trackedPackages()
        fun applySwitches(items: List<TrackedAppListItem>) = items.map { app ->
          val checked = app.packageName in tracked
          if (checked == app.switchState) app else app.copy(switchState = checked)
        }

        allItems = applySwitches(apps)
        _uiState.value = _uiState.value.copy(
          items = filterTrackItems(allItems, query, _uiState.value.options),
          isLoading = false,
          loadFailed = false,
          isSearchVisible = true
        )
      }
    }
  }

  fun setQuery(query: String) {
    _uiState.value = _uiState.value.copy(
      query = query,
      items = filterTrackItems(allItems, query, _uiState.value.options)
    )
  }

  fun setOptions(options: TrackOptions) {
    if (options == _uiState.value.options) return
    settings.trackOptions = options
    _uiState.value = _uiState.value.copy(options = options, items = filterTrackItems(allItems, query, options))
  }

  fun setPackageTracked(packageName: String, tracked: Boolean) {
    viewModelScope.launch {
      trackWorkflow.setPackageTracked(packageName, tracked)
    }
  }
}

internal fun filterTrackItems(
  items: List<TrackedAppListItem>,
  query: String,
  options: TrackOptions
): List<TrackedAppListItem> {
  val filtered = items.filter { app ->
    (options.showSystemApps || (app.packageInfo.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM == 0) &&
      (app.label.contains(query, ignoreCase = true) || (options.searchPackageName && app.packageName.contains(query, ignoreCase = true)))
  }
  // TrackWorkflow has already collated the names off the main thread.
  val sorted = when (options.sort) {
    TrackSort.NAME -> filtered
    TrackSort.PACKAGE_NAME -> filtered.sortedBy { it.packageName }
    TrackSort.INSTALL_TIME -> filtered.sortedBy { it.packageInfo.firstInstallTime }
    TrackSort.UPDATE_TIME -> filtered.sortedBy { it.packageInfo.lastUpdateTime }
  }
  return if (options.reverse) sorted.asReversed() else sorted
}

data class TrackListUiState(
  val items: List<TrackedAppListItem> = emptyList(),
  val isLoading: Boolean = true,
  val loadFailed: Boolean = false,
  val isSearchVisible: Boolean = false,
  val options: TrackOptions = TrackOptions(),
  val query: String = ""
)
