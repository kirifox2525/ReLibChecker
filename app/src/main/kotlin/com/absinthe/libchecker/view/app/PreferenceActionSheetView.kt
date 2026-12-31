package com.absinthe.libchecker.view.app

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.preference.ArrowPreference

class PreferenceActionSheetView(context: Context, @StringRes title: Int) : ComposeSheetBody(context, title) {
  private data class Action(val key: String, val icon: Int, val title: Int, val summary: Int, val click: () -> Unit)

  private val actions = mutableListOf<Action>()

  fun addAction(key: String, @DrawableRes iconRes: Int, @StringRes titleRes: Int, @StringRes summaryRes: Int, onClick: () -> Unit) {
    actions += Action(key, iconRes, titleRes, summaryRes, onClick)
  }

  @Composable
  override fun ColumnScope.Body() {
    GlassCard(Modifier.fillMaxWidth()) {
      actions.forEach { action ->
        ArrowPreference(
          modifier = Modifier.testTag(action.key),
          title = stringResource(action.title),
          summary = stringResource(action.summary),
          startAction = { Icon(painterResource(action.icon), null, Modifier.size(24.dp)) },
          onClick = action.click
        )
      }
    }
  }
}
