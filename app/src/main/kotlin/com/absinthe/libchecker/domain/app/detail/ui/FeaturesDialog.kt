package com.absinthe.libchecker.domain.app.detail.ui

import android.content.Context
import android.graphics.drawable.Drawable
import android.text.Html
import android.text.style.ImageSpan
import android.widget.ImageView
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp as composeDp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.inSpans
import androidx.fragment.app.FragmentActivity
import com.absinthe.libchecker.R
import com.absinthe.libchecker.constant.Constants
import com.absinthe.libchecker.domain.app.detail.feature.FeatureDialogSpec
import com.absinthe.libchecker.domain.app.detail.feature.FeatureDialogTitleLabel
import com.absinthe.libchecker.domain.app.detail.navigation.EXTRA_PACKAGE_NAME
import com.absinthe.libchecker.domain.app.detail.ui.dialog.AppBundleBottomSheetDialogFragment
import com.absinthe.libchecker.domain.app.detail.ui.dialog.AppBundleSheetPosition
import com.absinthe.libchecker.domain.app.detail.ui.dialog.AppInstallSourceBSDFragment
import com.absinthe.libchecker.domain.app.detail.ui.dialog.detailMessage
import com.absinthe.libchecker.ui.theme.LcSize
import com.absinthe.libchecker.utils.Telemetry
import com.absinthe.libchecker.utils.UiUtils
import com.absinthe.libchecker.utils.extensions.copyToClipboard
import com.absinthe.libchecker.utils.extensions.dp
import com.absinthe.libchecker.utils.extensions.putArguments
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

object FeaturesDialog {

  internal fun showSplitApksDialog(activity: FragmentActivity, source: String?, position: AppBundleSheetPosition? = null) {
    AppBundleBottomSheetDialogFragment.forPosition(position).showForSource(activity, source)
  }

  fun show(context: FragmentActivity, spec: FeatureDialogSpec) {
    val icon = spec.iconTint?.let {
      UiUtils.changeDrawableColor(context, spec.iconRes, it)
    } ?: requireNotNull(AppCompatResources.getDrawable(context, spec.iconRes))
    val message = buildSpannedString {
      spec.subtitleEntries?.forEach { entry ->
        if (isNotEmpty()) append(", ")
        bold { append(entry.label.resolve(context)) }
        entry.value?.let {
          append(" ")
          append(it)
        }
      }
      spec.messageRes?.let { messageRes ->
        if (isNotEmpty()) append("\n\n")
        append(Html.fromHtml(context.getString(messageRes), Html.FROM_HTML_MODE_COMPACT))
      }
      spec.items?.forEach { item ->
        if (isNotEmpty()) append("\n\n")
        spec.itemIconRes?.let { res ->
          context.getDrawable(res)?.let { itemIcon ->
            itemIcon.setBounds(0, 0, 16.dp, 16.dp)
            inSpans(ImageSpan(itemIcon, ImageSpan.ALIGN_BASELINE)) { append("\uFFFC") }
            append(" ")
          }
        }
        bold { append(item.label.resolve(context)) }
        append("\n")
        append(item.value ?: context.getString(R.string.lib_permission_description_not_provided))
      }
    }
    val title = spec.titleEntries?.joinToString(", ") { entry ->
      "${entry.label.resolve(context)} ${entry.value.orEmpty()}"
    } ?: context.getString(spec.titleRes)
    val dialog = context.detailMessage(title, message, icon, spec.sourceUrl)
    (context as? BaseAppDetailActivity)?.bindFeatureDialog(dialog)
    Telemetry.recordEvent(
      Constants.Event.FEATURE_DIALOG,
      mapOf(Telemetry.Param.CONTENT to context.getString(spec.titleRes))
    )
  }

  private fun FeatureDialogTitleLabel.resolve(context: Context): String {
    return when (this) {
      is FeatureDialogTitleLabel.Resource -> context.getString(res)
      is FeatureDialogTitleLabel.Text -> value
    }
  }

  fun showAppInstallSourceDialog(activity: FragmentActivity, packageName: String) {
    AppInstallSourceBSDFragment()
      .putArguments(EXTRA_PACKAGE_NAME to packageName)
      .show(activity.supportFragmentManager, AppInstallSourceBSDFragment::class.java.name)
  }

  fun showAppIconsDialog(context: FragmentActivity, drawables: List<Drawable>, isFirstMonochrome: Boolean) {
    val dialogDrawables = drawables.map { drawable ->
      drawable.constantState?.newDrawable(context.resources)?.mutate() ?: drawable
    }
    val titleRes = R.string.dialog_themed_and_alternative_app_icons
    val title = context.getString(titleRes)
    val dialog = context.detailMessage(title, "", null) {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.composeDp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(12.composeDp)
      ) {
        dialogDrawables.forEachIndexed { index, drawable ->
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AndroidView(
              factory = { ctx ->
                ImageView(ctx).apply {
                  setImageDrawable(drawable)
                  contentDescription = title
                  setOnLongClickListener {
                    copyToClipboard()
                    true
                  }
                }
              },
              modifier = Modifier.size(LcSize.listIcon)
            )
            if (isFirstMonochrome && index == 0) {
              Badge { Text(context.getString(R.string.dialog_themed), color = MiuixTheme.colorScheme.onError) }
            }
          }
        }
      }
    }
    (context as? BaseAppDetailActivity)?.bindFeatureDialog(dialog)
    Telemetry.recordEvent(
      Constants.Event.FEATURE_DIALOG,
      mapOf(Telemetry.Param.CONTENT to context.getString(titleRes))
    )
  }
}
