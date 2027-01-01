package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class AppBundleSizeChart(context: Context) : AbstractComposeView(context) {
  private var total by mutableStateOf("")

  fun bind(value: String) {
    total = value
  }

  @Composable
  override fun Content() {
    GlassCard(Modifier.fillMaxWidth()) {
      Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(total, style = MiuixTheme.textStyles.title2)
        Text(stringResource(R.string.app_bundle_total_size), style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
      }
    }
  }
}
