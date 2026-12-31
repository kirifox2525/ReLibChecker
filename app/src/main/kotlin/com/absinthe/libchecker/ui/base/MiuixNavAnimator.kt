package com.absinthe.libchecker.ui.base

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.View
import android.view.animation.AnimationUtils
import androidx.fragment.app.Fragment
import com.absinthe.libchecker.R

private const val MIUIX_NAV_DURATION_MS = 500L
private const val MIUIX_NAV_PARALLAX_RATIO = 0.25f

internal fun Fragment.createMiuixNavAnimator(nextAnim: Int): Animator? {
  val target = view ?: return null
  val context = context ?: return null
  val containerWidth = (target.parent as? View)?.width?.takeIf { it > 0 }
    ?: resources.displayMetrics.widthPixels
  val width = containerWidth.toFloat()
  val sign = if (target.layoutDirection == View.LAYOUT_DIRECTION_RTL) -1f else 1f
  val interpolator = AnimationUtils.loadInterpolator(context, R.interpolator.miuix_nav_decelerate)

  val resetOnEnd: Boolean
  val animator: Animator = when (nextAnim) {
    R.anim.miuix_nav_enter -> {
      resetOnEnd = true
      val startX = width * sign
      target.translationX = startX
      ObjectAnimator.ofFloat(target, View.TRANSLATION_X, startX, 0f)
    }

    R.anim.miuix_nav_exit -> {
      resetOnEnd = true
      val endX = -width * MIUIX_NAV_PARALLAX_RATIO * sign
      AnimatorSet().apply {
        playTogether(
          ObjectAnimator.ofFloat(target, View.TRANSLATION_X, 0f, endX),
          ObjectAnimator.ofFloat(target, View.ALPHA, 1f, 0.9f)
        )
      }
    }

    R.anim.miuix_nav_pop_enter -> {
      resetOnEnd = true
      val startX = -width * MIUIX_NAV_PARALLAX_RATIO * sign
      target.translationX = startX
      target.alpha = 0.9f
      AnimatorSet().apply {
        playTogether(
          ObjectAnimator.ofFloat(target, View.TRANSLATION_X, startX, 0f),
          ObjectAnimator.ofFloat(target, View.ALPHA, 0.9f, 1f)
        )
      }
    }

    R.anim.miuix_nav_pop_exit -> {
      resetOnEnd = false
      val endX = width * sign
      ObjectAnimator.ofFloat(target, View.TRANSLATION_X, 0f, endX)
    }

    else -> return null
  }

  animator.duration = MIUIX_NAV_DURATION_MS
  animator.interpolator = interpolator
  animator.addListener(object : AnimatorListenerAdapter() {
    override fun onAnimationEnd(animation: Animator) {
      if (resetOnEnd) {
        target.translationX = 0f
        target.alpha = 1f
      }
    }

    override fun onAnimationCancel(animation: Animator) {
      target.translationX = 0f
      target.alpha = 1f
    }
  })
  return animator
}
