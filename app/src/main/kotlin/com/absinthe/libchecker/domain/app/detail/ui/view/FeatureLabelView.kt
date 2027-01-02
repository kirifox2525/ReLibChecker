package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import android.view.ViewGroup
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.absinthe.libchecker.domain.app.detail.model.FeatureItem
import com.absinthe.libchecker.domain.app.detail.model.FeatureItemIcon
import com.absinthe.libchecker.utils.extensions.dp as viewDp
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

class FeatureLabelView(context: Context) : AbstractComposeView(context) {
  private var feature by mutableStateOf<FeatureItem?>(null)

  init {
    layoutParams = ViewGroup.MarginLayoutParams(48.viewDp, 48.viewDp)
    importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
  }

  fun bind(item: FeatureItem, onClick: (FeatureItem) -> Unit) {
    feature = item
    contentDescription = item.titleRes.takeIf { it != 0 }?.let(context::getString)
    setOnClickListener { onClick(item) }
  }

  fun recycle() {
    feature = null
    contentDescription = null
    setOnClickListener(null)
    isClickable = false
  }

  @Composable
  override fun Content() {
    val item = feature ?: return
    val label = item.titleRes.takeIf { it != 0 }?.let { stringResource(it) }
    IconButton(
      onClick = { if (feature == item) performClick() },
      modifier = Modifier.size(48.dp),
      backgroundColor = MiuixTheme.colorScheme.secondaryContainer
    ) {
      when (val icon = item.icon) {
        is FeatureItemIcon.Resource -> AsyncImage(
          model = icon.res,
          contentDescription = label,
          modifier = Modifier.size(24.dp),
          contentScale = ContentScale.FillBounds,
          colorFilter = icon.tint?.let { ColorFilter.tint(Color(it)) }
        )

        is FeatureItemIcon.Drawables -> {
          val images = icon.values
          var index by remember(images) { mutableIntStateOf(0) }
          LaunchedEffect(images) {
            while (images.size > 1) {
              delay(3000)
              index = (index + 1) % images.size
            }
          }
          Crossfade(images.getOrNull(index), label = "feature icon") { drawable ->
            AsyncImage(drawable, label, Modifier.size(24.dp), contentScale = ContentScale.FillBounds)
          }
        }
      }
    }
  }
}
