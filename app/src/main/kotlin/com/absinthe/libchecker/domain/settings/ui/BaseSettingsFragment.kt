package com.absinthe.libchecker.domain.settings.ui

import android.animation.Animator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import androidx.core.view.updatePadding
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceGroupAdapter
import androidx.preference.PreferenceScreen
import androidx.preference.PreferenceViewHolder
import androidx.preference.TwoStatePreference
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SimpleItemAnimator
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.domain.settings.presentation.SettingsViewModel
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.base.IAppBarContainer
import com.absinthe.libchecker.ui.base.ThemedListHost
import com.absinthe.libchecker.ui.base.createMiuixNavAnimator
import com.absinthe.libchecker.ui.components.SubpageTopBar
import com.absinthe.libchecker.ui.preference.buildPreferenceItemRenderState
import com.absinthe.libchecker.ui.preference.findPreferencePosition
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.utils.Telemetry
import com.absinthe.libchecker.view.app.FloatingBottomNavigationView
import kotlin.math.roundToInt
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import rikka.widget.borderview.BorderRecyclerView
import top.yukonga.miuix.kmp.basic.TopAppBarState

internal inline fun dispatchPreferenceClick(
  isInvalidClick: Boolean,
  action: () -> Unit
): Boolean {
  if (isInvalidClick) {
    return false
  }
  action()
  return true
}

abstract class BaseSettingsFragment : PreferenceFragmentCompat() {

  private companion object {
    val NAVIGATION_PREFERENCE_KEYS = setOf(
      APPEARANCE_PREFERENCE_KEY,
      Constants.PREF_ABOUT
    )
  }

  protected lateinit var prefRecyclerView: RecyclerView
  protected val settingsViewModel: SettingsViewModel by viewModel()
  private val appearance: AppearanceSettingsRepository by inject()
  private val updateBadges = mutableSetOf<String>()
  private var navigationView: View? = null
  private var navigationLayoutChangeListener: View.OnLayoutChangeListener? = null
  protected abstract val preferencesResource: Int
  protected abstract val topBarTitleRes: Int
  protected open val showBackButton: Boolean get() = false
  private var threshold by mutableStateOf(LIB_REFERENCE_THRESHOLD_MIN)
  private val topAppBarState = TopAppBarState(
    initialHeightOffsetLimit = -Float.MAX_VALUE,
    initialHeightOffset = 0f,
    initialContentOffset = 0f
  )
  internal var isContentScrolled by mutableStateOf(false)
    private set
  private var expandedTopBarHeightPx by mutableIntStateOf(0)
  private var topBarScrollListener: RecyclerView.OnScrollListener? = null

