package com.absinthe.libchecker.domain.app.detail.ui

import androidx.activity.OnBackPressedCallback
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.absinthe.libchecker.ui.home.HomeTopBarSearch

internal class DetailMenuController(
  private val currentQuery: () -> String,
  private val onQueryTextChanged: (String) -> Unit
) {
  var query by mutableStateOf("")
    private set
  var expanded by mutableStateOf(false)
    private set

  val backFromSearch = object : OnBackPressedCallback(false) {
    override fun handleOnBackPressed() = collapseActionView()
  }

  fun search() = HomeTopBarSearch(
    query = query,
    expanded = expanded,
    onQueryChange = ::updateQuery,
    onExpandedChange = ::setSearchExpanded
  )

  fun syncQuery() {
    query = currentQuery()
    setSearchExpanded(query.isNotEmpty())
  }

  fun updateQuery(text: String) {
    if (query == text) return
    query = text
    onQueryTextChanged(text)
  }

  fun setSearchExpanded(value: Boolean) {
    expanded = value
    backFromSearch.isEnabled = value
    if (!value) updateQuery("")
  }

  fun collapseActionView() = setSearchExpanded(false)
}
