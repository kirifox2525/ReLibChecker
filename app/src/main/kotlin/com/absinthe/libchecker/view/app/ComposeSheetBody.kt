package com.absinthe.libchecker.view.app

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Render in the sheet composition so Miuix glass, scroll and theme locals reach the rows. */
abstract class ComposeSheetBody(context: Context, @StringRes title: Int, private val scrollBody: Boolean = true) : BottomSheetScaffoldView(context) {
  init {
    header.title.setText(title)
  }

  @Composable
  internal fun Content(modifier: Modifier) {
    Column(
      modifier = (if (scrollBody) modifier.verticalScroll(rememberScrollState()) else modifier).padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Body()
    }
  }

  @Composable
  protected abstract fun ColumnScope.Body()
}
