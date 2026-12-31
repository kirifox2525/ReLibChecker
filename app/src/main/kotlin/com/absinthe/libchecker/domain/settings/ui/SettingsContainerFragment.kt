package com.absinthe.libchecker.domain.settings.ui

import android.os.Bundle
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.doOnPreDraw
import androidx.fragment.app.Fragment
import androidx.fragment.compose.AndroidFragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.about.ui.AboutFragment
import com.absinthe.libchecker.domain.home.presentation.HomeDestination
import com.absinthe.libchecker.domain.home.presentation.HomeViewModel
import com.absinthe.libchecker.domain.home.presentation.SettingsSubpage
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.navigation.LibCheckerNavigation
import com.absinthe.libchecker.ui.navigation.LibCheckerRoute
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import top.yukonga.miuix.kmp.nav.core.NavController
import top.yukonga.miuix.kmp.nav.core.rememberNavController

internal const val APPEARANCE_PREFERENCE_KEY = "appearance"

class SettingsContainerFragment : Fragment(R.layout.fragment_settings_container) {
  private val home: HomeViewModel by activityViewModel()
  private val appearance: AppearanceSettingsRepository by inject()
  private var navigator: NavController? = null

  // The root list can leave composition before its Fragment receives onSaveInstanceState.
  private var listAnchor: IntArray? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    listAnchor = savedInstanceState?.getIntArray("settings_list_anchor")
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    listAnchor?.let { outState.putIntArray("settings_list_anchor", it) }
  }

  internal fun restoreListAnchor(list: RecyclerView) {
    val anchor = listAnchor ?: return
    val layout = list.layoutManager as? LinearLayoutManager ?: return
    // PreferenceFragment binds its adapter asynchronously. Restore after the first real layout.
    list.doOnPreDraw {
      if (navigator?.backStack?.lastOrNull() != LibCheckerRoute.Settings || listAnchor !== anchor) return@doOnPreDraw
      listAnchor = null
      val row = layout.findViewByPosition(anchor[0])
      if (row == null) {
        layout.scrollToPositionWithOffset(anchor[0], anchor[1])
      } else {
        list.scrollBy(0, layout.getDecoratedTop(row) - list.paddingTop - anchor[1])
      }
    }
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)
    childFragmentManager.setFragmentResultListener(AboutFragment.REQUEST_CHECK_UPDATES, viewLifecycleOwner) { _, _ ->
      val tag = InAppUpdateDialogFragment::class.java.name
      if (!childFragmentManager.isStateSaved && childFragmentManager.findFragmentByTag(tag) == null) {
        InAppUpdateDialogFragment().show(childFragmentManager, tag)
      }
    }
    (view as ComposeView).setLibCheckerContent(appearance) {
      val controller = rememberNavController<LibCheckerRoute>(LibCheckerRoute.Settings)
      DisposableEffect(controller) {
        navigator = controller
        onDispose { navigator = null }
      }
      val state by home.navigation.collectAsStateWithLifecycle()
      val current = controller.backStack.lastOrNull()
      LaunchedEffect(state.destination, current) {
        if (state.destination != HomeDestination.SETTINGS) {
          controller.popUntil { it == LibCheckerRoute.Settings }
        } else {
          home.showSettingsSubpage(
            when (current) {
              LibCheckerRoute.Appearance -> SettingsSubpage.APPEARANCE
              LibCheckerRoute.About -> SettingsSubpage.ABOUT
              else -> null
            }
          )
        }
      }

      // AndroidFragment preserves the existing business owners while NavDisplay owns transitions and back.
      LibCheckerNavigation(controller) {
        entry<LibCheckerRoute.Settings> { AndroidFragment<SettingsFragment>(Modifier.fillMaxSize()) }
        entry<LibCheckerRoute.Appearance> { AndroidFragment<AppearanceSettingsFragment>(Modifier.fillMaxSize()) }
        entry<LibCheckerRoute.About> { AndroidFragment<AboutFragment>(Modifier.fillMaxSize()) }
      }
    }
  }

  fun openAppearance() = open(LibCheckerRoute.Appearance)

  fun openAbout() = open(LibCheckerRoute.About)

  private fun open(route: LibCheckerRoute) {
    val controller = navigator ?: return
    if (controller.backStack.lastOrNull() == LibCheckerRoute.Settings && !childFragmentManager.isStateSaved) {
      val root = childFragmentManager.fragments.filterIsInstance<SettingsFragment>().firstOrNull { it.view != null }
      val list = root?.listView
      val layout = list?.layoutManager as? LinearLayoutManager
      if (layout != null) {
        val position = layout.findFirstVisibleItemPosition()
        layout.findViewByPosition(position)?.let { row ->
          listAnchor = intArrayOf(position, layout.getDecoratedTop(row) - list.paddingTop)
        }
      }
      controller.push(route)
    }
  }
}
