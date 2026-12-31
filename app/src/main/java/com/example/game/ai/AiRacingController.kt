package com.example.game.ai

import kotlin.math.abs

/**
 * Deterministic, pure-JVM tactical AI racing controller.
 *
 * Allocates zero objects during [evaluate] by operating on caller-owned
 * [AiDecisionInput] / [AiDecisionOutput] and internal fixed-size scratch arrays.
 * Evaluates position, rival gaps, finish-line distance, lane occupancy, stamina,
 * boost cooldown, track difficulty, obstacles/hazards, boost pads, and
 * [AiDifficultyProfile].
 */
class AiRacingController {
  private val lanes = AiTrackConstants.CANONICAL_LANES
  private val laneScores = FloatArray(lanes.size)
  private val laneBlockedByObs = BooleanArray(lanes.size)
  private val laneOccupiedByRacer = BooleanArray(lanes.size)
  private val laneObstacleRisk = FloatArray(lanes.size)

  fun evaluate(input: AiDecisionInput, out: AiDecisionOutput) {
    val profile = input.personality
    val diff = input.difficulty
    val distanceToFinish = (input.trackLength - input.distance).coerceAtLeast(0f)
    val staminaRatio = if (input.maxStamina > 0f) (input.stamina / input.maxStamina).coerceIn(0f, 1f) else 0f
    val posFraction = if (input.totalRacers > 1) {
      ((input.rank - 1).toFloat() / (input.totalRacers - 1).toFloat()).coerceIn(0f, 1f)
    } else {
      0f
    }

    var rng = input.rngState
    fun nextUnitFloat(): Float {
      rng = rng * 1664525 + 1013904223
      return ((rng ushr 8) and 0xFFFFFF) / 16777216f
    }

    // 1. Identify nearest rival directly ahead in current lane and closest rival overall ahead
    var rivalAheadSameLaneGap = Float.MAX_VALUE
    var rivalAheadSameLaneSpeed = input.speed
    var nearestRivalAheadGap = Float.MAX_VALUE
    var rivalRightBehind = false

    for (i in 0 until input.competitorCount) {
      val c = input.competitors[i]
      if (c.finished) continue
      val dz = c.distance - input.distance
      val dxCurrent = abs(c.laneX - input.targetLaneX)
      if (dz > 0f && dz < nearestRivalAheadGap) {
        nearestRivalAheadGap = dz
      }
      if (dz > 0.2f && dz < rivalAheadSameLaneGap && dxCurrent < AiTrackConstants.RACER_OCCUPANCY_LAT_GAP) {
        rivalAheadSameLaneGap = dz
        rivalAheadSameLaneSpeed = c.speed
      }
      if (dz < -0.5f && dz > -7.5f && abs(c.laneX - input.laneX) < 1.9f) {
        rivalRightBehind = true
      }
    }

    // 2. Score all 5 canonical lanes
    val obsLookahead = diff.hazardLookaheadMeters * (0.92f + 0.08f * input.trackDifficultyFactor)
    val padLookahead = diff.boostPadLookaheadMeters
    val currentLaneIdx = nearestLaneIndex(input.targetLaneX)
    var currentLaneImmediateDanger = false

    for (li in lanes.indices) {
      val candX = lanes[li]
      var score = 0f
      var blockedObs = false
      var occupied = false
      var obsRisk = 0f

      // 2a. Obstacle hazard evaluation (bypassed while flying safely above ground hazards)
      if (!input.isFlying) {
        for (oi in 0 until input.obstacleCount) {
          val obs = input.obstacles[oi]
          if (!obs.active) continue
          val dz = obs.distance - input.distance
          if (dz < -1.0f || dz > obsLookahead) continue
          val dx = abs(obs.laneX - candX)
          if (dx < AiTrackConstants.OBSTACLE_HIT_HALF_WIDTH) {
            val urgency = (1f - (dz / obsLookahead)).coerceIn(0.1f, 1f)
            obsRisk += urgency * profile.safetyMarginWeight
            if (dz < obsLookahead * 0.65f) {
              blockedObs = true
            }
          }
        }
      }

      // 2b. Competitor lane occupancy check (never intentionally pick an occupied lane)
      for (ci in 0 until input.competitorCount) {
        val c = input.competitors[ci]
        if (c.finished || c.isFlying != input.isFlying) continue
        val dz = c.distance - input.distance
        if (dz > -AiTrackConstants.RACER_OCCUPANCY_BEHIND_GAP && dz < AiTrackConstants.RACER_OCCUPANCY_AHEAD_GAP) {
          val dxCurr = abs(c.laneX - candX)
          val dxTgt = abs(c.targetLaneX - candX)
          if (dxCurr < AiTrackConstants.RACER_OCCUPANCY_LAT_GAP || dxTgt < AiTrackConstants.RACER_OCCUPANCY_LAT_GAP * 0.85f) {
            occupied = true
            val proximity = if (dz >= 0f) {
              (1f - dz / AiTrackConstants.RACER_OCCUPANCY_AHEAD_GAP).coerceIn(0.15f, 1f)
            } else {
              0.45f
            }
            score -= (5.5f + proximity * 4.0f) * profile.safetyMarginWeight
          }
        }
      }

      // 2c. Boost pad attraction (scaled by personality & difficulty discipline)
      for (pi in 0 until input.boostPadCount) {
        val pad = input.boostPads[pi]
        if (!pad.active) continue
        val dz = pad.distance - input.distance
        if (dz < 1.5f || dz > padLookahead) continue
        val dx = abs(pad.laneX - candX)
        if (dx < 1.9f && !blockedObs && !occupied) {
          val proximity = (1f - dz / padLookahead).coerceIn(0.1f, 1f)
          score += proximity * profile.boostPadSeekWeight * 1.45f * (0.55f + 0.45f * diff.tacticalEfficiency)
        }
      }

      // 2d. Hard hazard penalties vs clean passing corridor bonus
      if (obsRisk > 0f) {
        score -= obsRisk * (12.0f * (0.65f + 0.35f * diff.tacticalEfficiency))
      }
      if (blockedObs) {
        score -= 18.0f
      }
      if (rivalAheadSameLaneGap < profile.overtakeTriggerGap && !occupied && !blockedObs && li != currentLaneIdx) {
        val overtakeUrgency = (1f - rivalAheadSameLaneGap / profile.overtakeTriggerGap).coerceIn(0.15f, 1f)
        score += overtakeUrgency * profile.overtakeBonusWeight * (0.75f + 0.5f * posFraction) * diff.overtakeSkill
      }

      // 2e. Safe racing line return bias & anti-weaving switch penalty
      val lineDiff = abs(abs(candX) - profile.preferredLineAbs)
      score -= lineDiff * 0.22f
      val distFromCurrent = abs(candX - input.targetLaneX)
      if (li == currentLaneIdx) {
        score += (profile.laneSwitchHysteresis + diff.laneStabilityBonus)
      } else {
        score -= distFromCurrent * 0.16f
        // Discourage sudden multi-lane jumps unless avoiding hazard
        if (abs(li - currentLaneIdx) >= 2 && !blockedObs) {
          score -= 0.75f * profile.safetyMarginWeight
        }
      }

      // 2f. Subtle beginner hesitation noise (0 on Royal)
      if (diff.hesitationChance > 0f && !blockedObs) {
        score += (nextUnitFloat() - 0.5f) * (diff.hesitationChance * 3.0f)
      }

      laneScores[li] = score
      laneBlockedByObs[li] = blockedObs
      laneOccupiedByRacer[li] = occupied
      laneObstacleRisk[li] = obsRisk

      if (li == currentLaneIdx && (blockedObs || (occupied && rivalAheadSameLaneGap < 7.5f))) {
        currentLaneImmediateDanger = true
      }
    }

    // 3. Pick best lane with cooldown/hysteresis protection against jittery weaving
    var bestIdx = currentLaneIdx
    var bestScore = laneScores[currentLaneIdx]
    for (li in lanes.indices) {
      if (laneScores[li] > bestScore) {
        bestScore = laneScores[li]
        bestIdx = li
      }
    }

    val maySwitch = currentLaneImmediateDanger ||
      (input.laneChangeCooldown <= 0f && (bestScore - laneScores[currentLaneIdx]) > 0.65f)

    val chosenIdx = if (maySwitch) bestIdx else currentLaneIdx
    val targetLaneX = lanes[chosenIdx].coerceIn(-AiTrackConstants.TRACK_SAFE_HALF_WIDTH, AiTrackConstants.TRACK_SAFE_HALF_WIDTH)
    val switched = chosenIdx != currentLaneIdx

    val reason = when {
      switched && laneBlockedByObs[currentLaneIdx] -> "avoid_obstacle"
      switched && rivalAheadSameLaneGap < profile.overtakeTriggerGap && !laneOccupiedByRacer[chosenIdx] -> "overtake"
      switched && laneOccupiedByRacer[currentLaneIdx] -> "avoid_racer"
      switched -> "racing_line"
      rivalRightBehind && profile == AiPersonality.DEFENSIVE -> "hold_line"
      else -> "cruise"
    }

    // 4. Boost & stamina strategy (respects cooldown, stamina floor, clear lane, position, finish sprint)
    val laneIsClearForBoost = !laneBlockedByObs[chosenIdx] && laneObstacleRisk[chosenIdx] < 0.35f
    val minStaminaRequired = (input.maxStamina * profile.boostMinStaminaRatio)
      .coerceAtLeast(AiTrackConstants.HARD_MIN_BOOST_STAMINA)
    val canStartBoost = !input.isBoosting &&
      !input.isFlying &&
      input.boostCooldown <= 0f &&
      input.padBoostTimer <= 0.1f &&
      input.stamina >= minStaminaRequired &&
      laneIsClearForBoost

    var shouldBoost = false
    var boostDuration = 0f
    var nextBoostCooldown = input.boostCooldown

    if (canStartBoost) {
      val nearFinishSprint = distanceToFinish <= AiTrackConstants.FINISH_SPRINT_DISTANCE && staminaRatio >= 0.42f
      val closingToPass = rivalAheadSameLaneGap < profile.overtakeTriggerGap && rivalAheadSameLaneSpeed <= input.speed * 1.08f
      val trailingUrgency = posFraction >= 0.4f && staminaRatio >= (profile.boostMinStaminaRatio + 0.08f)
      val fullEnergyEfficiency = staminaRatio >= 0.86f
      val leadingConservation = input.rank == 1 && distanceToFinish > 360f &&
        staminaRatio < (0.78f + profile.leadConservationBias * 0.18f)

      val wantsBoost = when (profile) {
        AiPersonality.AGGRESSIVE -> (closingToPass || nearFinishSprint || trailingUrgency || fullEnergyEfficiency) && !leadingConservation
        AiPersonality.SPEED_FOCUSED -> (fullEnergyEfficiency || nearFinishSprint || (staminaRatio >= 0.72f && !input.isSlowed)) && !leadingConservation
        AiPersonality.DEFENSIVE -> (nearFinishSprint || (fullEnergyEfficiency && !rivalRightBehind)) && !input.isSlowed
        AiPersonality.BALANCED -> (nearFinishSprint || closingToPass || (fullEnergyEfficiency && !leadingConservation))
      }

      if (wantsBoost) {
        val efficiencyRoll = nextUnitFloat()
        val fireChance = (0.55f + 0.45f * diff.boostDiscipline) * if (nearFinishSprint) 1.25f else 1.0f
        if (efficiencyRoll <= fireChance || nearFinishSprint) {
          shouldBoost = true
          // Duration scales safely within available stamina budget to avoid emptying completely
          val drainEstimate = 24f
          val reserveRatio = if (nearFinishSprint) 0.10f else 0.22f
          val usableStamina = (input.stamina - input.maxStamina * reserveRatio).coerceAtLeast(10f)
          val maxSafeDur = (usableStamina / drainEstimate).coerceIn(0.6f, 2.2f)
          boostDuration = (profile.boostBurstBaseSec * (0.82f + 0.28f * diff.boostDiscipline))
            .coerceIn(0.6f, maxSafeDur)
          nextBoostCooldown = (profile.boostCooldownBaseSec * (1.18f - 0.28f * diff.boostDiscipline))
            .coerceAtLeast(1.1f)
        }
      }
    }

    // 5. Strategic winged flight (clear hazards, mid-late overtake, finish sprint)
    val shouldFly = input.isWinged &&
      !input.isFlying &&
      input.flightCooldown <= 0f &&
      input.distance > 180f &&
      (laneBlockedByObs[currentLaneIdx] ||
        (distanceToFinish <= 240f && input.rank >= 2) ||
        (nearestRivalAheadGap < 18f && posFraction >= 0.4f && nextUnitFloat() < profile.flightAggression * diff.tacticalEfficiency))

    val span = (diff.maxDecisionIntervalSec - diff.minDecisionIntervalSec).coerceAtLeast(0f)
    out.targetLaneX = targetLaneX
    out.laneSwitched = switched
    out.shouldBoost = shouldBoost
    out.boostDurationSec = boostDuration
    out.shouldFly = shouldFly
    out.nextDecisionIntervalSec = diff.minDecisionIntervalSec + span * nextUnitFloat()
    out.nextLaneChangeCooldownSec = if (switched) {
      (0.55f + 0.45f * profile.laneSwitchHysteresis).coerceIn(0.45f, 1.35f)
    } else {
      input.laneChangeCooldown
    }
    out.nextBoostCooldownSec = nextBoostCooldown
    out.nextRngState = rng
    out.reason = reason
  }

  private fun nearestLaneIndex(laneX: Float): Int {
    var best = 0
    var bestDist = abs(lanes[0] - laneX)
    for (i in 1 until lanes.size) {
      val d = abs(lanes[i] - laneX)
      if (d < bestDist) {
        bestDist = d
        best = i
      }
    }
    return best
  }
}
