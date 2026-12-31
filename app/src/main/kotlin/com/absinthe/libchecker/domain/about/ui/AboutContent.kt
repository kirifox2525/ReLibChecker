package com.absinthe.libchecker.domain.about.ui

import android.text.method.LinkMovementMethod
import android.widget.TextView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.absinthe.libchecker.BuildConfig
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.URLManager
import com.absinthe.libchecker.domain.about.model.DeveloperInfo
import com.absinthe.libchecker.domain.about.model.DevelopersDialogState
import com.absinthe.libchecker.ui.base.LocalThemedListBackdrop
import com.absinthe.libchecker.ui.base.LocalThemedListPopupTracker
import com.absinthe.libchecker.ui.base.RootOverlay
import com.absinthe.libchecker.ui.components.AppIcon
import com.absinthe.libchecker.ui.components.SubpageTopBar
import com.absinthe.libchecker.ui.theme.LcSize
import com.mikepenz.aboutlibraries.entity.Library
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBarState
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AboutScreen(
  libraries: List<Library>?,
  showLicensesSheet: Boolean,
  showDevelopersSheet: Boolean = false,
  developersState: DevelopersDialogState = DevelopersDialogState.Loading,
  message: AboutMessage?,
  startInset: Dp = 0.dp,
  blurActive: Boolean = true,
  centerObstructionStart: Dp = Dp.Unspecified,
  updateBadgeVisible: Boolean = false,
  scrollState: ScrollState = rememberScrollState(),
  onBack: () -> Unit = {},
  onCheckUpdates: () -> Unit = {},
  onOpenUrl: (String) -> Unit,
  onDevelopers: () -> Unit,
  onShowDevelopers: (Boolean) -> Unit = {},
  onContributors: () -> Unit,
  onCredits: () -> Unit,
  onShowLicenses: (Boolean) -> Unit,
  onSelectLibrary: (Library) -> Unit,
  onDismissMessage: () -> Unit
) {
  val colors = MiuixTheme.colorScheme
  val density = LocalDensity.current
  val shaderSupported = isRuntimeShaderSupported()
  val backdrop = if (shaderSupported) rememberLayerBackdrop(backgroundColor = colors.surface) else null
  val heroTravel = remember { mutableIntStateOf(0) }
  var topBarHeightPx by remember { mutableIntStateOf(0) }
  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val topInset = if (topBarHeightPx > 0) with(density) { topBarHeightPx.toDp() } else statusBarTop + 56.dp
  val topAppBarState = remember { TopAppBarState(-Float.MAX_VALUE, 0f, 0f) }
  val progress = remember(scrollState) {
    { (scrollState.value.toFloat() / heroTravel.intValue.coerceAtLeast(1)).coerceIn(0f, 1f) }
  }
  val showTitle by remember(progress) { derivedStateOf { progress() >= 0.45f } }
  val titleAlpha by animateFloatAsState(if (showTitle) 1f else 0f, tween(200), label = "aboutTitleAlpha")

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = colors.surface,
    contentWindowInsets = WindowInsets(0)
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Os3BackgroundEffect(
        modifier = Modifier
          .fillMaxSize()
          .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        isFullSize = true,
        alpha = { 1f - progress() }
      ) {
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val bottomPad = navBottom + 24.dp
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(start = startInset)) {
          val viewport = (maxHeight - topInset - bottomPad).coerceAtLeast(0.dp)
          val shortViewport = viewport < 480.dp
          Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
              AboutHeroHeader(
                progress = progress,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(
                    top = topInset + if (shortViewport) 48.dp else 84.dp,
                    bottom = if (shortViewport) 56.dp else 96.dp
                  )
              )
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .verticalScroll(scrollState)
                  .testTag("about_list")
                  .padding(
                    start = LcSize.pageInset,
                    end = LcSize.pageInset,
                    top = topInset,
                    bottom = bottomPad
                  ),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Spacer(
                  Modifier.layout { measurable, constraints ->
                    val height = heroTravel.intValue
                    val spacer = measurable.measure(
                      constraints.copy(minHeight = height, maxHeight = height)
                    )
                    layout(spacer.width, spacer.height) { spacer.placeRelative(0, 0) }
                  }
                )
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewport)
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                  ) {
                    AboutCard(shaderSupported) {
                      ArrowPreference(
                        title = stringResource(R.string.settings_get_updates),
                        endActions = {
                          Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                          ) {
                            AboutEndLabel(stringResource(R.string.about_check_updates))
                            if (updateBadgeVisible) {
                              Box(
                                Modifier
                                  .size(7.dp)
                                  .clip(CircleShape)
                                  .background(colors.error)
                              )
                            }
                          }
                        },
                        onClick = onCheckUpdates
                      )
                    }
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
                    AboutCard(shaderSupported) {
                      ArrowPreference(
                        title = stringResource(R.string.about_view_source_code),
                        endActions = { AboutEndLabel("GitHub") },
                        onClick = { onOpenUrl(URLManager.GITHUB_REPO_PAGE) }
                      )
                      ArrowPreference(
                        title = stringResource(R.string.about_libraries),
                        modifier = Modifier.testTag("about_open_source_licenses"),
                        onClick = { onShowLicenses(true) }
                      )
                    }
                  }
                }
              }
            }
          ) { measurables, constraints ->
            val hero = measurables[0].measure(constraints.copy(minHeight = 0))
            heroTravel.intValue = (hero.height - topInset.roundToPx()).coerceAtLeast(0)
            val info = measurables[1].measure(constraints)
            layout(info.width, info.height) {
              hero.placeRelative(0, 0)
              info.placeRelative(0, 0)
            }
          }
        }
      }

      SubpageTopBar(
        title = stringResource(R.string.settings_about),
        showBack = true,
        expandable = false,
        blurActive = blurActive,
        isContentScrolled = scrollState.canScrollBackward,
        backdrop = backdrop,
        topAppBarState = topAppBarState,
        titleAlpha = { titleAlpha },
        backgroundAlpha = { ((progress() - 0.8f) / 0.2f).coerceIn(0f, 1f) },
        centerObstructionStart = centerObstructionStart,
        onNavigateUp = onBack,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(start = startInset)
          .onSizeChanged { size ->
            if (size.height > 0 && topBarHeightPx != size.height) {
              topBarHeightPx = size.height
            }
          }
      )
    }

    RootOverlay {
      val trackPopup = LocalThemedListPopupTracker.current
      val overlayBackdrop = if (trackPopup != null) {
        LocalThemedListBackdrop.current
      } else if (blurActive) {
        backdrop
      } else {
        null
      }
      val anyPopupVisible = showDevelopersSheet || showLicensesSheet || message != null
      DisposableEffect(anyPopupVisible, trackPopup) {
        if (anyPopupVisible) {
          trackPopup?.invoke(true)
        }
        onDispose {
          if (anyPopupVisible) {
            trackPopup?.invoke(false)
          }
        }
      }

      GlassBottomSheet(
        backdrop = overlayBackdrop,
        show = showDevelopersSheet,
        progressiveBlur = blurActive,
        title = stringResource(R.string.about_devs),
        onDismissRequest = { onShowDevelopers(false) },
        insideMargin = DpSize(0.dp, 0.dp)
      ) { innerPadding ->
        val sheetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        when (developersState) {
          DevelopersDialogState.Loading -> {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(
                  top = innerPadding.calculateTopPadding() + 48.dp,
                  bottom = innerPadding.calculateBottomPadding() + sheetBottom + 64.dp
                ),
              contentAlignment = Alignment.Center
            ) {
              CircularProgressIndicator()
            }
          }

          is DevelopersDialogState.Content -> {
            val items = developersState.items
            LazyColumn(
              modifier = Modifier.fillMaxWidth().testTag("about_developers_list"),
              contentPadding = PaddingValues(
                start = LcSize.pageInset,
                end = LcSize.pageInset,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + sheetBottom + 16.dp
              )
            ) {
              itemsIndexed(items, key = { _, dev -> "${dev.name}_${dev.github}" }) { index, developer ->
                DeveloperRow(
                  developer = developer,
                  first = index == 0,
                  last = index == items.lastIndex,
                  onClick = { onOpenUrl(developer.github) }
                )
              }
            }
          }
        }
      }

      GlassBottomSheet(
        backdrop = overlayBackdrop,
        show = showLicensesSheet,
        progressiveBlur = blurActive,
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

      AboutMessageDialog(
        message = message,
        backdrop = overlayBackdrop,
        openWebsite = onOpenUrl,
        dismiss = onDismissMessage
      )
    }
  }
}

