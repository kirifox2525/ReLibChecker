package com.absinthe.libchecker.domain.app.detail.ui.dialog

import android.content.pm.PackageInfo
import android.os.Bundle
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.lifecycle.lifecycleScope
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.app.detail.model.AppPropItem
import com.absinthe.libchecker.domain.app.detail.model.BundledFontPreviewSession
import com.absinthe.libchecker.domain.app.detail.resource.AppResourcePreview
import com.absinthe.libchecker.domain.app.detail.resource.ResolveAppResourceValueUseCase
import com.absinthe.libchecker.domain.app.detail.resource.ResolveAppResourceValueUseCase.AppResourceValue
import com.absinthe.libchecker.domain.app.detail.ui.view.AppInformationSheetView
import com.absinthe.libchecker.domain.app.detail.ui.view.AppProperties
import com.absinthe.libchecker.domain.app.detail.ui.view.BundledFonts
import com.absinthe.libchecker.domain.app.detail.ui.view.InformationText
import com.absinthe.libchecker.domain.app.detail.ui.view.LanguageResources
import com.absinthe.libchecker.utils.apk.locale.PackagedLanguageCoverage
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.android.inject

class AppInformationDialogFragment : PackageFeatureDialogFragment<AppInformationSheetView>() {
  private data class Page(val title: Int = R.string.lib_detail_app_props_title, val xmlId: Int = 0)

  private val page = MutableStateFlow(Page())
  private val resolveResource: ResolveAppResourceValueUseCase by inject()
  private var pagesJob: Job? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (savedInstanceState != null) {
      page.value = Page(savedInstanceState.getInt("page", R.string.lib_detail_app_props_title), savedInstanceState.getInt("xml_id"))
    }
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    outState.putInt("page", page.value.title)
    outState.putInt("xml_id", page.value.xmlId)
  }

  override fun initRootView() = AppInformationSheetView(requireContext(), { page.value = Page(it) }, ::goBack)

  override fun init() = Unit

  private fun goBack() {
    page.value = Page()
  }

  override suspend fun bindPackage(packageInfo: PackageInfo): Boolean {
    pagesJob?.cancelAndJoin()
    root.reset()
    pagesJob = viewLifecycleOwner.lifecycleScope.launch {
      var properties: SnapshotStateList<AppPropItem>? = null
      var coverage: PackagedLanguageCoverage? = null
      try {
        val fonts = viewModel.bundledFontsFor(packageInfo).onEach { entries ->
          root.setBundledFontsAvailable(!entries.isNullOrEmpty())
          if (entries?.isEmpty() == true && page.value.title == R.string.string_bundled_fonts) goBack()
        }
        page.combine(fonts) { requested, entries ->
          when {
            requested.title != R.string.string_bundled_fonts -> requested to emptyList()
            entries.isNullOrEmpty() -> Page() to emptyList()
            else -> requested to entries
          }
        }.distinctUntilChanged().collectLatest { (selected, fontEntries) ->
          val title = selected.title
          nestedBackAction = if (title == R.string.xml_detail) ::goBack else null
          when (title) {
            R.string.lib_detail_app_props_title -> coroutineScope {
              val list = properties ?: viewModel.getAppManifestProperties(packageInfo).toMutableStateList().also { properties = it }
              val scope = this
              val scroll = root.propertyScroll
              root.showPage(title) {
                AppProperties(list, scroll) { index, item ->
                  if (!scope.isActive || list.getOrNull(index) !== item) return@AppProperties
                  val ref = item.resource
                  if (item.isTransformed) {
                    list[index] = item.restore()
                  } else if (ref?.type == "xml") {
                    page.value = Page(R.string.xml_detail, ref.id)
                  } else if (ref != null) {
                    scope.launch {
                      val preview = when (val value = resource(packageInfo, ref.id, ref.type)) {
                        is AppResourceValue.Text -> AppResourcePreview.Text(value.value)
                        is AppResourceValue.ColorPreview -> AppResourcePreview.ColorValue(value.color)
                        is AppResourceValue.DrawablePreview -> AppResourcePreview.DrawableValue(value.drawable)
                        else -> null
                      }
                      if (preview != null && list[index] === item) list[index] = item.copy(preview = preview)
                    }
                  }
                }
              }
              awaitCancellation()
            }

            R.string.xml_detail -> {
              val xml = resource(packageInfo, selected.xmlId, "xml") as? AppResourceValue.Xml
              if (xml != null) root.showPage(title) { InformationText(xml.value.toString()) } else goBack()
            }

            R.string.language_resources -> {
              if (viewModel.isApkPreview) {
                val message = getString(R.string.app_info_preview_unavailable)
                root.showPage(title) { InformationText(message) }
              } else {
                if (coverage == null) root.showPage(title) { LanguageResources(null) }
                val result = coverage ?: viewModel.loadLanguageResources(packageInfo).also { coverage = it }
                root.showPage(title) { LanguageResources(result) }
              }
            }

            R.string.string_bundled_fonts -> {
              val session = get<BundledFontPreviewSession>()
              try {
                coroutineScope {
                  val owner = this
                  root.showPage(title) {
                    BundledFonts(fontEntries) { entry ->
                      val work = owner.async { viewModel.readPackage(packageInfo) { session.load(entry) } }
                      try {
                        work.await()
                      } finally {
                        work.cancel()
                      }
                    }
                  }
                  awaitCancellation()
                }
              } finally {
                session.close()
              }
            }

            else -> page.value = Page()
          }
        }
      } finally {
        nestedBackAction = null
      }
    }
    return true
  }

  private suspend fun resource(pkg: PackageInfo, id: Int, type: String) = viewModel.readPackage(pkg) {
    resolveResource(ResolveAppResourceValueUseCase.Request(applicationInfo = pkg.applicationInfo, resourceId = id, resourceType = type))
  }
}
