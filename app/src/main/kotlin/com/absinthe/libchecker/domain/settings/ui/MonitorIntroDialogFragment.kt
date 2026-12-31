package com.absinthe.libchecker.domain.settings.ui

import android.content.Context
import android.os.Bundle
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.absinthe.libchecker.R
import com.absinthe.libchecker.ui.base.BaseBottomSheetViewDialogFragment
import com.absinthe.libchecker.view.app.ComposeSheetBody
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassCard

class MonitorIntroDialogFragment : BaseBottomSheetViewDialogFragment<MonitorIntroDialogFragment.Intro>() {
  override fun initRootView() = Intro(requireContext()) {
    parentFragmentManager.setFragmentResult(MonitorIntroDialogFragment::class.java.name, Bundle.EMPTY)
    dismiss()
  }

  override fun init() = Unit

  class Intro(context: Context, private val onContinue: () -> Unit) : ComposeSheetBody(context, R.string.component_monitor) {
    @Composable
    override fun ColumnScope.Body() {
      GlassCard(Modifier.fillMaxWidth()) {
        AndroidView(factory = { MonitorIntroPreview(it) }, modifier = Modifier.fillMaxWidth().height(170.dp))
        BasicComponent(title = stringResource(R.string.component_monitor_intro), summary = stringResource(R.string.component_monitor_intro_note))
      }
      TextButton(text = stringResource(R.string.component_monitor_continue), modifier = Modifier.fillMaxWidth(), onClick = onContinue)
    }
  }
}
