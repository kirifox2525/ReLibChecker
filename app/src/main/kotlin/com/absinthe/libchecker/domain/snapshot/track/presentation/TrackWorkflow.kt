package com.absinthe.libchecker.domain.snapshot.track.presentation

import android.content.pm.PackageManager
import com.absinthe.libchecker.database.entity.TrackItem
import com.absinthe.libchecker.domain.app.repository.InstalledAppRepository
import com.absinthe.libchecker.domain.snapshot.SnapshotRepository
import com.absinthe.libchecker.domain.snapshot.sync.SnapshotDiffCache
import com.absinthe.libchecker.domain.snapshot.track.model.TrackedAppListItem
import com.absinthe.libchecker.domain.snapshot.track.model.buildTrackedAppListItemDescription
import com.absinthe.libchecker.domain.snapshot.track.repository.SnapshotTrackChangeRepository
import com.absinthe.libchecker.utils.extensions.getAppName
import java.text.Collator

class TrackWorkflow(
  private val packageManager: PackageManager,
  private val installedAppRepository: InstalledAppRepository,
  private val snapshotRepository: SnapshotRepository,
  private val snapshotTrackChangeRepository: SnapshotTrackChangeRepository
) {
  val revisions = snapshotTrackChangeRepository.revisions

  suspend fun trackedPackages(): Set<String> = snapshotRepository.getTrackItems().mapTo(HashSet()) { it.packageName }

  fun getItems(): List<TrackedAppListItem> {
    val collator = Collator.getInstance()
    return installedAppRepository.getApplicationList()
      .asSequence()
      .map {
        val label = it.getAppName(packageManager).toString()
        TrackedAppListItem(
          packageInfo = it,
          label = label,
          packageName = it.packageName,
          description = buildTrackedAppListItemDescription(label, it.packageName)
        )
      }
      .sortedWith(compareBy<TrackedAppListItem, String>(collator) { it.label }.thenBy { it.packageName })
      .toList()
  }

  suspend fun setPackageTracked(packageName: String, tracked: Boolean) {
    SnapshotDiffCache.mutateInputs {
      val item = TrackItem(packageName)
      if (tracked) {
        snapshotRepository.insertTrackItem(item)
      } else {
        snapshotRepository.deleteTrackItem(item)
      }
      snapshotRepository.deleteSnapshotDiff(packageName)
      snapshotTrackChangeRepository.markChanged()
    }
  }
}
