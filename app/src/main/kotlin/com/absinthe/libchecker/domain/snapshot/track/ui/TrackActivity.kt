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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import com.absinthe.libchecker.domain.snapshot.TrackOptions
import com.absinthe.libchecker.domain.snapshot.TrackSort
import com.absinthe.libchecker.domain.snapshot.track.model.TrackedAppListItem
import com.absinthe.libchecker.domain.snapshot.track.presentation.TrackViewModel
import com.absinthe.libchecker.ui.base.BaseActivity
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.ui.home.HomeTopBarAction
import com.absinthe.libchecker.ui.home.HomeTopBarPageConfig
import com.absinthe.libchecker.ui.home.HomeTopBarSearch
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.verticalScrollBar
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter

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
      val anchor = rememberGlassPopupAnchor()
      var menu by remember { mutableStateOf(false) }
      val sort = HomeTopBarAction(
        id = R.id.track_sort,
        symbol = MiuixIcons.Symbol.Tune,
        contentDescriptionRes = R.string.menu_sort,
        testTag = "track_sort",
        visible = state.isSearchVisible,
        popupAnchor = anchor,
        onClick = { menu = !menu }
      )
      LaunchedEffect(state.query, state.options) {
        if (state.isSearchVisible) list.scrollToItem(0)
      }
      SnapshotPage(
        title = stringResource(R.string.album_item_track_title),
        config = HomeTopBarPageConfig(search = search, actions = listOf(sort)),
        scrolled = list.canScrollBackward,
        onBack = { requireActivity().onBackPressedDispatcher.onBackPressed() },
        overlay = { backdrop ->
          Box(Modifier.fillMaxSize()) {
            GlassIconDropdownMenu(
              show = menu,
              onDismissRequest = { menu = false },
              anchor = anchor,
              anchorContent = { Icon(rememberSymbolPainter(sort.symbol), null, Modifier.size(24.dp)) },
              entries = trackMenuEntries(state.options, viewModel::setOptions),
              backdrop = backdrop,
              sizing = GlassPopupSizing(maxWidth = 360.dp, safeMargin = 16.dp),
              collapseOnSelection = false
            )
          }
        }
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

@Composable
private fun trackMenuEntries(options: TrackOptions, update: (TrackOptions) -> Unit): List<DropdownEntry> {
  val sorts = TrackSort.entries.map { sort ->
    val label = when (sort) {
      TrackSort.NAME -> R.string.adv_sort_by_name
      TrackSort.PACKAGE_NAME -> R.string.track_package_name
      TrackSort.INSTALL_TIME -> R.string.lib_detail_app_installed_time
      TrackSort.UPDATE_TIME -> R.string.adv_sort_by_time
    }
    DropdownItem(text = stringResource(label), selected = options.sort == sort, onClick = { update(options.copy(sort = sort)) })
  }
  val toggles = listOf(
    DropdownItem(
      text = stringResource(R.string.track_search_package),
      selected = options.searchPackageName,
      onClick = { update(options.copy(searchPackageName = !options.searchPackageName)) }
    ),
    DropdownItem(
      text = stringResource(R.string.adv_show_system_apps),
      selected = options.showSystemApps,
      onClick = { update(options.copy(showSystemApps = !options.showSystemApps)) }
    ),
    DropdownItem(
      text = stringResource(R.string.track_reverse),
      selected = options.reverse,
      onClick = { update(options.copy(reverse = !options.reverse)) }
    )
  )
  return listOf(DropdownEntry(sorts), DropdownEntry(toggles))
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
