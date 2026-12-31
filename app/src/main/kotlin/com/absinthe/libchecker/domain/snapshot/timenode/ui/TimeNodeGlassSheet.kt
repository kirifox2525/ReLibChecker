package com.absinthe.libchecker.domain.snapshot.timenode.ui

import androidx.appcompat.widget.AppCompatImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.load
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.snapshot.model.SnapshotPackageIconSource
import com.absinthe.libchecker.domain.snapshot.sync.SnapshotDropTarget
import com.absinthe.libchecker.domain.snapshot.timenode.model.DayContribution
import com.absinthe.libchecker.domain.snapshot.timenode.model.SnapshotContributionData
import com.absinthe.libchecker.domain.snapshot.timenode.model.SnapshotTimeNodeItem
import com.absinthe.libchecker.domain.snapshot.timenode.model.SnapshotUpdatedAppItem
import com.absinthe.libchecker.domain.snapshot.timenode.model.TimeNodeBottomSheetState
import com.absinthe.libchecker.domain.snapshot.timenode.model.TimeNodeHeaderState
import com.absinthe.libchecker.domain.snapshot.timenode.usecase.ComputeSnapshotContributionsUseCase
import com.absinthe.libchecker.ui.base.LocalThemedListBackdrop
import com.absinthe.libchecker.ui.base.LocalThemedListPopupTracker
import com.absinthe.libchecker.ui.theme.LcSize
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val DAY_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

@Composable
internal fun TimeNodeGlassSheet(
  visible: Boolean,
  blurActive: Boolean,
  managementMode: Boolean,
  state: TimeNodeBottomSheetState,
  showAutoRemoveDialog: Boolean,
  pendingDeleteTarget: SnapshotDropTarget?,
  pendingDeleteTimestampText: String,
  selectedDayUpdates: DayContribution?,
  selectedDayIconSources: Map<String, SnapshotPackageIconSource>,
  onSelectItem: (SnapshotTimeNodeItem) -> Unit,
  onSelectDay: (DayContribution) -> Unit,
  onSetAutoRemoveEnabled: (Boolean) -> Unit,
  onConfirmAutoRemoveThreshold: (Int) -> Unit,
  onDismissAutoRemoveDialog: () -> Unit,
  onConfirmDelete: (SnapshotDropTarget) -> Unit,
  onDismissDeleteDialog: () -> Unit,
  onOpenUpdatedApp: (SnapshotUpdatedAppItem) -> Unit,
  onDismissDayUpdates: () -> Unit,
  onDismiss: () -> Unit
) {
  val anyVisible = visible || showAutoRemoveDialog || pendingDeleteTarget != null || selectedDayUpdates != null
  val trackPopup = LocalThemedListPopupTracker.current
  DisposableEffect(anyVisible, trackPopup) {
    if (anyVisible) {
      trackPopup?.invoke(true)
    }
    onDispose {
      if (anyVisible) {
        trackPopup?.invoke(false)
      }
    }
  }

  val backdrop = LocalThemedListBackdrop.current
  val colors = MiuixTheme.colorScheme

  GlassBottomSheet(
    show = visible,
    title = state.title.ifEmpty {
      stringResource(if (managementMode) R.string.dialog_title_select_to_delete else R.string.dialog_title_change_timestamp)
    },
    backdrop = backdrop,
    progressiveBlur = blurActive,
    insideMargin = DpSize(0.dp, 0.dp),
    onDismissRequest = onDismiss
  ) { innerPadding ->
    val sheetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(modifier = Modifier.fillMaxWidth()) {
      LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
          start = LcSize.pageInset,
          end = LcSize.pageInset,
          top = innerPadding.calculateTopPadding() + 8.dp,
          bottom = innerPadding.calculateBottomPadding() + sheetBottom + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        state.contributionData?.let { data ->
          item(key = "contribution_wall") {
            SnapshotContributionWallSection(
              data = data,
              selectedDate = state.selectedDate,
              onSelectDay = onSelectDay
            )
          }
        }

        val header = state.header
        if (header is TimeNodeHeaderState.AutoRemove) {
          item(key = "auto_remove_header") {
            val enabled = header.threshold > 0
            val title = if (enabled) {
              stringResource(
                R.string.album_item_management_snapshot_auto_remove_specific_title,
                header.threshold
              )
            } else {
              stringResource(R.string.album_item_management_snapshot_auto_remove_default_title)
            }
            Card(
              modifier = Modifier.fillMaxWidth(),
              cornerRadius = LcSize.cardRadius,
              colors = CardDefaults.defaultColors(color = colors.surfaceContainer)
            ) {
              SwitchPreference(
                title = title,
                checked = enabled,
                onCheckedChange = onSetAutoRemoveEnabled
              )
            }
          }
        }

        items(
          items = state.listData.items,
          key = { it.timestamp }
        ) { item ->
          TimeNodeItemCard(
            item = item,
            managementMode = managementMode,
            iconSources = state.listData.packageIconSources,
            onClick = { onSelectItem(item) }
          )
        }
      }

      if (state.updating) {
        Box(
          modifier = Modifier
            .matchParentSize()
            .background(colors.surface.copy(alpha = 0.55f)),
          contentAlignment = Alignment.Center
        ) {
          CircularProgressIndicator()
        }
      }
    }
  }

  val autoRemoveThreshold = (state.header as? TimeNodeHeaderState.AutoRemove)?.threshold ?: 5
  AutoRemoveThresholdGlassDialog(
    visible = showAutoRemoveDialog,
    initialThreshold = autoRemoveThreshold,
    onConfirm = onConfirmAutoRemoveThreshold,
    onDismiss = onDismissAutoRemoveDialog
  )

  DeleteTimeNodeGlassDialog(
    target = pendingDeleteTarget,
    timestampText = pendingDeleteTimestampText,
    onConfirm = onConfirmDelete,
    onDismiss = onDismissDeleteDialog
  )

  ContributionDayUpdatesGlassDialog(
    day = selectedDayUpdates,
    iconSources = selectedDayIconSources,
    onOpenApp = onOpenUpdatedApp,
    onDismiss = onDismissDayUpdates
  )
}

