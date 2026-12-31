package com.absinthe.libchecker.domain.app.detail.ui.dialog

import android.content.pm.PackageInfo
import android.os.Bundle
import android.os.Parcelable
import androidx.core.os.BundleCompat
import androidx.core.view.doOnPreDraw
import com.absinthe.libchecker.domain.app.detail.ui.AppBundleOwner
import com.absinthe.libchecker.domain.app.detail.ui.BaseAppDetailActivity
import com.absinthe.libchecker.domain.app.detail.ui.view.AppBundleBottomSheetView
import kotlinx.parcelize.Parcelize

@Parcelize
internal data class AppBundleSheetPosition(val firstRow: Int, val rowOffset: Int) : Parcelable

class AppBundleBottomSheetDialogFragment : PackageFeatureDialogFragment<AppBundleBottomSheetView>() {

  private var owner: AppBundleOwner? = null
  private var pendingPosition: AppBundleSheetPosition? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    pendingPosition = (savedInstanceState ?: arguments)?.let { BundleCompat.getParcelable(it, POSITION, AppBundleSheetPosition::class.java) }
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    outState.putParcelable(POSITION, pendingPosition ?: capturePosition())
  }

  private fun capturePosition(): AppBundleSheetPosition? {
    if (view == null) return null
    val layout = root.fileLayout
    val first = layout.findFirstVisibleItemPosition()
    val row = layout.findViewByPosition(first) ?: return null
    return AppBundleSheetPosition(first, layout.getDecoratedTop(row) - layout.paddingTop)
  }

  override fun initRootView() = AppBundleBottomSheetView(requireContext()) { item ->
    val file = item.sourceFile
    val boundOwner = owner
    if (file != null && boundOwner != null && canActOnDisplayedPackage) {
      val host = requireActivity() as BaseAppDetailActivity
      val position = capturePosition()
      dismissNow()
      host.openBundleMember(file, boundOwner, position)
    }
  }

  override fun init() = Unit

  override suspend fun bindPackage(packageInfo: PackageInfo): Boolean {
    val packageName = packageInfo.packageName
    val display = viewModel.getAppBundleItems(packageInfo)
    if (display.items.size < 2) return false
    owner = (activity as? BaseAppDetailActivity)?.appBundleOwner?.takeIf { it.packageName == packageName }
      ?: AppBundleOwner(packageName, packageName, null)
    root.bind(display)
    pendingPosition?.let { position ->
      val layout = root.fileLayout
      root.doOnPreDraw {
        layout.scrollToPositionWithOffset(position.firstRow.coerceIn(0, layout.itemCount - 1), position.rowOffset)
        pendingPosition = null
      }
    }
    return true
  }

  internal companion object {
    private const val POSITION = "bundle_sheet_position"

    fun forPosition(position: AppBundleSheetPosition?) = AppBundleBottomSheetDialogFragment().apply {
      if (position != null) arguments = Bundle().apply { putParcelable(POSITION, position) }
    }
  }
}
