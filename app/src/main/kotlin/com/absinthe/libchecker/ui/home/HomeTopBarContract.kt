package com.absinthe.libchecker.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.StringRes

data class HomeTopBarAction(
  @IdRes val id: Int,
  @DrawableRes val iconRes: Int,
  @StringRes val contentDescriptionRes: Int,
  val testTag: String,
  val visible: Boolean = true,
  val enabled: Boolean = true,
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
