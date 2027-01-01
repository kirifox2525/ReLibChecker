package com.absinthe.libchecker.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.utils.extensions.copyToClipboard
import top.yukonga.miuix.kmp.basic.Card

@Composable
internal fun DetailIdentityCard(
  identity: @Composable () -> Unit,
  attributes: @Composable () -> Unit
) {
  Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
    Card(modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth(), cornerRadius = LcSize.cardRadius) {
      BoxWithConstraints(Modifier.fillMaxWidth().padding(LcSize.pageInset)) {
        if (maxWidth >= 568.dp) {
          Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { identity() }
            Column(
              Modifier.weight(1f).testTag("detail_header_wide_attributes"),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) { attributes() }
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            identity()
            attributes()
          }
        }
      }
    }
  }
}

@Composable
internal fun Modifier.copyOnHold(text: String): Modifier {
  val context = LocalContext.current
  val copy = stringResource(android.R.string.copy)
  return pointerInput(text) {
    detectTapGestures(onLongPress = { context.copyToClipboard(text) })
  }.semantics {
    onLongClick(copy) {
      context.copyToClipboard(text)
      true
    }
  }
}
