package com.absinthe.libchecker.domain.snapshot.list.ui

import android.text.Html
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.snapshot.list.model.SnapshotDashboardAction
import com.absinthe.libchecker.ui.base.LocalThemedListBackdrop
import com.absinthe.libchecker.ui.base.LocalThemedListPopupTracker
import com.absinthe.libchecker.ui.theme.LcSize
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val SNAPSHOT_SCHEME_PREFIX = Regex("""^.{1,12}?[：:]\s*""")

@Composable
internal fun SnapshotToolsGlassSheet(
  visible: Boolean,
  onSelect: (SnapshotDashboardAction) -> Unit,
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
    title = stringResource(R.string.title_album),
    backdrop = LocalThemedListBackdrop.current,
    onDismissRequest = onDismiss
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(top = 8.dp, bottom = 16.dp)
    ) {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = LcSize.cardRadius
      ) {
        ArrowPreference(
          title = stringResource(R.string.album_item_comparison_title),
          summary = stringResource(R.string.album_item_comparison_subtitle),
          onClick = {
            onDismiss()
            onSelect(SnapshotDashboardAction.Comparison)
          }
        )
        ArrowPreference(
          title = stringResource(R.string.album_item_management_title),
          summary = stringResource(R.string.album_item_management_subtitle),
          onClick = {
            onDismiss()
            onSelect(SnapshotDashboardAction.Management)
          }
        )
        ArrowPreference(
          title = stringResource(R.string.album_backup),
          summary = stringResource(R.string.album_item_backup_restore_subtitle),
          onClick = {
            onDismiss()
            onSelect(SnapshotDashboardAction.BackupRestore)
          }
        )
        ArrowPreference(
          title = stringResource(R.string.album_item_track_title),
          summary = stringResource(R.string.album_item_track_subtitle),
          onClick = {
            onDismiss()
            onSelect(SnapshotDashboardAction.Track)
          }
        )
      }
    }
  }
}

@Composable
internal fun KeepPreviousSnapshotGlassDialog(
  bridgeUri: String?,
  onDecision: (dropPrevious: Boolean) -> Unit,
  onCopyScheme: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val visible = bridgeUri != null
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

  GlassDialog(
    show = visible,
    title = stringResource(R.string.dialog_title_keep_previous_snapshot),
    backdrop = LocalThemedListBackdrop.current,
    onDismissRequest = onDismiss
  ) {
    val colors = MiuixTheme.colorScheme
    val linkText = stringResource(R.string.url)
    val rawTip = Html.fromHtml(
      stringResource(R.string.snapshot_scheme_tip, linkText)
        .replace("<br>", " ")
        .replaceFirst(SNAPSHOT_SCHEME_PREFIX, ""),
      Html.FROM_HTML_MODE_COMPACT
    ).toString()
    val styledTip = buildAnnotatedString {
      append(rawTip)
      val start = rawTip.indexOf(linkText)
      if (start >= 0) {
        addLink(
          LinkAnnotation.Clickable(
            tag = "copy_snapshot_scheme",
            styles = TextLinkStyles(
              style = SpanStyle(color = colors.primary, textDecoration = TextDecoration.Underline)
            )
          ) { bridgeUri?.let(onCopyScheme) },
          start,
          start + linkText.length
        )
      }
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(
        text = stringResource(R.string.dialog_message_keep_previous_snapshot),
        style = MiuixTheme.textStyles.body1,
        color = colors.onSurface
      )
      // A wrapped link's expanded touch target must not cover the adjacent line.
      val configuration = LocalViewConfiguration.current
      val inlineConfiguration = remember(configuration) {
        object : ViewConfiguration by configuration {
          override val minimumTouchTargetSize = DpSize.Zero
        }
      }
      CompositionLocalProvider(LocalViewConfiguration provides inlineConfiguration) {
        Text(
          text = styledTip,
          style = MiuixTheme.textStyles.footnote1,
          color = colors.onSurfaceVariantSummary
        )
      }

      Spacer(Modifier.height(4.dp))

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        GlassDialogButton(
          onClick = { onDecision(true) },
          role = GlassDialogButtonRole.Destructive,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = stringResource(R.string.btn_drop),
            style = MiuixTheme.textStyles.button
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          GlassDialogButton(
            onClick = onDismiss,
            role = GlassDialogButtonRole.Normal,
            modifier = Modifier.weight(1f)
          ) {
            Text(
              text = stringResource(android.R.string.cancel),
              style = MiuixTheme.textStyles.button
            )
          }
          GlassDialogButton(
            onClick = { onDecision(false) },
            role = GlassDialogButtonRole.Primary,
            modifier = Modifier.weight(1f)
          ) {
            Text(
              text = stringResource(R.string.btn_keep),
              style = MiuixTheme.textStyles.button
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun SnapshotLoadingView(
  progress: Int,
  modifier: Modifier = Modifier
) {
  val colors = MiuixTheme.colorScheme
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 260.dp)
        .padding(LcSize.pageInset),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      CircularProgressIndicator()
      if (progress > 1) {
        LinearProgressIndicator(
          progress = (progress / 100f).coerceIn(0f, 1f),
          modifier = Modifier.fillMaxWidth()
        )
        Text(
          text = "$progress%",
          style = MiuixTheme.textStyles.footnote1,
          color = colors.onSurfaceVariantSummary
        )
      }
    }
  }
}
