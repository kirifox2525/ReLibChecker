package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.model.BundledFontPreview
import com.absinthe.libchecker.utils.apk.font.BundledFontEntry
import com.absinthe.libchecker.utils.apk.font.FontCategory
import com.absinthe.libchecker.utils.apk.font.FontFaceMetadata
import java.text.NumberFormat
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun BundledFonts(entries: List<BundledFontEntry>, load: suspend (BundledFontEntry) -> BundledFontPreview) {
  val locale = LocalConfiguration.current.locales[0]
  val numbers = remember(locale) {
    NumberFormat.getNumberInstance(locale).apply {
      isGroupingUsed = false
      maximumFractionDigits = 2
    }
  }
  val context = LocalContext.current
  val secondary = MiuixTheme.colorScheme.onSurfaceSecondary
  LazyColumn(Modifier.fillMaxWidth().testTag("fonts")) {
    items(entries) { entry ->
      key(entry, load) {
        val preview by produceState<BundledFontPreview?>(null) { value = load(entry) }
        val metadata = preview?.metadata
        val face = preview?.typeface
        val sample = metadata?.sample
        val filename = entry.entryName.substringAfterLast('/')
        val fallback = if (entry.faceIndex > 0) "$filename #${entry.faceIndex + 1}" else filename
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
          Text(metadata?.name ?: fallback, style = MiuixTheme.textStyles.body1)
          if (face != null && sample != null) {
            Text(
              sample,
              modifier = Modifier.padding(vertical = 6.dp).testTag("font_sample"),
              style = MiuixTheme.textStyles.body1.copy(
                fontFamily = remember(face) { FontFamily(face) },
                fontSize = 26.sp,
                lineHeight = 36.sp,
                letterSpacing = if (metadata.isIconSample) 0.125.em else 0.em
              )
            )
          } else {
            Text(stringResource(if (preview == null) R.string.loading else R.string.bundled_font_preview_unavailable), color = secondary)
          }
          Text(describe(context, numbers, entry, metadata), style = MiuixTheme.textStyles.body2, color = secondary)
          Text(entry.entryName, style = MiuixTheme.textStyles.body2.copy(textDirection = TextDirection.Ltr), color = secondary)
        }
      }
    }
  }
}

private fun fileFormat(item: BundledFontEntry) = item.entryName.substringAfterLast('.').uppercase(Locale.ROOT)

private fun describe(context: Context, weightFormat: NumberFormat, item: BundledFontEntry, metadata: FontFaceMetadata?): String = buildList {
  add(fileFormat(item))
  metadata?.category?.let { category ->
    val label = when (category) {
      FontCategory.SERIF -> R.string.bundled_font_serif
      FontCategory.SANS_SERIF -> R.string.bundled_font_sans_serif
      FontCategory.MONOSPACE -> R.string.bundled_font_monospace
      FontCategory.SCRIPT -> R.string.bundled_font_script
      FontCategory.DECORATIVE -> R.string.bundled_font_decorative
      FontCategory.SYMBOL -> R.string.bundled_font_symbol
    }
    add(context.getString(label))
  }
  if (metadata?.isVariable == true) add(context.getString(R.string.bundled_font_variable))
  val weight = metadata?.weight
  val range = metadata?.weightRange
  add(
    when {
      weight == null -> context.getString(R.string.bundled_font_weight_unknown)

      range == null -> context.getString(R.string.bundled_font_weight, weightFormat.format(weight))

      else -> context.getString(
        R.string.bundled_font_variable_weight,
        weightFormat.format(weight),
        weightFormat.format(range.start),
        weightFormat.format(range.endInclusive)
      )
    }
  )
}.joinToString(" · ")
