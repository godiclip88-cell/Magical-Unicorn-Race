package com.example

import com.example.game.economy.DailyClock
import com.example.game.economy.EconomyConfig
import com.example.game.economy.EconomyManager
import com.example.game.economy.ProgressionRewardSystem
import com.example.game.economy.RewardCalculator
import com.example.game.economy.RewardClaimGuard
import com.example.game.economy.UpgradeEconomy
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

class Phase7EconomyProgressionTest {

  private class FakeDailyClock(var day: Long) : DailyClock {
    override fun currentEpochDay(): Long = day
  }

  private fun trackWithDifficulty(difficulty: String) =
    GameCatalog.tracks.firstOrNull { it.difficulty == difficulty }
      ?: error("No track found with difficulty=$difficulty")

  @Test
  fun raceRewardUsesIntegerMathAndSofiaTenPercentBonus() {
    val track = trackWithDifficulty("Easy")
    val aria = RewardCalculator.calculateRaceReward(
      track = track,
      rank = 1,
      collectedTrackCoins = 23,
      playerLevel = 1,
      riderId = "aria",
      isChampionshipRound = false
    )
    val sofia = RewardCalculator.calculateRaceReward(
      track = track,
      rank = 1,
      collectedTrackCoins = 23,
      playerLevel = 1,
      riderId = "sofia",
      isChampionshipRound = false
    )
    val preRider = track.rewardCoins[0] + 23 + EconomyConfig.RACE_COMPLETION_COINS
    assertEquals(preRider, aria.totalCoins)
    assertEquals(0, aria.riderBonusCoins)
    assertEquals((preRider * 10) / 100, sofia.riderBonusCoins)
    assertEquals(preRider + (preRider * 10) / 100, sofia.totalCoins)
  }

  @Test
  fun positionBasedRewardsDecreaseByRankAndOnlyFirstAwardsTrophy() {
    val track = GameCatalog.tracks.first()
    val rewards = (1..6).map { rank ->
      RewardCalculator.calculateRaceReward(
        track = track,
        rank = rank,
        collectedTrackCoins = 0,
        playerLevel = 1,
        riderId = "aria",
        isChampionshipRound = false
      )
    }
    for (i in 0 until rewards.lastIndex) {
      assertTrue("Coin reward rank ${i + 1} should exceed rank ${i + 2}", rewards[i].totalCoins >= rewards[i + 1].totalCoins)
      assertTrue("XP reward rank ${i + 1} should exceed rank ${i + 2}", rewards[i].xpEarned > rewards[i + 1].xpEarned)
    }
    assertEquals(1, rewards[0].trophiesEarned)
    rewards.drop(1).forEach { assertEquals(0, it.trophiesEarned) }
  }

  @Test
  fun difficultyBasedRewardsScaleDeterministicallyAcrossTiers() {
    val easy = trackWithDifficulty("Easy")
    val medium = trackWithDifficulty("Medium")
    val challenging = trackWithDifficulty("Challenging")
    val expert = trackWithDifficulty("Expert")

    val rEasy = RewardCalculator.calculateRaceReward(easy, 1, 0, 1, "aria", false)
    val rMed = RewardCalculator.calculateRaceReward(medium, 1, 0, 1, "aria", false)
    val rChal = RewardCalculator.calculateRaceReward(challenging, 1, 0, 1, "aria", false)
    val rExp = RewardCalculator.calculateRaceReward(expert, 1, 0, 1, "aria", false)

    assertEquals(0, rEasy.difficultyBonusCoins)
    assertEquals((medium.rewardCoins[0] * 5) / 100, rMed.difficultyBonusCoins)
    assertEquals((challenging.rewardCoins[0] * 10) / 100, rChal.difficultyBonusCoins)
    assertEquals((expert.rewardCoins[0] * 15) / 100, rExp.difficultyBonusCoins)

    assertTrue(rEasy.xpEarned < rMed.xpEarned)
    assertTrue(rMed.xpEarned < rChal.xpEarned)
    assertTrue(rChal.xpEarned < rExp.xpEarned)
  }

