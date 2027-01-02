package com.absinthe.libchecker.domain.app.detail.ui.controller

import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.toArgb
import com.absinthe.libchecker.domain.app.detail.model.AppIconItem
import com.absinthe.libchecker.utils.OsUtils
import com.absinthe.libchecker.utils.UiUtils
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

class DetailAppIconDrawableBuilder(
  private val context: Context
) {

  fun build(appIcons: List<AppIconItem>): List<Drawable> {
    val firstIcon = appIcons[0]
    val drawables = appIcons.map { it.drawable }.toMutableList()

    val processedDrawable = when {
      OsUtils.atLeastT() && firstIcon.isMonochrome && firstIcon.drawable is AdaptiveIconDrawable -> {
        createMonochromeIconWithBackground(firstIcon.drawable)
      }

      else -> firstIcon.drawable
    }

    processedDrawable?.let {
      drawables[0] = it
    } ?: drawables.removeAt(0)

    return drawables
  }

  @RequiresApi(Build.VERSION_CODES.TIRAMISU)
  private fun createMonochromeIconWithBackground(adaptiveIcon: AdaptiveIconDrawable): Drawable? {
    val colors = if (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES) darkColorScheme() else lightColorScheme()
    return adaptiveIcon.monochrome?.apply {
      setTint(colors.primary.toArgb())
    }?.let { foreground ->
      UiUtils.addCircleBackground(
        context,
        foreground,
        colors.secondaryContainer.toArgb()
      )
    }
  }
}
