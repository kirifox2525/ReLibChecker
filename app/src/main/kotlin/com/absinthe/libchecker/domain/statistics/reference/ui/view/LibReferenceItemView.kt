package com.absinthe.libchecker.domain.statistics.reference.ui.view

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.domain.statistics.reference.model.LibReferenceItemDisplay
import com.absinthe.libchecker.domain.statistics.reference.model.MultipleAppsIconItemDisplay
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.ui.components.toStyledAnnotatedString
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.ui.theme.LibCheckerTheme
import org.koin.core.context.GlobalContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

class LibReferenceItemView(context: Context) : AbstractComposeView(context) {
  private var row by mutableStateOf<(@Composable () -> Unit)?>(null)

  fun bind(display: LibReferenceItemDisplay, highlightText: String, onDetail: () -> Unit = {}) {
    row = {
      ReferenceRow(display.label, display.italicLabel, display.libName, display.count, display.contentDescription, highlightText) {
        val image: @Composable () -> Unit = {
          AsyncImage(
            model = display.iconRes,
            contentDescription = display.iconContentDescription.takeIf { display.canOpenDetail },
            modifier = Modifier.size(36.dp),
            colorFilter = if (display.desaturateIcon) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
          )
        }
        if (display.canOpenDetail) {
          IconButton(onClick = onDetail, modifier = Modifier.size(LcSize.minTouch)) { image() }
        } else {
          image()
        }
      }
    }
  }

  fun bind(display: MultipleAppsIconItemDisplay, highlightText: String) {
    row = {
      ReferenceRow(display.label, display.italicLabel, display.libName, display.count, display.contentDescription, highlightText) {
        val icons = display.iconPackages.take(4)
        if (icons.size <= 1) {
          AppIcon(icons.firstOrNull(), size = 38.dp)
        } else {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            icons.chunked(2).forEach { pair ->
              Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                pair.forEach { AppIcon(it, size = 21.dp) }
              }
            }
          }
        }
      }
    }
  }

  @Composable
  override fun Content() {
    val repository = remember { GlobalContext.get().get<AppearanceSettingsRepository>() }
    val appearance by repository.appearanceValues.collectAsStateWithLifecycle(repository.appearance)
    LibCheckerTheme(appearance) { row?.invoke() }
  }

  @Composable
  private fun ReferenceRow(
    label: String,
    italic: Boolean,
    name: String,
    count: String,
    description: String,
    query: String,
    icon: @Composable () -> Unit
  ) {
    val colors = MiuixTheme.colorScheme
    Card(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).semantics { contentDescription = description },
      onClick = { performClick() }
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(Modifier.size(LcSize.minTouch), contentAlignment = Alignment.Center) { icon() }
        Column(Modifier.weight(1f)) {
          Text(
            label.toStyledAnnotatedString(query, colors.primary),
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            name.toStyledAnnotatedString(query, colors.primary),
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceSecondary,
            maxLines = 1,
            overflow = TextOverflow.MiddleEllipsis
          )
        }
        Text(count, color = colors.onSurfaceSecondary)
      }
    }
  }
}
