package com.absinthe.libchecker.domain.app.detail.ui.controller

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.fragment.app.FragmentActivity
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.constant.options.AdvancedOptions
import com.absinthe.libchecker.domain.app.detail.header.DetailHeaderExtraInfoState
import com.absinthe.libchecker.domain.app.detail.header.DetailHeaderRenderState
import com.absinthe.libchecker.domain.app.detail.header.GetHarmonyBundleInfoUseCase
import com.absinthe.libchecker.domain.app.detail.model.DetailExtraBean
import com.absinthe.libchecker.domain.app.detail.presentation.DetailViewModel
import com.absinthe.libchecker.domain.app.detail.ui.DetailHeaderBinder
import com.absinthe.libchecker.utils.Toasty
import com.absinthe.libchecker.utils.extensions.getOrElseRecoverable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import timber.log.Timber

class DetailHeaderController(
  private val activity: FragmentActivity,
  private val headerBinder: DetailHeaderBinder,
  private val viewModel: DetailViewModel,
  private val coroutineScope: CoroutineScope,
  private val isDisplayOptionEnabled: (Int) -> Boolean,
  private val getHarmonyBundleInfo: GetHarmonyBundleInfoUseCase
) {
  private var state: DetailHeaderRenderState? = null
  private var applicationInfo: ApplicationInfo? = null
  private var extraInfoJob: Job? = null
  fun bind(
    packageInfo: PackageInfo,
    extraBean: DetailExtraBean?,
    isHarmonyMode: Boolean,
    apkAnalyticsMode: Boolean,
    renderId: Int
  ): DetailHeaderRenderState? {
    extraInfoJob?.cancel()
    return runCatching {
      val renderState = DetailHeaderRenderState(
        renderId = renderId,
        title = viewModel.buildAppDetailHeaderTitleData(packageInfo, apkAnalyticsMode)
      )
      state = renderState
      applicationInfo = packageInfo.applicationInfo
      headerBinder.bind(renderState, applicationInfo)
      bindExtraInfo(packageInfo, extraBean, isHarmonyMode, renderState)
      renderState
    }.getOrElse { e ->
      if (e !is Exception) throw e
      handleBindingError(e)
      null
    }
  }

  fun release() {
    extraInfoJob?.cancel()
    extraInfoJob = null
    state = null
    applicationInfo = null
  }

  private fun bindExtraInfo(
    packageInfo: PackageInfo,
    extraBean: DetailExtraBean?,
    isHarmonyMode: Boolean,
    initialState: DetailHeaderRenderState
  ) {
    extraInfoJob = coroutineScope.launch {
      runCatching {
        val extraInfo = loadExtraInfo(
          packageInfo = packageInfo,
          extraBean = extraBean,
          isHarmonyMode = isHarmonyMode,
          packageName = initialState.packageName
        )
        if (viewModel.tabs.session != initialState.renderId) return@launch
        val currentState = state ?: return@launch
        val updatedState = currentState.withExtraInfo(initialState.renderId, extraInfo)
        if (updatedState === currentState) {
          return@launch
        }
        state = updatedState
        headerBinder.bind(updatedState, applicationInfo)
      }.getOrElseRecoverable { e ->
        if (viewModel.tabs.session == initialState.renderId) handleBindingError(e)
      }
    }
  }

  private suspend fun loadExtraInfo(
    packageInfo: PackageInfo,
    extraBean: DetailExtraBean?,
    isHarmonyMode: Boolean,
    packageName: String
  ): DetailHeaderExtraInfoState {
    if (!isHarmonyMode) {
      return DetailHeaderExtraInfoState.Android(
        viewModel.buildAppDetailHeaderExtraInfo(
          packageInfo = packageInfo,
          showAndroidVersion = isDisplayOptionEnabled(AdvancedOptions.SHOW_ANDROID_VERSION)
        )
      )
    }

    if (extraBean?.variant != Constants.VARIANT_HAP) {
      return DetailHeaderExtraInfoState.Empty
    }
    val bundleInfo = getHarmonyBundleInfo(packageName)
      ?: return DetailHeaderExtraInfoState.Empty
    return DetailHeaderExtraInfoState.Harmony(
      targetVersion = bundleInfo.targetVersion.toString(),
      minSdkVersion = bundleInfo.minSdkVersion.toString(),
      jointUserId = bundleInfo.jointUserId?.takeIf(String::isNotEmpty)
    )
  }

  private fun handleBindingError(error: Exception) {
    Timber.e(error)
    Toasty.showLong(activity, error.toString())
    activity.finish()
  }
}
