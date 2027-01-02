package com.absinthe.libchecker.ui.components

import android.graphics.Typeface
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

internal fun CharSequence.toStyledAnnotatedString(
  highlightText: String = "",
  highlightColor: Color = Color.Unspecified
): AnnotatedString {
  val raw = toString()
  val spanned = this as? Spanned
  return buildAnnotatedString {
    append(raw)
    if (spanned != null) {
      for (span in spanned.getSpans(0, spanned.length, Any::class.java)) {
        val start = spanned.getSpanStart(span).coerceIn(0, raw.length)
        val end = spanned.getSpanEnd(span).coerceIn(start, raw.length)
        if (start >= end) continue
        when (span) {
          is ForegroundColorSpan -> addStyle(SpanStyle(color = Color(span.foregroundColor)), start, end)

          is StyleSpan -> {
            val weight = if (span.style == Typeface.BOLD || span.style == Typeface.BOLD_ITALIC) FontWeight.Bold else null
            val style = if (span.style == Typeface.ITALIC || span.style == Typeface.BOLD_ITALIC) FontStyle.Italic else null
            addStyle(SpanStyle(fontWeight = weight, fontStyle = style), start, end)
          }

          is StrikethroughSpan -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start, end)
        }
      }
    }
    if (highlightText.isNotEmpty() && highlightColor != Color.Unspecified) {
      var index = raw.indexOf(highlightText, ignoreCase = true)
      while (index >= 0) {
        addStyle(
          SpanStyle(color = highlightColor, fontWeight = FontWeight.SemiBold),
          index,
          index + highlightText.length
        )
        index = raw.indexOf(highlightText, index + highlightText.length, ignoreCase = true)
      }
    }
  }
}