  @Test
  fun tournamentBonusAwardsOnlyWhenRequiredPointsMet() {
    val cup = GameCatalog.tournaments.first()
    val required = cup.rounds.size * 4
    val lost = EconomyManager.calculateTournamentBonus(cup, required - 1)
    assertFalse(lost.wonCup)
    assertEquals(0, lost.bonusCoins)
    assertEquals(0, lost.bonusTrophies)

    val won = EconomyManager.calculateTournamentBonus(cup, required)
    assertTrue(won.wonCup)
    assertEquals(cup.bonusCoins, won.bonusCoins)
    assertEquals(cup.bonusTrophies, won.bonusTrophies)
  }

  @Test
  fun playerXpAndLevelFormulaMatchesLegacyFormula() {
    val lv1 = PlayerSaveState(totalXp = 0)
    val lv1Edge = PlayerSaveState(totalXp = 299)
    val lv2 = PlayerSaveState(totalXp = 300)
    val lv8 = PlayerSaveState(totalXp = 2100)
    assertEquals(1, lv1.playerLevel())
    assertEquals(1, lv1Edge.playerLevel())
    assertEquals(2, lv2.playerLevel())
    assertEquals(8, lv8.playerLevel())
    assertEquals(ChampionshipProgression.royalTier.minPlayerLevel, lv8.playerLevel())
  }

  @Test
  fun levelMilestonesUnlockAndAllowSingleClaimOnly() {
    val lowLevelSave = PlayerSaveState(coins = 100, totalXp = 100)
    val tooEarly = EconomyManager.claimLevelMilestone(lowLevelSave, 2)
    assertFalse(tooEarly.success)
    assertEquals(100, tooEarly.save.coins)

    val levelFiveSave = PlayerSaveState(coins = 100, trophies = 0, totalXp = 1200) // Lv 5
    val claim5 = EconomyManager.claimLevelMilestone(levelFiveSave, 5)
    assertTrue(claim5.success)
    assertEquals(100 + 250, claim5.save.coins)
    assertEquals(1, claim5.save.trophies)
    assertTrue(5 in claim5.save.claimedLevelMilestones)

    val dupClaim5 = EconomyManager.claimLevelMilestone(claim5.save, 5)
    assertFalse(dupClaim5.success)
    assertEquals(claim5.save.coins, dupClaim5.save.coins)
    assertEquals(claim5.save.trophies, dupClaim5.save.trophies)
  }

  @Test
  fun duplicateTransactionGuardRejectsReplayAndCapsHistory() {
    val track = GameCatalog.tracks.first()
    val start = PlayerSaveState(coins = 50, totalXp = 0)
    val first = EconomyManager.applyRaceReward(
      save = start,
      track = track,
      rank = 1,
      completionTime = 60f,
      collectedTrackCoins = 10,
      isChampionshipRound = false,
      transactionId = "race_unique_1"
    )
    assertTrue(first.success)
    val replay = EconomyManager.applyRaceReward(
      save = first.save,
      track = track,
      rank = 1,
      completionTime = 60f,
      collectedTrackCoins = 10,
      isChampionshipRound = false,
      transactionId = "race_unique_1"
    )
    assertFalse(replay.success)
    assertEquals(first.save.coins, replay.save.coins)
    assertEquals(first.save.racesCompleted, replay.save.racesCompleted)

    var history = emptySet<String>()
    repeat(EconomyConfig.MAX_PROCESSED_TX_HISTORY + 15) { idx ->
      history = RewardClaimGuard.recordTransaction("tx_$idx", history)
    }
    assertEquals(EconomyConfig.MAX_PROCESSED_TX_HISTORY, history.size)
    assertFalse("tx_0" in history)
    assertTrue("tx_${EconomyConfig.MAX_PROCESSED_TX_HISTORY + 14}" in history)
  }

