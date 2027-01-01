package com.absinthe.libchecker.domain.app.detail.ui.view

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.model.AppDetailToolbarAction
import com.absinthe.libchecker.domain.app.detail.model.AppDetailToolbarItem
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ConvertFile
import top.yukonga.miuix.kmp.icon.symbol.DigitalStatistics
import top.yukonga.miuix.kmp.icon.symbol.Menu
import top.yukonga.miuix.kmp.icon.symbol.Processor
import top.yukonga.miuix.kmp.icon.symbol.Rocket
import top.yukonga.miuix.kmp.icon.symbol.Sort2
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

class DetailActionsView(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {
  internal var actions by mutableStateOf(emptyList<AppDetailToolbarItem>())
  internal var count by mutableIntStateOf(0)

  internal fun install(appearance: AppearanceSettingsRepository, onAction: (AppDetailToolbarAction) -> Unit) {
    addView(
      ComposeView(context).apply {
        setLibCheckerContent(appearance) {
          if (actions.isEmpty()) return@setLibCheckerContent
          val colors = MiuixTheme.colorScheme
          Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Card(
              modifier = Modifier.widthIn(max = DetailMaxWidth).fillMaxWidth()
                .padding(horizontal = LcSize.pageInset, vertical = 4.dp),
              cornerRadius = LcSize.cardRadius
            ) {
              Row(
                Modifier.fillMaxWidth().padding(start = LcSize.pageInset, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Text(
                  "${stringResource(R.string.items_count)} $count",
                  modifier = Modifier.weight(1f).testTag("detail_item_count"),
                  color = colors.onSurfaceSecondary,
                  style = MiuixTheme.textStyles.body2
                )
                Box(Modifier.weight(2f), contentAlignment = Alignment.CenterEnd) {
                  Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    actions.forEach { item ->
                      ActionButton(item) { onAction(item.action) }
                    }
                  }
                }
              }
            }
          }
        }
      }
    )
  }
}

@Composable
private fun ActionButton(item: AppDetailToolbarItem, onClick: () -> Unit) {
  val symbol = when (item.action) {
    AppDetailToolbarAction.SORT -> MiuixIcons.Symbol.Sort2
    AppDetailToolbarAction.ADVANCED_MENU -> MiuixIcons.Symbol.Menu
    AppDetailToolbarAction.ONLINE_RULE_ANALYSIS -> MiuixIcons.Symbol.DigitalStatistics
    AppDetailToolbarAction.QUICK_LAUNCH -> MiuixIcons.Symbol.Rocket
    AppDetailToolbarAction.PROCESS -> MiuixIcons.Symbol.Processor
    AppDetailToolbarAction.COMPARE -> MiuixIcons.Symbol.ConvertFile
    AppDetailToolbarAction.HARMONY_TOGGLE -> null
  }
  IconButton(
    onClick = onClick,
    modifier = Modifier.size(LcSize.minTouch).testTag("detail_action_${item.action.name}")
  ) {
    Icon(
      painter = if (symbol == null) painterResource(item.iconRes) else rememberSymbolPainter(symbol),
      contentDescription = item.label.toString(),
      modifier = Modifier.size(24.dp),
      tint = if (symbol == null) Color.Unspecified else MiuixTheme.colorScheme.onSurface
    )
  }
}