@Composable
private fun SnapshotContributionWallSection(
  data: SnapshotContributionData,
  selectedDate: LocalDate?,
  onSelectDay: (DayContribution) -> Unit
) {
  val colors = MiuixTheme.colorScheme
  val weeks = remember(data.startDate, data.endDate) {
    val startOfFirstWeek = data.startDate.minusDays((data.startDate.dayOfWeek.value - 1).toLong())
    val totalSlots = ChronoUnit.DAYS.between(startOfFirstWeek, data.endDate).toInt() + 1
    val weekCount = (totalSlots + 6) / 7
    List(weekCount) { weekIndex ->
      List(7) { dayOfWeek ->
        val date = startOfFirstWeek.plusDays((weekIndex * 7 + dayOfWeek).toLong())
        date.takeIf { !it.isBefore(data.startDate) && !it.isAfter(data.endDate) }
      }
    }
  }
  val maxUpdates = remember(data.days) {
    data.days.values.maxOfOrNull { it.updateCount }?.coerceAtLeast(1) ?: 1
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = stringResource(
          R.string.snapshot_contribution_recent_days,
          ComputeSnapshotContributionsUseCase.RECENT_DAYS_COUNT
        ),
        style = MiuixTheme.textStyles.footnote1.copy(fontWeight = FontWeight.Medium),
        color = colors.onSurfaceVariantSummary
      )
      Text(
        text = pluralStringResource(
          R.plurals.snapshot_contribution_updates_count,
          data.totalUpdates,
          data.totalUpdates
        ),
        style = MiuixTheme.textStyles.footnote1,
        color = colors.onSurfaceVariantSummary
      )
    }

    Card(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 18.dp,
      colors = CardDefaults.defaultColors(color = colors.surfaceContainer)
    ) {
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .padding(10.dp)
      ) {
        val gap = 3.dp
        val cols = weeks.size.coerceAtLeast(1)
        val cellSize = ((maxWidth - gap * (cols - 1)) / cols).coerceAtLeast(4.dp)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)
        ) {
          weeks.forEach { week ->
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
              week.forEach { date ->
                val day = date?.let { data.days[it] }
                val isSelected = date != null && date == selectedDate
                val baseColor = when {
                  date == null -> colors.onSurface.copy(alpha = 0.05f)

                  day != null && (day.updateCount > 0 || day.isSnapshotDay) -> {
                    val paletteColor = day.snapshotColor?.let(::Color) ?: colors.primary
                    val fraction = if (day.isSnapshotDay) {
                      1f
                    } else {
                      (0.32f + 0.68f * (day.updateCount.toFloat() / maxUpdates)).coerceIn(0.32f, 1f)
                    }
                    paletteColor.copy(alpha = fraction)
                  }

                  else -> colors.onSurface.copy(alpha = 0.09f)
                }
                val cellShape = RoundedCornerShape(4.dp)
                Box(
                  modifier = Modifier
                    .size(cellSize)
                    .clip(cellShape)
                    .background(baseColor)
                    .then(
                      if (isSelected) {
                        Modifier.border(1.5.dp, colors.primary, cellShape)
                      } else {
                        Modifier
                      }
                    )
                    .then(
                      if (date != null) {
                        val targetDay = day ?: DayContribution(date = date)
                        Modifier.clickable { onSelectDay(targetDay) }
                      } else {
                        Modifier
                      }
                    ),
                  contentAlignment = Alignment.Center
                ) {
                  if (day?.isSnapshotDay == true) {
                    Box(
                      modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    val selectedDay = selectedDate?.let { data.days[it] ?: DayContribution(date = it) }
    val detailText = if (selectedDay == null) {
      stringResource(R.string.snapshot_contribution_hint)
    } else {
      val dateStr = DAY_FORMATTER.format(selectedDay.date)
      val updateStr = pluralStringResource(
        R.plurals.snapshot_contribution_updates_count,
        selectedDay.updateCount,
        selectedDay.updateCount
      )
      if (selectedDay.isSnapshotDay) {
        stringResource(R.string.snapshot_contribution_tile_detail_with_snapshot, dateStr, updateStr)
      } else {
        stringResource(R.string.snapshot_contribution_tile_detail, dateStr, updateStr)
      }
    }
    Text(
      text = detailText,
      style = MiuixTheme.textStyles.footnote1,
      color = colors.onSurfaceVariantSummary,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth()
    )
  }
}

@Composable
private fun TimeNodeItemCard(
  item: SnapshotTimeNodeItem,
  managementMode: Boolean,
  iconSources: Map<String, SnapshotPackageIconSource>,
  onClick: () -> Unit
) {
  val colors = MiuixTheme.colorScheme
  val shape = RoundedCornerShape(18.dp)
  val cardColor = if (item.isSelected) {
    colors.primary.copy(alpha = 0.08f)
  } else {
    colors.surfaceContainer
  }
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .then(
        if (item.isSelected) {
          Modifier.border(1.5.dp, colors.primary, shape)
        } else {
          Modifier
        }
      )
      .semantics {
        contentDescription = item.description
        role = Role.Button
      },
    cornerRadius = 18.dp,
    colors = CardDefaults.defaultColors(color = cardColor),
    onClick = onClick
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(item.tagColor?.let(::Color) ?: colors.primary)
          )
          Text(
            text = item.timestampText,
            style = MiuixTheme.textStyles.main.copy(
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold
            ),
            color = if (item.isSelected) colors.primary else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Text(
          text = pluralStringResource(
            R.plurals.snapshot_time_node_apps_count,
            item.appCount,
            item.appCount
          ),
          style = MiuixTheme.textStyles.footnote1.copy(fontWeight = FontWeight.Medium),
          color = if (item.isSelected) colors.primary else colors.onSurfaceVariantSummary
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          val icons = item.topAppPackageNames.take(6)
          icons.forEach { pkg ->
            val source = iconSources[pkg]
            AndroidView(
              factory = { ctx ->
                AppCompatImageView(ctx).apply {
                  importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }
              },
              update = { imageView ->
                when (source) {
                  is SnapshotPackageIconSource.InstalledPackage -> imageView.load(source.packageInfo)

                  SnapshotPackageIconSource.Fallback,
                  null -> imageView.load(R.drawable.ic_icon_blueprint)
                }
              },
              modifier = Modifier.size(20.dp)
            )
          }
          if (item.appCount > icons.size) {
            Text(
              text = "...",
              style = MiuixTheme.textStyles.footnote1,
              color = colors.onSurfaceVariantSummary
            )
          }
        }

        if (managementMode) {
          Icon(
            painter = rememberSymbolPainter(MiuixIcons.Symbol.Delete),
            contentDescription = stringResource(R.string.dialog_action_delete),
            modifier = Modifier.size(18.dp),
            tint = colors.error
          )
        } else if (item.isSelected) {
          Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colors.primary
          )
        }
      }
    }
  }
}

