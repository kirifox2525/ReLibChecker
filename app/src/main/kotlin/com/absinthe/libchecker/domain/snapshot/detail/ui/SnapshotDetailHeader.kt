package com.absinthe.libchecker.domain.snapshot.detail.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotTitleDisplayData
import com.absinthe.libchecker.domain.snapshot.list.ui.toStyledAnnotatedString
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.ui.components.DetailIdentityCard
import com.absinthe.libchecker.ui.components.copyOnHold
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SnapshotDetailHeader(data: SnapshotTitleDisplayData, icon: Any?, legacy: Boolean, open: () -> Unit) {
  val colors = MiuixTheme.colorScheme
  val name = data.appName.toString()
  DetailIdentityCard(
    identity = {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = open, modifier = Modifier.semantics { contentDescription = name }) {
          AppIcon(icon, size = 48.dp)
        }
        Column(Modifier.weight(1f)) {
          Text(name, Modifier.copyOnHold(name).semantics { heading() }, style = MiuixTheme.textStyles.title2)
          Text(
            data.packageName.toStyledAnnotatedString(),
            Modifier.copyOnHold(data.packageName.toString()),
            color = colors.onSurfaceSecondary,
            style = MiuixTheme.textStyles.body2
          )
        }
      }
    },
    attributes = {
      SnapshotMetric(R.string.signature_version, data.versionInfo, legacy)
      SnapshotMetric(R.string.snapshot_detail_sdk_label, data.apis, legacy)
      data.packageSize?.let { SnapshotMetric(R.string.snapshot_detail_size_label, it.text, legacy) }
    }
  )
}

@Composable
private fun SnapshotMetric(label: Int, value: CharSequence, legacy: Boolean) {
  if (value.isBlank()) return
  val title = stringResource(label)
  val description = stringResource(R.string.snapshot_detail_metric_description, title, value)
  Column(Modifier.copyOnHold(value.toString()).semantics(mergeDescendants = true) { contentDescription = description }) {
    if (!legacy) Text(title, color = MiuixTheme.colorScheme.onSurfaceSecondary, style = MiuixTheme.textStyles.body2)
    Text(value.toStyledAnnotatedString(), style = MiuixTheme.textStyles.body2)
  }
}