@Composable
private fun AboutEndLabel(text: String) {
  Text(
    text = text,
    style = MiuixTheme.textStyles.body2,
    color = MiuixTheme.colorScheme.onSurfaceVariantActions
  )
}

@Composable
private fun AboutCard(glass: Boolean, content: @Composable ColumnScope.() -> Unit) {
  if (glass) {
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, content = content)
  } else {
    Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, content = content)
  }
}

@Composable
private fun AboutHeroHeader(
  progress: () -> Float,
  modifier: Modifier = Modifier
) {
  val colors = MiuixTheme.colorScheme
  val fullyCollapsed by remember(progress) { derivedStateOf { progress() >= 0.5f } }
  Column(
    modifier = modifier.then(if (fullyCollapsed) Modifier.clearAndSetSemantics {} else Modifier),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    AppIcon(
      R.mipmap.ic_launcher,
      size = 96.dp,
      modifier = Modifier.aboutHeroExit(progress, start = 0.35f)
    )
    Text(
      text = stringResource(R.string.app_name),
      color = colors.onSurface,
      fontWeight = FontWeight.Bold,
      fontSize = 32.sp,
      modifier = Modifier
        .padding(top = 12.dp, bottom = 5.dp)
        .aboutHeroExit(progress, start = 0.20f)
    )
    Text(
      text = "v${stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)}",
      modifier = Modifier
        .testTag("about_version")
        .aboutHeroExit(progress, start = 0.05f),
      style = MiuixTheme.textStyles.body2,
      color = colors.onSurfaceVariantSummary
    )
  }
}