@Composable
private fun AutoRemoveThresholdGlassDialog(
  visible: Boolean,
  initialThreshold: Int,
  onConfirm: (Int) -> Unit,
  onDismiss: () -> Unit
) {
  var sliderValue by remember(visible, initialThreshold) {
    mutableFloatStateOf((initialThreshold.takeIf { it in 2..10 } ?: 5).toFloat())
  }
  val count = sliderValue.roundToInt().coerceIn(2, 10)
  val keyPoints = remember { (2..10).map(Int::toFloat) }

  GlassDialog(
    show = visible,
    title = stringResource(R.string.album_item_management_snapshot_auto_remove_default_title),
    backdrop = LocalThemedListBackdrop.current,
    onDismissRequest = onDismiss
  ) {
    val colors = MiuixTheme.colorScheme
    val countText = count.toString()
    val rawLabel = stringResource(
      R.string.album_item_management_snapshot_auto_remove_specific_title,
      count
    )
    val styledLabel = buildAnnotatedString {
      append(rawLabel)
      val index = rawLabel.indexOf(countText)
      if (index >= 0) {
        addStyle(
          SpanStyle(fontWeight = FontWeight.Bold, color = colors.onSurface),
          index,
          index + countText.length
        )
      }
    }
    Column(
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = stringResource(
          R.string.album_item_management_snapshot_auto_remove_desc,
          stringResource(android.R.string.ok)
        ),
        style = MiuixTheme.textStyles.body1,
        color = colors.onSurfaceSecondary,
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth()
      )
      Spacer(Modifier.height(14.dp))
      Text(
        text = styledLabel,
        style = MiuixTheme.textStyles.body2,
        color = colors.onSurfaceVariantSummary,
        textAlign = TextAlign.Start,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp)
      )
      Spacer(Modifier.height(10.dp))
      Slider(
        value = sliderValue,
        onValueChange = { sliderValue = it },
        valueRange = 2f..10f,
        steps = 7,
        showKeyPoints = true,
        keyPoints = keyPoints,
        hapticEffect = SliderDefaults.SliderHapticEffect.Step,
        modifier = Modifier.fillMaxWidth()
      )
      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "2",
          style = MiuixTheme.textStyles.footnote1,
          color = colors.onSurfaceVariantSummary
        )
        Text(
          text = "10",
          style = MiuixTheme.textStyles.footnote1,
          color = colors.onSurfaceVariantSummary
        )
      }
      Spacer(Modifier.height(20.dp))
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
          onClick = {
            onDismiss()
            onConfirm(count)
          },
          role = GlassDialogButtonRole.Primary,
          modifier = Modifier.weight(1f)
        ) {
          Text(
            text = stringResource(android.R.string.ok),
            style = MiuixTheme.textStyles.button
          )
        }
      }
    }
  }
}

