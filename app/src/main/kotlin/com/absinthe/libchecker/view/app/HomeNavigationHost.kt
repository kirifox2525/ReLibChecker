package com.absinthe.libchecker.view.app

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.absinthe.libchecker.R

/** Compose owns the entire visible bar. View-only bounds anchor legacy popups and pre-33 drag gestures. */
abstract class HomeNavigationHost(
  context: Context,
  attrs: AttributeSet?,
  vertical: Boolean
) : FrameLayout(context, attrs) {
  val destinations = listOf(R.id.navigation_app_list, R.id.navigation_classify, R.id.navigation_snapshot, R.id.navigation_settings)
  internal var onSelect: (Int) -> Unit = {}
  private var current = destinations.first()
  var selectedItemId: Int
    get() = current
    set(value) {
      if (value in destinations) onSelect(value)
    }

  internal fun reflectSelection(id: Int) {
    current = id
  }

  private val anchors = LinearLayout(context).apply {
    orientation = if (vertical) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
    visibility = View.INVISIBLE
    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    for (destination in destinations) {
      val anchor = View(context).apply {
        id = destination
        setOnClickListener { onSelect(destination) }
      }
      val size = LayoutParams.MATCH_PARENT
      addView(anchor, LinearLayout.LayoutParams(if (vertical) size else 0, if (vertical) 0 else size, 1f))
    }
  }

  init {
    clipChildren = false
    clipToPadding = false
    // Bare Views fill an AT_MOST constraint. Do not let popup bounds size the
    // wrap-content bar, otherwise the whole viewport becomes a bottom inset.
    addView(anchors, LayoutParams(0, 0))
  }

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    anchors.measure(
      MeasureSpec.makeMeasureSpec((measuredWidth - paddingLeft - paddingRight).coerceAtLeast(0), MeasureSpec.EXACTLY),
      MeasureSpec.makeMeasureSpec((measuredHeight - paddingTop - paddingBottom).coerceAtLeast(0), MeasureSpec.EXACTLY)
    )
  }
}
