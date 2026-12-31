package com.example.game.economy

import com.example.game.model.GameCatalog
import com.example.game.model.PlayerSaveState

data class DailyRewardStatus(
  val canClaim: Boolean,
  val nextDayNumber: Int,
  val nextReward: DailyRewardDef,
  val currentStreak: Int,
  val blockedReason: String? = null
)

/**
 * Pure-JVM progression reward manager handling:
 * - Player-level milestone rewards (claimed strictly once per level).
 * - Achievement evaluation, legacy ID migration, and single-claim rewards.
 * - Fair daily / returning player rewards protected against timezone shifts
 *   and backward device-clock manipulation.
 */
object ProgressionRewardSystem {

  fun evaluateAchievements(save: PlayerSaveState, hadCustomSave: Boolean = false): Set<String> {
    val out = GameCatalog.migrateAchievementIds(save.achievements).toMutableSet()
    if (save.racesCompleted >= 1) out.add("first_race")
    if (save.racesCompleted >= 10) out.add("ten_races")
    if (save.racesWon >= 1) out.add("first_win")
    if (save.racesWon >= 5) out.add("five_wins")
    if (save.unlockedUnicorns.any { GameCatalog.unicornById(it).winged }) out.add("winged_owner")
    if (hadCustomSave) out.add("studio_artist")
    if (save.averageUpgradeLevel() >= 5) out.add("upgrade_pro")
    if (save.championshipWins >= 1) out.add("champ_winner")
    if (save.unlockedTracks.size >= 6) out.add("all_tracks")
    if (save.completedTournaments.isNotEmpty()) out.add("first_cup")
    if (save.bestTimes.size >= 5) out.add("track_master")
    if (save.playerLevel() >= 5) out.add("level_five")
    return out
  }

  fun availableLevelMilestones(save: PlayerSaveState): List<LevelMilestoneDef> {
    val lvl = save.playerLevel()
    return EconomyConfig.levelMilestones.filter { m ->
      lvl >= m.level && RewardClaimGuard.canClaimMilestone(m.level, save.claimedLevelMilestones)
    }
  }

  fun nextLevelMilestone(save: PlayerSaveState): LevelMilestoneDef? {
    val lvl = save.playerLevel()
    return EconomyConfig.levelMilestones.firstOrNull { m ->
      m.level !in save.claimedLevelMilestones && m.level >= lvl
    } ?: EconomyConfig.levelMilestones.firstOrNull { it.level !in save.claimedLevelMilestones }
  }

  fun claimLevelMilestone(save: PlayerSaveState, level: Int): EconomyOutcome {
    val milestone = EconomyConfig.levelMilestones.find { it.level == level }
      ?: return EconomyOutcome(false, save, failureReason = "Unknown level milestone")
    if (save.playerLevel() < level) {
      return EconomyOutcome(false, save, failureReason = "Level $level not reached")
    }
    if (!RewardClaimGuard.canClaimMilestone(level, save.claimedLevelMilestones)) {
      return EconomyOutcome(false, save, failureReason = "Milestone already claimed")
    }
    val txId = "milestone_lv_$level"
    val nextSave = save.copy(
      coins = (save.coins + milestone.coins).coerceAtLeast(0),
      trophies = (save.trophies + milestone.trophies).coerceAtLeast(0),
      claimedLevelMilestones = save.claimedLevelMilestones + level,
      processedTransactionIds = RewardClaimGuard.recordTransaction(txId, save.processedTransactionIds)
    )
    return EconomyOutcome(
      success = true,
      save = nextSave,
      transaction = RewardTransaction(
        transactionId = txId,
        source = RewardSource.LEVEL_MILESTONE,
        coinsDelta = milestone.coins,
        xpDelta = 0,
        trophiesDelta = milestone.trophies,
        label = "Lv $level: ${milestone.title}"
      )
    )
  }

