package com.absinthe.libchecker.ui.home

import androidx.annotation.IdRes
import androidx.annotation.StringRes
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.symbol.VariableSymbol

data class HomeTopBarAction(
  @IdRes val id: Int,
  val symbol: VariableSymbol,
  @StringRes val contentDescriptionRes: Int,
  val testTag: String,
  val visible: Boolean = true,
  val enabled: Boolean = true,
  val popupAnchor: GlassPopupAnchor? = null,
  val onClick: () -> Unit
)

data class HomeTopBarSearch(
  val visible: Boolean = true,
  val query: String = "",
  val expanded: Boolean = false,
  val suppressIme: Boolean = false,
  val emptyShakeToken: Int = 0,
  val onQueryChange: (String) -> Unit = {},
  val onExpandedChange: (Boolean) -> Unit = {}
)

data class HomeTopBarPageConfig(
  val search: HomeTopBarSearch? = null,
  val actions: List<HomeTopBarAction> = emptyList()
)

interface HomeTopBarHost {
  fun updateTopBarPage(config: HomeTopBarPageConfig)
  fun clearTopBarPage()
}