  override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
    setPreferencesFromResource(preferencesResource, rootKey)
    preferenceScreen.useComposeRows()
    threshold = normalizeLibReferenceThreshold(settingsViewModel.getLibReferenceThreshold())
  }

  private fun PreferenceGroup.useComposeRows() {
    for (index in 0 until preferenceCount) {
      val item = getPreference(index)
      item.layoutResource = R.layout.preference_compose
      item.widgetLayoutResource = 0
      if (item is PreferenceGroup) item.useComposeRows()
    }
  }

  // The preference hierarchy owns persistence and visibility. Keep the existing scrolling
  // host for app-bar anchors, blur and restoration, with a single theme for all pooled rows.
  override fun onCreateAnimator(transit: Int, enter: Boolean, nextAnim: Int): Animator? = createMiuixNavAnimator(nextAnim) ?: super.onCreateAnimator(transit, enter, nextAnim)

  override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
    val list = super.onCreateView(inflater, container, savedInstanceState)
    return ThemedListHost(
      content = list,
      appearance = appearance,
      useSurfaceBackground = true,
      enableGlassBackdrop = true,
      topBar = { backdrop ->
        val host = activity as? IAppBarContainer
        val startInset = host?.padContentStartInsetDp ?: 0.dp
        val compact = host?.isCompactHomeLayout ?: true
        val blurActive = host?.isBlurDesignActive ?: true
        val titleAlpha = if (showBackButton) ({ 1f }) else (host?.homeTopBarTitleAlpha ?: { 1f })
        val obstructionStart = host?.homeTopBarCenterObstructionStart ?: Dp.Unspecified
        SubpageTopBar(
          title = stringResource(topBarTitleRes),
          showBack = showBackButton,
          expandable = compact && !showBackButton,
          blurActive = blurActive,
          isContentScrolled = isContentScrolled,
          backdrop = backdrop,
          topAppBarState = topAppBarState,
          titleAlpha = titleAlpha,
          centerObstructionStart = obstructionStart,
          onNavigateUp = { activity?.onBackPressedDispatcher?.onBackPressed() },
          modifier = Modifier
            .padding(start = startInset)
            .onSizeChanged { size ->
              if (size.height > 0 && (topAppBarState.collapsedFraction < 0.01f || expandedTopBarHeightPx == 0)) {
                if (expandedTopBarHeightPx != size.height) {
                  expandedTopBarHeightPx = size.height
                  applyTopBarListPadding(size.height)
                }
              }
            }
        )
      }
    ) {
      val startInset = (activity as? IAppBarContainer)?.padContentStartInsetDp ?: 0.dp
      val startInsetPx = with(LocalDensity.current) { startInset.roundToPx() }
      SideEffect {
        if (::prefRecyclerView.isInitialized) {
          val horizontalInset = (LcSize.pageInset.value * prefRecyclerView.resources.displayMetrics.density).roundToInt()
          val targetStart = horizontalInset + startInsetPx
          if (prefRecyclerView.paddingStart != targetStart || prefRecyclerView.paddingEnd != horizontalInset) {
            prefRecyclerView.updatePadding(left = targetStart, right = horizontalInset)
          }
        }
      }
      Dialogs()
    }
  }

  private fun applyTopBarListPadding(topPx: Int) {
    if (!::prefRecyclerView.isInitialized || topPx <= 0) return
    val oldTop = prefRecyclerView.paddingTop
    if (oldTop == topPx) return
    val wasAtTop = !prefRecyclerView.canScrollVertically(-1)
    prefRecyclerView.updatePadding(top = topPx)
    if (wasAtTop && topPx > oldTop) {
      prefRecyclerView.scrollBy(0, oldTop - topPx)
    }
  }

  @Composable
  protected open fun Dialogs() = Unit

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)
    val recycler = listView as BorderRecyclerView
    val host = view as? ThemedListHost
    val listener = object : RecyclerView.OnScrollListener() {
      override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
        if (dy != 0) {
          topAppBarState.contentOffset = (topAppBarState.contentOffset - dy).coerceAtMost(0f)
          val limit = topAppBarState.heightOffsetLimit
          if (limit < 0f && limit > -Float.MAX_VALUE / 2f) {
            if (dy > 0) {
              topAppBarState.heightOffset = (topAppBarState.heightOffset - dy).coerceIn(limit, 0f)
            } else if (!recyclerView.canScrollVertically(-1) || recyclerView.computeVerticalScrollOffset() <= -limit) {
              topAppBarState.heightOffset = (topAppBarState.heightOffset - dy).coerceIn(limit, 0f)
            }
          }
        }
        val scrolled = recyclerView.canScrollVertically(-1)
        if (!scrolled) {
          topAppBarState.heightOffset = 0f
          topAppBarState.contentOffset = 0f
        }
        if (isContentScrolled != scrolled) {
          isContentScrolled = scrolled
        }
        host?.notifyBackdropChanged()
      }

      override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
        if (newState != RecyclerView.SCROLL_STATE_IDLE) return
        val limit = topAppBarState.heightOffsetLimit
        if (limit >= 0f || limit <= -Float.MAX_VALUE / 2f) return
        val fraction = topAppBarState.collapsedFraction
        if (fraction > 0.01f && fraction < 0.99f) {
          topAppBarState.heightOffset = if (!recyclerView.canScrollVertically(-1) || fraction < 0.5f) 0f else limit
        }
      }
    }
    topBarScrollListener = listener
    recycler.addOnScrollListener(listener)
    if (expandedTopBarHeightPx > 0) {
      applyTopBarListPadding(expandedTopBarHeightPx)
    }
  }

  protected fun showUpdateBadge(key: String, visible: Boolean) {
    val changed = if (visible) updateBadges.add(key) else updateBadges.remove(key)
    if (changed) findPreference<Preference>(key)?.let(::rebindVisiblePreference)
  }

  protected fun rebindVisiblePreference(preference: Preference) {
    if (!::prefRecyclerView.isInitialized) return
    val adapter = prefRecyclerView.adapter as? PreferenceGroupAdapter ?: return
    adapter.findPreferencePosition(preference)?.let { adapter.notifyItemChanged(it) }
  }

  private fun selectThreshold(value: Int) {
    val next = normalizeLibReferenceThreshold(value)
    if (next == threshold) return
    threshold = next
    settingsViewModel.setLibReferenceThreshold(next)
    recordPreferenceEvent(Constants.PREF_LIB_REF_THRESHOLD, next.toLong())
  }

  override fun onCreateRecyclerView(
    inflater: LayoutInflater,
    parent: ViewGroup,
    savedInstanceState: Bundle?
  ): RecyclerView {
    val recyclerView =
      super.onCreateRecyclerView(inflater, parent, savedInstanceState) as BorderRecyclerView
    recyclerView.id = android.R.id.list
    (recyclerView.itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false
    recyclerView.overScrollMode = RecyclerView.OVER_SCROLL_NEVER
    recyclerView.isVerticalScrollBarEnabled = false
    recyclerView.applySettingsBottomPadding()

    val horizontalInset = (LcSize.pageInset.value * recyclerView.resources.displayMetrics.density).roundToInt()
    val statusTop = ViewCompat.getRootWindowInsets(requireActivity().window.decorView)
      ?.getInsets(WindowInsetsCompat.Type.statusBars())
      ?.top ?: 0
    val compact = (activity as? IAppBarContainer)?.isCompactHomeLayout ?: true
    val estimatedBarHeight = ((if (compact && !showBackButton) 108f else 56f) * recyclerView.resources.displayMetrics.density).roundToInt()
    val initialTop = if (expandedTopBarHeightPx > 0) expandedTopBarHeightPx else statusTop + estimatedBarHeight
    recyclerView.clipToPadding = false
    recyclerView.updatePadding(left = horizontalInset, top = initialTop, right = horizontalInset)
    val lp = recyclerView.layoutParams
    if (lp is FrameLayout.LayoutParams) {
      lp.leftMargin = 0
      lp.rightMargin = 0
    }

    prefRecyclerView = recyclerView
    return recyclerView
  }

  override fun onCreateAdapter(preferenceScreen: PreferenceScreen): RecyclerView.Adapter<*> {
    return object : PreferenceGroupAdapter(preferenceScreen) {
      override fun onBindViewHolder(holder: PreferenceViewHolder, position: Int) {
        val item = requireNotNull(getItem(position))
        val row = holder.itemView as ComposeView
        row.background = null
        row.setParentCompositionContext((requireView() as ThemedListHost).rowContext)
        val state = buildPreferenceItemRenderState(
          position,
          showChevron = { it.key in NAVIGATION_PREFERENCE_KEYS },
          badgeDescription = { if (it.key in updateBadges) getString(R.string.settings_update_available) else null }
        )
        val choice = item as? ListPreference
        val entries = choice?.entries?.map(CharSequence::toString).orEmpty()
        val selected = choice?.findIndexOfValue(choice.value) ?: -1
        val label = item.title?.toString().orEmpty()
        val toggle = item as? TwoStatePreference
        row.setContent {
          SettingsRow(
            label, state, entries, selected, threshold,
            onThreshold = ::selectThreshold,
            onSelect = { index ->
              if (choice != null && index != selected) {
                val value = choice.entryValues[index].toString()
                if (choice.callChangeListener(value) && choice.key != Constants.PREF_DARK_MODE) choice.value = value
              }
            },
            onToggle = { checked ->
              if (toggle?.callChangeListener(checked) == true) toggle.isChecked = checked
            },
            onClick = { item.onPreferenceClickListener?.onPreferenceClick(item) }
          )
        }
      }
    }
  }

  override fun onDestroyView() {
    topBarScrollListener?.let { listener ->
      if (::prefRecyclerView.isInitialized) {
        prefRecyclerView.removeOnScrollListener(listener)
      }
    }
    topBarScrollListener = null
    navigationLayoutChangeListener?.let { listener ->
      navigationView?.removeOnLayoutChangeListener(listener)
    }
    navigationLayoutChangeListener = null
    navigationView = null
    super.onDestroyView()
  }

  private fun RecyclerView.applySettingsBottomPadding() {
    val basePadding = resources.getDimensionPixelSize(R.dimen.settings_list_vertical_padding)
    val appNavigationView = activity?.findViewById<View>(R.id.nav_view)
    var systemBarBottomInset = 0

    fun updateBottomPadding() {
      val bottomNavigationView = appNavigationView as? FloatingBottomNavigationView
      val bottomNavigationHeight = bottomNavigationView
        ?.height
        ?.takeIf { it > 0 }
      val bottomNavigationBottomMargin = (bottomNavigationView?.layoutParams as? ViewGroup.MarginLayoutParams)
        ?.bottomMargin ?: 0
      updatePadding(
        bottom = calculateSettingsBottomPadding(
          basePadding = basePadding,
          systemBarBottomInset = systemBarBottomInset,
          bottomNavigationHeight = bottomNavigationHeight,
          bottomNavigationBottomMargin = bottomNavigationBottomMargin
        )
      )
    }

    ViewCompat.setOnApplyWindowInsetsListener(this) { _, windowInsets ->
      systemBarBottomInset =
        windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
      updateBottomPadding()
      windowInsets
    }

    val listener =
      View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateBottomPadding() }
    appNavigationView?.addOnLayoutChangeListener(listener)
    navigationView = appNavigationView
    navigationLayoutChangeListener = listener

    doOnAttach {
      it.requestApplyInsets()
      updateBottomPadding()
    }
  }

  protected fun recordPreferenceEvent(key: String, value: Any = "") {
    Telemetry.recordEvent(
      Constants.Event.SETTINGS,
      mapOf(Telemetry.Param.CONTENT to key, Telemetry.Param.VALUE to value)
    )
  }
}