  @Test
  fun duplicatePurchaseTransactionsAreRejectedAcrossStoreTypes() {
    val start = PlayerSaveState(coins = 5000, trophies = 20)
    val upg1 = EconomyManager.purchaseUpgrade(start, "speed", "upg_tx_1")
    assertTrue(upg1.success)
    val upgDup = EconomyManager.purchaseUpgrade(upg1.save, "speed", "upg_tx_1")
    assertFalse(upgDup.success)
    assertEquals(upg1.save.coins, upgDup.save.coins)
    assertEquals(upg1.save.upgradeSpeed, upgDup.save.upgradeSpeed)

    val lockedUni = GameCatalog.unicorns.first { it.id !in start.unlockedUnicorns }
    val uni1 = EconomyManager.purchaseUnicorn(upg1.save, lockedUni.id, "uni_tx_1")
    assertTrue(uni1.success)
    val uniDup = EconomyManager.purchaseUnicorn(uni1.save, lockedUni.id, "uni_tx_1")
    assertFalse(uniDup.success)
    assertEquals(uni1.save.coins, uniDup.save.coins)

    val lockedRider = GameCatalog.riders.first { it.id !in start.unlockedRiders }
    val rider1 = EconomyManager.purchaseRider(uni1.save, lockedRider.id, "rider_tx_1")
    assertTrue(rider1.success)
    val riderDup = EconomyManager.purchaseRider(rider1.save, lockedRider.id, "rider_tx_1")
    assertFalse(riderDup.success)

    val lockedTrack = GameCatalog.tracks.first { it.id !in start.unlockedTracks }
    val trk1 = EconomyManager.purchaseTrack(rider1.save, lockedTrack.id, "trk_tx_1")
    assertTrue(trk1.success)
    val trkDup = EconomyManager.purchaseTrack(trk1.save, lockedTrack.id, "trk_tx_1")
    assertFalse(trkDup.success)
  }

  @Test
  fun insufficientCurrencyNeverAllowsNegativeBalance() {
    val broke = PlayerSaveState(coins = 5, trophies = 0)
    val upg = EconomyManager.purchaseUpgrade(broke, "speed", "tx_broke_upg")
    assertFalse(upg.success)
    assertEquals(5, upg.save.coins)

    val lockedUni = GameCatalog.unicorns.first { it.id !in broke.unlockedUnicorns }
    val uni = EconomyManager.purchaseUnicorn(broke, lockedUni.id, "tx_broke_uni")
    assertFalse(uni.success)
    assertEquals(5, uni.save.coins)
    assertTrue(lockedUni.id !in uni.save.unlockedUnicorns)

    val lockedTrack = GameCatalog.tracks.first { it.id !in broke.unlockedTracks }
    val trk = EconomyManager.purchaseTrack(broke, lockedTrack.id, "tx_broke_trk")
    assertFalse(trk.success)
    assertEquals(5, trk.save.coins)
  }

  @Test
  fun upgradeCostFormulaAndMaxLevelCapAreEnforced() {
    val speedDef = GameCatalog.upgrades.first { it.key == "speed" }
    val save = PlayerSaveState(coins = 10_000, upgradeSpeed = 5)
    assertEquals(speedDef.baseCost + 4 * speedDef.stepCost, UpgradeEconomy.costForNextLevel(speedDef, 5))
    assertEquals(UpgradeEconomy.costForNextLevel(speedDef, 5), save.upgradeCost(speedDef))

    val maxed = PlayerSaveState(coins = 100_000, upgradeSpeed = 30)
    val attempt = EconomyManager.purchaseUpgrade(maxed, "speed", "tx_over_cap")
    assertFalse(attempt.success)
    assertEquals(30, attempt.save.upgradeSpeed)
    assertEquals(100_000, attempt.save.coins)
  }

