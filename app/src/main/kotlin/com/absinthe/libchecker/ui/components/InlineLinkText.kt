package com.absinthe.libchecker.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.DpSize
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun InlineLinkText(
  text: String,
  tag: String,
  style: TextStyle,
  color: Color,
  linkText: String = text,
  onClick: () -> Unit
) {
  val primary = MiuixTheme.colorScheme.primary
  val annotated = buildAnnotatedString {
    append(text)
    val start = text.indexOf(linkText)
    if (start >= 0 && linkText.isNotBlank()) {
      addLink(
        LinkAnnotation.Clickable(
          tag = tag,
          styles = TextLinkStyles(style = SpanStyle(color = primary, textDecoration = TextDecoration.Underline))
        ) { onClick() },
        start,
        start + linkText.length
      )
    }
  }
  // Do not expand a wrapped link's touch target onto the adjacent line.
  val configuration = LocalViewConfiguration.current
  val inlineConfiguration = remember(configuration) {
    object : ViewConfiguration by configuration {
      override val minimumTouchTargetSize = DpSize.Zero
    }
  }
  CompositionLocalProvider(LocalViewConfiguration provides inlineConfiguration) {
    Text(text = annotated, style = style, color = color)
  }
}
