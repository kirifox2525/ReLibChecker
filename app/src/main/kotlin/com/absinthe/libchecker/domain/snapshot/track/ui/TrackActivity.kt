package com.absinthe.libchecker.domain.snapshot.track.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.absinthe.libchecker.R
import com.absinthe.libchecker.databinding.ActivityTrackBinding
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.domain.snapshot.SnapshotPage
import com.absinthe.libchecker.domain.snapshot.track.model.TrackedAppListItem
import com.absinthe.libchecker.domain.snapshot.track.presentation.TrackViewModel
import com.absinthe.libchecker.ui.base.BaseActivity
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.ui.home.HomeTopBarPageConfig
import com.absinthe.libchecker.ui.home.HomeTopBarSearch
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.verticalScrollBar
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.SwitchPreference

class TrackActivity : BaseActivity<ActivityTrackBinding>() {
  override fun inflateBinding(inflater: LayoutInflater) = ActivityTrackBinding.inflate(inflater)
}

@OptIn(ExperimentalScrollBarApi::class)
class TrackFragment : Fragment(R.layout.fragment_snapshot_tool) {
  private val appearanceSettings: AppearanceSettingsRepository by inject()
  private val viewModel: TrackViewModel by viewModel()

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    viewModel.loadTrackList()
    (view as ComposeView).setLibCheckerContent(appearanceSettings) {
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      var expanded by rememberSaveable { mutableStateOf(false) }
      val list = rememberLazyListState()
      val closeSearch = {
        viewModel.setQuery("")
        expanded = false
      }
      BackHandler(enabled = expanded, onBack = closeSearch)
      val search = HomeTopBarSearch(
        visible = state.isSearchVisible,
        query = state.query,
        expanded = expanded,
        onQueryChange = viewModel::setQuery,
        onExpandedChange = { if (it) expanded = true else closeSearch() }
      )
      LaunchedEffect(state.query) {
        if (state.isSearchVisible) list.scrollToItem(0)
      }
      SnapshotPage(
        title = stringResource(R.string.album_item_track_title),
        config = HomeTopBarPageConfig(search = search),
        scrolled = list.canScrollBackward,
        onBack = { requireActivity().onBackPressedDispatcher.onBackPressed() }
      ) { top ->
        when {
          state.isLoading -> Box(Modifier.fillMaxSize().testTag("track_loading"), Alignment.Center) {
            CircularProgressIndicator()
          }

          state.loadFailed -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            TextButton(text = stringResource(R.string.package_list_load_failed), onClick = viewModel::loadTrackList)
          }

          state.items.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            Text(stringResource(R.string.empty_list), modifier = Modifier.testTag("track_empty"))
          }

          else -> {
            val groups = remember(state.items) { state.items.partition { it.switchState } }
            val padding = PaddingValues(
              start = LcSize.pageInset,
              end = LcSize.pageInset,
              top = top,
              bottom = LcSize.pageInset
            )
            LazyColumn(
              state = list,
              modifier = Modifier.fillMaxSize().testTag("track_list")
                .verticalScrollBar(list, trackPadding = PaddingValues(top = top)),
              contentPadding = padding
            ) {
              trackGroup(R.string.track_enabled, groups.first, viewModel::setPackageTracked)
              trackGroup(R.string.track_disabled, groups.second, viewModel::setPackageTracked)
            }
          }
        }
      }
    }
  }
}

private fun LazyListScope.trackGroup(
  title: Int,
  apps: List<TrackedAppListItem>,
  onChange: (String, Boolean) -> Unit
) {
  if (apps.isEmpty()) return
  item(key = title) {
    SmallTitle(
      text = stringResource(title, apps.size),
      insideMargin = PaddingValues(horizontal = LcSize.pageInset, vertical = 8.dp)
    )
  }
  itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
    val top = if (index == 0) LcSize.cardRadius else 0.dp
    val bottom = if (index == apps.lastIndex) LcSize.cardRadius else 0.dp
    Card(
      modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(top, top, bottom, bottom)),
      cornerRadius = 0.dp
    ) {
      SwitchPreference(
        title = app.label,
        summary = app.packageName,
        checked = app.switchState,
        onCheckedChange = { onChange(app.packageName, it) },
        startAction = { AppIcon(app.packageInfo, modifier = Modifier.padding(end = LcSize.groupGap), size = 36.dp) },
        modifier = Modifier.testTag("track_app_" + app.packageName)
      )
    }
  }
}
