package com.example.game.engine

import com.example.game.model.ChampionshipTierDef
import com.example.game.model.ChampionshipTierStatus
import com.example.game.model.PlayerSaveState

/**
 * Pure-JVM progressive championship tier catalog and unlock evaluator.
 * Derives all lock states dynamically from the existing [PlayerSaveState]
 * (using [PlayerSaveState.playerLevel] = 1 + totalXp / 300), so no DataStore
 * schema migration or second player-level system is required.
 */
object ChampionshipProgression {
  const val BEGINNER_TIER_ID = "beginner_racing"
  const val AMATEUR_TIER_ID = "amateur_championship"
  const val ADVANCED_TIER_ID = "advanced_championship"
  const val PROFESSIONAL_TIER_ID = "professional_championship"
  const val ROYAL_TIER_ID = "royal_elimination"

  val tiers: List<ChampionshipTierDef> = listOf(
    ChampionshipTierDef(
      id = BEGINNER_TIER_ID,
      name = "Beginner Racing",
      shortName = "Beginner",
      tierOrder = 1,
      difficultyLabel = "Easy",
      description = "Gentle 3-round elimination series welcoming new riders.",
      minPlayerLevel = 1,
      minRacesCompleted = 0,
      minTrophies = 0,
      minCompletedTournaments = 0,
      minUnlockedTracks = 2,
      aiStrengthScale = 0.88f,
      goldBonusCoins = 360,
      silverBonusCoins = 220,
      bronzeBonusCoins = 140,
      goldBonusTrophies = 1,
      silverBonusTrophies = 0,
      bronzeBonusTrophies = 0,
      participationCoinsPerRound = 50,
      unlocksChampionAchievement = false,
      recommendedTrackIds = listOf("royal_garden", "rainbow_kingdom", "cloud_palace")
    ),
    ChampionshipTierDef(
      id = AMATEUR_TIER_ID,
      name = "Amateur Championship",
      shortName = "Amateur",
      tierOrder = 2,
      difficultyLabel = "Normal",
      description = "Balanced elimination challenge for rising racers.",
      minPlayerLevel = 2,
      minRacesCompleted = 2,
      minTrophies = 1,
      minCompletedTournaments = 0,
      minUnlockedTracks = 2,
      aiStrengthScale = 0.94f,
      goldBonusCoins = 480,
      silverBonusCoins = 300,
      bronzeBonusCoins = 190,
      goldBonusTrophies = 1,
      silverBonusTrophies = 0,
      bronzeBonusTrophies = 0,
      participationCoinsPerRound = 70,
      unlocksChampionAchievement = false,
      recommendedTrackIds = listOf("royal_garden", "rainbow_kingdom", "enchanted_forest")
    ),
    ChampionshipTierDef(
      id = ADVANCED_TIER_ID,
      name = "Advanced Championship",
      shortName = "Advanced",
      tierOrder = 3,
      difficultyLabel = "Hard",
      description = "Faster AI rivals across scenic fantasy kingdoms.",
      minPlayerLevel = 4,
      minRacesCompleted = 5,
      minTrophies = 2,
      minCompletedTournaments = 1,
      minUnlockedTracks = 3,
      aiStrengthScale = 1.00f,
      goldBonusCoins = 620,
      silverBonusCoins = 380,
      bronzeBonusCoins = 240,
      goldBonusTrophies = 1,
      silverBonusTrophies = 1,
      bronzeBonusTrophies = 0,
      participationCoinsPerRound = 90,
      unlocksChampionAchievement = false,
      recommendedTrackIds = listOf("enchanted_forest", "sakura_kingdom", "golden_desert")
    ),
    ChampionshipTierDef(
      id = PROFESSIONAL_TIER_ID,
      name = "Professional Championship",
      shortName = "Pro",
      tierOrder = 4,
      difficultyLabel = "Expert",
      description = "High-speed elimination series for veteran champions.",
      minPlayerLevel = 6,
      minRacesCompleted = 8,
      minTrophies = 4,
      minCompletedTournaments = 2,
      minUnlockedTracks = 4,
      aiStrengthScale = 1.06f,
      goldBonusCoins = 740,
      silverBonusCoins = 450,
      bronzeBonusCoins = 280,
      goldBonusTrophies = 2,
      silverBonusTrophies = 1,
      bronzeBonusTrophies = 0,
      participationCoinsPerRound = 105,
      unlocksChampionAchievement = false,
      recommendedTrackIds = listOf("golden_desert", "crystal_ice", "crystal_ocean")
    ),
    ChampionshipTierDef(
      id = ROYAL_TIER_ID,
      name = "Royal Elimination Championship",
      shortName = "Royal",
      tierOrder = 5,
      difficultyLabel = "Royal",
      description = "The premier 3-round Royal Elimination title and crown.",
      minPlayerLevel = 8,
      minRacesCompleted = 12,
      minTrophies = 6,
      minCompletedTournaments = 2,
      minUnlockedTracks = 5,
      aiStrengthScale = 1.12f,
      // Preserves exact Phase 5 Royal Elimination economy values
      goldBonusCoins = EliminationLogic.GOLD_BONUS_COINS,
      silverBonusCoins = EliminationLogic.SILVER_BONUS_COINS,
      bronzeBonusCoins = EliminationLogic.BRONZE_BONUS_COINS,
      goldBonusTrophies = EliminationLogic.GOLD_BONUS_TROPHIES,
      silverBonusTrophies = EliminationLogic.SILVER_BONUS_TROPHIES,
      bronzeBonusTrophies = EliminationLogic.BRONZE_BONUS_TROPHIES,
      participationCoinsPerRound = EliminationLogic.PARTICIPATION_COINS_PER_ROUND,
      unlocksChampionAchievement = true,
      recommendedTrackIds = listOf("cloud_palace", "celestial_kingdom", "royal_grand_arena")
    )
  )

