package com.absinthe.libchecker.domain.snapshot

enum class TrackSort { NAME, PACKAGE_NAME, INSTALL_TIME, UPDATE_TIME }

data class TrackOptions(
  val sort: TrackSort = TrackSort.NAME,
  val searchPackageName: Boolean = true,
  val showSystemApps: Boolean = true,
  val reverse: Boolean = false
)

interface SnapshotSettingsRepository {
  var trackOptions: TrackOptions
  val legacyDetail: Boolean
  fun setLegacyDetail(enabled: Boolean)
  var options: Int
  var autoRemoveThreshold: Int
  var keepRule: String
  val listDisplayOptions: SnapshotListDisplayOptions
}

data class SnapshotListDisplayOptions(
  val highlightDiffs: Boolean = false,
  val emphasizeDiffs: Boolean = false,
  val showUpdateTime: Boolean = false,
  val tintAbiLabels: Boolean = false,
  val useIecUnits: Boolean = false
)
