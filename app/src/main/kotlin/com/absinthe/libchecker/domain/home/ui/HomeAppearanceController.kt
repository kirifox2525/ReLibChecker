package com.absinthe.libchecker.domain.home.ui

import android.view.View
import android.view.ViewGroup
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.absinthe.libchecker.databinding.ActivityMainBinding
import com.absinthe.libchecker.domain.settings.repository.AppearanceSettings
import com.absinthe.libchecker.domain.settings.repository.NavigationEffect
import com.absinthe.libchecker.utils.OsUtils
import com.absinthe.libchecker.view.app.BlurCoordinatorLayout
import com.absinthe.libchecker.view.app.FloatingBottomNavigationView
import com.absinthe.libchecker.view.app.HomeNavigationHost
import com.absinthe.libchecker.view.app.InvalidatingHideBottomViewOnScrollBehavior

internal class HomeAppearanceController(
  private val binding: ActivityMainBinding,
  initial: AppearanceSettings,
  initialSidebarExpanded: Boolean = false
) {
  private var effect = initial.navigationEffect
  private var appliedBlur = initial.effectiveBlurEnabled
  private var appliedFloating = initial.isFloatingNavBar
  var imeController: HomeImeAnimationController? = null
    private set
  private var blurContainer: BlurCoordinatorLayout? = null

  @Suppress("DEPRECATION")
  private val navViewBehavior by lazy { InvalidatingHideBottomViewOnScrollBehavior { imeController?.miniActive != true } }
  val appBar = HomeAppBarController(binding) { blurContainer }
  val navigation = HomeFloatingNavigationController(
    binding,
    initiallyFloating = initial.isFloatingNavBar,
    initiallyExpanded = initialSidebarExpanded,
    backdrop = { blurContainer },
    refreshIme = { imeController?.refresh() },
    updateUnderlap = { appBar.updateAppbarContentUnderlap() }
  )

  fun attachBehavior(view: FloatingBottomNavigationView) {
    (view.layoutParams as CoordinatorLayout.LayoutParams).behavior = navViewBehavior
  }

  fun revealNavigation() {
    (binding.navView as? FloatingBottomNavigationView)?.let { navViewBehavior.slideUp(it, false) }
  }

  fun invalidateBackdrop() {
    blurContainer?.notifyBackdropChanged()
    blurContainer?.invalidate()
  }

  fun bind(navView: HomeNavigationHost) {
    // Apply floating nav bar config before blur design replaces the background with transparency.
    navigation.initFloatingNavBar(navView)
    imeController = HomeImeAnimationController(
      root = binding.root,
      navigation = navView,
      floatingEnabled = { navigation.floatingNavEnabled },
      revealNavigation = ::revealNavigation,
      invalidateBackdrop = ::invalidateBackdrop
    )
    // Apply blur config last so it wins over the behavior/background setup above.
    setBlurDesignEnabled(appliedBlur)
    applyNavigationEffect()
  }

  private fun applyNavigationEffect() {
    if (!OsUtils.atLeastT()) return
    val container = blurContainer ?: return
    val effective = effect ?: NavigationEffect.GLASS
    container.glassBackdropActive = true
    container.setNavigationEffect(effective != NavigationEffect.OFF, effective == NavigationEffect.GLASS)
    navigation.updateBackdrop(effective)
  }

  fun applySettings(settings: AppearanceSettings) {
    if (appliedFloating != settings.isFloatingNavBar) {
      appliedFloating = settings.isFloatingNavBar
      navigation.setFloatingNavBarEnabled(appliedFloating)
    }
    if (effect != settings.navigationEffect) {
      effect = settings.navigationEffect
      applyNavigationEffect()
    }
    val nextBlur = settings.effectiveBlurEnabled
    if (appliedBlur != nextBlur) {
      appliedBlur = nextBlur
      setBlurDesignEnabled(appliedBlur)
    }
  }

  fun dispose() {
    navigation.dispose()
    imeController?.dispose()
    appBar.dispose()
  }

  fun showNavigationView() {
    if (imeController?.miniActive == true) return
    (binding.navView as? FloatingBottomNavigationView)?.let { navViewBehavior.slideUp(it) }
  }

  fun hideNavigationView() {
    if (imeController?.miniActive == true) return
    (binding.navView as? FloatingBottomNavigationView)?.let { navViewBehavior.slideDown(it) }
  }

  fun setBlurDesignEnabled(enabled: Boolean) {
    val finishLayoutTransition = appBar.prepareBlurTransition()
    val contentUnderlaps = appBar.isListItemUnderAppbar()
    val container = installBlurContainer()
    container?.setAppbarContentUnderlap(contentUnderlaps)
    if (container != null) navigation.prepareBlurChange(container)
    if (!enabled && container != null) {
      container.glassBackdropActive = true
      container.setBlurEnabled(false) transitionEnd@{
        if (blurContainer !== container) return@transitionEnd
        navigation.updateBackdrop(effect)
        finishLayoutTransition(true)
      }
      return
    }
    container?.glassBackdropActive = true
    container?.setBlurEnabled(enabled)
    navigation.updateBackdrop(effect)
    finishLayoutTransition(container != null)
  }

  internal fun appListVisibleBottom(list: View): Int = imeController?.visibleBottom(list) ?: list.height

  internal fun showAppListLight(color: Int, bottom: Boolean) {
    if (OsUtils.atLeastT()) blurContainer?.showEdgeLight(color, bottom) { imeController?.keyboardBottomInset ?: 0 }
  }

  internal fun clearAppListLight() {
    if (OsUtils.atLeastT()) blurContainer?.clearEdgeLight()
  }

  private fun installBlurContainer(): BlurCoordinatorLayout? {
    if (!OsUtils.atLeastT()) return null
    return blurContainer ?: BlurCoordinatorLayout(binding.root.context).also { container ->
      replaceMainContainer(binding.container, container)
      blurContainer = container
    }
  }

  private fun replaceMainContainer(from: ViewGroup, to: ViewGroup) {
    val parent = from.parent as? ViewGroup ?: return
    val index = parent.indexOfChild(from)
    to.id = from.id
    to.layoutParams = from.layoutParams
    to.setPaddingRelative(
      from.paddingStart,
      from.paddingTop,
      from.paddingEnd,
      from.paddingBottom
    )
    while (from.childCount > 0) {
      val child = from.getChildAt(0)
      from.removeViewAt(0)
      to.addView(child)
    }
    parent.removeViewAt(index)
    parent.addView(to, index)
    to.bringChildToFront(binding.appbar)
    if (binding.navView.parent === to) to.bringChildToFront(binding.navView)
  }
}
