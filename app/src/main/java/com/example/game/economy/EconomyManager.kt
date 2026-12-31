package com.example.game.economy

import com.example.game.model.ChampionshipReward
import com.example.game.model.GameCatalog
import com.example.game.model.PlayerSaveState
import com.example.game.model.TournamentDef
import com.example.game.model.TrackDef

/**
 * Unified, pure-JVM authoritative coordinator for all coin, XP, trophy,
 * purchase, milestone, achievement, and daily-reward transactions.
 *
 * Strictly preserves Phase 5 Royal Elimination Championship rewards by
 * applying pre-computed [ChampionshipReward] payloads verbatim without
 * recalculating or duplicating them.
 */
object EconomyManager {

  fun purchaseUpgrade(save: PlayerSaveState, key: String, transactionId: String): EconomyOutcome {
    val outcome = UpgradeEconomy.purchaseUpgrade(save, key, transactionId)
    if (!outcome.success) return outcome
    return outcome.copy(
      save = outcome.save.copy(achievements = ProgressionRewardSystem.evaluateAchievements(outcome.save))
    )
  }

  fun purchaseUnicorn(save: PlayerSaveState, unicornId: String, transactionId: String): EconomyOutcome {
    if (!RewardClaimGuard.canProcessTransaction(transactionId, save.processedTransactionIds)) {
      return EconomyOutcome(false, save, failureReason = "Duplicate purchase transaction")
    }
    val def = GameCatalog.unicorns.find { it.id == unicornId }
      ?: return EconomyOutcome(false, save, failureReason = "Unknown unicorn")
    if (unicornId in save.unlockedUnicorns) {
      return EconomyOutcome(false, save, failureReason = "Already unlocked")
    }
    if (save.trophies < def.requiredTrophies) {
      return EconomyOutcome(false, save, failureReason = "Needs ${def.requiredTrophies} trophies")
    }
    if (save.coins < def.cost) {
      return EconomyOutcome(false, save, failureReason = "Insufficient coins")
    }
    val updated = save.copy(
      coins = (save.coins - def.cost).coerceAtLeast(0),
      unlockedUnicorns = save.unlockedUnicorns + unicornId,
      selectedUnicorn = unicornId,
      processedTransactionIds = RewardClaimGuard.recordTransaction(transactionId, save.processedTransactionIds)
    )
    return EconomyOutcome(
      success = true,
      save = updated.copy(achievements = ProgressionRewardSystem.evaluateAchievements(updated)),
      transaction = RewardTransaction(
        transactionId = transactionId,
        source = RewardSource.PURCHASE_UNICORN,
        coinsDelta = -def.cost,
        xpDelta = 0,
        trophiesDelta = 0,
        label = "Unlocked ${def.name}"
      )
    )
  }

  fun purchaseRider(save: PlayerSaveState, riderId: String, transactionId: String): EconomyOutcome {
    if (!RewardClaimGuard.canProcessTransaction(transactionId, save.processedTransactionIds)) {
      return EconomyOutcome(false, save, failureReason = "Duplicate purchase transaction")
    }
    val def = GameCatalog.riders.find { it.id == riderId }
      ?: return EconomyOutcome(false, save, failureReason = "Unknown rider")
    if (riderId in save.unlockedRiders) {
      return EconomyOutcome(false, save, failureReason = "Already unlocked")
    }
    if (save.coins < def.cost) {
      return EconomyOutcome(false, save, failureReason = "Insufficient coins")
    }
    val updated = save.copy(
      coins = (save.coins - def.cost).coerceAtLeast(0),
      unlockedRiders = save.unlockedRiders + riderId,
      selectedRider = riderId,
      processedTransactionIds = RewardClaimGuard.recordTransaction(transactionId, save.processedTransactionIds)
    )
    return EconomyOutcome(
      success = true,
      save = updated,
      transaction = RewardTransaction(
        transactionId = transactionId,
        source = RewardSource.PURCHASE_RIDER,
        coinsDelta = -def.cost,
        xpDelta = 0,
        trophiesDelta = 0,
        label = "Unlocked ${def.name}"
      )
    )
  }

  fun purchaseTrack(save: PlayerSaveState, trackId: String, transactionId: String): EconomyOutcome {
    if (!RewardClaimGuard.canProcessTransaction(transactionId, save.processedTransactionIds)) {
      return EconomyOutcome(false, save, failureReason = "Duplicate purchase transaction")
    }
    val def = GameCatalog.tracks.find { it.id == trackId }
      ?: return EconomyOutcome(false, save, failureReason = "Unknown track")
    if (trackId in save.unlockedTracks) {
      return EconomyOutcome(false, save, failureReason = "Already unlocked")
    }
    if (save.trophies < def.requiredTrophies) {
      return EconomyOutcome(false, save, failureReason = "Needs ${def.requiredTrophies} trophies")
    }
    if (save.coins < def.cost) {
      return EconomyOutcome(false, save, failureReason = "Insufficient coins")
    }
    val updated = save.copy(
      coins = (save.coins - def.cost).coerceAtLeast(0),
      unlockedTracks = save.unlockedTracks + trackId,
      selectedTrack = trackId,
      processedTransactionIds = RewardClaimGuard.recordTransaction(transactionId, save.processedTransactionIds)
    )
    return EconomyOutcome(
      success = true,
      save = updated.copy(achievements = ProgressionRewardSystem.evaluateAchievements(updated)),
      transaction = RewardTransaction(
        transactionId = transactionId,
        source = RewardSource.PURCHASE_TRACK,
        coinsDelta = -def.cost,
        xpDelta = 0,
        trophiesDelta = 0,
        label = "Unlocked ${def.name}"
      )
    )
  }

