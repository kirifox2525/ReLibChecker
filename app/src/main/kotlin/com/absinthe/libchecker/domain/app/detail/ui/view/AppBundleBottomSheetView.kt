package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import android.view.Gravity
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.model.AppBundleDisplayData
import com.absinthe.libchecker.domain.app.detail.model.AppBundleItem
import com.absinthe.libchecker.ui.adapter.BindOnlyAdapter
import com.absinthe.libchecker.ui.app.BottomSheetRecyclerView
import com.absinthe.libchecker.utils.extensions.dpToDimensionPixelSize
import com.absinthe.libchecker.view.app.BottomSheetScaffoldView
import top.yukonga.miuix.kmp.basic.SmallTitle

class AppBundleBottomSheetView(context: Context, onFileClick: (AppBundleItem) -> Unit) : BottomSheetScaffoldView(context) {

  private val fileList = BottomSheetRecyclerView(context).apply { configureVerticalList() }
  internal val fileLayout get() = fileList.layoutManager as LinearLayoutManager
  private val chart = AppBundleSizeChart(context)
  private val listHeader = LinearLayout(context).apply {
    orientation = VERTICAL
    setPaddingRelative(context.dpToDimensionPixelSize(16), context.dpToDimensionPixelSize(4), context.dpToDimensionPixelSize(16), 0)
  }
  private val columns = LinearLayout(context).apply {
    orientation = HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
    isBaselineAligned = false
  }
  private val adapter = BindOnlyAdapter({ AppBundleItemView(it, onFileClick) }, AppBundleItemView::bind)
  init {
    val inset = context.dpToDimensionPixelSize(16)
    setPadding(0, context.dpToDimensionPixelSize(10), 0, 0)
    (header.layoutParams as LayoutParams).apply {
      marginStart = inset
      marginEnd = inset
    }
    header.title.setText(R.string.app_bundle)

    listHeader.apply {
      layoutParams = RecyclerView.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
      addView(
        ComposeView(context).apply {
          setContent { SmallTitle(stringResource(R.string.detail)) }
        },
        LayoutParams(MATCH_PARENT, WRAP_CONTENT)
      )
    }
    adapter.setHeaderView(listHeader)
    columns.addView(
      fileList.apply {
        setPadding(0, 0, 0, context.dpToDimensionPixelSize(14))
        itemAnimator = null
        adapter = this@AppBundleBottomSheetView.adapter
      },
      LayoutParams(0, WRAP_CONTENT, 2f)
    )
    addContentView(columns)
  }

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    val wide = MeasureSpec.getSize(widthMeasureSpec) >= 560 * resources.displayMetrics.density
    val chartParent = if (wide) columns else listHeader
    if (chart.parent !== chartParent) {
      (chart.parent as? ViewGroup)?.removeView(chart)
      val params = if (wide) {
        LayoutParams(0, WRAP_CONTENT, 1f).apply {
          marginStart = context.dpToDimensionPixelSize(16)
          bottomMargin = context.dpToDimensionPixelSize(14)
        }
      } else {
        LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = context.dpToDimensionPixelSize(16) }
      }
      chartParent.addView(chart, 0, params)
    }
    super.onMeasure(widthMeasureSpec, heightMeasureSpec)
  }

  fun bind(data: AppBundleDisplayData) {
    chart.bind(data.totalSizeText)
    adapter.setList(data.items)
  }
}