  val beginnerTier: ChampionshipTierDef get() = tiers.first()
  val royalTier: ChampionshipTierDef get() = tiers.last()

  fun tierById(id: String): ChampionshipTierDef =
    tiers.find { it.id == id } ?: royalTier

  fun tierByIdOrBeginner(id: String): ChampionshipTierDef =
    tiers.find { it.id == id } ?: beginnerTier

  fun evaluateTierStatus(tier: ChampionshipTierDef, save: PlayerSaveState): ChampionshipTierStatus {
    val playerLvl = save.playerLevel()
    val races = save.racesCompleted
    val trophies = save.trophies
    val cups = save.completedTournaments.size
    val tracks = save.unlockedTracks.size

    val missing = ArrayList<String>()
    val ratios = ArrayList<Float>(5)

    fun check(label: String, current: Int, required: Int) {
      if (required <= 0) return
      ratios.add((current.toFloat() / required.toFloat()).coerceIn(0f, 1f))
      if (current < required) {
        missing.add("$label ($current/$required)")
      }
    }

    if (tier.minPlayerLevel > 1) {
      check("Level ${tier.minPlayerLevel}", playerLvl, tier.minPlayerLevel)
    } else {
      ratios.add(1f)
    }
    check("${tier.minRacesCompleted} races", races, tier.minRacesCompleted)
    check("${tier.minTrophies} trophies", trophies, tier.minTrophies)
    check("${tier.minCompletedTournaments} ${if (tier.minCompletedTournaments == 1) "cup" else "cups"}", cups, tier.minCompletedTournaments)
    check("${tier.minUnlockedTracks} tracks", tracks, tier.minUnlockedTracks)

    val progress = if (ratios.isEmpty()) 1f else ratios.average().toFloat().coerceIn(0f, 1f)
    val unlocked = missing.isEmpty()

    return ChampionshipTierStatus(
      tier = tier,
      isUnlocked = unlocked,
      progressFraction = if (unlocked) 1f else progress,
      missingRequirements = missing
    )
  }

  fun evaluateAll(save: PlayerSaveState): List<ChampionshipTierStatus> =
    tiers.map { evaluateTierStatus(it, save) }

  fun canEnterTier(tierId: String, save: PlayerSaveState): Boolean {
    val tier = tiers.find { it.id == tierId } ?: return false
    return evaluateTierStatus(tier, save).isUnlocked
  }

  fun highestUnlockedTier(save: PlayerSaveState): ChampionshipTierDef =
    evaluateAll(save).lastOrNull { it.isUnlocked }?.tier ?: beginnerTier
}
