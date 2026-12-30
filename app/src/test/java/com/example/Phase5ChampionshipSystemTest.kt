package com.example

import com.example.game.data.ChampionshipSerializer
import com.example.game.engine.EliminationLogic
import com.example.game.model.ChampionshipPhase
import com.example.game.model.GameCatalog
import com.example.game.model.RacerFinishEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM comprehensive unit tests verifying all 17 Phase 5 Royal Elimination Championship
 * rules, state transitions, tie-breakers, anti-duplication guards, reward idempotency,
 * and persistence round-trip recovery.
 */
class Phase5ChampionshipSystemTest {

  private fun newChamp(id: String = "champ_test_01") = EliminationLogic.createChampionship(
    tracks = listOf(
      GameCatalog.trackById("royal_garden"),
      GameCatalog.trackById("sakura_kingdom"),
      GameCatalog.trackById("royal_grand_arena")
    ),
    playerUnicorn = GameCatalog.unicorns.first(),
    playerRider = GameCatalog.riders.first(),
    playerCustomName = "Princess Aria",
    championshipId = id
  )

  @Test
  fun fullThreeRoundElimination6To5To4To3WithNoFourthRace() {
    var state = newChamp()

    // 1. Six participants enter Round 1 on 3 distinct tracks
    assertEquals(6, EliminationLogic.activeCompetitors(state).size)
    assertEquals(3, state.tracks.map { it.id }.toSet().size)
    assertEquals(1, state.currentRound)
    assertEquals(ChampionshipPhase.PARTICIPANTS, state.phase)

    state = EliminationLogic.openRoundIntro(state)
    assertEquals(ChampionshipPhase.ROUND_INTRO, state.phase)
    state = EliminationLogic.beginRoundRace(state)
    assertEquals(ChampionshipPhase.RACING, state.phase)

    // 2. Round 1: 6th place eliminated -> 5 advance
    val r1 = EliminationLogic.activeCompetitors(state).mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, rank = idx + 1, finishTime = 80f + idx * 1.5f)
    }
    val expectedOutR1 = r1.last().competitorId
    state = EliminationLogic.applyRoundResults(state, r1)
    assertEquals(expectedOutR1, state.lastRoundResult?.eliminated?.id)
    assertEquals(5, EliminationLogic.activeCompetitors(state).size)
    assertEquals(2, state.currentRound)
    assertFalse(state.isComplete)
    assertEquals(1, state.eliminationRecords.size)

    // 3. Round 2: 5 race -> 5th eliminated -> 4 advance
    val r2 = EliminationLogic.activeCompetitors(state).mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, rank = idx + 1, finishTime = 85f + idx * 1.2f)
    }
    val expectedOutR2 = r2.last().competitorId
    state = EliminationLogic.applyRoundResults(state, r2)
    assertEquals(expectedOutR2, state.lastRoundResult?.eliminated?.id)
    assertEquals(4, EliminationLogic.activeCompetitors(state).size)
    assertEquals(3, state.currentRound)
    assertFalse(state.isComplete)
    assertEquals(2, state.eliminationRecords.size)

    // 4. Round 3: 4 race -> 4th eliminated -> 3 remain on Final Podium, NO 4th race!
    val r3 = EliminationLogic.activeCompetitors(state).mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, rank = idx + 1, finishTime = 90f + idx * 1.1f)
    }
    val expectedOutR3 = r3.last().competitorId
    state = EliminationLogic.applyRoundResults(state, r3)
    assertEquals(expectedOutR3, state.lastRoundResult?.eliminated?.id)
    assertEquals(3, EliminationLogic.activeCompetitors(state).size)
    assertEquals(3, state.finalPodium.size)
    assertEquals(3, state.roundHistory.size)
    assertEquals(3, state.eliminationRecords.size)
    assertTrue(state.isComplete)
    assertEquals(3, state.currentRound)

    // Attempting Round 4 or advancing past Round 3 does NOT create a 4th round
    val afterAdvance = EliminationLogic.advanceAfterRoundResults(state)
    assertEquals(ChampionshipPhase.COMPLETED, afterAdvance.phase)
    assertEquals(3, afterAdvance.currentRound)
    val afterExtraSubmit = EliminationLogic.applyRoundResults(afterAdvance, r3, roundNumber = 4)
    assertEquals(3, afterExtraSubmit.roundHistory.size)
    assertEquals(3, afterExtraSubmit.finalPodium.size)
  }

  @Test
  fun officialPointTableMatchesSpecificationExactly() {
    assertEquals(100, EliminationLogic.pointsForRank(1))
    assertEquals(80, EliminationLogic.pointsForRank(2))
    assertEquals(60, EliminationLogic.pointsForRank(3))
    assertEquals(40, EliminationLogic.pointsForRank(4))
    assertEquals(20, EliminationLogic.pointsForRank(5))
    assertEquals(10, EliminationLogic.pointsForRank(6))
    assertEquals(listOf(100, 80, 60, 40, 20, 10), EliminationLogic.ROUND_POINTS)
  }

  @Test
  fun cumulativePointsAndCumulativeRaceTimesAreComputedAccurately() {
    val s0 = newChamp()
    val r1 = s0.competitors.mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, rank = idx + 1, finishTime = 70f + idx * 5f)
    }
    val s1 = EliminationLogic.applyRoundResults(s0, r1)
    val pAfter1 = s1.competitors.first { it.isPlayer }
    assertEquals(100, pAfter1.totalPoints)
    assertEquals(70f, pAfter1.cumulativeTime, 0.001f)

    // Round 2: player finishes 3rd (+60 pts, 82.5s) -> total 160 pts, 152.5s
    val active = EliminationLogic.activeCompetitors(s1)
    val orderIds = listOf("ai_1", "ai_2", "player", "ai_3", "ai_4")
    val r2 = orderIds.mapIndexed { idx, id ->
      val c = active.first { it.id == id }
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, rank = idx + 1, finishTime = if (id == "player") 82.5f else 80f + idx)
    }
    val s2 = EliminationLogic.applyRoundResults(s1, r2)
    val pAfter2 = s2.competitors.first { it.isPlayer }
    assertEquals(160, pAfter2.totalPoints)
    assertEquals(152.5f, pAfter2.cumulativeTime, 0.001f)
    assertEquals(listOf(100, 60), pAfter2.roundPoints)
    assertEquals(listOf(1, 3), pAfter2.roundRanks)
  }

  @Test
  fun tieBreakerPrefersLowestCumulativeTimeWhenPointsTie() {
    val s0 = newChamp()
    // R1: player 1st (100, 80s), ai_1 2nd (80, 82s)
    val r1 = s0.competitors.mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, idx + 1, 80f + idx * 2f)
    }
    val s1 = EliminationLogic.applyRoundResults(s0, r1)

    // R2: ai_1 1st (100, 81s -> 180pts, 163s), player 2nd (80, 85s -> 180pts, 165s)
    val active = EliminationLogic.activeCompetitors(s1)
    val r2 = active.map { c ->
      when (c.id) {
        "ai_1" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 1, 81f)
        "player" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, true, 2, 85f)
        else -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 3, 95f)
      }
    }
    val s2 = EliminationLogic.applyRoundResults(s1, r2)
    assertEquals("ai_1", s2.lastRoundResult?.standings?.first()?.id)
    assertEquals("player", s2.lastRoundResult?.standings?.get(1)?.id)
  }

  @Test
  fun tieBreakerPrefersBestIndividualRankWhenPointsAndTotalTimeTie() {
    val s0 = newChamp()
    // Both player and ai_1 finish R1+R2 with 160 pts and 160.0s total time:
    // player: 1st (100, 80s) + 3rd (60, 80s) => bestRank = 1
    // ai_1:   2nd (80, 80s)  + 2nd (80, 80s) => bestRank = 2
    val r1 = s0.competitors.map { c ->
      when (c.id) {
        "player" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, true, 1, 80f)
        "ai_1" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 2, 80f)
        "ai_2" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 3, 82f)
        "ai_3" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 4, 83f)
        "ai_4" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 5, 84f)
        else -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 6, 90f)
      }
    }
    val s1 = EliminationLogic.applyRoundResults(s0, r1)

    val active = EliminationLogic.activeCompetitors(s1)
    val r2 = active.map { c ->
      when (c.id) {
        "ai_2" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 1, 95f)
        "ai_1" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 2, 80f)
        "player" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, true, 3, 80f)
        "ai_3" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 4, 96f)
        else -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 5, 99f)
      }
    }
    val s2 = EliminationLogic.applyRoundResults(s1, r2)
    val pComp = s2.competitors.first { it.isPlayer }
    val ai1Comp = s2.competitors.first { it.id == "ai_1" }
    assertEquals(160, pComp.totalPoints)
    assertEquals(160, ai1Comp.totalPoints)
    assertEquals(160f, pComp.cumulativeTime, 0.001f)
    assertEquals(160f, ai1Comp.cumulativeTime, 0.001f)
    assertEquals("player", s2.lastRoundResult?.standings?.first()?.id)
  }

  @Test
  fun eliminatedParticipantsCannotReEnterOrAdvance() {
    val s0 = newChamp()
    val r1 = s0.competitors.mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, idx + 1, 80f + idx)
    }
    val s1 = EliminationLogic.applyRoundResults(s0, r1)
    val eliminatedId = s1.lastRoundResult!!.eliminated!!.id
    assertEquals(1, s1.competitors.first { it.id == eliminatedId }.eliminatedInRound)

    // Inject eliminated participant as rank 1 in Round 2 finish entries — must be ignored!
    val bogusR2 = listOf(
      RacerFinishEntry(eliminatedId, "Ghost", "Ghost", false, rank = 1, finishTime = 1f)
    ) + EliminationLogic.activeCompetitors(s1).mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, rank = idx + 2, finishTime = 85f + idx)
    }
    val s2 = EliminationLogic.applyRoundResults(s1, bogusR2)
    assertTrue("Eliminated racer must never advance", s2.lastRoundResult!!.advancing.none { it.id == eliminatedId })
    assertEquals("Eliminated racer must keep old points unchanged", 10, s2.competitors.first { it.id == eliminatedId }.totalPoints)
    assertEquals(4, EliminationLogic.activeCompetitors(s2).size)
  }

  @Test
  fun duplicateRoundResultSubmissionsAreBlocked() {
    val s0 = newChamp()
    val r1 = s0.competitors.mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, idx + 1, 80f + idx)
    }
    val s1 = EliminationLogic.applyRoundResults(s0, r1, roundNumber = 1)
    val dup = EliminationLogic.applyRoundResults(s1, r1, roundNumber = 1)

    assertEquals(s1.currentRound, dup.currentRound)
    assertEquals(s1.roundHistory.size, dup.roundHistory.size)
    assertEquals(100, dup.competitors.first { it.isPlayer }.totalPoints)
    assertEquals(1, dup.eliminationRecords.size)
  }

  @Test
  fun duplicateRewardClaimsAreStrictlyPrevented() {
    var state = newChamp(id = "champ_reward_guard")
    for (round in 1..3) {
      val entries = EliminationLogic.activeCompetitors(state).mapIndexed { idx, c ->
        RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, idx + 1, 78f + idx + round)
      }
      state = EliminationLogic.applyRoundResults(state, entries)
    }
    assertTrue(state.isComplete)
    assertEquals("GOLD", state.reward.medalTier)

    // First claim succeeds
    val (claimed1, rw1) = EliminationLogic.claimFinalReward(state, emptySet())
    assertNotNull(rw1)
    assertEquals(EliminationLogic.GOLD_BONUS_COINS, rw1!!.bonusCoins)
    assertEquals(EliminationLogic.GOLD_BONUS_TROPHIES, rw1.bonusTrophies)
    assertTrue(claimed1.rewardClaimed)

    // Second claim on same state returns null
    val (_, rw2) = EliminationLogic.claimFinalReward(claimed1, emptySet())
    assertNull("Duplicate claim on same state must return null", rw2)

    // Claim on reloaded state when ID is already in persisted claimed set returns null
    val (claimed3, rw3) = EliminationLogic.claimFinalReward(state, setOf("champ_reward_guard"))
    assertNull("Duplicate claim across restart must return null", rw3)
    assertTrue(claimed3.rewardClaimed)
  }

  @Test
  fun serializationRoundTripRestoresCompleteChampionshipState() {
    var state = newChamp(id = "champ_persist_99")
    val r1 = state.competitors.mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, idx + 1, 82.25f + idx * 1.1f)
    }
    state = EliminationLogic.applyRoundResults(state, r1)
    val encoded = ChampionshipSerializer.encode(state)
    val restored = ChampionshipSerializer.decode(encoded)

    assertNotNull(restored)
    assertEquals(state.championshipId, restored!!.championshipId)
    assertEquals(state.currentRound, restored.currentRound)
    assertEquals(state.phase, restored.phase)
    assertEquals(state.tracks.map { it.id }, restored.tracks.map { it.id })
    assertEquals(state.competitors.size, restored.competitors.size)
    assertEquals(state.completedRoundNumbers, restored.completedRoundNumbers)
    assertEquals(state.eliminationRecords.size, restored.eliminationRecords.size)
    assertEquals(state.roundHistory.size, restored.roundHistory.size)
    assertEquals(EliminationLogic.activeCompetitors(state).map { it.id }, EliminationLogic.activeCompetitors(restored).map { it.id })
    assertEquals(
      state.competitors.first { it.isPlayer }.totalPoints,
      restored.competitors.first { it.isPlayer }.totalPoints
    )
    assertEquals(
      state.competitors.first { it.isPlayer }.cumulativeTime,
      restored.competitors.first { it.isPlayer }.cumulativeTime,
      0.001f
    )
    assertEquals(state.isComplete, restored.isComplete)
    assertEquals(state.rewardClaimed, restored.rewardClaimed)

    // Corrupt input safely returns null instead of crashing
    assertNull(ChampionshipSerializer.decode("INVALID_CORRUPT_BLOB"))
    assertNull(ChampionshipSerializer.decode(""))
  }
}
