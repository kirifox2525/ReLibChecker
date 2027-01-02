package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.api.ApiManager
import com.absinthe.libchecker.domain.app.detail.insight.LibraryInsightUiState
import com.absinthe.libchecker.domain.app.detail.model.LibraryDetailBottomSheetState
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.utils.extensions.openUrlInBrowser
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

class LibDetailBottomSheetView(
  context: Context,
  private val onLocaleSelected: (String) -> Unit = {}
) : ComposeSheetBody(context, R.string.lib_detail_dialog_title) {
  private var current by mutableStateOf<LibraryDetailBottomSheetState?>(null)
  private var insight by mutableStateOf<LibraryInsightUiState>(LibraryInsightUiState.Hidden)
  private var retry: () -> Unit = {}
  internal var selectedLocale by mutableStateOf<String?>(null)
    private set

  fun bind(state: LibraryDetailBottomSheetState) {
    current = state
    selectedLocale = (state as? LibraryDetailBottomSheetState.Content)?.content?.selectedLocaleTag
  }

  internal fun selectLocale(tag: String) {
    val content = (current as? LibraryDetailBottomSheetState.Content)?.content ?: return
    if (content.locales.none { it.localeTag == tag }) return
    selectedLocale = tag
    onLocaleSelected(tag)
  }

  fun renderLibraryInsight(state: LibraryInsightUiState, onRetry: () -> Unit) {
    retry = onRetry
    insight = state.toDeferredDisplayState()
  }

  @Composable
  override fun ColumnScope.Body() {
    val state = current ?: return
    val header = when (state) {
      is LibraryDetailBottomSheetState.Loading -> state.header
      is LibraryDetailBottomSheetState.Content -> state.header
      is LibraryDetailBottomSheetState.NotFound -> state.header
    }
    DetailSheetIdentity(state.title, null, header?.iconRes ?: com.absinthe.lc.rulesbundle.R.drawable.ic_sdk_placeholder)
    val reveal = insight.shouldAnimateReveal()
    AnimatedVisibility(visible = insight != LibraryInsightUiState.Hidden, enter = if (reveal) fadeIn() + expandVertically() else EnterTransition.None) {
      LibraryExtraInfoCard(insight) { retry() }
    }
    when (state) {
      is LibraryDetailBottomSheetState.Loading -> {
        Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(modifier = Modifier.testTag("library_loading"))
        }
      }

      is LibraryDetailBottomSheetState.NotFound -> if (insight !is LibraryInsightUiState.Content) {
        Column(
          Modifier.fillMaxWidth().padding(LcSize.pageInset),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(stringResource(R.string.not_found), color = MiuixTheme.colorScheme.onSurfaceSecondary)
          TextButton(
            text = stringResource(R.string.create_an_issue),
            minHeight = LcSize.minTouch,
            onClick = { context.openUrlInBrowser(ApiManager.GITHUB_NEW_ISSUE_URL) }
          )
        }
      }

      is LibraryDetailBottomSheetState.Content -> {
        val locales = state.content.locales
        DetailTabs(
          current = remember(locales) { locales.map { DetailTabsView.Entry(it.localeTag, it.localeName) } },
          selectedKey = selectedLocale,
          tag = "detail_rule_languages",
          onSelect = ::selectLocale
        )
        val locale = locales.first { it.localeTag == selectedLocale }
        GlassCard(Modifier.fillMaxWidth()) {
          locale.items.forEach { DetailFactRow(it.toFact(context)) }
        }
      }
    }
  }
}

internal fun LibraryInsightUiState.toDeferredDisplayState(): LibraryInsightUiState {
  return if (this == LibraryInsightUiState.Loading) {
    LibraryInsightUiState.Hidden
  } else {
    this
  }
}

internal fun LibraryInsightUiState.shouldAnimateReveal(): Boolean = this is LibraryInsightUiState.Content
