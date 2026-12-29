package com.absinthe.libchecker.domain.about.ui

import android.text.method.LinkMovementMethod
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.absinthe.libchecker.BuildConfig
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.URLManager
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.ui.theme.LcSize
import com.mikepenz.aboutlibraries.entity.Library
import kotlinx.coroutines.flow.distinctUntilChanged
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
internal fun AboutScreen(
  libraries: List<Library>?,
  showLicensesSheet: Boolean,
  message: AboutMessage?,
  topInset: Dp,
  listState: LazyListState = rememberLazyListState(),
  onScrolledChange: (Boolean) -> Unit,
  onOpenUrl: (String) -> Unit,
  onDevelopers: () -> Unit,
  onContributors: () -> Unit,
  onCredits: () -> Unit,
  onShowLicenses: (Boolean) -> Unit,
  onSelectLibrary: (Library) -> Unit,
  onDismissMessage: () -> Unit
) {
  val colors = MiuixTheme.colorScheme
  val shaderSupported = isRuntimeShaderSupported()
  val backdrop = if (shaderSupported) rememberLayerBackdrop(backgroundColor = colors.surface) else null

  LaunchedEffect(listState) {
    snapshotFlow { listState.canScrollBackward }
      .distinctUntilChanged()
      .collect(onScrolledChange)
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = colors.surface,
    contentWindowInsets = WindowInsets(0)
  ) {
    Os3BackgroundEffect(
      modifier = Modifier
        .fillMaxSize()
        .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
      isFullSize = true
    ) {
      val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 840.dp)
          .align(Alignment.TopCenter)
          .testTag("about_list"),
        contentPadding = PaddingValues(
          start = LcSize.pageInset,
          end = LcSize.pageInset,
          top = topInset + 24.dp,
          bottom = navBottom + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        item(key = "header") {
          AboutHeroHeader()
        }
        item(key = "links") {
          AboutCard(shaderSupported) {
            ArrowPreference(
              title = "GitHub",
              endActions = {
                Text(
                  text = "LibChecker/LibChecker",
                  fontSize = MiuixTheme.textStyles.body2.fontSize,
                  color = colors.onSurfaceVariantActions
                )
              },
              onClick = { onOpenUrl(URLManager.GITHUB_REPO_PAGE) }
            )
            ArrowPreference(
              title = "Telegram",
              endActions = {
                Text(
                  text = "@libcheckerr",
                  fontSize = MiuixTheme.textStyles.body2.fontSize,
                  color = colors.onSurfaceVariantActions
                )
              },
              onClick = { onOpenUrl(URLManager.TELEGRAM_GROUP) }
            )
          }
        }
        item(key = "team") {
          AboutCard(shaderSupported) {
            ArrowPreference(
              title = stringResource(R.string.about_devs),
              onClick = onDevelopers
            )
            ArrowPreference(
              title = stringResource(R.string.about_contribs),
              onClick = onContributors
            )
            ArrowPreference(
              title = stringResource(R.string.about_credits),
              onClick = onCredits
            )
          }
        }
        item(key = "licenses") {
          AboutCard(shaderSupported) {
            ArrowPreference(
              title = stringResource(R.string.about_libraries),
              modifier = Modifier.testTag("about_open_source_licenses"),
              endActions = {
                libraries?.takeIf { it.isNotEmpty() }?.let { list ->
                  Text(
                    text = list.size.toString(),
                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                    color = colors.onSurfaceVariantActions
                  )
                }
              },
              onClick = { onShowLicenses(true) }
            )
          }
        }
      }
    }

    GlassBottomSheet(
      backdrop = backdrop,
      show = showLicensesSheet,
      title = stringResource(R.string.about_libraries),
      onDismissRequest = { onShowLicenses(false) },
      insideMargin = DpSize(0.dp, 0.dp)
    ) { innerPadding ->
      val sheetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
      val items = libraries.orEmpty()
      LazyColumn(
        modifier = Modifier.fillMaxWidth().testTag("about_licenses_list"),
        contentPadding = PaddingValues(
          start = LcSize.pageInset,
          end = LcSize.pageInset,
          top = innerPadding.calculateTopPadding() + 8.dp,
          bottom = innerPadding.calculateBottomPadding() + sheetBottom + 16.dp
        )
      ) {
        if (items.isEmpty()) {
          item(key = "empty") {
            Box(
              modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = stringResource(if (libraries == null) R.string.loading else R.string.about_libraries_unavailable),
                color = colors.onSurfaceSecondary
              )
            }
          }
        } else {
          itemsIndexed(items, key = { _, lib -> lib.uniqueId }) { index, library ->
            LibraryRow(
              library = library,
              first = index == 0,
              last = index == items.lastIndex,
              onClick = { onSelectLibrary(library) }
            )
          }
        }
      }
    }

    message?.let { current ->
      AboutMessageDialog(
        message = current,
        openWebsite = onOpenUrl,
        dismiss = onDismissMessage
      )
    }
  }
}