  @Test
  fun achievementsMigrateLegacyAliasesAndClaimOnce() {
    val legacySave = PlayerSaveState(
      coins = 100,
      achievements = setOf("first_victory", "fashion_icon", "upg_master", "elim_champion")
    )
    val evaluated = ProgressionRewardSystem.evaluateAchievements(legacySave)
    assertTrue("first_win" in evaluated)
    assertTrue("studio_artist" in evaluated)
    assertTrue("upgrade_pro" in evaluated)
    assertTrue("champ_winner" in evaluated)
    assertFalse("first_victory" in evaluated)

    val claimedOnce = EconomyManager.claimAchievement(legacySave, "first_victory")
    assertTrue(claimedOnce.success)
    assertEquals(100 + 80, claimedOnce.save.coins)
    assertTrue("first_win" in claimedOnce.save.claimedAchievementRewardIds)

    val claimedTwice = EconomyManager.claimAchievement(claimedOnce.save, "first_win")
    assertFalse(claimedTwice.success)
    assertEquals(claimedOnce.save.coins, claimedTwice.save.coins)

    val champClaim = EconomyManager.claimAchievement(claimedOnce.save, "champ_winner")
    assertTrue(champClaim.success)
    assertEquals(1, champClaim.save.trophies)
    assertEquals(100 + 80 + 350, champClaim.save.coins)
  }

  @Test
  fun dailyRewardsProgressSevenDayStreakWrapAndResetOnGap() {
    val clock = FakeDailyClock(day = 20_000L)
    var save = PlayerSaveState(coins = 0, totalXp = 0, trophies = 0)

    for (expectedDay in 1..7) {
      val res = EconomyManager.claimDailyReward(save, clock)
      assertTrue("Day $expectedDay should claim", res.success)
      assertEquals(expectedDay, res.save.dailyRewardStreak)
      save = res.save
      clock.day += 1L
    }
    // Day 7 grants +1 trophy
    assertEquals(1, save.trophies)
    assertEquals(EconomyConfig.dailyRewards.sumOf { it.coins }, save.coins)
    assertEquals(EconomyConfig.dailyRewards.sumOf { it.xp }, save.totalXp)

    // Day 8 wraps back to Day 1
    val wrap = EconomyManager.claimDailyReward(save, clock)
    assertTrue(wrap.success)
    assertEquals(1, wrap.save.dailyRewardStreak)

    // Skip a day (gap of 2 days) resets streak to Day 1
    clock.day += 2L
    val afterGap = EconomyManager.claimDailyReward(wrap.save, clock)
    assertTrue(afterGap.success)
    assertEquals(1, afterGap.save.dailyRewardStreak)
  }

  @Test
  fun dailyRewardsBlockSameDayDoubleClaimAndClockRollback() {
    val clock = FakeDailyClock(day = 20_100L)
    val start = PlayerSaveState(coins = 50)

    val claim1 = EconomyManager.claimDailyReward(start, clock)
    assertTrue(claim1.success)

    // Same-day repeat
    val sameDay = EconomyManager.claimDailyReward(claim1.save, clock)
    assertFalse(sameDay.success)
    assertEquals(claim1.save.coins, sameDay.save.coins)

    // Clock rolled back 5 days
    clock.day = 20_095L
    val rollbackStatus = EconomyManager.evaluateDailyReward(claim1.save, clock)
    assertFalse(rollbackStatus.canClaim)
    assertNotNull(rollbackStatus.blockedReason)
    val rollbackClaim = EconomyManager.claimDailyReward(claim1.save, clock)
    assertFalse(rollbackClaim.success)
    assertEquals(claim1.save.coins, rollbackClaim.save.coins)

    // Clock advances past last claimed day
    clock.day = 20_101L
    val resumed = EconomyManager.claimDailyReward(claim1.save, clock)
    assertTrue(resumed.success)
    assertEquals(2, resumed.save.dailyRewardStreak)
  }

