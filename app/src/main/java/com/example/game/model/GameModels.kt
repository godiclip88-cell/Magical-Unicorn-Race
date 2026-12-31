package com.example.game.model

enum class GameScreen {
  LOADING,
  MENU,
  UNICORNS,
  RIDERS,
  CHARACTER_STUDIO,
  TRACKS,
  UPGRADES,
  TOURNAMENT,
  ELIMINATION_SETUP,
  ELIMINATION_PARTICIPANTS,
  ELIMINATION_ROUND_INTRO,
  ELIMINATION_ROUND_RESULT,
  CHAMPIONSHIP_RESULTS,
  TROPHY_ROOM,
  PLAYER_PROFILE,
  SETTINGS,
  COUNTDOWN,
  RACING,
  PAUSED,
  FINISHED,
  RESULTS
}

enum class GraphicsQuality(
  val label: String,
  val renderScale: Float,
  val propDensity: Float,
  val enableVolumetrics: Boolean,
  val enablePostFx: Boolean,
  val enableShadows: Boolean
) {
  LOW("Low", 0.68f, 0.45f, false, false, true),
  MEDIUM("Medium", 0.84f, 0.70f, true, false, true),
  HIGH("High", 1.0f, 0.90f, true, true, true),
  ULTRA("Ultra", 1.0f, 1.25f, true, true, true)
}

enum class UnicornRarity(val label: String, val badgeColorHex: Int) {
  COMMON("Common", 0xFF90A4AE.toInt()),
  UNCOMMON("Uncommon", 0xFF66BB6A.toInt()),
  RARE("Rare", 0xFF42A5F5.toInt()),
  EPIC("Epic", 0xFF9570D9.toInt()),
  LEGENDARY("Legendary", 0xFFF6D47C.toInt())
}

enum class HornDesign(val label: String) {
  SPIRAL("Royal Spiral"),
  CRYSTAL("Star Crystal"),
  TWISTED("Crown Twist"),
  SHORT("Pixie Spire")
}

enum class WingStyle(val label: String) {
  FEATHERED("Feathered"),
  BUTTERFLY("Butterfly"),
  CRYSTAL("Crystal"),
  GOLDEN("Seraph Gold")
}

enum class HairStyle(val label: String) {
  CURLS("Princess Curls"),
  TWIN_BUNS("Royal Twin Buns"),
  BRAID("Sunlit Braid"),
  PONYTAIL("Star Ponytail")
}

enum class OutfitStyle(val label: String) {
  PRINCESS_GOWN("Princess Gown"),
  RACING_TUNIC("Racing Tunic"),
  CELESTIAL_CAPE("Star Cape")
}

enum class TrailStyle(val label: String, val colorHex: Int) {
  GOLD_SPARKS("Golden Sparks", 0xFFF6D47C.toInt()),
  PINK_PETALS("Rose Petals", 0xFFF4A4C7.toInt()),
  SKY_STARS("Sky Stardust", 0xFFA8DDF5.toInt()),
  ROYAL_PRISM("Royal Prism", 0xFF9570D9.toInt())
}

data class RiderCustomization(
  val customName: String = "Princess Aria",
  val racingNumber: Int = 7,
  val hairStyle: HairStyle = HairStyle.CURLS,
  val hairColor: Int = 0xFF3B2316.toInt(),
  val eyeColor: Int = 0xFF3D274D.toInt(),
  val skinColor: Int = 0xFFF4C7A5.toInt(),
  val outfitStyle: OutfitStyle = OutfitStyle.PRINCESS_GOWN,
  val dressColor: Int = 0xFFF479B0.toInt(),
  val trimColor: Int = 0xFFF6D47C.toInt(),
  val bootColor: Int = 0xFFF6D47C.toInt(),
  val gloveColor: Int = 0xFFFFF8F0.toInt(),
  val crownGemColor: Int = 0xFFFF4081.toInt(),
  val showCrown: Boolean = true
)

