package com.absinthe.libchecker.domain.snapshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.domain.home.ui.HomeTopBar
import com.absinthe.libchecker.ui.base.IAppBarContainer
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
  modalVisible: Boolean = false,
  overlay: @Composable (Backdrop?) -> Unit = {},
  content: @Composable (Dp) -> Unit
) {
  val state = remember { TopAppBarState(-Float.MAX_VALUE, 0f, 0f) }
  val density = LocalDensity.current
  var barHeight by remember { mutableStateOf(0) }
  val host = LocalContext.current as? IAppBarContainer
  val inset = host?.padContentStartInsetDp ?: 0.dp
  LibCheckerScaffold(
    modalVisible = modalVisible,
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
        centerObstructionStart = host?.homeTopBarCenterObstructionStart ?: Dp.Unspecified,
        topAppBarState = state,
        pageConfig = config,
        onNavigateUp = onBack,
        modifier = Modifier.padding(start = inset).onSizeChanged { barHeight = it.height }
      )
    },
    overlays = overlay
  ) {
    Box(Modifier.fillMaxSize().padding(start = inset).navigationBarsPadding().imePadding()) {
      content(with(density) { barHeight.toDp() })
    }
  }
}