  @Test
  fun championshipRewardsRemainExactAndAreNotDuplicated() {
    val track = trackWithDifficulty("Expert")
    val champRound = RewardCalculator.calculateRaceReward(
      track = track,
      rank = 1,
      collectedTrackCoins = 15,
      playerLevel = 12,
      riderId = "aria",
      isChampionshipRound = true
    )
    // Exact Phase 5 round economics: no extra completion/diff/level inflation in championship rounds
    assertEquals(0, champRound.completionCoins)
    assertEquals(0, champRound.difficultyBonusCoins)
    assertEquals(0, champRound.levelBonusCoins)
    assertEquals(track.rewardCoins[0] + 15, champRound.totalCoins)
    assertEquals(110 + 6 * 35, champRound.xpEarned)

    // Simulate completing a full Royal Elimination Championship win and claiming final reward once
    var champ = EliminationLogic.createChampionship(
      tracks = listOf(
        GameCatalog.trackById("royal_garden"),
        GameCatalog.trackById("rainbow_kingdom"),
        GameCatalog.trackById("cloud_palace")
      ),
      playerUnicorn = GameCatalog.unicornById("pearl_rose"),
      playerRider = GameCatalog.riderById("aria"),
      playerCustomName = "Aria",
      championshipId = "royal_test_champ_1",
      tier = ChampionshipProgression.royalTier
    )
    // Play all 3 rounds with player finishing 1st each time
    for (round in 1..3) {
      val finishers = EliminationLogic.activeCompetitors(champ).mapIndexed { idx, comp ->
        RacerFinishEntry(
          competitorId = comp.id,
          name = comp.name,
          unicornName = comp.unicorn.name,
          isPlayer = comp.isPlayer,
          rank = idx + 1,
          finishTime = 60f + idx * 1.5f
        )
      }
      champ = EliminationLogic.applyRoundResults(champ, finishers, round)
    }
    assertTrue(champ.isComplete)
    val (claimedState, reward) = EliminationLogic.claimFinalReward(champ, emptySet())
    assertNotNull(reward)
    assertEquals("GOLD", reward!!.medalTier)
    assertEquals(850, reward.bonusCoins)
    assertEquals(2, reward.bonusTrophies)

    val saveStart = PlayerSaveState(coins = 100, trophies = 0)
    val applied = EconomyManager.applyRaceReward(
      save = saveStart,
      track = track,
      rank = 1,
      completionTime = 60f,
      collectedTrackCoins = 0,
      isChampionshipRound = true,
      transactionId = "champ_final_tx_1",
      championshipReward = reward
    )
    assertTrue(applied.success)
    assertEquals(100 + track.rewardCoins[0] + 850, applied.save.coins)
    assertEquals(1 + 2, applied.save.trophies)
    assertEquals(1, applied.save.goldMedals)
    assertEquals(1, applied.save.championshipWins)

    // Attempting to apply the same championshipReward ID again on a new tx MUST NOT duplicate bonus
    val dupBonus = EconomyManager.applyRaceReward(
      save = applied.save,
      track = track,
      rank = 1,
      completionTime = 60f,
      collectedTrackCoins = 0,
      isChampionshipRound = true,
      transactionId = "champ_final_tx_2",
      championshipReward = reward
    )
    assertTrue(dupBonus.success)
    assertEquals(applied.save.coins + track.rewardCoins[0], dupBonus.save.coins)
    assertEquals(1, dupBonus.save.goldMedals)

    val (_, secondClaim) = EliminationLogic.claimFinalReward(claimedState, applied.save.claimedChampionshipRewardIds)
    assertNull(secondClaim)
  }

  @Test
  fun existingSaveDefaultsPreservePlayerProgressCleanly() {
    val legacy = PlayerSaveState(
      coins = 1234,
      trophies = 7,
      totalXp = 950,
      unlockedUnicorns = setOf("pearl_rose", "starlight_wings"),
      achievements = setOf("first_race", "first_win")
    )
    assertEquals(1234, legacy.coins)
    assertEquals(7, legacy.trophies)
    assertEquals(4, legacy.playerLevel())
    assertTrue(legacy.claimedLevelMilestones.isEmpty())
    assertTrue(legacy.claimedAchievementRewardIds.isEmpty())
    assertEquals(-1L, legacy.lastDailyClaimEpochDay)
    assertEquals(0, legacy.dailyRewardStreak)
    assertTrue(legacy.processedTransactionIds.isEmpty())
  }
}