  fun claimAchievementReward(save: PlayerSaveState, rawAchievementId: String): EconomyOutcome {
    val migratedAchSet = GameCatalog.migrateAchievementIds(save.achievements)
    val canonicalId = GameCatalog.legacyAchievementAliases[rawAchievementId] ?: rawAchievementId
    if (canonicalId !in migratedAchSet) {
      return EconomyOutcome(false, save, failureReason = "Achievement not unlocked")
    }
    val migratedClaimed = GameCatalog.migrateAchievementIds(save.claimedAchievementRewardIds)
    if (!RewardClaimGuard.canClaimAchievement(canonicalId, migratedClaimed)) {
      return EconomyOutcome(false, save, failureReason = "Achievement reward already claimed")
    }
    val rewardDef = EconomyConfig.achievementRewards[canonicalId]
      ?: return EconomyOutcome(false, save, failureReason = "No reward defined for achievement")
    val txId = "ach_reward_$canonicalId"
    val achTitle = GameCatalog.achievements.find { it.id == canonicalId }?.title ?: canonicalId
    val nextSave = save.copy(
      coins = (save.coins + rewardDef.coins).coerceAtLeast(0),
      trophies = (save.trophies + rewardDef.trophies).coerceAtLeast(0),
      achievements = migratedAchSet,
      claimedAchievementRewardIds = migratedClaimed + canonicalId,
      processedTransactionIds = RewardClaimGuard.recordTransaction(txId, save.processedTransactionIds)
    )
    return EconomyOutcome(
      success = true,
      save = nextSave,
      transaction = RewardTransaction(
        transactionId = txId,
        source = RewardSource.ACHIEVEMENT,
        coinsDelta = rewardDef.coins,
        xpDelta = 0,
        trophiesDelta = rewardDef.trophies,
        label = "Achievement: $achTitle"
      )
    )
  }

  /**
   * Evaluates daily reward availability safely against same-day double claims,
   * timezone shifts, and backward device-clock manipulation.
   */
  fun evaluateDailyReward(save: PlayerSaveState, clock: DailyClock): DailyRewardStatus {
    val today = clock.currentEpochDay()
    val last = save.lastDailyClaimEpochDay
    val rewards = EconomyConfig.dailyRewards

    if (last >= 0L && today <= last) {
      val streak = save.dailyRewardStreak.coerceIn(1, rewards.size)
      val nextIdx = (streak % rewards.size)
      val reason = if (today < last) {
        "Clock moved back — claim opens after day advances"
      } else {
        "Already claimed today"
      }
      return DailyRewardStatus(
        canClaim = false,
        nextDayNumber = nextIdx + 1,
        nextReward = rewards[nextIdx],
        currentStreak = streak,
        blockedReason = reason
      )
    }

    val nextStreak = if (last >= 0L && today == last + 1L) {
      (save.dailyRewardStreak % rewards.size) + 1
    } else {
      1
    }
    val def = rewards[(nextStreak - 1).coerceIn(0, rewards.lastIndex)]
    return DailyRewardStatus(
      canClaim = true,
      nextDayNumber = nextStreak,
      nextReward = def,
      currentStreak = save.dailyRewardStreak.coerceAtLeast(0),
      blockedReason = null
    )
  }

  fun claimDailyReward(save: PlayerSaveState, clock: DailyClock): EconomyOutcome {
    val today = clock.currentEpochDay()
    val status = evaluateDailyReward(save, clock)
    if (!status.canClaim) {
      return EconomyOutcome(false, save, failureReason = status.blockedReason ?: "Daily reward unavailable")
    }
    val reward = status.nextReward
    val txId = "daily_$today"
    if (!RewardClaimGuard.canProcessTransaction(txId, save.processedTransactionIds)) {
      return EconomyOutcome(false, save, failureReason = "Daily reward already claimed")
    }
    val nextSave = save.copy(
      coins = (save.coins + reward.coins).coerceAtLeast(0),
      totalXp = (save.totalXp + reward.xp).coerceAtLeast(0),
      trophies = (save.trophies + reward.trophies).coerceAtLeast(0),
      lastDailyClaimEpochDay = maxOf(save.lastDailyClaimEpochDay, today),
      dailyRewardStreak = status.nextDayNumber,
      processedTransactionIds = RewardClaimGuard.recordTransaction(txId, save.processedTransactionIds)
    )
    return EconomyOutcome(
      success = true,
      save = nextSave.copy(achievements = evaluateAchievements(nextSave)),
      transaction = RewardTransaction(
        transactionId = txId,
        source = RewardSource.DAILY_REWARD,
        coinsDelta = reward.coins,
        xpDelta = reward.xp,
        trophiesDelta = reward.trophies,
        label = "Daily Reward Day ${status.nextDayNumber}",
        epochDay = today
      )
    )
  }
}
