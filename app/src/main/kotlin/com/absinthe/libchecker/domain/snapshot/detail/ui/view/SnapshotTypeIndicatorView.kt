package com.absinthe.libchecker.domain.snapshot.detail.ui.view

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.ui.components.AppIcon
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

class SnapshotTypeIndicatorView(context: Context) : AbstractComposeView(context) {
  private var label by mutableStateOf("")
  private var icon by mutableStateOf<Drawable?>(null)
  private var color by mutableStateOf(Color.Transparent)

  fun setIndicatorInfo(str: String, iconDrawable: Drawable?, labelColorRes: Int) {
    label = str
    icon = iconDrawable
    color = Color(labelColorRes)
    contentDescription = str
  }

  @Composable
  override fun Content() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(label, style = MiuixTheme.textStyles.body2)
      icon?.let { AppIcon(it, size = 16.dp) }
      Badge(containerColor = color)
    }
  }
}
