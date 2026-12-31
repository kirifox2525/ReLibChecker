package com.absinthe.libchecker.domain.snapshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.absinthe.libchecker.R
import com.absinthe.libchecker.domain.snapshot.model.SnapshotPackageIconSource
import com.absinthe.libchecker.ui.components.AppIcon

@Composable
internal fun SnapshotAppIcon(source: SnapshotPackageIconSource?, modifier: Modifier = Modifier) {
  val model = (source as? SnapshotPackageIconSource.InstalledPackage)?.packageInfo
  AppIcon(model ?: R.drawable.ic_icon_blueprint, modifier = modifier)
}
