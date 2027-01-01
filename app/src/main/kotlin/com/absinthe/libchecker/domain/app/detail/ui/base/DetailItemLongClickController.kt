package com.absinthe.libchecker.domain.app.detail.ui.base

import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.absinthe.libchecker.R
import com.absinthe.libchecker.annotation.ACTIVITY
import com.absinthe.libchecker.domain.app.detail.action.DetailItemLongClickActions
import com.absinthe.libchecker.domain.app.detail.action.DetailItemResolver
import com.absinthe.libchecker.domain.app.detail.model.LibStringItemChip
import com.absinthe.libchecker.domain.app.detail.presentation.DetailDialogActions
import com.absinthe.libchecker.domain.app.detail.ui.adapter.LibStringAdapter
import com.absinthe.libchecker.domain.app.detail.ui.dialog.ELFDetailDialogFragment
import com.absinthe.libchecker.domain.app.detail.ui.dialog.detailDialog
import com.absinthe.libchecker.domain.app.detail.ui.dialog.detailLoadingDialog
import com.absinthe.libchecker.domain.app.repository.PackageListLoadException
import com.absinthe.libchecker.integrations.anywhere.AnywhereManager
import com.absinthe.libchecker.integrations.blocker.BlockerManager
import com.absinthe.libchecker.integrations.monkeyking.MonkeyKingManager
import com.absinthe.libchecker.integrations.monkeyking.ShareCmpInfo
import com.absinthe.libchecker.ui.navigation.launchLibReferencePage
import com.absinthe.libchecker.utils.extensions.copyToClipboard
import com.absinthe.libchecker.utils.extensions.reverseStrikeThroughAnimation
import com.absinthe.libchecker.utils.extensions.startStrikeThroughAnimation
import com.absinthe.libchecker.utils.showToast
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent

