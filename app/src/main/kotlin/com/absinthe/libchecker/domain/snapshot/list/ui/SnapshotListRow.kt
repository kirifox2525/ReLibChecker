package com.absinthe.libchecker.domain.snapshot.list.ui

import android.content.Context
import android.graphics.Typeface
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.view.ViewGroup
import androidx.appcompat.widget.AppCompatImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.load
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.snapshot.display.BuildSnapshotItemDisplayDataUseCase
import com.absinthe.libchecker.domain.snapshot.display.SnapshotAbiDisplayItem
import com.absinthe.libchecker.domain.snapshot.display.SnapshotItemCardPresentation
import com.absinthe.libchecker.domain.snapshot.display.SnapshotItemDisplayData
import com.absinthe.libchecker.domain.snapshot.display.SnapshotItemPackageStateLabel
import com.absinthe.libchecker.domain.snapshot.display.SnapshotUpdateTimeText
import com.absinthe.libchecker.domain.snapshot.list.ui.adapter.ARROW
import com.absinthe.libchecker.domain.snapshot.list.ui.adapter.SnapshotAdapter
import com.absinthe.libchecker.domain.snapshot.model.SnapshotDiffItem
import com.absinthe.libchecker.domain.snapshot.model.SnapshotPackageIconSource
import com.absinthe.libchecker.ui.theme.LcSize
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val snapshotCardInset = LcSize.groupGap / 2

internal class SnapshotListRowAdapter(
  buildSnapshotItemDisplayData: BuildSnapshotItemDisplayDataUseCase,
  private val parentContext: () -> CompositionContext?
) : SnapshotAdapter(buildSnapshotItemDisplayData) {

  private var highlightDiffColorArgb: Int? = null

  fun updateHighlightDiffColor(colorArgb: Int) {
    highlightDiffColorArgb = colorArgb
  }

  override fun onCreateDefViewHolder(parent: ViewGroup, viewType: Int): BaseViewHolder {
    val row = SnapshotListRowView(parent.context)
    row.setParentCompositionContext(parentContext())
    return createBaseViewHolder(row)
  }

  override fun convert(holder: BaseViewHolder, item: SnapshotDiffItem) {
    val row = holder.itemView as SnapshotListRowView
    row.bind(
      buildSnapshotItemDisplayData(
        BuildSnapshotItemDisplayDataUseCase.Request(
          item = item,
          cardPresentation = SnapshotItemCardPresentation.Normal,
          iconSource = renderState.packageIconSources[item.packageName],
          showUpdateTime = renderState.displayOptions.showUpdateTime,
          isApexPackage = item.packageName in renderState.apexPackageNames,
          animateStateIndicator = false,
          tintChangedAbiBadge = renderState.displayOptions.tintAbiLabels,
          highlightDiffColor = if (renderState.displayOptions.highlightDiffs) {
            highlightDiffColorArgb
          } else {
            null
          },
          emphasizeDiffs = renderState.displayOptions.emphasizeDiffs,
          highlightText = highlightText
        )
      )
    )
  }
}

internal class SnapshotListRowView(context: Context) : AbstractComposeView(context) {
  private var display by mutableStateOf<SnapshotItemDisplayData?>(null)

  init {
    consumeWindowInsets = false
    layoutParams = ViewGroup.MarginLayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.WRAP_CONTENT
    )
    importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
  }

  fun bind(data: SnapshotItemDisplayData) {
    display = data
  }

  @Composable
  override fun Content() {
    val item = display ?: return
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = snapshotCardInset)
        .padding(bottom = LcSize.groupGap)
        .clearAndSetSemantics {
          testTag = "snapshot_row_${item.packageName}"
          contentDescription = item.contentDescription
          role = Role.Button
          onClick { performClick() }
        },
      cornerRadius = LcSize.cardRadius,
      colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
      showIndication = true,
      onClick = { performClick() }
    ) {
      SnapshotListRow(data = item)
    }
  }
}

private val snapshotDetailFont by lazy {
  FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))
}

private val snapshotDetailStyle
  @Composable get() = MiuixTheme.textStyles.footnote1.copy(
    fontFamily = snapshotDetailFont,
    fontSize = 12.sp,
    lineHeight = 15.sp,
    letterSpacing = 0.sp
  )

