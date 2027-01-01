package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import android.view.ViewGroup
import android.widget.ImageView
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.model.LibStringComponentItemDisplay
import com.absinthe.libchecker.domain.app.detail.model.LibStringItemDisplay
import com.absinthe.libchecker.domain.app.detail.model.LibStringItemNameDisplay
import com.absinthe.libchecker.domain.app.detail.model.LibStringMetadataItemDisplay
import com.absinthe.libchecker.domain.app.detail.model.LibStringNativeItemDisplay
import com.absinthe.libchecker.domain.app.detail.model.LibStringPermissionItemDisplay
import com.absinthe.libchecker.domain.app.detail.model.LibStringStaticItemDisplay
import com.absinthe.libchecker.domain.app.detail.resource.AppResourcePreview
import com.absinthe.libchecker.ui.components.AnalysisCard
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.rulesbundle.Rule
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** View-based paging, position anchors and item event dispatch stay with the RecyclerView. */
internal class DetailRowView(context: Context, private val opensDetail: Boolean) : AbstractComposeView(context) {
  internal data class Render(
    val display: LibStringItemDisplay,
    val query: String,
    val colorfulRuleIcon: Boolean,
    val located: Boolean,
    val onPreview: (() -> Unit)? = null
  )

  private var render by mutableStateOf<Render?>(null)

  init {
    consumeWindowInsets = false
    importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    layoutParams = ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
  }

  fun bind(data: Render) {
    contentDescription = data.display.contentDescription
    isActivated = data.located
    render = data
  }

  @Composable
  override fun Content() {
    val item = render ?: return
    val display = item.display
    val actions = if (opensDetail) {
      Modifier.combinedClickable(role = Role.Button, onClick = { performClick() }, onLongClick = { performLongClick() })
    } else {
      Modifier.pointerInput(Unit) {
        detectTapGestures(onLongPress = { performLongClick() })
      }.semantics { onLongClick { performLongClick() } }
    }
    AnalysisCard(
      interaction = Modifier.testTag("detail_row_${display.name.text}").then(actions)
        .semantics { contentDescription = display.contentDescription },
      located = item.located
    ) {
      DetailRowContent(item)
    }
  }
}

@Composable
internal fun DetailRowContent(item: DetailRowView.Render) {
  val display = item.display
  val marker = when (display) {
    is LibStringPermissionItemDisplay -> MiuixTheme.colorScheme.error.takeIf { display.showNotGrantedIndicator }
    is LibStringComponentItemDisplay -> display.processIndicatorColor?.let { Color(it) }
    else -> null
  }

  BoxWithConstraints(Modifier.widthIn(max = DetailMaxWidth).fillMaxWidth()) {
    val wide = maxWidth >= 544.dp
    val rule = when (display) {
      is LibStringNativeItemDisplay -> display.rule
      is LibStringComponentItemDisplay -> display.rule
      is LibStringStaticItemDisplay -> display.rule
      else -> null
    }
    Column {
      Row(
        Modifier.fillMaxWidth().heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        if (item.located) Badge(containerColor = MiuixTheme.colorScheme.primary)
        if (marker != null) Badge(containerColor = marker)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          RowName(display.name, item.query)
          when (display) {
            is LibStringNativeItemDisplay -> {
              FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SupportingText(display.sizeText)
                display.labels.forEach { name -> Tag(name) }
              }
            }

            is LibStringComponentItemDisplay -> display.processName?.let { SupportingText(it) }

            is LibStringPermissionItemDisplay -> display.notGrantedLabel?.let { SupportingText(it) }

            is LibStringMetadataItemDisplay -> SupportingText(display.visibleValue.toString(), item.query)

            is LibStringStaticItemDisplay -> display.detail?.let { SupportingText(it.plainText) }
          }
          if (rule != null && !wide) RuleTag(rule, item.colorfulRuleIcon)
        }
        if (rule != null && wide) {
          Box(Modifier.widthIn(max = 220.dp)) { RuleTag(rule, item.colorfulRuleIcon) }
        }
        if (display is LibStringMetadataItemDisplay && item.onPreview != null) {
          ResourcePreview(display.preview, item.onPreview)
        }
      }
    }
  }
}

