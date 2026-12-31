package com.absinthe.libchecker.ui.base

import android.transition.Fade
import android.transition.TransitionManager
import android.transition.TransitionSet
import android.view.MenuItem
import android.view.animation.PathInterpolator
import androidx.appcompat.widget.Toolbar

/** AppCompat replaces the toolbar children synchronously when a search action expands. */
internal fun MenuItem.animateSearchAction(toolbar: Toolbar, onExpanded: (Boolean) -> Unit = {}) {
  setOnActionExpandListener(object : MenuItem.OnActionExpandListener {
    override fun onMenuItemActionExpand(item: MenuItem) = change(true)
    override fun onMenuItemActionCollapse(item: MenuItem) = change(false)

    private fun change(expanded: Boolean): Boolean {
      if (toolbar.isLaidOut && toolbar.isShown) {
        val transition = TransitionSet()
          .addTransition(Fade(Fade.OUT).setDuration(150))
          .addTransition(
            Fade(Fade.IN).apply {
              duration = if (expanded) 400 else 150
              interpolator = PathInterpolator(0.2f, 0.8f, 0.2f, 1f)
            }
          )
        TransitionManager.beginDelayedTransition(toolbar, transition)
      }
      onExpanded(expanded)
      return true
    }
  })
}
