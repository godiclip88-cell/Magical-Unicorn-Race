package com.example

import com.example.game.data.ChampionshipSerializer
import com.example.game.engine.ChampionshipProgression
import com.example.game.engine.EliminationLogic
import com.example.game.model.GameCatalog
import com.example.game.model.PlayerSaveState
import com.example.game.model.RacerFinishEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase5ProgressionUnlockTest {

  private fun threeTracks() = GameCatalog.tracks.take(3)

  private fun playerSaveForTier(
    totalXp: Int,
    racesCompleted: Int,
    trophies: Int,
    cups: Set<String>,
    tracks: Set<String>
  ) = PlayerSaveState(
    totalXp = totalXp,
    racesCompleted = racesCompleted,
    trophies = trophies,
    completedTournaments = cups,
    unlockedTracks = tracks
  )

  private fun finishOrder(ids: List<String>, baseTime: Float = 88f): List<RacerFinishEntry> =
    ids.mapIndexed { idx, id ->
      RacerFinishEntry(
        competitorId = id,
        name = id,
        unicornName = "Pearl Rose",
        isPlayer = id == "player",
        rank = idx + 1,
        finishTime = baseTime + idx * 1.1f
      )
    }

  @Test
  fun newPlayerCanOnlyAccessBeginnerTierAndNotRoyal() {
    val fresh = PlayerSaveState()
    assertEquals(1, fresh.playerLevel())
    assertTrue(ChampionshipProgression.canEnterTier(ChampionshipProgression.BEGINNER_TIER_ID, fresh))
    assertFalse(ChampionshipProgression.canEnterTier(ChampionshipProgression.AMATEUR_TIER_ID, fresh))
    assertFalse(ChampionshipProgression.canEnterTier(ChampionshipProgression.ADVANCED_TIER_ID, fresh))
    assertFalse(ChampionshipProgression.canEnterTier(ChampionshipProgression.PROFESSIONAL_TIER_ID, fresh))
    assertFalse(ChampionshipProgression.canEnterTier(ChampionshipProgression.ROYAL_TIER_ID, fresh))

    assertEquals(ChampionshipProgression.BEGINNER_TIER_ID, ChampionshipProgression.highestUnlockedTier(fresh).id)
    val royalStatus = ChampionshipProgression.evaluateTierStatus(ChampionshipProgression.royalTier, fresh)
    assertFalse(royalStatus.isUnlocked)
    assertTrue(royalStatus.missingRequirements.any { it.contains("Level 8") })
    assertTrue(royalStatus.missingRequirements.any { it.contains("12 races") })
    assertTrue(royalStatus.progressFraction in 0f..0.99f)
  }

  @Test
  fun lockedTiersCannotBeEnteredDirectly() {
    val fresh = PlayerSaveState()
    val deniedRoyal = EliminationLogic.createChampionshipIfUnlocked(
      tier = ChampionshipProgression.royalTier,
      tracks = threeTracks(),
      playerUnicorn = GameCatalog.unicorns.first(),
      playerRider = GameCatalog.riders.first(),
      playerCustomName = "NewRider",
      save = fresh
    )
    assertNull(deniedRoyal)

    val deniedPro = EliminationLogic.createChampionshipIfUnlocked(
      tier = ChampionshipProgression.tierById(ChampionshipProgression.PROFESSIONAL_TIER_ID),
      tracks = threeTracks(),
      playerUnicorn = GameCatalog.unicorns.first(),
      playerRider = GameCatalog.riders.first(),
      playerCustomName = "NewRider",
      save = fresh
    )
    assertNull(deniedPro)

    val allowedBeginner = EliminationLogic.createChampionshipIfUnlocked(
      tier = ChampionshipProgression.beginnerTier,
      tracks = threeTracks(),
      playerUnicorn = GameCatalog.unicorns.first(),
      playerRider = GameCatalog.riders.first(),
      playerCustomName = "NewRider",
      save = fresh
    )
    assertNotNull(allowedBeginner)
    assertEquals(ChampionshipProgression.BEGINNER_TIER_ID, allowedBeginner!!.tierId)
  }

  @Test
  fun progressiveThresholdsUnlockCorrectTiersSequentially() {
    // Amateur: Lv 2 (300 XP), 2 races, 1 trophy, 0 cups, 2 tracks
    val amateurSave = playerSaveForTier(
      totalXp = 300,
      racesCompleted = 2,
      trophies = 1,
      cups = emptySet(),
      tracks = setOf("royal_garden", "rainbow_kingdom")
    )
    assertEquals(2, amateurSave.playerLevel())
    assertTrue(ChampionshipProgression.canEnterTier(ChampionshipProgression.AMATEUR_TIER_ID, amateurSave))
    assertFalse(ChampionshipProgression.canEnterTier(ChampionshipProgression.ADVANCED_TIER_ID, amateurSave))
    assertEquals(ChampionshipProgression.AMATEUR_TIER_ID, ChampionshipProgression.highestUnlockedTier(amateurSave).id)

    // Advanced: Lv 4 (900 XP), 5 races, 2 trophies, 1 cup, 3 tracks
    val advancedSave = playerSaveForTier(
      totalXp = 900,
      racesCompleted = 5,
      trophies = 2,
      cups = setOf("garden_cup"),
      tracks = setOf("royal_garden", "rainbow_kingdom", "enchanted_forest")
    )
    assertEquals(4, advancedSave.playerLevel())
    assertTrue(ChampionshipProgression.canEnterTier(ChampionshipProgression.ADVANCED_TIER_ID, advancedSave))
    assertFalse(ChampionshipProgression.canEnterTier(ChampionshipProgression.PROFESSIONAL_TIER_ID, advancedSave))

    // Professional: Lv 6 (1500 XP), 8 races, 4 trophies, 2 cups, 4 tracks
    val proSave = playerSaveForTier(
      totalXp = 1500,
      racesCompleted = 8,
      trophies = 4,
      cups = setOf("garden_cup", "nature_cup"),
      tracks = setOf("royal_garden", "rainbow_kingdom", "enchanted_forest", "sakura_kingdom")
    )
    assertEquals(6, proSave.playerLevel())
    assertTrue(ChampionshipProgression.canEnterTier(ChampionshipProgression.PROFESSIONAL_TIER_ID, proSave))
    assertFalse(ChampionshipProgression.canEnterTier(ChampionshipProgression.ROYAL_TIER_ID, proSave))

    // Royal: Lv 8 (2100 XP), 12 races, 6 trophies, 2 cups, 5 tracks
    val royalSave = playerSaveForTier(
      totalXp = 2100,
      racesCompleted = 12,
      trophies = 6,
      cups = setOf("garden_cup", "nature_cup"),
      tracks = setOf("royal_garden", "rainbow_kingdom", "enchanted_forest", "sakura_kingdom", "golden_desert")
    )
    assertEquals(8, royalSave.playerLevel())
    assertTrue(ChampionshipProgression.canEnterTier(ChampionshipProgression.ROYAL_TIER_ID, royalSave))
    assertEquals(ChampionshipProgression.ROYAL_TIER_ID, ChampionshipProgression.highestUnlockedTier(royalSave).id)
  }

  @Test
  fun unlocksPersistAfterReloadAndMatchUnifiedLevelFormula() {
    val savedValues = playerSaveForTier(
      totalXp = 960,
      racesCompleted = 6,
      trophies = 3,
      cups = setOf("garden_cup"),
      tracks = setOf("royal_garden", "rainbow_kingdom", "cloud_palace")
    )
    // Simulate reload from DataStore with identical fields
    val reloaded = savedValues.copy()
    assertEquals((1 + 960 / 300).coerceAtLeast(1), reloaded.playerLevel())
    assertEquals(
      ChampionshipProgression.evaluateAll(savedValues).map { it.tier.id to it.isUnlocked },
      ChampionshipProgression.evaluateAll(reloaded).map { it.tier.id to it.isUnlocked }
    )
    assertTrue(ChampionshipProgression.canEnterTier(ChampionshipProgression.ADVANCED_TIER_ID, reloaded))
    assertFalse(ChampionshipProgression.canEnterTier(ChampionshipProgression.ROYAL_TIER_ID, reloaded))
  }

  @Test
  fun serializerRoundTripsTierIdAndDefaultsLegacySaveToRoyal() {
    val beginner = EliminationLogic.createChampionship(
      tracks = threeTracks(),
      playerUnicorn = GameCatalog.unicorns.first(),
      playerRider = GameCatalog.riders.first(),
      playerCustomName = "Luna",
      championshipId = "champ_tier_rt",
      tier = ChampionshipProgression.beginnerTier
    )
    val encoded = ChampionshipSerializer.encode(beginner)
    val decoded = ChampionshipSerializer.decode(encoded)
    assertNotNull(decoded)
    assertEquals(ChampionshipProgression.BEGINNER_TIER_ID, decoded!!.tierId)

    // Remove the tierId line to simulate a pre-tier Phase 5 saved championship
    val legacyEncoded = encoded.lines().filterNot { it.startsWith("tierId=") }.joinToString("\n")
    val legacyDecoded = ChampionshipSerializer.decode(legacyEncoded)
    assertNotNull(legacyDecoded)
    assertEquals(ChampionshipProgression.ROYAL_TIER_ID, legacyDecoded!!.tierId)
  }

  @Test
  fun difficultyScalingIsMonotonicAndRoyalPreservesExactEconomyRewards() {
    val tiers = ChampionshipProgression.tiers
    assertEquals(5, tiers.size)
    for (i in 1 until tiers.size) {
      assertTrue(
        "AI scale must increase strictly across tiers",
        tiers[i].aiStrengthScale > tiers[i - 1].aiStrengthScale
      )
      assertTrue(
        "Gold reward must increase strictly across tiers",
        tiers[i].goldBonusCoins > tiers[i - 1].goldBonusCoins
      )
    }

    // Verify Royal Elimination rewards match exact preserved Phase 5 constants
    val royal = ChampionshipProgression.royalTier
    assertEquals(EliminationLogic.GOLD_BONUS_COINS, royal.goldBonusCoins)
    assertEquals(EliminationLogic.SILVER_BONUS_COINS, royal.silverBonusCoins)
    assertEquals(EliminationLogic.BRONZE_BONUS_COINS, royal.bronzeBonusCoins)
    assertEquals(EliminationLogic.GOLD_BONUS_TROPHIES, royal.goldBonusTrophies)
    assertEquals(EliminationLogic.SILVER_BONUS_TROPHIES, royal.silverBonusTrophies)
    assertEquals(EliminationLogic.BRONZE_BONUS_TROPHIES, royal.bronzeBonusTrophies)
    assertEquals(EliminationLogic.PARTICIPATION_COINS_PER_ROUND, royal.participationCoinsPerRound)
    assertTrue(royal.unlocksChampionAchievement)

    // Beginner gold reward should NOT unlock Royal Champion achievement
    var bState = EliminationLogic.createChampionship(
      tracks = threeTracks(),
      playerUnicorn = GameCatalog.unicorns.first(),
      playerRider = GameCatalog.riders.first(),
      playerCustomName = "Star",
      championshipId = "champ_beg_gold",
      tier = ChampionshipProgression.beginnerTier
    )
    bState = EliminationLogic.applyRoundResults(bState, finishOrder(listOf("player", "ai_1", "ai_2", "ai_3", "ai_4", "ai_5")), 1)
    bState = EliminationLogic.applyRoundResults(bState, finishOrder(listOf("player", "ai_1", "ai_2", "ai_3", "ai_4")), 2)
    bState = EliminationLogic.applyRoundResults(bState, finishOrder(listOf("player", "ai_1", "ai_2", "ai_3")), 3)
    assertTrue(bState.isComplete)
    assertEquals(ChampionshipProgression.beginnerTier.goldBonusCoins, bState.reward.bonusCoins)
    assertFalse(bState.reward.unlocksChampionAchievement)
  }

  @Test
  fun playerEliminationStillEndsChampionshipImmediatelyWithoutAiOnlyRounds() {
    var state = EliminationLogic.createChampionship(
      tracks = threeTracks(),
      playerUnicorn = GameCatalog.unicorns.first(),
      playerRider = GameCatalog.riders.first(),
      playerCustomName = "Aria",
      championshipId = "champ_elim_rule",
      tier = ChampionshipProgression.beginnerTier
    )
    state = EliminationLogic.applyRoundResults(
      state,
      finishOrder(listOf("ai_1", "ai_2", "ai_3", "ai_4", "ai_5", "player")),
      1
    )
    assertTrue(state.isComplete)
    assertEquals(1, state.roundHistory.size)
    assertEquals(1, state.completedRoundNumbers.size)
    assertEquals(6, state.competitors.size)
    assertEquals(ChampionshipProgression.beginnerTier.participationCoinsPerRound, state.reward.bonusCoins)
    val standings = EliminationLogic.buildFullStandings(state)
    assertEquals(6, standings.size)
    assertEquals("player", standings.last().competitor.id)
  }
}