data class UnicornCustomization(
  val bodyColor: Int = 0xFFFFF8F2.toInt(),
  val maneColor: Int = 0xFFF48FB1.toInt(),
  val tailColor: Int = 0xFFFFD1DC.toInt(),
  val hornDesign: HornDesign = HornDesign.SPIRAL,
  val hornColor: Int = 0xFFF6D47C.toInt(),
  val eyeColor: Int = 0xFF2B1840.toInt(),
  val wingStyle: WingStyle = WingStyle.FEATHERED,
  val wingColor: Int = 0xFFFFFAF5.toInt(),
  val saddleColor: Int = 0xFFF479B0.toInt(),
  val bridleColor: Int = 0xFFF6D47C.toInt(),
  val armorColor: Int = 0xFFF6D47C.toInt(),
  val hasArmor: Boolean = true,
  val gemColor: Int = 0xFFFF5C9E.toInt(),
  val trailStyle: TrailStyle = TrailStyle.GOLD_SPARKS,
  val particleAura: Boolean = true
)

data class UnicornStats(
  val baseSpeed: Float,
  val maxSpeed: Float,
  val acceleration: Float,
  val stamina: Float,
  val boostPower: Float,
  val recoveryRate: Float,
  val agility: Float = 1.0f,
  val flightPower: Float = 1.5f,
  val flightDuration: Float = 3.2f
)

data class UnicornDef(
  val id: String,
  val name: String,
  val rarity: UnicornRarity,
  val tier: String,
  val winged: Boolean,
  val bodyColor: Int,
  val maneColor: Int,
  val maneAccent: Int,
  val hornColor: Int,
  val gemColor: Int,
  val wingColor: Int = 0xFFFFFAF5.toInt(),
  val wingTipColor: Int = 0xFFF4A4C7.toInt(),
  val rainbowMane: Boolean = false,
  val cost: Int,
  val requiredTrophies: Int,
  val stats: UnicornStats,
  val description: String
)

data class RiderDef(
  val id: String,
  val name: String,
  val title: String,
  val dressColor: Int,
  val trimColor: Int,
  val hairColor: Int,
  val skinColor: Int,
  val crownGem: Int,
  val hasTwinBuns: Boolean,
  val hairStyle: HairStyle,
  val perkLabel: String,
  val cost: Int,
  val description: String
)

data class TrackDef(
  val id: String,
  val number: Int,
  val name: String,
  val subtitle: String,
  val difficulty: String,
  val length: Float, // 3x original extended length
  val cost: Int,
  val requiredTrophies: Int,
  val skyTopColor: Int,
  val skyHorizonColor: Int,
  val fogColor: Int,
  val groundColor: Int,
  val trackBaseColor: Int,
  val borderColor: Int,
  val accentColor: Int,
  val sunColor: Int,
  val rewardCoins: List<Int>,
  val aiStrength: Float,
  val description: String
)

data class TournamentDef(
  val id: String,
  val name: String,
  val requiredTrophies: Int,
  val rounds: List<String>,
  val bonusCoins: Int,
  val bonusTrophies: Int,
  val description: String
)

data class UpgradeDef(
  val key: String,
  val name: String,
  val description: String,
  val maxLevel: Int = 30,
  val baseCost: Int,
  val stepCost: Int
)

data class AchievementDef(
  val id: String,
  val title: String,
  val description: String,
  val targetLabel: String
)

data class RacerDot(
  val isPlayer: Boolean,
  val progress: Float
)

data class HudSnapshot(
  val rank: Int = 1,
  val totalRacers: Int = 6,
  val elapsedTime: Float = 0f,
  val speedKmh: Int = 0,
  val stamina: Float = 100f,
  val maxStamina: Float = 100f,
  val progress: Float = 0f,
  val checkpointIndex: Int = 1,
  val totalCheckpoints: Int = 3,
  val racerDots: List<RacerDot> = emptyList(),
  val isWinged: Boolean = false,
  val isFlying: Boolean = false,
  val flightCooldown: Float = 0f,
  val isBoosting: Boolean = false,
  val overtaking: Boolean = false,
  val coinsCollected: Int = 0
)

