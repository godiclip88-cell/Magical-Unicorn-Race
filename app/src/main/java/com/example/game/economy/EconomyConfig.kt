package com.example.game.economy

/**
 * Single authoritative source for all economy constants, reward tables,
 * milestone definitions, daily rewards, and upgrade caps.
 * Uses strictly integer math for all currency calculations.
 */
data class LevelMilestoneDef(
  val level: Int,
  val title: String,
  val coins: Int,
  val trophies: Int,
  val rewardNote: String
)

data class AchievementRewardDef(
  val achievementId: String,
  val coins: Int,
  val trophies: Int = 0
)

data class DailyRewardDef(
  val day: Int,
  val coins: Int,
  val xp: Int,
  val trophies: Int = 0
)

object EconomyConfig {
  const val XP_PER_LEVEL = 300
  const val RACE_XP_BASE = 110
  const val RACE_XP_RANK_STEP = 35
  const val RACE_COMPLETION_COINS = 10
  const val SOFIA_COIN_BONUS_PCT = 10
  const val MAX_UPGRADE_LEVEL = 30
  const val LEVEL_COIN_BONUS_PCT_PER_LEVEL = 2
  const val MAX_LEVEL_COIN_BONUS_PCT = 20
  const val MAX_PROCESSED_TX_HISTORY = 64

  fun difficultyCoinBonusPct(difficulty: String): Int = when (difficulty) {
    "Easy" -> 0
    "Medium" -> 5
    "Challenging" -> 10
    "Expert" -> 15
    else -> 0
  }

  fun difficultyXpBonusPct(difficulty: String): Int = when (difficulty) {
    "Easy" -> 0
    "Medium" -> 8
    "Challenging" -> 15
    "Expert" -> 20
    else -> 0
  }

  val levelMilestones: List<LevelMilestoneDef> = listOf(
    LevelMilestoneDef(2, "Rising Star", 120, 0, "+120 Coins • Amateur tier progress"),
    LevelMilestoneDef(3, "Garden Sprinter", 160, 0, "+160 Coins"),
    LevelMilestoneDef(5, "Royal Contender", 250, 1, "+250 Coins & +1 Trophy"),
    LevelMilestoneDef(8, "Elimination Challenger", 360, 1, "+360 Coins & +1 Trophy • Royal Tier Ready"),
    LevelMilestoneDef(10, "Starlight Rider", 450, 1, "+450 Coins & +1 Trophy"),
    LevelMilestoneDef(12, "Crown Veteran", 520, 1, "+520 Coins & +1 Trophy"),
    LevelMilestoneDef(15, "Celestial Legend", 650, 2, "+650 Coins & +2 Trophies"),
    LevelMilestoneDef(20, "Grand Empress", 900, 2, "+900 Coins & +2 Trophies")
  )

  val achievementRewards: Map<String, AchievementRewardDef> = listOf(
    AchievementRewardDef("first_race", 50),
    AchievementRewardDef("first_win", 80),
    AchievementRewardDef("five_wins", 180),
    AchievementRewardDef("winged_owner", 200),
    AchievementRewardDef("studio_artist", 75),
    AchievementRewardDef("upgrade_pro", 220),
    AchievementRewardDef("champ_winner", 350, trophies = 1),
    AchievementRewardDef("all_tracks", 240),
    AchievementRewardDef("ten_races", 140),
    AchievementRewardDef("first_cup", 160),
    AchievementRewardDef("track_master", 220),
    AchievementRewardDef("level_five", 180)
  ).associateBy { it.achievementId }

  val dailyRewards: List<DailyRewardDef> = listOf(
    DailyRewardDef(day = 1, coins = 60, xp = 40),
    DailyRewardDef(day = 2, coins = 80, xp = 50),
    DailyRewardDef(day = 3, coins = 100, xp = 60),
    DailyRewardDef(day = 4, coins = 125, xp = 75),
    DailyRewardDef(day = 5, coins = 150, xp = 90),
    DailyRewardDef(day = 6, coins = 180, xp = 110),
    DailyRewardDef(day = 7, coins = 240, xp = 150, trophies = 1)
  )
}
