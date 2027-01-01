package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import android.os.Parcelable
import android.text.Spannable
import android.text.SpannableString
import android.text.style.UnderlineSpan
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.view.doOnPreDraw
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.URLManager
import com.absinthe.libchecker.domain.app.detail.model.AppPropItem
import com.absinthe.libchecker.domain.app.detail.ui.adapter.AppPropsAdapter
import com.absinthe.libchecker.utils.extensions.dp
import com.absinthe.libchecker.utils.extensions.getDrawable
import com.absinthe.libchecker.utils.extensions.openUrlInBrowser
import com.absinthe.libchecker.view.span.CenterAlignImageSpan

internal class AppPropsContentView(
  context: Context,
  onResourceClick: (AppPropItem) -> Unit
) : AppInformationListView(context) {
  data class ReadingState(
    val items: List<AppPropItem>,
    val scroll: Parcelable?,
    val viewport: Int,
    val endOffset: Int?
  )

  private val rows = AppPropsAdapter(onResourceClick)
  private val viewport get() = height - paddingTop - paddingBottom
  private val endOffset: Int?
    get() = findViewHolderForAdapterPosition(rows.itemCount - 1)?.itemView?.let {
      it.bottom - (height - paddingBottom)
    }

  private val tipView = AppCompatTextView(context).apply {
    layoutParams = FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER)
    gravity = Gravity.CENTER
    minHeight = 48.dp
    setPadding(0, 0, 0, 6.dp)
    val tip = context.getString(R.string.lib_detail_app_props_tip)
    contentDescription = tip
    text = R.drawable.ic_open_in_new.getDrawable(context)?.let {
      it.setBounds(0, 0, it.intrinsicWidth, it.intrinsicHeight)
      val span = CenterAlignImageSpan(it)
      val spannableString = SpannableString("$tip \uFFFC")
      spannableString.setSpan(span, tip.length + 1, spannableString.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
      spannableString.setSpan(UnderlineSpan(), 0, tip.length, Spannable.SPAN_INCLUSIVE_EXCLUSIVE)
      spannableString
    } ?: tip
    setOnClickListener {
      context.openUrlInBrowser(URLManager.ANDROID_DEV_MANIFEST_APPLICATION)
    }
  }

  init {
    rows.addHeaderView(
      FrameLayout(context).apply {
        layoutParams = LayoutParams(MATCH_PARENT, WRAP_CONTENT)
        addView(tipView)
      }
    )
    adapter = rows
  }

  fun bind(items: List<AppPropItem>) = rows.setList(items)

  fun restore(state: ReadingState) {
    bind(state.items)
    layoutManager?.onRestoreInstanceState(state.scroll)
    // AndroidView may measure more than once before the sheet settles. Correct any clamping
    // at the end only when restoring into the same viewport.
    if (state.endOffset != null) {
      doOnPreDraw {
        val offset = endOffset
        if (state.viewport == viewport && offset != null) {
          scrollBy(0, offset - state.endOffset)
        }
      }
    }
  }

  fun saveReadingState() = ReadingState(rows.data.toList(), layoutManager?.onSaveInstanceState(), viewport, endOffset)

  fun updateItem(item: AppPropItem) {
    rows.replace(item)
  }
}
