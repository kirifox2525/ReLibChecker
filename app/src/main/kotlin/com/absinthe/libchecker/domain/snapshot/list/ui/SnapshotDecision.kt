package com.absinthe.libchecker.domain.snapshot.list.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class SnapshotDecision {
  var bridgeUri by mutableStateOf<String?>(null)
    private set

  private var pending: ((Boolean) -> Unit)? = null

  fun request(uri: String, action: (Boolean) -> Unit) {
    pending = action
    bridgeUri = uri
  }

  fun cancel() {
    bridgeUri = null
    pending = null
  }

  fun resolve(dropPrevious: Boolean) {
    val action = pending ?: return
    cancel()
    action(dropPrevious)
  }
}
