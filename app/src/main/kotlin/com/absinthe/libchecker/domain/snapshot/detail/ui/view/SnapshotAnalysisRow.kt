package com.absinthe.libchecker.domain.snapshot.detail.ui.view

import android.content.Context
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailItemDisplayData
import com.absinthe.libchecker.domain.snapshot.detail.model.SnapshotDetailRuleChipDisplayData
import com.absinthe.libchecker.domain.snapshot.detail.ui.adapter.SnapshotDetailRow
import com.absinthe.libchecker.ui.components.AnalysisCard
import com.absinthe.libchecker.ui.components.toStyledAnnotatedString
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.ui.theme.LibCheckerTheme
import com.absinthe.libraries.utils.utils.AntiShakeUtils
import org.koin.core.context.GlobalContext
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ArrowDown
import top.yukonga.miuix.kmp.icon.symbol.ExpandLess
import top.yukonga.miuix.kmp.icon.symbol.ExpandMore1
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class SnapshotAnalysisRow(
  context: Context,
  private val compact: Boolean,
  private val onRule: (SnapshotDetailItemDisplayData) -> Unit
) : AbstractComposeView(context) {
  init {
    consumeWindowInsets = false
    importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
  }

  private var row by mutableStateOf<SnapshotDetailRow?>(null)

  fun bind(value: SnapshotDetailRow) {
    row = value
    contentDescription = value.description()
  }

  @Composable
  override fun Content() {
    val current = row ?: return
    // RecyclerView creates an independent Compose root, outside the title's theme.
    val repository = remember { GlobalContext.get().get<AppearanceSettingsRepository>() }
    val appearance by repository.appearanceValues.collectAsStateWithLifecycle(repository.appearance)
    LibCheckerTheme(appearance) { RowContent(current) }
  }

  @Composable
  private fun RowContent(current: SnapshotDetailRow) {
    val interaction = Modifier.combinedClickable(
      role = Role.Button,
      onClick = { performClick() },
      onLongClick = if (current is SnapshotDetailRow.Item) ({ performLongClick() }) else null
    ).semantics { contentDescription = current.description() }
    when (current) {
      is SnapshotDetailRow.Header -> AnalysisCard(
        interaction.testTag("snapshot_section_${current.section.type}").semantics { heading() }
      ) { Section(current) }

      is SnapshotDetailRow.Item -> AnalysisCard(interaction.testTag("snapshot_change_${current.displayData.item.name}")) {
        Change(current.displayData, compact) {
          if (!AntiShakeUtils.isInvalidClick(this@SnapshotAnalysisRow)) onRule(current.displayData)
        }
      }
    }
  }
}

private fun SnapshotDetailRow.description() = when (this) {
  is SnapshotDetailRow.Header -> if (expanded) section.expandedDescription else section.collapsedDescription
  is SnapshotDetailRow.Item -> displayData.description
}

@Composable
private fun Section(row: SnapshotDetailRow.Header) {
  Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
    FlowRow(
      Modifier.weight(1f),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Text(row.section.title, style = MiuixTheme.textStyles.title3)
      row.section.statusCounts.forEach { count ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Badge(containerColor = colorResource(count.status.colorRes))
          Text(count.countText, style = MiuixTheme.textStyles.body2, modifier = Modifier.semantics { contentDescription = count.label })
        }
      }
    }
    Icon(
      rememberSymbolPainter(if (row.expanded) MiuixIcons.Symbol.ExpandLess else MiuixIcons.Symbol.ExpandMore1),
      contentDescription = null,
      modifier = Modifier.size(20.dp),
      tint = MiuixTheme.colorScheme.onSurfaceSecondary
    )
  }
}

@Composable
private fun Change(data: SnapshotDetailItemDisplayData, compact: Boolean, openRule: () -> Unit) {
  val status = colorResource(data.status.colorRes)
  val colors = MiuixTheme.colorScheme
  val body = MiuixTheme.textStyles.body2
  BoxWithConstraints(Modifier.fillMaxWidth()) {
    val wide = maxWidth >= 544.dp
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Badge(containerColor = status)
          Text(stringResource(data.status.labelRes), color = colors.onSurfaceSecondary, style = body)
        }
        data.previousPackagePath?.let {
          Text(it.withSnapshotTechnicalPathBreakOpportunities().toStyledAnnotatedString(), color = colors.onSurfaceSecondary, style = body)
          Icon(rememberSymbolPainter(MiuixIcons.Symbol.ArrowDown), null, Modifier.size(16.dp), tint = colors.onSurfaceSecondary)
        }
        val name = if (data.previousPackagePath == null) data.title else data.item.name
        Text(name.withSnapshotTechnicalPathBreakOpportunities().toStyledAnnotatedString(), style = if (compact) body else MiuixTheme.textStyles.body1)
        if (data.extra.isNotBlank()) Text(data.extra.toStyledAnnotatedString(), color = colors.onSurfaceSecondary, style = body)
        if (!wide) data.ruleChip?.let { RuleButton(it, openRule) }
      }
      if (wide) data.ruleChip?.let { RuleButton(it, openRule) }
    }
  }
}

@Composable
private fun RuleButton(chip: SnapshotDetailRuleChipDisplayData, onClick: () -> Unit) {
  val tint = MiuixTheme.colorScheme.onSurface
  Button(
    modifier = Modifier.widthIn(max = 224.dp),
    minHeight = LcSize.minTouch,
    insideMargin = PaddingValues(horizontal = 12.dp),
    onClick = onClick
  ) {
    AsyncImage(
      model = chip.iconRes,
      contentDescription = null,
      colorFilter = when {
        chip.isSimpleColorIcon -> ColorFilter.tint(tint)
        !chip.useColorfulIcon -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        else -> null
      },
      modifier = Modifier.size(20.dp)
    )
    Text(chip.label, style = MiuixTheme.textStyles.body2, maxLines = 2, overflow = TextOverflow.Ellipsis)
  }
}