private fun Modifier.aboutHeroExit(progress: () -> Float, start: Float): Modifier = graphicsLayer {
  val phase = ((progress() - start) / 0.15f).coerceIn(0f, 1f)
  alpha = 1f - phase
  val scale = 1f - 0.05f * phase
  scaleX = scale
  scaleY = scale
}

@Composable
private fun DeveloperRow(
  developer: DeveloperInfo,
  first: Boolean,
  last: Boolean,
  onClick: () -> Unit
) {
  val colors = MiuixTheme.colorScheme
  val top = if (first) LcSize.cardRadius else 0.dp
  val bottom = if (last) LcSize.cardRadius else 0.dp
  val shape = RoundedCornerShape(top, top, bottom, bottom)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .background(colors.surfaceContainer)
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = LcSize.pageInset, vertical = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    AsyncImage(
      model = developer.avatarUrl,
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(colors.surfaceContainerHigh)
    )
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = developer.name,
        style = MiuixTheme.textStyles.headline1,
        color = colors.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = developer.desc,
        style = MiuixTheme.textStyles.body2,
        color = colors.onSurfaceVariantSummary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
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
internal fun AboutMessageDialog(
  message: AboutMessage?,
  backdrop: Backdrop?,
  openWebsite: (String) -> Unit,
  dismiss: () -> Unit
) {
  val lastMessage = remember { mutableStateOf<AboutMessage?>(null) }
  if (message != null) {
    lastMessage.value = message
  }
  val current = message ?: lastMessage.value
  GlassDialog(
    show = message != null && current != null,
    backdrop = backdrop,
    title = current?.title,
    onDismissRequest = dismiss,
    onDismissFinished = {
      if (message == null) {
        lastMessage.value = null
      }
    }
  ) {
    if (current == null) return@GlassDialog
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
          it.text = current.body
        },
        modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())
      )
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        current.website?.let { url ->
          GlassDialogButton(
            onClick = { openWebsite(url) },
            modifier = Modifier.weight(1f)
          ) {
            Text(text = stringResource(R.string.about_website), style = MiuixTheme.textStyles.button)
          }
        }
        GlassDialogButton(
          onClick = dismiss,
          modifier = Modifier.weight(1f),
          role = if (current.website != null) GlassDialogButtonRole.Primary else GlassDialogButtonRole.Normal
        ) {
          Text(text = stringResource(android.R.string.ok), style = MiuixTheme.textStyles.button)
        }
      }
    }
  }
}
