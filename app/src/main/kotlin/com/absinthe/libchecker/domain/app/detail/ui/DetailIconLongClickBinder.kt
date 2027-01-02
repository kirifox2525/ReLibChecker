package com.absinthe.libchecker.domain.app.detail.ui

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.fragment.app.FragmentActivity
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.ui.dialog.detailDialog
import com.absinthe.libchecker.utils.extensions.copyBitmapToClipboard
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun Context.inspectDetailIcon(
  size: Int,
  bitmap: Bitmap?,
  copy: (Bitmap) -> Unit = { copyBitmapToClipboard(it) },
  loadIcon: () -> Drawable?
) {
  val activity = findActivity()
  val drawable = loadIcon()
  val icon = drawable as? AdaptiveIconDrawable
  if (activity == null || icon?.background == null || icon.foreground == null) {
    (bitmap ?: drawable?.toBitmap(size, size))?.let(copy)
  } else {
    val layers = listOf(
      R.string.adaptive_icon_copy_full to icon.toBitmap(size, size),
      R.string.adaptive_icon_copy_background to icon.background.toBitmap(size, size),
      R.string.adaptive_icon_copy_foreground to icon.foreground.toBitmap(size, size)
    )
    val dialog = activity.detailDialog {
      layers.forEach { (label, bitmap) ->
        BasicComponent(
          title = stringResource(label),
          startAction = {
            Card(
              cornerRadius = 14.dp,
              colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)
            ) {
              Image(bitmap.asImageBitmap(), null, Modifier.size(56.dp).padding(6.dp))
            }
          },
          onClick = { copy(bitmap) }
        )
      }
    }
    dialog.show()
    (activity as? BaseAppDetailActivity)?.bindFeatureDialog(dialog)
  }
}

private tailrec fun Context.findActivity(): FragmentActivity? = when (this) {
  is FragmentActivity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}