@Composable
internal fun SnapshotListRow(
  data: SnapshotItemDisplayData,
  modifier: Modifier = Modifier
) {
  val colors = MiuixTheme.colorScheme
  val isNewOrDeleted = data.isNewInstalled || data.isDeleted
  val secondaryColor = colors.onSurfaceVariantSummary

  Box(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = LcSize.minRow)
      .alpha(if (data.isDeleted) 0.65f else 1f)
      .padding(horizontal = LcSize.pageInset, vertical = 12.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(end = if (isNewOrDeleted) 0.dp else 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(LcSize.groupGap)
    ) {
      AndroidView(
        factory = { ctx ->
          AppCompatImageView(ctx).apply {
            importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
          }
        },
        update = { imageView ->
          when (val source = data.iconSource) {
            is SnapshotPackageIconSource.InstalledPackage -> imageView.load(source.packageInfo)

            SnapshotPackageIconSource.Fallback,
            null -> imageView.load(R.drawable.ic_icon_blueprint)
          }
        },
        modifier = Modifier.size(LcSize.listIcon)
      )

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = data.appName.text.toStyledAnnotatedString(
              highlightText = data.highlightText,
              highlightColor = colors.primary
            ),
            modifier = Modifier.weight(1f, fill = false),
            style = MiuixTheme.textStyles.main.copy(
              fontSize = 16.sp,
              lineHeight = 21.sp,
              fontWeight = FontWeight.Medium
            ),
            color = colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
          if (data.appName.showTrackIcon) {
            Icon(
              painter = painterResource(R.drawable.ic_track_two_tone),
              contentDescription = null,
              modifier = Modifier.size(15.dp),
              tint = secondaryColor
            )
          }
          data.appName.packageStateLabel?.let { stateLabel ->
            SnapshotStateBadge(stateLabel)
          }
        }

        Text(
          text = data.packageName.toStyledAnnotatedString(
            highlightText = data.highlightText,
            highlightColor = colors.primary
          ),
          style = MiuixTheme.textStyles.body2.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium
          ),
          color = secondaryColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )

        if (data.versionInfo.isNotEmpty()) {
          Text(
            text = data.versionInfo.toStyledAnnotatedString(),
            style = snapshotDetailStyle,
            color = secondaryColor
          )
        }

        data.packageSize?.let { sizeData ->
          val size = sizeData.text.toStyledAnnotatedString()
          val split = sizeData.breakStart
          if (split in 1 until size.length) {
            // Keep the delta together when the comparison and delta cannot fit on one line.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
              val end = if (size[split - 1] == ' ') split - 1 else split
              Text(size.subSequence(0, end), style = snapshotDetailStyle, color = secondaryColor)
              Text(size.subSequence(split, size.length), style = snapshotDetailStyle, color = secondaryColor)
            }
          } else {
            Text(size, style = snapshotDetailStyle, color = secondaryColor)
          }
        }

        if (data.apiText.isNotBlank()) {
          Text(
            text = data.apiText.toStyledAnnotatedString(),
            style = snapshotDetailStyle,
            color = secondaryColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        SnapshotAbiRow(
          old = data.abi.abiDisplayData.old,
          new = data.abi.abiDisplayData.new,
          showChangedAbi = data.abi.showChangedAbi,
          tintChangedAbiBadge = data.abi.tintChangedAbiBadge
        )

        data.updateTimeDisplayData?.let { updateTime ->
          val timeText = when (val t = updateTime.text) {
            SnapshotUpdateTimeText.Preinstalled -> stringResource(R.string.snapshot_preinstalled_app)
            is SnapshotUpdateTimeText.LastUpdated -> stringResource(R.string.format_last_updated).format(t.timeText)
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = timeText,
              style = snapshotDetailStyle,
              color = secondaryColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (updateTime.isApexPackage) {
              Text(
                text = "APEX",
                style = MiuixTheme.textStyles.footnote2.copy(fontWeight = FontWeight.Medium),
                color = colors.primary,
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(colors.primary.copy(alpha = 0.12f))
                  .padding(horizontal = 5.dp, vertical = 1.dp)
              )
            }
          }
        }
      }
    }

    // Measure the indicator after the text so wrapped size changes cannot clip the ABI row.
    if (!isNewOrDeleted) {
      Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
        SnapshotStateSegments(
          added = data.stateIndicator.added > 0,
          removed = data.stateIndicator.removed > 0,
          changed = data.stateIndicator.changed > 0,
          moved = data.stateIndicator.moved > 0
        )
      }
    }
  }
}