@Composable
private fun RowName(name: LibStringItemNameDisplay, query: String) {
  val colors = MiuixTheme.colorScheme
  val disabled = name.decoration == LibStringItemNameDisplay.Decoration.Disabled
  val exported = name.decoration == LibStringItemNameDisplay.Decoration.Exported
  Text(
    HighlightedDetailText(name.text, query),
    color = when {
      disabled -> colors.onSurfaceSecondary
      exported -> colors.primary
      else -> colors.onSurface
    },
    style = MiuixTheme.textStyles.body2.copy(
      fontSize = 14.sp,
      fontWeight = FontWeight.Medium,
      fontStyle = if (disabled) FontStyle.Italic else FontStyle.Normal,
      textDecoration = if (disabled) TextDecoration.LineThrough else TextDecoration.None
    )
  )
}

@Composable
private fun SupportingText(text: String, query: String = "") {
  Text(
    HighlightedDetailText(text, query),
    color = MiuixTheme.colorScheme.onSurfaceSecondary,
    style = MiuixTheme.textStyles.body2.copy(fontSize = 12.sp, lineHeight = 17.sp)
  )
}

@Composable
private fun HighlightedDetailText(text: String, query: String): androidx.compose.ui.text.AnnotatedString {
  val accent = MiuixTheme.colorScheme.primary
  return remember(text, query, accent) {
    buildAnnotatedString {
      append(text)
      if (query.isNotEmpty()) {
        var start = text.indexOf(query, ignoreCase = true)
        while (start >= 0) {
          val end = start + query.length
          addStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold, background = accent.copy(alpha = 0.12f)), start, end)
          start = text.indexOf(query, startIndex = end, ignoreCase = true)
        }
      }
    }
  }
}

@Composable
private fun Tag(text: String) {
  val colors = MiuixTheme.colorScheme
  Badge(containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
    Text(text, color = colors.onPrimaryContainer, style = MiuixTheme.textStyles.body2.copy(fontSize = 12.sp))
  }
}

@Composable
private fun RuleTag(rule: Rule, colorful: Boolean) {
  val context = LocalContext.current
  val color = MiuixTheme.colorScheme.onSurface
  val icon = remember(context, rule, colorful) { RuleChipIconCache.newDrawable(context, rule, colorful) }
  Badge(containerColor = MiuixTheme.colorScheme.secondaryVariant, contentColor = color) {
    Row(
      Modifier.padding(vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
      if (icon != null) {
        AndroidView(
          factory = { ImageView(it).apply { importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO } },
          update = { it.setImageDrawable(icon) },
          modifier = Modifier.size(15.dp)
        )
      }
      Text(rule.label, color = color, style = MiuixTheme.textStyles.body2.copy(fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun ResourcePreview(preview: AppResourcePreview, onClick: () -> Unit) {
  val description = stringResource(R.string.lib_detail_app_props_tip)
  IconButton(
    onClick = onClick,
    modifier = Modifier.size(LcSize.minTouch).testTag("detail_resource_preview").semantics { contentDescription = description }
  ) {
    when (preview) {
      is AppResourcePreview.ColorValue -> Badge(modifier = Modifier.size(24.dp), containerColor = Color(preview.color))

      is AppResourcePreview.DrawableValue -> AndroidView(
        factory = { ImageView(it) },
        update = { it.setImageDrawable(preview.drawable) },
        modifier = Modifier.size(24.dp)
      )

      AppResourcePreview.Original,
      is AppResourcePreview.Text -> Icon(
        painter = rememberSymbolPainter(MiuixIcons.Symbol.Document),
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = MiuixTheme.colorScheme.primary
      )
    }
  }
}
