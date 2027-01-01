package com.absinthe.libchecker.domain.app.detail.ui

import android.content.pm.ApplicationInfo
import android.view.View
import androidx.core.graphics.drawable.toBitmap
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.header.DetailHeaderRenderState
import com.absinthe.libchecker.domain.app.detail.ui.view.DetailHeaderView
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import me.zhanghai.android.appiconloader.AppIconLoader
import timber.log.Timber

class DetailHeaderBinder(
  private val detailsTitleView: DetailHeaderView,
  private val onTitle: (String, Any?) -> Unit,
  blurView: View,
  appearance: AppearanceSettingsRepository,
  onAppInfoClick: (String) -> Unit,
  onPackageSizeClick: () -> Unit
) {
  private var boundApplicationInfo: ApplicationInfo? = null
  internal var appBundleOwner: AppBundleOwner? = null
    private set

  init {
    detailsTitleView.install(appearance, blurView, onAppInfoClick, onPackageSizeClick)
  }

  fun bind(state: DetailHeaderRenderState, applicationInfo: ApplicationInfo?) {
    val previous = detailsTitleView.identity
    if (previous?.header?.title == state.title && boundApplicationInfo === applicationInfo) {
      detailsTitleView.identity = previous.copy(header = state)
      return
    }

    val context = detailsTitleView.context
    val title = state.title
    val archiveIdentity = title.archiveIdentity
    val iconSize = context.resources.getDimensionPixelSize(R.dimen.lib_detail_icon_size)
    val bitmap = runCatching {
      if (archiveIdentity != null) {
        archiveIdentity.icon?.toBitmap(iconSize, iconSize)
      } else {
        applicationInfo?.let { AppIconLoader(iconSize, false, context).loadIcon(it) }
      }
    }.getOrElse { error ->
      if (error !is RuntimeException) throw error
      Timber.w(error, "Unable to load app detail icon")
      null
    }

    boundApplicationInfo = applicationInfo
    appBundleOwner = AppBundleOwner(title.packageName, title.appName?.takeIf(String::isNotBlank) ?: title.packageName, bitmap)
    onTitle(title.title, bitmap)
    detailsTitleView.identity = DetailHeaderView.Identity(state, bitmap) {
      if (archiveIdentity != null) archiveIdentity.icon else applicationInfo?.loadIcon(context.packageManager)
    }
  }

  fun clear() {
    detailsTitleView.identity = null
    detailsTitleView.setAbiLabels(emptyList(), false)
    onTitle("", null)
    appBundleOwner = null
    boundApplicationInfo = null
  }
}
