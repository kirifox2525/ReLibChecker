package com.absinthe.libchecker.domain.snapshot.list.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SnapshotDecisionTest {
  @Test
  fun keepAndDropAreDeliveredOnceEvenWhenReentered() {
    val decision = SnapshotDecision()
    val results = mutableListOf<Boolean>()
    for (drop in listOf(false, true)) {
      decision.request("test") {
        assertEquals(null, decision.bridgeUri)
        results.add(it)
        decision.resolve(!it)
      }
      decision.resolve(drop)
      decision.resolve(!drop)
    }
    assertEquals(listOf(false, true), results)
  }

  @Test
  fun cancellationDoesNotCaptureOrBlockTheNextRequest() {
    val decision = SnapshotDecision()
    decision.request("test") { error("Cancelled capture") }
    decision.cancel()
    decision.resolve(true)
    var result: Boolean? = null
    decision.request("test") { result = it }
    decision.resolve(false)
    assertEquals(false, result)
  }
}
