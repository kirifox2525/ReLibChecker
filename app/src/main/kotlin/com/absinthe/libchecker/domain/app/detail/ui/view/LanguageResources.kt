package com.absinthe.libchecker.domain.app.detail.ui.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.absinthe.libchecker.R
import com.absinthe.libchecker.utils.apk.locale.PackagedLanguageCoverage
import com.absinthe.libchecker.utils.apk.locale.PackagedLanguageRow
import java.text.NumberFormat
import java.util.Locale
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LanguageResources(coverage: PackagedLanguageCoverage?) {
  val context = LocalContext.current
  val locale = LocalConfiguration.current.locales[0]
  val integer = remember(locale) { NumberFormat.getIntegerInstance(locale) }
  val secondary = MiuixTheme.colorScheme.onSurfaceSecondary
  LazyColumn(Modifier.fillMaxWidth().testTag("languages")) {
    item {
      BasicComponent(title = stringResource(R.string.packaged_string_coverage), summary = stringResource(R.string.language_coverage_scope))
      Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        if (coverage == null) {
          Text(stringResource(R.string.loading))
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
        } else {
          if (!coverage.incomplete) {
            Text(stringResource(R.string.language_untranslatable_count, integer.format(coverage.defaultOnlyStringCount)), color = secondary, style = MiuixTheme.textStyles.body2)
          }
          val messages = buildList {
            if (coverage.incomplete) add(R.string.language_resources_partial)
            if (coverage.declarationsIncomplete) add(R.string.language_declarations_partial)
            if (!coverage.incomplete) {
              val hasLanguages = coverage.languages.isNotEmpty() || coverage.defaultLanguageTag != null
              if (!hasLanguages && !coverage.declarationsIncomplete) {
                add(R.string.language_resources_empty)
              } else if (hasLanguages && coverage.coverageStringCount == 0) {
                add(R.string.language_no_default_strings)
              }
            }
          }

          messages.forEach { Text(context.getString(it), color = secondary) }
        }
      }
    }
    if (coverage == null) return@LazyColumn
    item { LanguageRow(PackagedLanguageRow("", coverage.coverageStringCount), coverage, integer, locale) }
    items(coverage.languages) { LanguageRow(it, coverage, integer, locale) }
  }
}

@Composable
private fun LanguageRow(item: PackagedLanguageRow, result: PackagedLanguageCoverage, integer: NumberFormat, locale: Locale) {
  val default = item.languageTag.isEmpty()
  val tag = item.languageTag.ifEmpty { result.defaultLanguageTag.orEmpty() }
  val id = item.languageTag.ifEmpty { "default" }
  val name = if (default) stringResource(R.string.language_default_strings) else Locale.forLanguageTag(tag).getDisplayName(locale)
  val covered = item.coveredStringCount
  val total = result.coverageStringCount
  val measured = !result.incomplete && covered != null && total > 0
  Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).testTag("language_$id")) {
    Text(name, style = MiuixTheme.textStyles.body1)
    if (tag.isNotEmpty()) Text(tag, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceSecondary)
    if (measured && covered != null) {
      val n = integer.format(covered)
      val d = integer.format(total)
      val description = stringResource(R.string.language_coverage_counts, n, d)
      val percent = remember(locale, covered, total) {
        NumberFormat.getPercentInstance(locale).apply {
          maximumFractionDigits = 1
          minimumFractionDigits = if (covered == 0 || covered == total) 0 else 1
        }.format(covered.toDouble() / total)
      }
      Text("$percent  ·  $n / $d", modifier = Modifier.semantics { contentDescription = description }, style = MiuixTheme.textStyles.body2)
      LinearProgressIndicator(progress = { covered.toFloat() / total }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("coverage_$id"))
    } else {
      Text(if (!result.incomplete && covered == null) stringResource(R.string.language_resources_unavailable) else "—", color = MiuixTheme.colorScheme.onSurfaceSecondary)
    }
  }
}
