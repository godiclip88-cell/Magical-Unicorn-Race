package com.example.game.ai

import com.example.game.model.RacerFinishEntry

/**
 * Pure-JVM race fairness, exact finish-line crossing interpolation,
 * deterministic simultaneous-finish ordering, and duplicate-finish protection.
 */
object RaceFairness {
  /**
   * Computes exact interpolated crossing timestamp within [prevTime, newTime]
   * when a racer transitions from [prevDistance] (< [trackLength]) to [newDistance] (>= [trackLength]).
   */
  fun computeCrossingTime(
    prevDistance: Float,
    newDistance: Float,
    trackLength: Float,
    prevTime: Float,
    newTime: Float
  ): Float {
    val safePrevTime = prevTime.coerceAtLeast(0f)
    val safeNewTime = newTime.coerceAtLeast(safePrevTime)
    if (newDistance <= prevDistance) return safeNewTime
    val fraction = ((trackLength - prevDistance) / (newDistance - prevDistance)).coerceIn(0f, 1f)
    return safePrevTime + (safeNewTime - safePrevTime) * fraction
  }

  /**
   * Compares two racers deterministically:
   * 1. Finished racers always precede unfinished racers.
   * 2. Among finished racers: lower finish time wins; exact ties break stably by competitorId.
   * 3. Among unfinished racers: greater distance leads; exact ties break stably by competitorId.
   */
  fun compareRacers(
    aFinished: Boolean,
    aFinishTime: Float,
    aDistance: Float,
    aId: String,
    bFinished: Boolean,
    bFinishTime: Float,
    bDistance: Float,
    bId: String
  ): Int {
    if (aFinished && bFinished) {
      val tCmp = aFinishTime.compareTo(bFinishTime)
      return if (tCmp != 0) tCmp else aId.compareTo(bId)
    }
    if (aFinished) return -1
    if (bFinished) return 1
    val dCmp = bDistance.compareTo(aDistance)
    return if (dCmp != 0) dCmp else aId.compareTo(bId)
  }

  /**
   * Builds a strictly sorted, fair finish list directly from actual simulation state.
   * Finished racers retain their exact recorded finish times; racers still on track
   * receive a monotonic projected time derived from remaining distance and effective speed.
   */
  data class RacerSimSnapshot(
    val competitorId: String,
    val displayName: String,
    val unicornName: String,
    val isPlayer: Boolean,
    val finished: Boolean,
    val finishTime: Float,
    val distance: Float,
    val currentSpeed: Float,
    val maxSpeed: Float
  )

  fun buildFinishEntries(
    snapshots: List<RacerSimSnapshot>,
    trackLength: Float,
    raceClockSec: Float
  ): List<RacerFinishEntry> {
    val ordered = snapshots.sortedWith { a, b ->
      compareRacers(
        a.finished, a.finishTime, a.distance, a.competitorId,
        b.finished, b.finishTime, b.distance, b.competitorId
      )
    }
    var lastTime = 0f
    return ordered.mapIndexed { idx, s ->
      val actualOrEst = if (s.finished) {
        s.finishTime.coerceAtLeast(0.01f)
      } else {
        val rem = (trackLength - s.distance).coerceAtLeast(0.5f)
        val effSpeed = maxOf(s.currentSpeed * 0.6f + s.maxSpeed * 0.4f, 18f)
        raceClockSec + (rem / effSpeed)
      }
      // Guarantee non-decreasing timestamps consistent with final rank order
      val fairTime = if (idx == 0) actualOrEst else maxOf(actualOrEst, lastTime + 0.0001f)
      lastTime = fairTime
      RacerFinishEntry(
        competitorId = s.competitorId,
        name = s.displayName,
        unicornName = s.unicornName,
        isPlayer = s.isPlayer,
        rank = idx + 1,
        finishTime = if (s.finished) s.finishTime.coerceAtLeast(0.01f) else fairTime
      )
    }
  }
}

/**
 * Per-race idempotent finish guard rejecting duplicate racer crossings and
 * duplicate race-completion callbacks.
 */
class RaceFinishGuard {
  private var sessionId: Long = 0L
  private var playerFinishEmitted: Boolean = false
  private val recordedFinishTimes = HashMap<String, Float>(8)

  fun startNewRace(): Long {
    sessionId++
    playerFinishEmitted = false
    recordedFinishTimes.clear()
    return sessionId
  }

  /**
   * Returns true only on the first finish crossing for [competitorId] in the active race.
   */
  fun tryRecordRacerFinish(competitorId: String, finishTime: Float): Boolean {
    if (competitorId in recordedFinishTimes) return false
    recordedFinishTimes[competitorId] = finishTime
    return true
  }

  fun recordedTimeFor(competitorId: String): Float? = recordedFinishTimes[competitorId]

  /**
   * Returns true only once per race session for the given [forSessionId].
   */
  fun tryEmitPlayerFinish(forSessionId: Long): Boolean {
    if (forSessionId != sessionId || playerFinishEmitted) return false
    playerFinishEmitted = true
    return true
  }

  fun currentSessionId(): Long = sessionId
}