@Composable
private fun SnapshotStateBadge(label: SnapshotItemPackageStateLabel) {
  val (text, color) = when (label) {
    SnapshotItemPackageStateLabel.New -> "NEW" to colorResource(R.color.material_green_300)
    SnapshotItemPackageStateLabel.Deleted -> "DELETED" to colorResource(R.color.material_red_300)
  }
  Text(
    text = text,
    style = MiuixTheme.textStyles.footnote2.copy(fontWeight = FontWeight.SemiBold),
    color = color,
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(color.copy(alpha = 0.16f))
      .padding(horizontal = 6.dp, vertical = 1.dp)
  )
}

@Composable
private fun SnapshotAbiRow(
  old: SnapshotAbiDisplayItem,
  new: SnapshotAbiDisplayItem?,
  showChangedAbi: Boolean,
  tintChangedAbiBadge: Boolean
) {
  val colors = MiuixTheme.colorScheme
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    SnapshotAbiChip(item = old, tint = colors.onSurfaceVariantSummary)
    if (showChangedAbi && new != null) {
      Text(
        text = ARROW,
        style = snapshotDetailStyle,
        color = colors.onSurfaceVariantSummary
      )
      SnapshotAbiChip(
        item = new,
        tint = if (tintChangedAbiBadge) colors.primary else colors.onSurfaceVariantSummary
      )
    }
  }
}

@Composable
private fun SnapshotAbiChip(
  item: SnapshotAbiDisplayItem,
  tint: Color
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(3.dp)
  ) {
    item.badgeRes?.let { res ->
      Image(
        painter = painterResource(res),
        contentDescription = null,
        modifier = Modifier.size(14.dp),
        colorFilter = ColorFilter.tint(tint)
      )
    }
    Text(
      text = item.text,
      style = snapshotDetailStyle,
      color = tint,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
private fun SnapshotStateSegments(
  added: Boolean,
  removed: Boolean,
  changed: Boolean,
  moved: Boolean
) {
  val segments = buildList {
    if (added) add(colorResource(R.color.material_green_300))
    if (removed) add(colorResource(R.color.material_red_300))
    if (changed) add(colorResource(R.color.material_yellow_300))
    if (moved) add(colorResource(R.color.material_blue_300))
  }
  if (segments.isEmpty()) return
  Column(
    modifier = Modifier
      .fillMaxHeight()
      .width(5.dp)
      .padding(vertical = 2.dp),
    verticalArrangement = Arrangement.spacedBy(3.dp)
  ) {
    segments.forEach { color ->
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .clip(CircleShape)
          .background(color)
      )
    }
  }
}

internal fun CharSequence.toStyledAnnotatedString(
  highlightText: String = "",
  highlightColor: Color = Color.Unspecified
): AnnotatedString {
  val raw = toString()
  val spanned = this as? Spanned
  return buildAnnotatedString {
    append(raw)
    if (spanned != null) {
      for (span in spanned.getSpans(0, spanned.length, Any::class.java)) {
        val start = spanned.getSpanStart(span).coerceIn(0, raw.length)
        val end = spanned.getSpanEnd(span).coerceIn(start, raw.length)
        if (start >= end) continue
        when (span) {
          is ForegroundColorSpan -> addStyle(SpanStyle(color = Color(span.foregroundColor)), start, end)

          is StyleSpan -> {
            val weight = if (span.style == Typeface.BOLD || span.style == Typeface.BOLD_ITALIC) FontWeight.Bold else null
            val style = if (span.style == Typeface.ITALIC || span.style == Typeface.BOLD_ITALIC) FontStyle.Italic else null
            addStyle(SpanStyle(fontWeight = weight, fontStyle = style), start, end)
          }

          is StrikethroughSpan -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start, end)
        }
      }
    }
    if (highlightText.isNotEmpty() && highlightColor != Color.Unspecified) {
      var index = raw.indexOf(highlightText, ignoreCase = true)
      while (index >= 0) {
        addStyle(
          SpanStyle(color = highlightColor, fontWeight = FontWeight.SemiBold),
          index,
          index + highlightText.length
        )
        index = raw.indexOf(highlightText, index + highlightText.length, ignoreCase = true)
      }
    }
  }
}
