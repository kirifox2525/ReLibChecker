package com.absinthe.libchecker.domain.statistics.reference.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.absinthe.libchecker.R
import com.absinthe.libchecker.annotation.NATIVE
import com.absinthe.libchecker.databinding.ActivityLibReferenceBinding
import com.absinthe.libchecker.domain.home.presentation.RecentVisitsViewModel
import com.absinthe.libchecker.domain.home.recent.RecentVisit
import com.absinthe.libchecker.domain.statistics.reference.presentation.LibReferenceAppsViewModel
import com.absinthe.libchecker.domain.statistics.reference.presentation.LibReferenceAppsViewModel.Query
import com.absinthe.libchecker.domain.statistics.reference.presentation.LibReferenceAppsViewModel.State
import com.absinthe.libchecker.ui.base.BaseActivity
import com.absinthe.libchecker.ui.components.LibCheckerScaffold
import com.absinthe.libchecker.ui.components.SubpageTopBar
import com.absinthe.libchecker.ui.navigation.launchDetailPage
import com.absinthe.libchecker.ui.theme.LocalAppearance
import com.absinthe.libchecker.ui.theme.setLibCheckerContent
import com.absinthe.libchecker.utils.showToast
import com.absinthe.libraries.utils.utils.AntiShakeUtils
import kotlinx.coroutines.launch
import me.zhanghai.android.fastscroll.FastScrollerBuilder
import org.koin.androidx.viewmodel.ext.android.viewModel
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior

const val EXTRA_REF_NAME = "REF_NAME"
const val EXTRA_REF_LABEL = "REF_LABEL"
const val EXTRA_REF_TYPE = "REF_TYPE"
const val EXTRA_REF_LIST = "REF_LIST"

class LibReferenceActivity : BaseActivity<ActivityLibReferenceBinding>() {

  override fun inflateBinding(inflater: LayoutInflater) = ActivityLibReferenceBinding.inflate(inflater)

  private val adapter = ReferenceAppsAdapter()
  private var scrolled by mutableStateOf(false)
  private var referenceIcon by mutableStateOf<Int?>(null)
  private lateinit var list: RecyclerView
  private val viewModel: LibReferenceAppsViewModel by viewModel()
  private val recentVisitsViewModel: RecentVisitsViewModel by viewModel()
  private var recordVisit = true
  private var replacementExtras: Bundle? = null
  private var displayed: State.Ready? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    recordVisit = savedInstanceState?.getBoolean(RECORD_VISIT) ?: true
    replacementExtras = savedInstanceState?.getBundle(REPLACEMENT_EXTRAS)
    replacementExtras?.let { setIntent(Intent(intent).replaceExtras(it)) }
    // Rows contain localized ABI descriptions. Rebuild them after a language change.
    val retained = viewModel.uiState.value?.query?.takeIf {
      savedInstanceState?.getString(ROW_LOCALES) == resources.configuration.locales.toLanguageTags()
    }
    if (retained == null && openReference() == null) return
    initView()
    lifecycleScope.launch {
      repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.uiState.collect { state ->
          when (state) {
            null -> Unit

            is State.Loading -> showLoading()

            is State.Ready -> display(state)

            is State.Failed -> {
              showToast(R.string.package_list_load_failed)
              finish()
            }
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    recordVisit = true
    setIntent(intent)
    replacementExtras = intent.extras
    showLoading()
    list.scrollToPosition(0)
    openReference()
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    outState.putString(ROW_LOCALES, resources.configuration.locales.toLanguageTags())
    outState.putBoolean(RECORD_VISIT, recordVisit)
    outState.putBundle(REPLACEMENT_EXTRAS, replacementExtras)
  }

  private fun openReference(): Query? {
    val name = intent.getStringExtra(EXTRA_REF_NAME)
    if (name == null) {
      finish()
      return null
    }
    return Query(
      name,
      intent.getIntExtra(EXTRA_REF_TYPE, NATIVE),
      intent.getStringExtra(EXTRA_REF_LABEL),
      intent.getStringArrayExtra(EXTRA_REF_LIST)?.toList()
    ).also(viewModel::open)
  }

  private fun initView() {
    val header = ComposeView(this).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      setLibCheckerContent(appearanceSettings) {
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        state?.let { ReferenceIdentity(it.query.name, referenceIcon, it is State.Ready && it.apps.items.isEmpty()) }
      }
    }
    list = RecyclerView(this).apply {
      id = android.R.id.list
      clipToPadding = false
      val grid = GridLayoutManager(context, if (resources.configuration.screenWidthDp >= 720) 2 else 1)
      grid.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
        override fun getSpanSize(position: Int) = if (position == 0) grid.spanCount else 1
      }
      layoutManager = grid
      addOnLayoutChangeListener { _, left, _, right, _, _, _, _, _ ->
        val columns = if (right - left >= 720 * resources.displayMetrics.density) 2 else 1
        if (right > left && grid.spanCount != columns) grid.spanCount = columns
      }
      adapter = this@LibReferenceActivity.adapter
      addOnScrollListener(object : RecyclerView.OnScrollListener() {
        override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
          scrolled = recyclerView.canScrollVertically(-1)
        }
      })
      this@LibReferenceActivity.adapter.addHeaderView(header)
      FastScrollerBuilder(this).build()
    }
    binding.referenceContent.setLibCheckerContent(appearanceSettings) {
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      val query = state?.query ?: return@setLibCheckerContent
      val behavior = MiuixScrollBehavior()
      val blur = LocalAppearance.current.effectiveBlurEnabled
      var top by remember { mutableIntStateOf(0) }
      LaunchedEffect(query) {
        referenceIcon = null
        referenceIcon = viewModel.icon(query)
      }
      LibCheckerScaffold(
        blurEnabled = blur,
        topBar = { backdrop ->
          SubpageTopBar(
            title = query.label ?: getString(R.string.tab_lib_reference_statistics),
            showBack = true,
            expandable = false,
            blurActive = blur && backdrop != null,
            isContentScrolled = scrolled,
            backdrop = backdrop,
            topAppBarState = behavior.state,
            scrollBehavior = behavior,
            onNavigateUp = { finish() },
            modifier = Modifier.onSizeChanged { top = it.height }
          )
        }
      ) {
        Box(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.Center) {
          AndroidView(
            factory = { list },
            modifier = Modifier.fillMaxSize(),
            update = {
              if (it.paddingTop != top) it.updatePadding(top = top)
            }
          )
          if (state is State.Loading) CircularProgressIndicator()
        }
      }
    }

    adapter.setOnItemClickListener { _, view, position ->
      if (AntiShakeUtils.isInvalidClick(view)) {
        return@setOnItemClickListener
      }
      val state = displayed ?: return@setOnItemClickListener
      if (state !== viewModel.uiState.value) return@setOnItemClickListener
      val item = adapter.getItem(position)
      val (name, type) = state.target(item.packageName)
      launchDetailPage(item = item, refName = name, refType = type)
    }
  }

  private fun display(state: State.Ready) {
    if (displayed === state) return
    displayed = state
    adapter.bind(state.rows, refreshItems = true)
    adapter.setList(state.apps.items)
    if (recordVisit) {
      val query = state.query
      recentVisitsViewModel.record(RecentVisit(query.name, query.type, query.label, query.packages))
      recordVisit = false
    }
  }

  private fun showLoading() {
    displayed = null
    if (adapter.data.isNotEmpty()) adapter.setList(emptyList())
  }

  private companion object {
    const val ROW_LOCALES = "rowLocales"
    const val RECORD_VISIT = "recordVisit"
    const val REPLACEMENT_EXTRAS = "replacementExtras"
  }
}