@Composable
private fun DeleteTimeNodeGlassDialog(
  target: SnapshotDropTarget?,
  timestampText: String,
  onConfirm: (SnapshotDropTarget) -> Unit,
  onDismiss: () -> Unit
) {
  GlassDialog(
    show = target != null,
    title = stringResource(R.string.dialog_title_confirm_to_delete),
    summary = stringResource(R.string.dialog_message_confirm_to_delete, timestampText),
    backdrop = LocalThemedListBackdrop.current,
    onDismissRequest = onDismiss
  ) {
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
        onClick = {
          val current = target
          onDismiss()
          if (current != null) onConfirm(current)
        },
        role = GlassDialogButtonRole.Destructive,
        modifier = Modifier.weight(1f)
      ) {
        Text(
          text = stringResource(R.string.dialog_action_delete),
          style = MiuixTheme.textStyles.button
        )
      }
    }
  }
}

@Composable
private fun ContributionDayUpdatesGlassDialog(
  day: DayContribution?,
  iconSources: Map<String, SnapshotPackageIconSource>,
  onOpenApp: (SnapshotUpdatedAppItem) -> Unit,
  onDismiss: () -> Unit
) {
  val title = day?.let { DAY_FORMATTER.format(it.date) }.orEmpty()
  GlassDialog(
    show = day != null,
    title = title,
    backdrop = LocalThemedListBackdrop.current,
    onDismissRequest = onDismiss
  ) {
    val colors = MiuixTheme.colorScheme
    val apps = day?.updatedApps.orEmpty()
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (apps.isEmpty()) {
        Text(
          text = stringResource(R.string.snapshot_contribution_no_updates),
          style = MiuixTheme.textStyles.body2,
          color = colors.onSurfaceVariantSummary,
          textAlign = TextAlign.Center,
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
        )
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 280.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          items(apps, key = { "${it.packageName}_${it.currentSnapshotTimestamp}" }) { app ->
            val source = iconSources[app.packageName]
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                  onDismiss()
                  onOpenApp(app)
                }
                .padding(horizontal = 8.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              AndroidView(
                factory = { ctx ->
                  AppCompatImageView(ctx).apply {
                    importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
                  }
                },
                update = { imageView ->
                  when (source) {
                    is SnapshotPackageIconSource.InstalledPackage -> imageView.load(source.packageInfo)

                    SnapshotPackageIconSource.Fallback,
                    null -> imageView.load(R.drawable.ic_icon_blueprint)
                  }
                },
                modifier = Modifier.size(32.dp)
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = app.label,
                  style = MiuixTheme.textStyles.main.copy(fontWeight = FontWeight.Medium),
                  color = colors.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = app.packageName,
                  style = MiuixTheme.textStyles.footnote1,
                  color = colors.onSurfaceVariantSummary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
      }

      GlassDialogButton(
        onClick = onDismiss,
        role = GlassDialogButtonRole.Normal,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = stringResource(android.R.string.ok),
          style = MiuixTheme.textStyles.button
        )
      }
    }
  }
}
