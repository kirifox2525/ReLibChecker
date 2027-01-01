package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import android.transition.ChangeBounds
import android.transition.Fade
import android.transition.TransitionManager
import android.transition.TransitionSet
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp as composeDp
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.absinthe.libchecker.R
import com.absinthe.libchecker.api.ApiManager
import com.absinthe.libchecker.domain.app.detail.insight.LibraryInsightUiState
import com.absinthe.libchecker.domain.app.detail.model.DetailInfoItemDisplay
import com.absinthe.libchecker.domain.app.detail.model.LibraryDetailBottomSheetState
import com.absinthe.libchecker.domain.app.detail.model.LibraryDetailContentDisplay
import com.absinthe.libchecker.domain.app.detail.model.LibraryDetailHeaderDisplay
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.adapter.BindOnlyAdapter
import com.absinthe.libchecker.ui.adapter.addSpacingDecoration
import com.absinthe.libchecker.ui.app.BottomSheetRecyclerView
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.utils.extensions.dp
import com.absinthe.libchecker.utils.extensions.openUrlInBrowser
import com.absinthe.libchecker.view.app.BottomSheetScaffoldView
import com.absinthe.libchecker.view.app.RuleLoadingView
import com.absinthe.libraries.utils.manager.SystemBarManager
import com.absinthe.libraries.utils.view.HeightAnimatableViewFlipper
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

