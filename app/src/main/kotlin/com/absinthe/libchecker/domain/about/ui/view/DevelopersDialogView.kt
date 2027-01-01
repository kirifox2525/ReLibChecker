package com.absinthe.libchecker.domain.about.ui.view

import android.content.Context
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.transform.CircleCropTransformation
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.about.model.DevelopersDialogAction
import com.absinthe.libchecker.domain.about.model.DevelopersDialogState
import com.absinthe.libchecker.domain.about.model.toDevelopersDialogAction
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.glass.GlassCard

class DevelopersDialogView(context: Context) : ComposeSheetBody(context, R.string.about_devs) {
  private var display by mutableStateOf<DevelopersDialogState>(DevelopersDialogState.Loading)
  private var dispatch: (DevelopersDialogAction) -> Unit = {}

  fun bind(state: DevelopersDialogState, onAction: (DevelopersDialogAction) -> Unit) {
    display = state
    dispatch = onAction
  }

  @Composable
  override fun ColumnScope.Body() {
    when (val state = display) {
      DevelopersDialogState.Loading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

      is DevelopersDialogState.Content -> GlassCard(Modifier.fillMaxWidth()) {
        state.items.forEach { developer ->
          BasicComponent(
            title = developer.name,
            summary = developer.desc,
            startAction = {
              val avatar = remember(developer.avatarUrl) { developerAvatarRequest(context, developer.avatarUrl).build() }
              AppIcon(avatar, size = 40.dp)
            },
            onClick = { dispatch(developer.toDevelopersDialogAction()) }
          )
        }
      }
    }
  }
}

internal fun developerAvatarRequest(context: Context, url: String): ImageRequest.Builder {
  val key = "developer_avatar:$url"
  return ImageRequest.Builder(context)
    .data(url)
    .memoryCacheKey(key)
    .diskCacheKey(key)
    .placeholderMemoryCacheKey(key)
    // Show the last avatar while the HTTP cache checks freshness.
    .memoryCachePolicy(CachePolicy.WRITE_ONLY)
    .transformations(CircleCropTransformation())
}
