package com.absinthe.libchecker.ui.components

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.home.HomeBackButton
import com.absinthe.libchecker.ui.home.HomeTopBar
import com.absinthe.libchecker.ui.home.HomeTopBarPageConfig
import com.absinthe.libchecker.ui.theme.LocalAppearance
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBarState

/** The analysis pager and diff list keep their own adapters and scroll positions. */
internal class DetailPage {
  var title by mutableStateOf("")
  var icon by mutableStateOf<Any?>(null)
  private val headerState = TopAppBarState(0f, 0f, 0f)
  private var pendingCollapse = false

  fun bindTitle(label: String, image: Any?) {
    title = label
    icon = image
  }

  fun collapse() {
    pendingCollapse = headerState.heightOffsetLimit == 0f
    headerState.heightOffset = headerState.heightOffsetLimit
  }

  fun expand() {
    pendingCollapse = false
    headerState.heightOffset = 0f
  }

  fun install(
    root: FrameLayout,
    header: View,
    body: View,
    appearance: AppearanceSettingsRepository,
    onBack: () -> Unit,
    config: () -> HomeTopBarPageConfig,
    owner: () -> View? = { null },
    onOffset: (Float) -> Unit = {}
  ) {
    root.removeView(header)
    root.removeView(body)
    body.isNestedScrollingEnabled = true
    root.addView(
      ComposeView(root.context).apply {
        setLibCheckerContent(appearance) {
          val scroll = MiuixScrollBehavior(state = headerState)
          val bar = remember { TopAppBarState(-Float.MAX_VALUE, 0f, 0f) }
          var barHeight by remember { mutableIntStateOf(0) }
          val ownerView = owner()
          LaunchedEffect(ownerView) {
            snapshotFlow { headerState.collapsedFraction }.collect(onOffset)
          }
          LibCheckerScaffold(
            topBar = { backdrop ->
              val collapsed = headerState.collapsedFraction >= 1f && ownerView == null
              HomeTopBar(
                title = if (collapsed) title else "",
                toolbarLoading = false,
                progressLoading = false,
                showBack = true,
                expandable = false,
                blurActive = LocalAppearance.current.effectiveBlurEnabled,
                isLifted = headerState.heightOffset < 0f,
                backdrop = backdrop,
                titleAlpha = { 1f },
                centerObstructionStart = Dp.Unspecified,
                topAppBarState = bar,
                pageConfig = config(),
                onNavigateUp = onBack,
                modifier = Modifier.onSizeChanged { barHeight = it.height },
                navigationContent = { glass ->
                  if (ownerView != null) {
                    Card(modifier = Modifier.widthIn(max = 216.dp)) {
                      AndroidView(
                        factory = { FrameLayout(it) },
                        update = { slot ->
                          // Search transitions can temporarily retain the outgoing navigation slot.
                          if (ownerView.parent !== slot) {
                            (ownerView.parent as? ViewGroup)?.removeView(ownerView)
                            slot.removeAllViews()
                            slot.addView(ownerView)
                          }
                        }
                      )
                    }
                  } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      HomeBackButton(glass, onBack)
                      if (collapsed) AppIcon(icon, Modifier.testTag("detail_title_icon"), 24.dp)
                    }
                  }
                }
              )
            }
          ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
              Column(
                Modifier.widthIn(max = 960.dp).fillMaxSize()
                  .padding(top = with(LocalDensity.current) { barHeight.toDp() })
                  .nestedScroll(scroll.nestedScrollConnection)
              ) {
                Header(header)
                AndroidView(factory = { body }, modifier = Modifier.fillMaxWidth().weight(1f))
              }
            }
          }
        }
      }
    )
  }

  @Composable
  private fun Header(view: View) {
    // Measure without a height cap so even a short landscape window can scroll the entire identity.
    AndroidView(
      factory = { view },
      modifier = Modifier.fillMaxWidth().clipToBounds()
        .scrollable(rememberScrollableState { 0f }, Orientation.Vertical)
        .layout { measurable, constraints ->
          val child = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
          val limit = -child.height.toFloat()
          if (headerState.heightOffsetLimit != limit) {
            val wasCollapsed = headerState.collapsedFraction >= 1f
            headerState.heightOffsetLimit = limit
            if (pendingCollapse || wasCollapsed) collapse()
          }
          val offset = headerState.heightOffset.roundToInt()
          layout(child.width, (child.height + offset).coerceIn(0, constraints.maxHeight)) {
            child.place(0, offset)
          }
        }
    )
  }
}