class LibDetailBottomSheetView(
  context: Context,
  private val onLocaleSelected: (String) -> Unit = {},
  detailAppearance: AppearanceSettingsRepository = org.koin.core.context.GlobalContext.get().get()
) : BottomSheetScaffoldView(context) {

  private var identityTitle by mutableStateOf("")
  private var identityIcon by mutableIntStateOf(com.absinthe.lc.rulesbundle.R.drawable.ic_sdk_placeholder)
  private val extraInfoCard = LibraryExtraInfoCardView(context)
  private val identityAndExtra = LinearLayout(context).apply {
    orientation = LinearLayout.VERTICAL
    layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    addView(
      ComposeView(context).apply {
        setLibCheckerContent(detailAppearance) { DetailSheetIdentity(identityTitle, null, identityIcon) }
      }
    )
    addView(extraInfoCard)
  }

  private val viewFlipper = HeightAnimatableViewFlipper(context).apply {
    layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    clipChildren = false
    clipToPadding = false
    setInAnimation(context, R.anim.anim_fade_in)
    setOutAnimation(context, R.anim.anim_fade_out)
  }

  private val loading = RuleLoadingView(context).apply {
    layoutParams = FrameLayout.LayoutParams(
      FrameLayout.LayoutParams.MATCH_PARENT,
      160.dp
    ).also {
      it.gravity = Gravity.CENTER
    }
  }

  private val notFoundView = ComposeView(context).apply {
    setLibCheckerContent(detailAppearance) {
      Column(
        Modifier.fillMaxWidth().padding(LcSize.pageInset),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.composeDp)
      ) {
        Text(stringResource(R.string.not_found), color = MiuixTheme.colorScheme.onSurfaceSecondary)
        TextButton(
          text = stringResource(R.string.create_an_issue),
          minHeight = LcSize.minTouch,
          onClick = { context.openUrlInBrowser(ApiManager.GITHUB_NEW_ISSUE_URL) }
        )
      }
    }
    layoutParams = FrameLayout.LayoutParams(
      FrameLayout.LayoutParams.MATCH_PARENT,
      FrameLayout.LayoutParams.WRAP_CONTENT
    ).also {
      it.gravity = Gravity.CENTER
    }
  }

  private var content: LibraryDetailContentDisplay? = null

  internal val miuixTabs = DetailTabsView(context).apply {
    install(detailAppearance, "detail_rule_languages") { tag ->
      val locales = content?.locales ?: return@install
      val position = locales.indexOfFirst { it.localeTag == tag }
      if (position >= 0) {
        render(entries, tag)
        bindLocale(position, notifySelection = true)
      }
    }
  }
  private val contentAdapter = BindOnlyAdapter<DetailInfoItemDisplay, DetailFactView>(
    { context -> DetailFactView(context, detailAppearance) },
    { display -> bind(display.toFact(context)) }
  ).apply { addHeaderView(miuixTabs) }

  private val contentView = BottomSheetRecyclerView(context).apply {
    configureVerticalList()
    layoutParams = FrameLayout.LayoutParams(
      FrameLayout.LayoutParams.MATCH_PARENT,
      FrameLayout.LayoutParams.WRAP_CONTENT
    )
    adapter = contentAdapter
    addSpacingDecoration(4.dp)
  }

  init {
    gravity = Gravity.CENTER_HORIZONTAL
    clipChildren = false
    clipToPadding = false
    val padding = 16.dp
    setPadding(
      padding,
      padding,
      padding,
      (padding - SystemBarManager.navigationBarSize).coerceAtLeast(0)
    )
    header.title.text = context.getString(R.string.lib_detail_dialog_title)
    addView(identityAndExtra)
    addView(viewFlipper)
    viewFlipper.addView(loading)
    viewFlipper.addView(contentView)
    viewFlipper.addView(notFoundView)
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    if (viewFlipper.displayedChildView == loading) {
      loading.start()
    }
  }

  private var descriptionMissing = false
  private var hasInsight = false

  fun bind(state: LibraryDetailBottomSheetState) {
    descriptionMissing = state is LibraryDetailBottomSheetState.NotFound
    viewFlipper.isVisible = !(descriptionMissing && hasInsight)
    identityTitle = state.title
    val headerDisplay = when (state) {
      is LibraryDetailBottomSheetState.Loading -> state.header
      is LibraryDetailBottomSheetState.Content -> state.header
      is LibraryDetailBottomSheetState.NotFound -> state.header
    }
    bindHeader(headerDisplay)

    when (state) {
      is LibraryDetailBottomSheetState.Loading -> showLoading()
      is LibraryDetailBottomSheetState.Content -> showContent(state.content)
      is LibraryDetailBottomSheetState.NotFound -> showNotFound()
    }
  }

  private fun bindHeader(headerDisplay: LibraryDetailHeaderDisplay?) {
    val iconRes = headerDisplay?.iconRes
      ?: com.absinthe.lc.rulesbundle.R.drawable.ic_sdk_placeholder
    loading.setInitialIcon(iconRes, headerDisplay?.isSimpleColorIcon == true)
    identityIcon = iconRes
  }

  fun renderLibraryInsight(state: LibraryInsightUiState, onRetry: () -> Unit) {
    val displayState = state.toDeferredDisplayState()
    val willBeGone = displayState == LibraryInsightUiState.Hidden
    val shouldAnimate = displayState.shouldAnimateReveal(
      isCurrentlyGone = extraInfoCard.isGone,
      isContainerLaidOut = identityAndExtra.isLaidOut
    )
    if (shouldAnimate) {
      TransitionManager.beginDelayedTransition(
        this,
        TransitionSet().apply {
          ordering = TransitionSet.ORDERING_TOGETHER
          duration = INSIGHT_VISIBILITY_DURATION
          interpolator = FastOutSlowInInterpolator()
          addTransition(
            ChangeBounds().apply {
              addTarget(extraInfoCard)
              addTarget(identityAndExtra)
              addTarget(viewFlipper)
            }
          )
          addTransition(
            Fade(if (willBeGone) Fade.OUT else Fade.IN).apply {
              addTarget(extraInfoCard)
            }
          )
        }
      )
    }
    hasInsight = displayState is LibraryInsightUiState.Content
    viewFlipper.isVisible = !(descriptionMissing && hasInsight)
    extraInfoCard.render(displayState, onRetry)
  }

  private fun showLoading() {
    if (viewFlipper.displayedChildView != loading) {
      viewFlipper.show(loading)
    }
    if (isAttachedToWindow) {
      loading.start()
    }
  }

  private fun showContent(content: LibraryDetailContentDisplay) {
    this.content = content
    val selectedPosition = content.locales.indexOfFirst {
      it.localeTag == content.selectedLocaleTag
    }
    miuixTabs.render(content.locales.map { DetailTabsView.Entry(it.localeTag, it.localeName) }, content.selectedLocaleTag)
    bindLocale(selectedPosition, notifySelection = false)

    loading.stop()
    if (viewFlipper.displayedChildView != contentView) {
      viewFlipper.show(contentView)
    }
  }

  private fun bindLocale(position: Int, notifySelection: Boolean) {
    val locale = content?.locales?.getOrNull(position) ?: return
    contentAdapter.setList(locale.items)
    if (notifySelection) {
      onLocaleSelected(locale.localeTag)
    }
  }

  private fun showNotFound() {
    loading.stop()
    if (viewFlipper.displayedChildView != notFoundView) {
      viewFlipper.show(notFoundView)
    }
  }

  private companion object {
    const val INSIGHT_VISIBILITY_DURATION = 350L
  }
}

internal fun LibraryInsightUiState.toDeferredDisplayState(): LibraryInsightUiState {
  return if (this == LibraryInsightUiState.Loading) {
    LibraryInsightUiState.Hidden
  } else {
    this
  }
}

internal fun LibraryInsightUiState.shouldAnimateReveal(
  isCurrentlyGone: Boolean,
  isContainerLaidOut: Boolean
): Boolean {
  return this is LibraryInsightUiState.Content && isCurrentlyGone && isContainerLaidOut
}
