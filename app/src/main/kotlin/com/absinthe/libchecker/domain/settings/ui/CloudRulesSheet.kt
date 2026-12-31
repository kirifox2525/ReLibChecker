package com.absinthe.libchecker.domain.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.settings.model.CloudRulesDialogState
import com.absinthe.libchecker.ui.base.LocalThemedListBackdrop
import com.absinthe.libchecker.ui.base.LocalThemedListPopupTracker
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CloudRulesSheet(
  visible: Boolean,
  blurActive: Boolean,
  state: CloudRulesDialogState,
  onUpdate: () -> Unit,
  onRetry: () -> Unit,
  onDismiss: () -> Unit
) {
  val trackPopup = LocalThemedListPopupTracker.current
  DisposableEffect(visible, trackPopup) {
    if (visible) {
      trackPopup?.invoke(true)
    }
    onDispose {
      if (visible) {
        trackPopup?.invoke(false)
      }
    }
  }

  GlassBottomSheet(
    show = visible,
    title = stringResource(R.string.cloud_rules),
    backdrop = if (blurActive) LocalThemedListBackdrop.current else null,
    onDismissRequest = onDismiss
  ) {
    CloudRulesContent(state, onUpdate, onRetry, Modifier.navigationBarsPadding())
  }
}

@Composable
internal fun CloudRulesContent(
  state: CloudRulesDialogState,
  onUpdate: () -> Unit,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = MiuixTheme.colorScheme
  val isLoading = state is CloudRulesDialogState.Loading
  val localText = when (state) {
    is CloudRulesDialogState.Content -> state.localVersion.toString()
    is CloudRulesDialogState.Error -> state.localVersion?.toString() ?: "?"
    CloudRulesDialogState.Loading -> "0"
  }
  val remoteText = when (state) {
    is CloudRulesDialogState.Content -> state.remoteVersion.toString()
    is CloudRulesDialogState.Error -> "?"
    CloudRulesDialogState.Loading -> "0"
  }
  val buttonEnabled = when (state) {
    is CloudRulesDialogState.Content -> state.updateAvailable
    is CloudRulesDialogState.Error -> true
    CloudRulesDialogState.Loading -> false
  }
  val buttonLabel = when (state) {
    is CloudRulesDialogState.Content,
    CloudRulesDialogState.Loading -> stringResource(R.string.rules_btn_update)

    is CloudRulesDialogState.Error -> stringResource(R.string.toast_cloud_rules_update_error)
  }
  val buttonAction = when (state) {
    is CloudRulesDialogState.Content -> onUpdate
    is CloudRulesDialogState.Error -> onRetry
    CloudRulesDialogState.Loading -> ({})
  }

  Box(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 24.dp, bottom = 24.dp)
        .alpha(if (isLoading) 0f else 1f)
        .then(if (isLoading) Modifier.clearAndSetSemantics {} else Modifier),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        CloudRulesVersionColumn(
          value = localText,
          label = stringResource(R.string.rules_local_repo_version)
        )
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Icon(
          painter = rememberSymbolPainter(MiuixIcons.Symbol.Back),
          contentDescription = null,
          modifier = Modifier.padding(horizontal = 24.dp).size(32.dp).scale(if (rtl) 1f else -1f, 1f),
          tint = colors.onSurface
        )
        CloudRulesVersionColumn(
          value = remoteText,
          label = stringResource(R.string.rules_remote_repo_version)
        )
      }

      Spacer(Modifier.height(36.dp))

      GlassDialogButton(
        onClick = buttonAction,
        enabled = buttonEnabled,
        role = GlassDialogButtonRole.Primary,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = buttonLabel,
          style = MiuixTheme.textStyles.button
        )
      }
    }

    if (isLoading) {
      CircularProgressIndicator(modifier = Modifier.testTag("cloud_rules_loading"))
    }
  }
}

@Composable
private fun CloudRulesVersionColumn(
  value: String,
  label: String
) {
  val colors = MiuixTheme.colorScheme
  Column(
    modifier = Modifier
      .width(120.dp)
      .semantics(mergeDescendants = true) {
        text = AnnotatedString("$label $value")
      },
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    Text(
      text = value,
      fontSize = 32.sp,
      fontWeight = FontWeight.Medium,
      color = colors.onSurface,
      textAlign = TextAlign.Center
    )
    Text(
      text = label,
      style = MiuixTheme.textStyles.body2,
      color = colors.onSurfaceVariantSummary,
      textAlign = TextAlign.Center
    )
  }
}
