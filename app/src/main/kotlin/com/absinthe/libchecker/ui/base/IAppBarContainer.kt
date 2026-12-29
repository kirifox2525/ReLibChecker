package com.absinthe.libchecker.ui.base

import android.view.View
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

interface IAppBarContainer {
  val padContentStartInsetDp: Dp get() = 0.dp
  fun scheduleAppbarLiftingStatus(isLifted: Boolean)
  fun setAppbarReturnTopRunning(running: Boolean)
  fun setBlurDesignEnabled(enabled: Boolean)
  fun setFloatingNavBarEnabled(enabled: Boolean)
  fun prepareAppbarContentInset(targetView: View)
  fun setLiftOnScrollTargetView(targetView: View)
  fun setSubpageTitleAlpha(alpha: Float) = Unit
}