data class RacerFinishEntry(
  val competitorId: String,
  val name: String,
  val unicornName: String,
  val isPlayer: Boolean,
  val rank: Int,
  val finishTime: Float
)

data class RaceResult(
  val rank: Int,
  val totalRacers: Int,
  val completionTime: Float,
  val topSpeedKmh: Int,
  val avgSpeedKmh: Int,
  val collectedTrackCoins: Int,
  val totalCoinsEarned: Int,
  val trophiesEarned: Int,
  val xpEarned: Int = 0,
  val finisherEntries: List<RacerFinishEntry> = emptyList(),
  val tournamentNote: String = "",
  val hasNextTournamentStage: Boolean = false,
  val rewardBreakdownNote: String = ""
)

data class ActiveTournament(
  val cup: TournamentDef,
  val roundIndex: Int = 0,
  val points: Int = 0
)

enum class ChampionshipPhase {
  SETUP,
  PARTICIPANTS,
  ROUND_INTRO,
  RACING,
  ROUND_RESULTS,
  COMPLETED
}

data class EliminationRecord(
  val roundNumber: Int,
  val trackId: String,
  val competitorId: String,
  val competitorName: String,
  val rankInRound: Int,
  val totalPoints: Int,
  val cumulativeTime: Float
)

data class ChampionshipReward(
  val championshipId: String = "",
  val bonusCoins: Int = 0,
  val bonusTrophies: Int = 0,
  val medalTier: String = "", // "GOLD", "SILVER", "BRONZE", or ""
  val trophyName: String = "",
  val unlocksChampionAchievement: Boolean = false
)

data class ChampionshipStanding(
  val position: Int,
  val competitor: EliminationCompetitor,
  val isEliminated: Boolean,
  val eliminatedInRound: Int?
)

data class EliminationCompetitor(
  val id: String,
  val name: String,
  val isPlayer: Boolean,
  val unicorn: UnicornDef,
  val rider: RiderDef,
  val aiVariance: Float,
  val roundRanks: List<Int> = emptyList(),
  val roundTimes: List<Float> = emptyList(),
  val roundPoints: List<Int> = emptyList(),
  val totalPoints: Int = 0,
  val cumulativeTime: Float = 0f,
  val bestRank: Int = 6,
  val eliminatedInRound: Int? = null
)

data class EliminationRoundResult(
  val roundNumber: Int,
  val track: TrackDef,
  val standings: List<EliminationCompetitor>,
  val eliminated: EliminationCompetitor?,
  val advancing: List<EliminationCompetitor>,
  val playerEliminated: Boolean
)

data class ChampionshipTierDef(
  val id: String,
  val name: String,
  val shortName: String,
  val tierOrder: Int,
  val difficultyLabel: String,
  val description: String,
  val minPlayerLevel: Int,
  val minRacesCompleted: Int,
  val minTrophies: Int,
  val minCompletedTournaments: Int,
  val minUnlockedTracks: Int,
  val aiStrengthScale: Float,
  val goldBonusCoins: Int,
  val silverBonusCoins: Int,
  val bronzeBonusCoins: Int,
  val goldBonusTrophies: Int,
  val silverBonusTrophies: Int,
  val bronzeBonusTrophies: Int,
  val participationCoinsPerRound: Int,
  val unlocksChampionAchievement: Boolean,
  val recommendedTrackIds: List<String>
)

data class ChampionshipTierStatus(
  val tier: ChampionshipTierDef,
  val isUnlocked: Boolean,
  val progressFraction: Float,
  val missingRequirements: List<String>
)

