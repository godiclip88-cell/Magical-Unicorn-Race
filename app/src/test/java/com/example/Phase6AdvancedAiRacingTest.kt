package com.example

import com.example.game.ai.AiDecisionInput
import com.example.game.ai.AiDecisionOutput
import com.example.game.ai.AiDifficultyProfile
import com.example.game.ai.AiPersonality
import com.example.game.ai.AiRacingController
import com.example.game.ai.AiTrackConstants
import com.example.game.ai.RaceFairness
import com.example.game.ai.RaceFinishGuard
import com.example.game.engine.ChampionshipProgression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class Phase6AdvancedAiRacingTest {

  private fun baseInput(
    personality: AiPersonality = AiPersonality.BALANCED,
    difficulty: AiDifficultyProfile = AiDifficultyProfile.ROYAL
  ): AiDecisionInput {
    val inp = AiDecisionInput(maxCompetitors = 6, maxObstacles = 12, maxBoostPads = 8)
    inp.competitorId = "ai_test"
    inp.personality = personality
    inp.difficulty = difficulty
    inp.rank = 3
    inp.totalRacers = 6
    inp.distance = 400f
    inp.trackLength = 1800f
    inp.trackDifficultyFactor = 1.15f
    inp.laneX = 0f
    inp.targetLaneX = 0f
    inp.speed = 28f
    inp.maxSpeed = 30f
    inp.stamina = 85f
    inp.maxStamina = 100f
    inp.isBoosting = false
    inp.isFlying = false
    inp.isWinged = false
    inp.boostCooldown = 0f
    inp.laneChangeCooldown = 0f
    inp.rngState = 42
    return inp
  }

  @Test
  fun personalitiesProduceDistinctDecisionTendencies() {
    val ctrl = AiRacingController()
    val out = AiDecisionOutput()

    // Rival 14m ahead in same lane: Aggressive should initiate overtake & boost; Defensive holds line
    val aggIn = baseInput(AiPersonality.AGGRESSIVE, AiDifficultyProfile.ROYAL).apply {
      stamina = 60f
      competitors[0].set("r1", 414f, 0f, 0f, 26f, false, false)
      competitorCount = 1
    }
    ctrl.evaluate(aggIn, out)
    assertTrue("Aggressive should overtake or boost when trailing rival 14m ahead", out.laneSwitched || out.shouldBoost)

    val defIn = baseInput(AiPersonality.DEFENSIVE, AiDifficultyProfile.ROYAL).apply {
      stamina = 60f
      competitors[0].set("r1", 414f, 0f, 0f, 26f, false, false)
      competitorCount = 1
    }
    ctrl.evaluate(defIn, out)
    assertFalse("Defensive should avoid risky low-stamina boost", out.shouldBoost)
    assertFalse("Defensive should hold line when rival is beyond defensive trigger gap", out.laneSwitched)

    // Speed-focused should seek a nearby clear boost pad more readily than Defensive
    val spdIn = baseInput(AiPersonality.SPEED_FOCUSED, AiDifficultyProfile.ROYAL).apply {
      boostPads[0].set(416f, 2.2f, true)
      boostPadCount = 1
      stamina = 90f
    }
    ctrl.evaluate(spdIn, out)
    assertEquals(2.2f, out.targetLaneX, 0.01f)
    assertTrue("Speed-focused should use boost efficiently on clear track with high stamina", out.shouldBoost)

    // Balanced adapts: conserves while leading far from finish at moderate stamina, pushes when trailing
    val balLead = baseInput(AiPersonality.BALANCED, AiDifficultyProfile.ROYAL).apply {
      rank = 1
      stamina = 65f
      distance = 500f
    }
    ctrl.evaluate(balLead, out)
    assertFalse("Balanced should conserve stamina while comfortably leading mid-race", out.shouldBoost)

    val balChase = baseInput(AiPersonality.BALANCED, AiDifficultyProfile.ROYAL).apply {
      rank = 5
      stamina = 65f
      distance = 1650f // near finish sprint
    }
    ctrl.evaluate(balChase, out)
    assertTrue("Balanced should boost on finish-line sprint", out.shouldBoost)
  }

  @Test
  fun aiSelectsAvailableClearLaneAroundObstacle() {
    val ctrl = AiRacingController()
    val out = AiDecisionOutput()
    val inp = baseInput(AiPersonality.BALANCED, AiDifficultyProfile.ROYAL).apply {
      targetLaneX = 0f
      laneX = 0f
      obstacles[0].set(412f, 0f, true)
      obstacleCount = 1
    }
    ctrl.evaluate(inp, out)
    assertTrue("AI should switch lanes to avoid obstacle straight ahead", out.laneSwitched)
    assertTrue("Selected lane must stay safely away from obstacle at 0f", abs(out.targetLaneX) >= 2.0f)
    assertEquals("avoid_obstacle", out.reason)
  }

  @Test
  fun aiAvoidsOccupiedLanesWhenOvertaking() {
    val ctrl = AiRacingController()
    val out = AiDecisionOutput()
    val inp = baseInput(AiPersonality.AGGRESSIVE, AiDifficultyProfile.ROYAL).apply {
      targetLaneX = 0f
      laneX = 0f
      // Rival straight ahead in center + rivals blocking left lanes (-2.2, -4.4)
      competitors[0].set("ahead", 406f, 0f, 0f, 24f, false, false)
      competitors[1].set("left_inner", 403f, -2.2f, -2.2f, 28f, false, false)
      competitors[2].set("left_outer", 403f, -4.4f, -4.4f, 28f, false, false)
      competitorCount = 3
    }
    ctrl.evaluate(inp, out)
    assertTrue("AI must choose an unoccupied right lane (+2.2 or +4.4)", out.targetLaneX >= 2.0f)
    assertNotEquals(0f, out.targetLaneX, 0.1f)
  }

  @Test
  fun aiDoesNotSwitchLanesUnnecessarilyOnClearTrack() {
    val ctrl = AiRacingController()
    val out = AiDecisionOutput()
    val inp = baseInput(AiPersonality.DEFENSIVE, AiDifficultyProfile.ROYAL).apply {
      targetLaneX = 0f
      laneX = 0f
    }
    ctrl.evaluate(inp, out)
    assertFalse("AI should hold clean center line without obstacles or rivals", out.laneSwitched)
    assertEquals(0f, out.targetLaneX, 0.001f)

    // Even with a mild boost pad temptation, active laneChangeCooldown prevents jittery switching
    val cooled = baseInput(AiPersonality.AGGRESSIVE, AiDifficultyProfile.ROYAL).apply {
      targetLaneX = 0f
      laneX = 0f
      laneChangeCooldown = 0.8f
      boostPads[0].set(420f, 2.2f, true)
      boostPadCount = 1
    }
    ctrl.evaluate(cooled, out)
    assertFalse("Cooldown must block non-emergency lane weaving", out.laneSwitched)
  }

  @Test
  fun aiBoostDecisionsRespectStaminaAndCooldown() {
    val ctrl = AiRacingController()
    val out = AiDecisionOutput()

    // Insufficient stamina -> never boost
    val lowStam = baseInput(AiPersonality.AGGRESSIVE, AiDifficultyProfile.ROYAL).apply {
      stamina = 15f
      distance = 1700f // even in final sprint
    }
    ctrl.evaluate(lowStam, out)
    assertFalse("AI must never boost with low stamina", out.shouldBoost)

    // Active boost cooldown -> never continuous boost
    val onCooldown = baseInput(AiPersonality.SPEED_FOCUSED, AiDifficultyProfile.ROYAL).apply {
      stamina = 100f
      boostCooldown = 1.5f
    }
    ctrl.evaluate(onCooldown, out)
    assertFalse("AI must respect boost cooldown to prevent continuous boosting", out.shouldBoost)

    // Already boosting -> do not re-trigger
    val alreadyBoosting = baseInput(AiPersonality.AGGRESSIVE, AiDifficultyProfile.ROYAL).apply {
      stamina = 95f
      isBoosting = true
    }
    ctrl.evaluate(alreadyBoosting, out)
    assertFalse(out.shouldBoost)

    // Obstacle directly ahead -> do not blindly boost into hazard
    val blocked = baseInput(AiPersonality.SPEED_FOCUSED, AiDifficultyProfile.ROYAL).apply {
      stamina = 100f
      obstacles[0].set(410f, 0f, true)
      obstacles[1].set(410f, -2.2f, true)
      obstacles[2].set(410f, 2.2f, true)
      obstacles[3].set(410f, -4.4f, true)
      obstacles[4].set(410f, 4.4f, true)
      obstacleCount = 5
    }
    ctrl.evaluate(blocked, out)
    assertFalse("AI must not trigger boost into a blocked lane", out.shouldBoost)
  }

  @Test
  fun difficultyScalingIsMonotonicAndMatchesChampionshipTiers() {
    val profiles = AiDifficultyProfile.allProfiles
    assertEquals(5, profiles.size)
    assertEquals(ChampionshipProgression.tiers.size, profiles.size)

    for (i in profiles.indices) {
      val tier = ChampionshipProgression.tiers[i]
      val profile = profiles[i]
      assertEquals(tier.id, profile.tierId)
      assertEquals(tier.aiStrengthScale, profile.aiStrengthScale, 0.0001f)
      if (i > 0) {
        val prev = profiles[i - 1]
        assertTrue(profile.aiStrengthScale > prev.aiStrengthScale)
        assertTrue(profile.tacticalEfficiency > prev.tacticalEfficiency)
        assertTrue(profile.overtakeSkill > prev.overtakeSkill)
        assertTrue(profile.boostDiscipline > prev.boostDiscipline)
        assertTrue(profile.hazardLookaheadMeters > prev.hazardLookaheadMeters)
        assertTrue(profile.minDecisionIntervalSec < prev.minDecisionIntervalSec)
        assertTrue(profile.hesitationChance <= prev.hesitationChance)
      }
    }
  }

  @Test
  fun aiDecisionsRemainWithinValidGameplayLimits() {
    val ctrl = AiRacingController()
    val out = AiDecisionOutput()
    for (p in AiPersonality.values()) {
      for (d in AiDifficultyProfile.allProfiles) {
        val inp = baseInput(p, d).apply {
          targetLaneX = -4.4f
          laneX = -4.4f
          stamina = 95f
          obstacles[0].set(408f, -4.4f, true)
          obstacleCount = 1
        }
        ctrl.evaluate(inp, out)
        assertTrue("targetLaneX out of bounds: ${out.targetLaneX}", out.targetLaneX in -AiTrackConstants.TRACK_SAFE_HALF_WIDTH..AiTrackConstants.TRACK_SAFE_HALF_WIDTH)
        assertTrue("nextDecisionIntervalSec must be positive", out.nextDecisionIntervalSec > 0f && out.nextDecisionIntervalSec.isFinite())
        assertTrue("boostDurationSec must be non-negative and finite", out.boostDurationSec >= 0f && out.boostDurationSec <= 2.25f)
        assertTrue("laneChangeCooldownSec must be non-negative", out.nextLaneChangeCooldownSec >= 0f)
        assertTrue("boostCooldownSec must be non-negative", out.nextBoostCooldownSec >= 0f)
      }
    }
  }

  @Test
  fun raceResultsUseInterpolatedFinishTimesAndStableSimultaneousOrdering() {
    // Sub-frame crossing interpolation
    val tFast = RaceFairness.computeCrossingTime(
      prevDistance = 1796f,
      newDistance = 1804f,
      trackLength = 1800f,
      prevTime = 60.0f,
      newTime = 60.2f
    )
    assertEquals(60.1f, tFast, 0.0005f)

    // Simultaneous finishers resolve deterministically by competitorId
    val entries = RaceFairness.buildFinishEntries(
      snapshots = listOf(
        RaceFairness.RacerSimSnapshot("ai_2", "Maya", "Celeste", false, true, 61.50f, 1802f, 30f, 30f),
        RaceFairness.RacerSimSnapshot("ai_1", "Luna", "Storm", false, true, 61.50f, 1802f, 30f, 30f),
        RaceFairness.RacerSimSnapshot("player", "Aria", "Pearl Rose", true, true, 61.10f, 1804f, 31f, 31f),
        RaceFairness.RacerSimSnapshot("ai_3", "Zara", "Aurora", false, false, 0f, 1750f, 29f, 30f),
        RaceFairness.RacerSimSnapshot("ai_4", "Sofia", "Comet", false, false, 0f, 1720f, 28f, 30f)
      ),
      trackLength = 1800f,
      raceClockSec = 61.50f
    )

    assertEquals(listOf("player", "ai_1", "ai_2", "ai_3", "ai_4"), entries.map { it.competitorId })
    assertEquals(listOf(1, 2, 3, 4, 5), entries.map { it.rank })
    assertEquals(61.10f, entries[0].finishTime, 0.0005f)
    assertTrue("Unfinished racer estimated time must exceed race clock", entries[3].finishTime > 61.50f)
    assertTrue("Further-behind racer must finish later", entries[4].finishTime > entries[3].finishTime)
  }

  @Test
  fun duplicateFinishEventsAreRejectedPerRaceSession() {
    val guard = RaceFinishGuard()
    val s1 = guard.startNewRace()

    assertTrue(guard.tryRecordRacerFinish("player", 59.42f))
    assertFalse("Duplicate crossing for same racer must be rejected", guard.tryRecordRacerFinish("player", 60.10f))
    assertEquals(59.42f, guard.recordedTimeFor("player")!!, 0.0001f)

    assertTrue(guard.tryEmitPlayerFinish(s1))
    assertFalse("Duplicate player finish emission must be rejected", guard.tryEmitPlayerFinish(s1))

    // Starting a new race cleanly resets the guard and invalidates old session IDs
    val s2 = guard.startNewRace()
    assertNotEquals(s1, s2)
    assertFalse("Stale session emission must be rejected", guard.tryEmitPlayerFinish(s1))
    assertTrue(guard.tryRecordRacerFinish("player", 58.11f))
    assertTrue(guard.tryEmitPlayerFinish(s2))
  }
}
