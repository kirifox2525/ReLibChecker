package com.absinthe.libchecker.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavController
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavEntryBuilder
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius

@Serializable
internal sealed interface LibCheckerRoute : NavKey {
  @Serializable
  data object Settings : LibCheckerRoute

  @Serializable
  data object Appearance : LibCheckerRoute

  @Serializable
  data object About : LibCheckerRoute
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
