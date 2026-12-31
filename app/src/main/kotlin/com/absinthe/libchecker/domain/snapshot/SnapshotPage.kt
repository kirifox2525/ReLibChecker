package com.absinthe.libchecker.domain.snapshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.absinthe.libchecker.domain.home.ui.HomeTopBar
import com.absinthe.libchecker.ui.components.LibCheckerScaffold
import com.absinthe.libchecker.ui.home.HomeTopBarPageConfig
import com.absinthe.libchecker.ui.theme.LocalAppearance
import top.yukonga.miuix.kmp.basic.TopAppBarState
import top.yukonga.miuix.kmp.blur.Backdrop

@Composable
internal fun SnapshotPage(
  title: String,
  config: HomeTopBarPageConfig,
  scrolled: Boolean,
  onBack: () -> Unit,
  overlay: @Composable (Backdrop?) -> Unit = {},
  content: @Composable (Dp) -> Unit
) {
  val state = remember { TopAppBarState(-Float.MAX_VALUE, 0f, 0f) }
  val density = LocalDensity.current
  var barHeight by remember { mutableStateOf(0) }
  LibCheckerScaffold(
    topBar = { backdrop ->
      HomeTopBar(
        title = title,
        toolbarLoading = false,
        progressLoading = false,
        showBack = true,
        expandable = false,
        blurActive = LocalAppearance.current.effectiveBlurEnabled,
        isLifted = scrolled,
        backdrop = backdrop,
        titleAlpha = { 1f },
        centerObstructionStart = Dp.Unspecified,
        topAppBarState = state,
        pageConfig = config,
        onNavigateUp = onBack,
        modifier = Modifier.onSizeChanged { barHeight = it.height }
      )
    },
    overlays = overlay
  ) {
    Box(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
      content(with(density) { barHeight.toDp() })
    }
  }
}