  fun applyRaceReward(
    save: PlayerSaveState,
    track: TrackDef,
    rank: Int,
    completionTime: Float,
    collectedTrackCoins: Int,
    isChampionshipRound: Boolean,
    transactionId: String,
    championshipReward: ChampionshipReward? = null,
    tournamentBonus: TournamentBonusBreakdown? = null,
    completedCupId: String? = null
  ): EconomyOutcome {
    if (!RewardClaimGuard.canProcessTransaction(transactionId, save.processedTransactionIds)) {
      return EconomyOutcome(false, save, failureReason = "Duplicate race reward transaction")
    }

    val breakdown = RewardCalculator.calculateRaceReward(
      track = track,
      rank = rank,
      collectedTrackCoins = collectedTrackCoins,
      playerLevel = save.playerLevel(),
      riderId = save.selectedRider,
      isChampionshipRound = isChampionshipRound
    )

    var totalCoinsDelta = breakdown.totalCoins
    var totalTrophiesDelta = breakdown.trophiesEarned
    var gold = save.goldMedals
    var silver = save.silverMedals
    var bronze = save.bronzeMedals
    var champWins = save.championshipWins
    var claimedChampIds = save.claimedChampionshipRewardIds
    var completedCups = save.completedTournaments

    // Apply pre-validated Phase 5 championship completion reward verbatim (never recalculated)
    if (championshipReward != null && championshipReward.championshipId.isNotBlank() &&
      championshipReward.championshipId !in claimedChampIds
    ) {
      totalCoinsDelta += championshipReward.bonusCoins.coerceAtLeast(0)
      totalTrophiesDelta += championshipReward.bonusTrophies.coerceAtLeast(0)
      when (championshipReward.medalTier) {
        "GOLD" -> {
          gold++
          if (championshipReward.unlocksChampionAchievement) champWins++
        }
        "SILVER" -> silver++
        "BRONZE" -> bronze++
      }
      claimedChampIds = claimedChampIds + championshipReward.championshipId
    }

    if (tournamentBonus != null && tournamentBonus.wonCup && completedCupId != null) {
      totalCoinsDelta += tournamentBonus.bonusCoins.coerceAtLeast(0)
      totalTrophiesDelta += tournamentBonus.bonusTrophies.coerceAtLeast(0)
      completedCups = completedCups + completedCupId
    }

    val updatedTimes = save.bestTimes.toMutableMap()
    val prevBest = updatedTimes[track.id]
    if (prevBest == null || completionTime < prevBest) {
      updatedTimes[track.id] = completionTime
    }

    val updatedUniXp = save.unicornXp.toMutableMap()
    updatedUniXp[save.selectedUnicorn] = (updatedUniXp[save.selectedUnicorn] ?: 0) + breakdown.xpEarned

    val updatedSaveBase = save.copy(
      coins = (save.coins + totalCoinsDelta).coerceAtLeast(0),
      trophies = (save.trophies + totalTrophiesDelta).coerceAtLeast(0),
      goldMedals = gold,
      silverMedals = silver,
      bronzeMedals = bronze,
      racesCompleted = save.racesCompleted + 1,
      racesWon = save.racesWon + (if (rank == 1) 1 else 0),
      totalXp = (save.totalXp + breakdown.xpEarned).coerceAtLeast(0),
      unicornXp = updatedUniXp,
      completedTournaments = completedCups,
      championshipWins = champWins,
      claimedChampionshipRewardIds = claimedChampIds,
      bestTimes = updatedTimes,
      processedTransactionIds = RewardClaimGuard.recordTransaction(transactionId, save.processedTransactionIds)
    )

    val finalSave = updatedSaveBase.copy(
      achievements = ProgressionRewardSystem.evaluateAchievements(updatedSaveBase)
    )
    return EconomyOutcome(
      success = true,
      save = finalSave,
      transaction = RewardTransaction(
        transactionId = transactionId,
        source = when {
          isChampionshipRound -> RewardSource.CHAMPIONSHIP
          tournamentBonus != null -> RewardSource.TOURNAMENT
          else -> RewardSource.RACE
        },
        coinsDelta = totalCoinsDelta,
        xpDelta = breakdown.xpEarned,
        trophiesDelta = totalTrophiesDelta,
        label = "${track.name} (#$rank)"
      )
    )
  }

  fun claimLevelMilestone(save: PlayerSaveState, level: Int): EconomyOutcome =
    ProgressionRewardSystem.claimLevelMilestone(save, level)

  fun claimAchievement(save: PlayerSaveState, achievementId: String): EconomyOutcome =
    ProgressionRewardSystem.claimAchievementReward(save, achievementId)

  fun evaluateDailyReward(save: PlayerSaveState, clock: DailyClock): DailyRewardStatus =
    ProgressionRewardSystem.evaluateDailyReward(save, clock)

  fun claimDailyReward(save: PlayerSaveState, clock: DailyClock): EconomyOutcome =
    ProgressionRewardSystem.claimDailyReward(save, clock)

  fun calculateTournamentBonus(cup: TournamentDef, totalPoints: Int): TournamentBonusBreakdown =
    RewardCalculator.calculateTournamentBonus(cup, totalPoints)
}
