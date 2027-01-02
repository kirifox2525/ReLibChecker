package com.absinthe.libchecker.domain.app.detail.ui.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.URLManager
import com.absinthe.libchecker.domain.app.detail.model.AppPropItem
import com.absinthe.libchecker.utils.extensions.openUrlInBrowser
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AppProperties(items: List<AppPropItem>, scroll: LazyListState, onPreview: (Int, AppPropItem) -> Unit) {
  val context = LocalContext.current
  LazyColumn(state = scroll, modifier = Modifier.fillMaxWidth().testTag("properties")) {
    item {
      Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        TextButton(
          text = stringResource(R.string.lib_detail_app_props_tip),
          modifier = Modifier.testTag("property_docs"),
          onClick = { context.openUrlInBrowser(URLManager.ANDROID_DEV_MANIFEST_APPLICATION) }
        )
      }
    }
    itemsIndexed(items) { index, item ->
      BasicComponent(
        modifier = Modifier.testTag("property_${item.key}"),
        title = item.key,
        summary = item.visibleValue.toString().takeIf { it.isNotEmpty() },
        endActions = {
          if (item.resource != null) ResourcePreview(item.preview) { onPreview(index, item) }
        }
      )
    }
  }
}

@Composable
internal fun InformationText(value: String) {
  SelectionContainer {
    Text(
      value,
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp).testTag("information_text"),
      style = MiuixTheme.textStyles.body2
    )
  }
}
