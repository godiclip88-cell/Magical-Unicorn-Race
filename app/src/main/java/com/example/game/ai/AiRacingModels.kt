package com.example.game.ai

/**
 * Pure-JVM, allocation-free data containers reused across AI evaluation ticks
 * to avoid per-frame GC churn on ~3 GB RAM mobile devices.
 */
object AiTrackConstants {
  val CANONICAL_LANES = floatArrayOf(-4.4f, -2.2f, 0.0f, 2.2f, 4.4f)
  const val TRACK_SAFE_HALF_WIDTH = 5.4f
  const val OBSTACLE_HIT_HALF_WIDTH = 1.95f
  const val RACER_OCCUPANCY_LAT_GAP = 1.85f
  const val RACER_OCCUPANCY_AHEAD_GAP = 11.5f
  const val RACER_OCCUPANCY_BEHIND_GAP = 4.2f
  const val HARD_MIN_BOOST_STAMINA = 12f
  const val FINISH_SPRINT_DISTANCE = 260f
}

/**
 * Reusable snapshot describing another racer on the track.
 */
class AiCompetitorSnapshot(
  var id: String = "",
  var distance: Float = 0f,
  var laneX: Float = 0f,
  var targetLaneX: Float = 0f,
  var speed: Float = 0f,
  var isFlying: Boolean = false,
  var finished: Boolean = false
) {
  fun set(
    id: String,
    distance: Float,
    laneX: Float,
    targetLaneX: Float,
    speed: Float,
    isFlying: Boolean,
    finished: Boolean
  ) {
    this.id = id
    this.distance = distance
    this.laneX = laneX
    this.targetLaneX = targetLaneX
    this.speed = speed
    this.isFlying = isFlying
    this.finished = finished
  }
}

/**
 * Reusable snapshot describing a track obstacle or boost pad.
 */
class AiTrackFeature(
  var distance: Float = 0f,
  var laneX: Float = 0f,
  var active: Boolean = true
) {
  fun set(distance: Float, laneX: Float, active: Boolean = true) {
    this.distance = distance
    this.laneX = laneX
    this.active = active
  }
}

/**
 * Mutable, reusable decision input populated before calling [AiRacingController.evaluate].
 */
class AiDecisionInput(
  maxCompetitors: Int = 6,
  maxObstacles: Int = 12,
  maxBoostPads: Int = 8
) {
  var competitorId: String = ""
  var personality: AiPersonality = AiPersonality.BALANCED
  var difficulty: AiDifficultyProfile = AiDifficultyProfile.ADVANCED
  var rank: Int = 1
  var totalRacers: Int = 6
  var distance: Float = 0f
  var trackLength: Float = 1800f
  var trackDifficultyFactor: Float = 1.0f // 1.0 Easy, 1.15 Medium, 1.3 Hard
  var laneX: Float = 0f
  var targetLaneX: Float = 0f
  var speed: Float = 0f
  var maxSpeed: Float = 30f
  var stamina: Float = 100f
  var maxStamina: Float = 100f
  var isBoosting: Boolean = false
  var isFlying: Boolean = false
  var isWinged: Boolean = false
  var isSlowed: Boolean = false
  var padBoostTimer: Float = 0f
  var boostCooldown: Float = 0f
  var flightCooldown: Float = 0f
  var laneChangeCooldown: Float = 0f
  var rngState: Int = 1337

  val competitors: Array<AiCompetitorSnapshot> = Array(maxCompetitors) { AiCompetitorSnapshot() }
  var competitorCount: Int = 0

  val obstacles: Array<AiTrackFeature> = Array(maxObstacles) { AiTrackFeature() }
  var obstacleCount: Int = 0

  val boostPads: Array<AiTrackFeature> = Array(maxBoostPads) { AiTrackFeature() }
  var boostPadCount: Int = 0

  fun clearFeatures() {
    competitorCount = 0
    obstacleCount = 0
    boostPadCount = 0
  }
}

/**
 * Mutable, reusable decision output populated by [AiRacingController.evaluate].
 */
class AiDecisionOutput {
  var targetLaneX: Float = 0f
  var laneSwitched: Boolean = false
  var shouldBoost: Boolean = false
  var boostDurationSec: Float = 0f
  var shouldFly: Boolean = false
  var nextDecisionIntervalSec: Float = 0.4f
  var nextLaneChangeCooldownSec: Float = 0f
  var nextBoostCooldownSec: Float = 0f
  var nextRngState: Int = 1337
  var reason: String = "cruise"
}
