package com.example.game.economy

import com.example.game.model.TournamentDef
import com.example.game.model.TrackDef

data class RaceRewardBreakdown(
  val baseCoins: Int,
  val collectedTrackCoins: Int,
  val completionCoins: Int,
  val difficultyBonusCoins: Int,
  val levelBonusCoins: Int,
  val riderBonusCoins: Int,
  val totalCoins: Int,
  val xpEarned: Int,
  val trophiesEarned: Int
)

data class TournamentBonusBreakdown(
  val wonCup: Boolean,
  val bonusCoins: Int,
  val bonusTrophies: Int
)

/**
 * Deterministic, integer-only reward calculator for races and tournaments.
 * Never uses floating-point math for currency.
 * Preserves exact existing Royal Elimination Championship reward economics.
 */
object RewardCalculator {
  fun calculateRaceReward(
    track: TrackDef,
    rank: Int,
    collectedTrackCoins: Int,
    playerLevel: Int,
    riderId: String,
    isChampionshipRound: Boolean
  ): RaceRewardBreakdown {
    val safeRank = rank.coerceIn(1, 6)
    val safeCollected = collectedTrackCoins.coerceAtLeast(0)
    val basePrize = track.rewardCoins.getOrElse(safeRank - 1) { 35 }.coerceAtLeast(0)
    val rawSubtotal = basePrize + safeCollected

    val completionCoins: Int
    val diffBonusCoins: Int
    val levelBonusCoins: Int
    val baseXp = EconomyConfig.RACE_XP_BASE + (7 - safeRank).coerceAtLeast(1) * EconomyConfig.RACE_XP_RANK_STEP
    val xpEarned: Int

    if (isChampionshipRound) {
      // Preserve exact Phase 5 championship per-round economics without extra inflation
      completionCoins = 0
      diffBonusCoins = 0
      levelBonusCoins = 0
      xpEarned = baseXp
    } else {
      completionCoins = EconomyConfig.RACE_COMPLETION_COINS
      val diffCoinPct = EconomyConfig.difficultyCoinBonusPct(track.difficulty)
      diffBonusCoins = (basePrize * diffCoinPct) / 100
      val lvlBonusPct = ((playerLevel.coerceAtLeast(1) - 1) * EconomyConfig.LEVEL_COIN_BONUS_PCT_PER_LEVEL)
        .coerceIn(0, EconomyConfig.MAX_LEVEL_COIN_BONUS_PCT)
      levelBonusCoins = (basePrize * lvlBonusPct) / 100
      val diffXpPct = EconomyConfig.difficultyXpBonusPct(track.difficulty)
      xpEarned = baseXp + (baseXp * diffXpPct) / 100
    }

    val preRiderTotal = rawSubtotal + completionCoins + diffBonusCoins + levelBonusCoins
    val riderBonusCoins = if (riderId == "sofia") {
      (preRiderTotal * EconomyConfig.SOFIA_COIN_BONUS_PCT) / 100
    } else {
      0
    }
    val totalCoins = (preRiderTotal + riderBonusCoins).coerceAtLeast(0)
    val trophiesEarned = if (safeRank == 1) 1 else 0

    return RaceRewardBreakdown(
      baseCoins = basePrize,
      collectedTrackCoins = safeCollected,
      completionCoins = completionCoins,
      difficultyBonusCoins = diffBonusCoins,
      levelBonusCoins = levelBonusCoins,
      riderBonusCoins = riderBonusCoins,
      totalCoins = totalCoins,
      xpEarned = xpEarned,
      trophiesEarned = trophiesEarned
    )
  }

  fun calculateTournamentBonus(cup: TournamentDef, totalPoints: Int): TournamentBonusBreakdown {
    val requiredPoints = cup.rounds.size * 4
    val won = totalPoints >= requiredPoints
    return if (won) {
      TournamentBonusBreakdown(true, cup.bonusCoins.coerceAtLeast(0), cup.bonusTrophies.coerceAtLeast(0))
    } else {
      TournamentBonusBreakdown(false, 0, 0)
    }
  }
}
