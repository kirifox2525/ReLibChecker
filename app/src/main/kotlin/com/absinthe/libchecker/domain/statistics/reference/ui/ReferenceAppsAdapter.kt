package com.absinthe.libchecker.domain.statistics.reference.ui

import android.content.Context
import android.view.ViewGroup
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.recyclerview.widget.RecyclerView
import coil3.compose.AsyncImage
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.list.model.AppListItemDisplay
import com.absinthe.libchecker.domain.app.list.model.AppListItemMetadataDisplay
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettingsRepository
import com.absinthe.libchecker.ui.adapter.AppAdapter
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.ui.components.toStyledAnnotatedString
import com.absinthe.libchecker.ui.theme.LibCheckerTheme
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import org.koin.core.context.GlobalContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class ReferenceAppsAdapter : AppAdapter() {
  override fun onCreateDefViewHolder(parent: ViewGroup, viewType: Int): BaseViewHolder {
    val row = ReferenceAppRow(parent.context)
    row.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    return BaseViewHolder(row)
  }

  override fun bindDisplay(holder: BaseViewHolder, display: AppListItemDisplay, identityOnly: Boolean) {
    (holder.itemView as ReferenceAppRow).item = display
  }
}

@Composable
internal fun ReferenceIdentity(name: String, icon: Int?, empty: Boolean) {
  val context = LocalContext.current
  val size = with(LocalDensity.current) { 24.dp.roundToPx() }
  Column(Modifier.fillMaxWidth()) {
    BasicComponent(
      title = name,
      startAction = {
        val drawable = remember(icon, context, size) {
          icon?.let { AppCompatResources.getDrawable(context, it)?.boundedReferenceIcon(size) }
        }
        AsyncImage(
          model = drawable,
          contentDescription = null,
          contentScale = ContentScale.Inside,
          modifier = Modifier.size(24.dp).testTag("reference_icon_$icon")
        )
      }
    )
    if (empty) {
      Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.empty_list), color = MiuixTheme.colorScheme.onSurfaceSecondary)
      }
    }
  }
}

private class ReferenceAppRow(context: Context) : AbstractComposeView(context) {
  var item by mutableStateOf<AppListItemDisplay?>(null)

  @Composable
  override fun Content() {
    val display = item ?: return
    val repository = remember { GlobalContext.get().get<AppearanceSettingsRepository>() }
    val appearance by repository.appearanceValues.collectAsStateWithLifecycle(repository.appearance)
    LibCheckerTheme(appearance) {
      Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        onClick = { performClick() }
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AppIcon(display.icon?.packageInfo)
            if (display.metadata.useDetachedAbiBadges) AbiBadges(display.metadata)
          }
          Column(Modifier.weight(1f)) { ReferenceAppText(display) }
        }
      }
    }
  }
}

@Composable
private fun ColumnScope.ReferenceAppText(display: AppListItemDisplay) {
  val identity = display.identity
  val metadata = display.metadata
  val secondary = MiuixTheme.colorScheme.onSurfaceSecondary
  val style = MiuixTheme.textStyles.body2
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      identity.label,
      modifier = Modifier.weight(1f, fill = false),
      textDecoration = if (identity.showMissingPackageStrikeThrough) TextDecoration.LineThrough else null
    )
    val badge = when (metadata.packageBadge) {
      AppListItemMetadataDisplay.PackageBadge.Harmony -> R.drawable.ic_harmony_badge
      AppListItemMetadataDisplay.PackageBadge.Frozen -> R.drawable.ic_disabled_package
      null -> null
    }
    if (badge != null) AsyncImage(badge, null, Modifier.size(18.dp))
  }
  Text(identity.packageName, style = style, color = secondary, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
  Text(metadata.versionInfo, style = style, color = secondary)
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    if (!metadata.useDetachedAbiBadges) AbiBadges(metadata)
    Text(metadata.abiInfo.toStyledAnnotatedString(), style = style, color = secondary)
  }
  if (display.chips.isNotEmpty()) Text(display.chips.joinToString(" · "), style = style, color = MiuixTheme.colorScheme.primary)
}

@Composable
private fun AbiBadges(metadata: AppListItemMetadataDisplay) {
  Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
    if (metadata.abiBadgeRes != 0) {
      AsyncImage(metadata.abiBadgeRes, null, Modifier.width(24.dp).height(14.dp))
    }
    if (metadata.showMultiArchBadge) AsyncImage(R.drawable.ic_multi_arch, null, Modifier.width(24.dp).height(14.dp))
  }
}
