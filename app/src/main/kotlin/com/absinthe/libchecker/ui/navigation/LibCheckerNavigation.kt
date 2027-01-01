package com.absinthe.libchecker.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.Fragment
import androidx.fragment.compose.AndroidFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.absinthe.libchecker.domain.about.ui.AboutFragment
import com.absinthe.libchecker.domain.snapshot.comparison.ui.ComparisonFragment
import com.absinthe.libchecker.domain.snapshot.track.ui.TrackFragment
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavController
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavEntryBuilder
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius

internal interface SnapshotToolHost {
  fun openTrack()
  fun openComparison()
}

internal interface AboutHost {
  fun navigateUp()

  companion object {
    const val REQUEST_CHECK_UPDATES = "about_check_updates"
  }
}

internal fun NavEntryBuilder.aboutEntry() {
  entry<LibCheckerRoute.About> { NavigationFragment<AboutFragment>() }
}

internal fun NavEntryBuilder.snapshotToolEntries() {
  entry<LibCheckerRoute.Track> { NavigationFragment<TrackFragment>() }
  entry<LibCheckerRoute.Comparison> { NavigationFragment<ComparisonFragment>() }
}

@Serializable
internal sealed interface LibCheckerRoute : NavKey {
  @Serializable
  data object Settings : LibCheckerRoute

  @Serializable
  data object Appearance : LibCheckerRoute

  @Serializable
  data object About : LibCheckerRoute

  @Serializable
  data object Snapshots : LibCheckerRoute

  @Serializable
  data object Track : LibCheckerRoute

  @Serializable
  data object Comparison : LibCheckerRoute
}

@Composable
internal fun LibCheckerNavigation(
  controller: NavController,
  content: NavEntryBuilder.() -> Unit
) {
  NavDisplay(
    navController = controller,
    modifier = Modifier.fillMaxSize(),
    effects = NavDisplayEffects(cornerClipRadius = rememberNavSystemCornerRadius()),
    content = content
  )
}

@Composable
internal inline fun <reified F : Fragment> NavigationFragment() {
  // NavDisplay marks a popping entry CREATED while it is still sliding out. FragmentManager
  // destroys its View at CREATED. Keep the View until AndroidFragment leaves composition;
  // the parent FragmentManager still caps it when the host stops.
  val state by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
  AndroidFragment<F>(
    modifier = Modifier.fillMaxSize(),
    maxLifecycle = state.coerceAtLeast(Lifecycle.State.STARTED)
  )
}
