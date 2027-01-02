package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import com.absinthe.libchecker.R
import com.absinthe.libchecker.ui.home.HomeBackButton
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

class AppInformationSheetView(
  context: Context,
  private val onSelect: (Int) -> Unit,
  private val onBack: () -> Unit
) : ComposeSheetBody(context, R.string.app_information, scrollBody = false) {
  private var content by mutableStateOf<@Composable () -> Unit>({})
  internal var propertyScroll = LazyListState()
    private set

  fun reset() {
    propertyScroll = LazyListState()
    fontsAvailable = false
    showPage(R.string.lib_detail_app_props_title) { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
  }

  private var fontsAvailable by mutableStateOf(false)
  private var currentTitle by mutableIntStateOf(R.string.lib_detail_app_props_title)
  internal val currentSection get() = if (currentTitle == R.string.xml_detail) R.string.lib_detail_app_props_title else currentTitle

  internal fun setBundledFontsAvailable(available: Boolean) {
    fontsAvailable = available
  }

  internal fun showPage(@StringRes title: Int, body: @Composable () -> Unit) {
    currentTitle = title
    content = body
  }

  @Composable
  override fun ColumnScope.Body() {
    val title = stringResource(currentTitle)
    AppInformationSectionMenu(currentSection, fontsAvailable, onSelect)
    if (currentTitle == R.string.xml_detail) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        HomeBackButton(glass = true, onClick = onBack, testTag = "info_xml_back")
        Text(title, style = MiuixTheme.textStyles.title3)
      }
    }
    GlassCard(Modifier.fillMaxWidth().weight(1f, fill = false).semantics { paneTitle = title }) {
      key(currentTitle) { content() }
    }
  }
}
