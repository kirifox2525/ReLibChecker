package com.absinthe.libchecker.domain.snapshot.comparison.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.snapshot.list.model.SnapshotTimeNodeListData
import com.absinthe.libchecker.domain.snapshot.timenode.ui.TimeNodeItemCard
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.ui.theme.LocalAppearance
import kotlinx.coroutines.flow.Flow
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ConvertFile
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ComparisonSourceSheet(
  visible: Boolean,
  backdrop: Backdrop?,
  selectedTimestamp: Long,
  sources: Flow<SnapshotTimeNodeListData>,
  onDismiss: () -> Unit,
  onSnapshot: (Long) -> Unit,
  onArchive: () -> Unit
) {
  GlassBottomSheet(
    show = visible,
    title = stringResource(R.string.comparison_choose_source),
    backdrop = backdrop,
    progressiveBlur = LocalAppearance.current.effectiveBlurEnabled,
    insideMargin = DpSize(0.dp, 0.dp),
    onDismissRequest = onDismiss
  ) { padding ->
    val data by sources.collectAsStateWithLifecycle(initialValue = null)
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
      modifier = Modifier.fillMaxWidth(),
      contentPadding = PaddingValues(
        start = LcSize.pageInset,
        end = LcSize.pageInset,
        top = padding.calculateTopPadding() + 8.dp,
        bottom = padding.calculateBottomPadding() + bottom + LcSize.pageInset
      ),
      verticalArrangement = Arrangement.spacedBy(LcSize.groupGap)
    ) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = LcSize.cardRadius) {
          BasicComponent(
            title = stringResource(R.string.album_item_comparison_choose_local_apk),
            startAction = {
              Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.ConvertFile),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MiuixTheme.colorScheme.primary
              )
            },
            onClick = onArchive
          )
        }
      }
      val list = data
      if (list == null) {
        item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
      } else {
        items(list.items, key = { it.timestamp }) { item ->
          TimeNodeItemCard(
            item = item.copy(isSelected = item.timestamp == selectedTimestamp),
            managementMode = false,
            iconSources = list.packageIconSources,
            onClick = { onSnapshot(item.timestamp) }
          )
        }
      }
    }
  }
}
