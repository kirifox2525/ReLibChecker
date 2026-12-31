package com.absinthe.libchecker.domain.snapshot.list.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.snapshot.list.model.SnapshotDashboardDisplayData
import com.absinthe.libchecker.ui.theme.LcSize
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ExpandList
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SnapshotDashboardCard(
  data: SnapshotDashboardDisplayData,
  onOpenActions: () -> Unit,
  onChangeTimestamp: () -> Unit
) {
  val colors = MiuixTheme.colorScheme
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = snapshotCardInset)
      .padding(top = 6.dp, bottom = LcSize.groupGap)
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .semantics {
          contentDescription = data.contentDescription
          role = Role.Button
        },
      cornerRadius = LcSize.cardRadius,
      colors = CardDefaults.defaultColors(color = colors.surfaceContainer),
      showIndication = true,
      onClick = onOpenActions
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.snapshot_current_timestamp),
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary
          )
          Spacer(Modifier.height(2.dp))
          Card(
            modifier = Modifier.semantics(mergeDescendants = true) {
              contentDescription = data.timestampContentDescription
              role = Role.Button
            },
            cornerRadius = 8.dp,
            colors = CardDefaults.defaultColors(color = Color.Transparent),
            showIndication = true,
            onClick = onChangeTimestamp
          ) {
            Row(
              modifier = Modifier.padding(vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Text(
                text = data.timestampText.toString(),
                style = MiuixTheme.textStyles.main.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.ExpandList),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = colors.onSurfaceVariantSummary
              )
            }
          }

          Spacer(Modifier.height(8.dp))

          Text(
            text = stringResource(R.string.snapshot_apps_count),
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary
          )
          if (data.appsCountText.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(
              text = data.appsCountText.toString(),
              style = MiuixTheme.textStyles.main.copy(fontWeight = FontWeight.Medium),
              color = colors.onSurface
            )
          }

          if (data.systemProps.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              data.systemProps.forEach { prop ->
                Row(
                  modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = prop.description
                  },
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = prop.label,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary
                  )
                  Text(
                    text = prop.displayValue,
                    style = MiuixTheme.textStyles.footnote1.copy(fontWeight = FontWeight.Medium),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }
        }

        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          SnapshotLegendItem(
            label = stringResource(R.string.snapshot_indicator_added),
            iconRes = R.drawable.ic_add,
            color = colorResource(R.color.material_green_300)
          )
          SnapshotLegendItem(
            label = stringResource(R.string.snapshot_indicator_removed),
            iconRes = R.drawable.ic_remove,
            color = colorResource(R.color.material_red_300)
          )
          SnapshotLegendItem(
            label = stringResource(R.string.snapshot_indicator_changed),
            iconRes = R.drawable.ic_changed,
            color = colorResource(R.color.material_yellow_300)
          )
          SnapshotLegendItem(
            label = stringResource(R.string.snapshot_indicator_moved),
            iconRes = R.drawable.ic_move,
            color = colorResource(R.color.material_blue_300)
          )
        }
      }
    }
  }
}

@Composable
private fun SnapshotLegendItem(
  label: String,
  @DrawableRes iconRes: Int,
  color: Color
) {
  val colors = MiuixTheme.colorScheme
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp)
  ) {
    Text(
      text = label,
      style = MiuixTheme.textStyles.footnote1,
      color = colors.onSurfaceVariantSummary
    )
    Icon(
      painter = painterResource(iconRes),
      contentDescription = null,
      modifier = Modifier.size(12.dp),
      tint = colors.onSurfaceVariantSummary
    )
    Box(
      modifier = Modifier
        .width(16.dp)
        .height(5.dp)
        .clip(CircleShape)
        .background(color)
    )
  }
}
