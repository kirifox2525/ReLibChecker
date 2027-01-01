package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.recyclerview.widget.RecyclerView
import com.absinthe.libchecker.domain.app.detail.model.AppBundleItem
import com.absinthe.libchecker.ui.components.AnalysisCard
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

class AppBundleItemView(context: Context, private val onFileClick: (AppBundleItem) -> Unit) : AbstractComposeView(context) {
  private var bound by mutableStateOf<AppBundleItem?>(null)

  init {
    layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
  }

  internal fun bind(item: AppBundleItem) {
    bound = item
    contentDescription = item.contentDescription
    setOnClickListener(if (item.sourceFile != null) OnClickListener { onFileClick(item) } else null)
    isClickable = item.sourceFile != null
  }

  @Composable
  override fun Content() {
    val item = bound ?: return
    val click = if (item.sourceFile != null) Modifier.clickable(role = Role.Button) { if (bound == item) performClick() } else Modifier
    AnalysisCard(Modifier.testTag("bundle_file_${item.nameText}").then(click)) {
      Text(item.nameText, style = MiuixTheme.textStyles.body1)
      Text(item.kindText, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
      LinearProgressIndicator(progress = { item.fraction.toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
      Text("${item.sizeText}  ·  ${item.percentText}", style = MiuixTheme.textStyles.body2)
    }
  }
}