class DetailItemLongClickController(
  private val fragment: Fragment,
  private val viewModel: DetailDialogActions,
  private val adapter: LibStringAdapter,
  private val packageName: String,
  private val type: Int,
  private val detailItemResolver: DetailItemResolver
) {
  private var integrationMonkeyKingBlockList: List<ShareCmpInfo.Component>? = null
  private var integrationBlockerList: List<ShareCmpInfo.Component>? = null

  fun onLongClick(item: LibStringItemChip, position: Int) {
    val owner = viewModel.analysisId
    val labels = mutableListOf<String>()
    val actionMap = mutableMapOf<Int, () -> Unit>()
    val actions = viewModel.buildDetailItemLongClickActions(
      item = item,
      packageName = packageName,
      detailType = type
    )

    addCopyAction(labels, actionMap, actions)
    addElfActions(labels, actionMap, item, actions)
    addReferenceAction(labels, actionMap, actions)
    addProviderPermissionAction(labels, actionMap, actions)
    addIntegrationActions(labels, actionMap, actions, position)

    val dialog = fragment.requireActivity().detailDialog { close ->
      labels.forEachIndexed { index, label ->
        BasicComponent(
          title = label,
          onClick = {
            close()
            if (fragment.isAdded && owner == viewModel.analysisId) actionMap[index]?.invoke()
          }
        )
      }
    }
    dialog.show()
    (fragment.activity as? com.absinthe.libchecker.domain.app.detail.ui.BaseAppDetailActivity)?.bindFeatureDialog(dialog)
  }

  private fun addCopyAction(
    labels: MutableList<String>,
    actionMap: MutableMap<Int, () -> Unit>,
    actions: DetailItemLongClickActions
  ) {
    val context = fragment.requireContext()
    labels.add(fragment.getString(android.R.string.copy))
    actionMap[labels.lastIndex] = {
      context.copyToClipboard(actions.copyText)
    }
  }

  private fun addElfActions(
    labels: MutableList<String>,
    actionMap: MutableMap<Int, () -> Unit>,
    item: LibStringItemChip,
    actions: DetailItemLongClickActions
  ) {
    if (!actions.elfExtractAvailable) {
      return
    }

    labels.add(fragment.getString(com.absinthe.libchecker.R.string.lib_detail_elf_extract))
    actionMap[labels.lastIndex] = {
      if (!viewModel.extractNativeLibrary(item.item)) fragment.context?.showToast(R.string.package_operation_busy)
    }

    actions.elfInfo?.let { elfInfo ->
      labels.add(fragment.getString(com.absinthe.libchecker.R.string.lib_detail_elf_info))
      actionMap[labels.lastIndex] = {
        ELFDetailDialogFragment.newInstance(
          packageName = elfInfo.packageName,
          elfPath = elfInfo.elfPath,
          ruleIcon = elfInfo.ruleIcon
        ).show(fragment.childFragmentManager, ELFDetailDialogFragment::class.java.name)
      }
    }
  }

  private fun addReferenceAction(
    labels: MutableList<String>,
    actionMap: MutableMap<Int, () -> Unit>,
    actions: DetailItemLongClickActions
  ) {
    val reference = actions.reference ?: return

    labels.add(fragment.getString(com.absinthe.libchecker.R.string.tab_lib_reference_statistics))
    actionMap[labels.lastIndex] = {
      fragment.activity?.launchLibReferencePage(reference.refName, reference.label, reference.type, null)
    }
  }

  private fun addProviderPermissionAction(
    labels: MutableList<String>,
    actionMap: MutableMap<Int, () -> Unit>,
    actions: DetailItemLongClickActions
  ) {
    if (!actions.providerPermissionAvailable) {
      return
    }

    labels.add(fragment.getString(R.string.lib_detail_permission_providers))
    actionMap[labels.lastIndex] = {
      fragment.showPermissionProviders(actions.componentName, detailItemResolver)
    }
  }

  private fun addIntegrationActions(
    labels: MutableList<String>,
    actionMap: MutableMap<Int, () -> Unit>,
    actions: DetailItemLongClickActions,
    position: Int
  ) {
    if (!actions.integrationsAvailable) {
      return
    }

    addBlockerAction(labels, actionMap, actions, position)
    addMonkeyKingAction(labels, actionMap, actions, position)
    addAnywhereAction(labels, actionMap, actions)
  }

  private fun addBlockerAction(
    labels: MutableList<String>,
    actionMap: MutableMap<Int, () -> Unit>,
    actions: DetailItemLongClickActions,
    position: Int
  ) {
    if (!BlockerManager.isSupportInteraction) {
      return
    }

    val context = fragment.requireContext()
    if (integrationBlockerList == null) {
      integrationBlockerList = BlockerManager().queryBlockedComponent(context, actions.packageName)
    }
    val blockerShouldBlock = integrationBlockerList?.any { it.name == actions.fullComponentName } == false
    val blockStr = if (blockerShouldBlock) {
      com.absinthe.libchecker.R.string.integration_blocker_menu_block
    } else {
      com.absinthe.libchecker.R.string.integration_blocker_menu_unblock
    }
    labels.add(fragment.getString(blockStr))
    actionMap[labels.lastIndex] = {
      BlockerManager().apply {
        addBlockedComponent(
          context,
          actions.packageName,
          actions.componentName,
          type,
          blockerShouldBlock
        )
        integrationBlockerList = queryBlockedComponent(context, actions.packageName)
        val shouldTurnToDisable =
          integrationBlockerList?.any { it.name == actions.fullComponentName } == true && blockerShouldBlock
        animateTvTitle(position, shouldTurnToDisable)
      }
    }
  }

  private fun addMonkeyKingAction(
    labels: MutableList<String>,
    actionMap: MutableMap<Int, () -> Unit>,
    actions: DetailItemLongClickActions,
    position: Int
  ) {
    if (!MonkeyKingManager.isSupportInteraction) {
      return
    }

    val context = fragment.requireContext()
    if (integrationMonkeyKingBlockList == null) {
      integrationMonkeyKingBlockList = MonkeyKingManager().queryBlockedComponent(context, actions.packageName)
    }
    val monkeyKingShouldBlock = integrationMonkeyKingBlockList?.any { it.name == actions.componentName } == false
    val actionTitle = if (monkeyKingShouldBlock) {
      com.absinthe.libchecker.R.string.integration_monkey_king_menu_block
    } else {
      com.absinthe.libchecker.R.string.integration_monkey_king_menu_unblock
    }
    labels.add(fragment.getString(actionTitle))
    actionMap[labels.lastIndex] = {
      MonkeyKingManager().apply {
        addBlockedComponent(
          context,
          actions.packageName,
          actions.componentName,
          type,
          monkeyKingShouldBlock
        )
        integrationMonkeyKingBlockList = queryBlockedComponent(context, actions.packageName)
        val shouldTurnToDisable =
          integrationMonkeyKingBlockList?.any { it.name == actions.fullComponentName } == true && monkeyKingShouldBlock
        animateTvTitle(position, shouldTurnToDisable)
      }
    }
  }

  private fun addAnywhereAction(
    labels: MutableList<String>,
    actionMap: MutableMap<Int, () -> Unit>,
    actions: DetailItemLongClickActions
  ) {
    if (type != ACTIVITY || !AnywhereManager.isSupportInteraction) {
      return
    }

    labels.add(fragment.getString(com.absinthe.libchecker.R.string.integration_anywhere_menu_editor))
    actionMap[labels.lastIndex] = {
      AnywhereManager.launchActivityEditor(
        fragment.requireContext(),
        actions.packageName,
        actions.fullComponentName
      )
    }
  }

  private fun animateTvTitle(position: Int, shouldTurnToDisable: Boolean) {
    (adapter.getViewByPosition(position, android.R.id.title) as? TextView)?.run {
      if (shouldTurnToDisable) startStrikeThroughAnimation() else reverseStrikeThroughAnimation()
    }
  }
}

internal fun Fragment.showPermissionProviders(permissionName: String, resolver: DetailItemResolver) = viewLifecycleOwner.lifecycleScope.launch {
  val context = requireContext()
  val scan = coroutineContext.job
  val loading = requireActivity().detailLoadingDialog(cancelOnBack = true).apply {
    setCancelable(true)
    setCanceledOnTouchOutside(false)
    setOnCancelListener { scan.cancel() }
    show()
  }
  val items = try {
    resolver.getPermissionProviders(permissionName).also { if (!loading.isShowing) return@launch }
  } catch (_: PackageListLoadException) {
    if (loading.isShowing) context.showToast(R.string.package_list_load_failed)
    return@launch
  } finally {
    loading.dismiss()
  }
  if (items.isEmpty()) {
    context.showToast(R.string.lib_detail_permission_providers_empty)
  } else {
    activity?.launchLibReferencePage(
      refName = permissionName,
      refLabel = getString(R.string.lib_detail_permission_providers),
      refType = com.absinthe.libchecker.annotation.PROVIDER,
      refList = items.map { "${it.packageName}|${it.providerName}" }.toTypedArray()
    )
  }
}