@Composable
private fun AboutCard(glass: Boolean, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
  if (glass) {
    GlassCard(modifier = Modifier.fillMaxWidth(), content = content)
  } else {
    Card(modifier = Modifier.fillMaxWidth(), content = content)
  }
}

@Composable
private fun AboutHeroHeader() {
  val colors = MiuixTheme.colorScheme
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 12.dp, bottom = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp)
  ) {
    AppIcon(R.mipmap.ic_launcher, size = 84.dp)
    Spacer(Modifier.height(4.dp))
    Text(
      text = stringResource(R.string.app_name),
      color = colors.onSurface,
      fontWeight = FontWeight.Bold,
      fontSize = 28.sp
    )
    Text(
      text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
      modifier = Modifier.testTag("about_version"),
      fontSize = 14.sp,
      color = colors.onSurfaceVariantSummary
    )
    Text(
      text = stringResource(R.string.about_info),
      modifier = Modifier.padding(horizontal = LcSize.pageInset, vertical = 6.dp),
      textAlign = TextAlign.Center,
      fontSize = 14.sp,
      color = colors.onSurfaceSecondary
    )
  }
}

@Composable
internal fun LibraryRow(library: Library, first: Boolean, last: Boolean, onClick: () -> Unit) {
  val colors = MiuixTheme.colorScheme
  val top = if (first) LcSize.cardRadius else 0.dp
  val bottom = if (last) LcSize.cardRadius else 0.dp
  val authors = library.developers.mapNotNull { it.name }.filter(String::isNotBlank)
    .joinToString(", ").ifBlank { library.organization?.name.orEmpty() }
  val metadata = listOfNotNull(library.artifactVersion, authors).filter(String::isNotBlank).joinToString(" · ")
  val licenses = library.licenses.map { it.spdxId?.takeIf(String::isNotBlank) ?: it.name }
    .filter(String::isNotBlank).distinct()
  Column(
    Modifier.fillMaxWidth().testTag(library.uniqueId)
      .clip(RoundedCornerShape(top, top, bottom, bottom))
      .background(colors.surfaceContainer)
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = LcSize.pageInset, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    Text(library.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    if (metadata.isNotBlank()) {
      Text(metadata, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, color = colors.onSurfaceSecondary)
    }
    if (licenses.isNotEmpty()) {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        licenses.forEach { label ->
          Text(
            label,
            modifier = Modifier.background(colors.primary.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
              .padding(horizontal = 8.dp, vertical = 2.dp),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = colors.primary
          )
        }
      }
    }
  }
}

@Composable
internal fun AboutMessageDialog(message: AboutMessage, openWebsite: (String) -> Unit, dismiss: () -> Unit) {
  WindowDialog(show = true, title = message.title, onDismissRequest = dismiss) {
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
      // Keep the original Spanned text and clickable URLSpan ranges, including offline licenses.
      AndroidView(
        factory = {
          TextView(it).apply {
            id = android.R.id.message
            movementMethod = LinkMovementMethod.getInstance()
          }
        },
        update = {
          it.setTextColor(colors.onSurface.toArgb())
          it.setLinkTextColor(colors.primary.toArgb())
          it.text = message.body
        },
        modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())
      )
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        message.website?.let { url ->
          TextButton(text = stringResource(R.string.about_website), modifier = Modifier.weight(1f), onClick = { openWebsite(url) })
        }
        TextButton(text = stringResource(android.R.string.ok), modifier = Modifier.weight(1f), onClick = dismiss)
      }
    }
  }
}
