package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

class XmlBottomSheetView(context: Context) : ComposeSheetBody(context, R.string.xml_detail) {
  private var xml by mutableStateOf("")

  fun setText(text: CharSequence?) {
    xml = text?.toString().orEmpty()
  }

  @Composable
  override fun ColumnScope.Body() {
    GlassCard(Modifier.fillMaxWidth()) {
      SelectionContainer {
        Text(
          text = xml,
          modifier = Modifier.padding(16.dp),
          style = MiuixTheme.textStyles.body2.copy(fontFamily = FontFamily.Monospace)
        )
      }
    }
  }
}