data class EliminationChampionshipState(
  val championshipId: String = "champ_default",
  val tracks: List<TrackDef>,
  val currentRound: Int = 1, // 1..3 (NO 4th race)
  val phase: ChampionshipPhase = ChampionshipPhase.SETUP,
  val competitors: List<EliminationCompetitor>,
  val roundHistory: List<EliminationRoundResult> = emptyList(),
  val completedRoundNumbers: Set<Int> = emptySet(),
  val eliminationRecords: List<EliminationRecord> = emptyList(),
  val lastRoundResult: EliminationRoundResult? = null,
  val finalPodium: List<EliminationCompetitor> = emptyList(),
  val reward: ChampionshipReward = ChampionshipReward(),
  val rewardClaimed: Boolean = false,
  val bonusCoins: Int = 0,
  val trophyAwarded: String = "",
  val isComplete: Boolean = false,
  val tierId: String = "royal_elimination"
)

data class PlayerSaveState(
  val coins: Int = 200,
  val trophies: Int = 0,
  val goldMedals: Int = 0,
  val silverMedals: Int = 0,
  val bronzeMedals: Int = 0,
  val racesWon: Int = 0,
  val racesCompleted: Int = 0,
  val totalXp: Int = 0,
  val unlockedUnicorns: Set<String> = setOf("pearl_rose"),
  val unlockedRiders: Set<String> = setOf("aria"),
  val unlockedTracks: Set<String> = setOf("royal_garden", "rainbow_kingdom"),
  val selectedUnicorn: String = "pearl_rose",
  val selectedRider: String = "aria",
  val selectedTrack: String = "royal_garden",
  val upgradeSpeed: Int = 1,
  val upgradeAcceleration: Int = 1,
  val upgradeStamina: Int = 1,
  val upgradeRecovery: Int = 1,
  val upgradeBoost: Int = 1,
  val upgradeAgility: Int = 1,
  val upgradeFlight: Int = 1,
  val unicornXp: Map<String, Int> = emptyMap(),
  val riderCustom: RiderCustomization = RiderCustomization(),
  val unicornCustom: UnicornCustomization = UnicornCustomization(),
  val completedTournaments: Set<String> = emptySet(),
  val championshipWins: Int = 0,
  val claimedChampionshipRewardIds: Set<String> = emptySet(),
  val achievements: Set<String> = emptySet(),
  val bestTimes: Map<String, Float> = emptyMap(),
  val musicEnabled: Boolean = true,
  val sfxEnabled: Boolean = true,
  val cameraShakeEnabled: Boolean = true,
  val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
  val claimedLevelMilestones: Set<Int> = emptySet(),
  val claimedAchievementRewardIds: Set<String> = emptySet(),
  val lastDailyClaimEpochDay: Long = -1L,
  val dailyRewardStreak: Int = 0,
  val processedTransactionIds: Set<String> = emptySet()
) {
  fun playerLevel(): Int = (1 + totalXp / 300).coerceAtLeast(1)

  fun levelXpProgress(): Float = ((totalXp % 300) / 300f).coerceIn(0f, 1f)

  fun upgradeLevel(key: String): Int = when (key) {
    "speed" -> upgradeSpeed
    "acceleration" -> upgradeAcceleration
    "stamina" -> upgradeStamina
    "recovery" -> upgradeRecovery
    "boost" -> upgradeBoost
    "agility" -> upgradeAgility
    "flight" -> upgradeFlight
    else -> 1
  }.coerceIn(1, 30)

  fun unicornLevel(id: String): Int {
    val xp = unicornXp[id] ?: 0
    return (1 + xp / 120).coerceIn(1, 30)
  }

  fun upgradeCost(def: UpgradeDef): Int =
    com.example.game.economy.UpgradeEconomy.costForNextLevel(def, upgradeLevel(def.key))

  fun averageUpgradeLevel(): Int =
    (upgradeSpeed + upgradeAcceleration + upgradeStamina + upgradeRecovery + upgradeBoost + upgradeAgility + upgradeFlight) / 7
}
