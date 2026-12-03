package com.example.game.model

enum class GameScreen {
  LOADING,
  MENU,
  UNICORNS,
  RIDERS,
  TRACKS,
  UPGRADES,
  TOURNAMENT,
  SETTINGS,
  COUNTDOWN,
  RACING,
  PAUSED,
  FINISHED,
  RESULTS
}

enum class GraphicsQuality(val label: String, val renderScale: Float) {
  LOW("Battery Saver", 0.72f),
  MEDIUM("Balanced", 0.88f),
  HIGH("Royal High", 1.0f)
}

data class UnicornStats(
  val baseSpeed: Float,
  val maxSpeed: Float,
  val acceleration: Float,
  val stamina: Float,
  val boostPower: Float,
  val recoveryRate: Float,
  val flightPower: Float = 1.5f,
  val flightDuration: Float = 3.2f
)

data class UnicornDef(
  val id: String,
  val name: String,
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
  val perkLabel: String,
  val cost: Int,
  val description: String
)

data class TrackDef(
  val id: String,
  val name: String,
  val subtitle: String,
  val difficulty: String,
  val length: Float,
  val cost: Int,
  val requiredTrophies: Int,
  val skyTopColor: Int,
  val skyHorizonColor: Int,
  val fogColor: Int,
  val trackBaseColor: Int,
  val borderColor: Int,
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
  val maxLevel: Int = 5,
  val baseCost: Int,
  val stepCost: Int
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
  val racerDots: List<RacerDot> = emptyList(),
  val isWinged: Boolean = false,
  val isFlying: Boolean = false,
  val flightCooldown: Float = 0f,
  val isBoosting: Boolean = false,
  val overtaking: Boolean = false,
  val coinsCollected: Int = 0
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
  val tournamentNote: String = "",
  val hasNextTournamentStage: Boolean = false
)

data class ActiveTournament(
  val cup: TournamentDef,
  val roundIndex: Int = 0,
  val points: Int = 0
)

data class PlayerSaveState(
  val coins: Int = 120,
  val trophies: Int = 0,
  val racesWon: Int = 0,
  val racesCompleted: Int = 0,
  val unlockedUnicorns: Set<String> = setOf("pearl_rose"),
  val unlockedRiders: Set<String> = setOf("aria"),
  val unlockedTracks: Set<String> = setOf("royal_garden"),
  val selectedUnicorn: String = "pearl_rose",
  val selectedRider: String = "aria",
  val selectedTrack: String = "royal_garden",
  val upgradeSpeed: Int = 1,
  val upgradeAcceleration: Int = 1,
  val upgradeStamina: Int = 1,
  val upgradeBoost: Int = 1,
  val completedTournaments: Set<String> = emptySet(),
  val bestTimes: Map<String, Float> = emptyMap(),
  val musicEnabled: Boolean = true,
  val sfxEnabled: Boolean = true,
  val cameraShakeEnabled: Boolean = true,
  val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
) {
  fun upgradeLevel(key: String): Int = when (key) {
    "speed" -> upgradeSpeed
    "acceleration" -> upgradeAcceleration
    "stamina" -> upgradeStamina
    "boost" -> upgradeBoost
    else -> 1
  }
}

object GameCatalog {
  val unicorns = listOf(
    UnicornDef(
      id = "pearl_rose",
      name = "Pearl Rose",
      tier = "Basic",
      winged = false,
      bodyColor = 0xFFFFF8F2.toInt(),
      maneColor = 0xFFF48FB1.toInt(),
      maneAccent = 0xFFFFD1DC.toInt(),
      hornColor = 0xFFF6D47C.toInt(),
      gemColor = 0xFFFF5C9E.toInt(),
      cost = 0,
      requiredTrophies = 0,
      stats = UnicornStats(34f, 52f, 18f, 100f, 1.32f, 15f),
      description = "Graceful pearl-white unicorn with a flowing blossom-pink mane."
    ),
    UnicornDef(
      id = "amethyst_star",
      name = "Amethyst Star",
      tier = "Basic",
      winged = false,
      bodyColor = 0xFFFBF5FF.toInt(),
      maneColor = 0xFF9570D9.toInt(),
      maneAccent = 0xFFD4B8FF.toInt(),
      hornColor = 0xFFF6D47C.toInt(),
      gemColor = 0xFFB388FF.toInt(),
      cost = 120,
      requiredTrophies = 0,
      stats = UnicornStats(35.5f, 54f, 19.5f, 108f, 1.34f, 16f),
      description = "Royal white steed crowned with shimmering lavender locks."
    ),
    UnicornDef(
      id = "sunbeam_cream",
      name = "Sunbeam Cream",
      tier = "Basic",
      winged = false,
      bodyColor = 0xFFFFF0D6.toInt(),
      maneColor = 0xFFF6C453.toInt(),
      maneAccent = 0xFFFFF2A6.toInt(),
      hornColor = 0xFFFFD54F.toInt(),
      gemColor = 0xFFFF9E80.toInt(),
      cost = 220,
      requiredTrophies = 1,
      stats = UnicornStats(36.5f, 56f, 20f, 112f, 1.36f, 17.5f),
      description = "Warm golden-cream racer blessed by afternoon sunbeams."
    ),
    UnicornDef(
      id = "silver_frost",
      name = "Silver Frost",
      tier = "Basic",
      winged = false,
      bodyColor = 0xFFEAF2F8.toInt(),
      maneColor = 0xFF6EC6FF.toInt(),
      maneAccent = 0xFFC2E9FB.toInt(),
      hornColor = 0xFFF6D47C.toInt(),
      gemColor = 0xFF4FC3F7.toInt(),
      cost = 340,
      requiredTrophies = 2,
      stats = UnicornStats(38f, 58f, 21f, 118f, 1.38f, 18f),
      description = "Sleek silver-coated runner with an icy sky-blue mane."
    ),
    UnicornDef(
      id = "prism_dash",
      name = "Prism Dash",
      tier = "Basic",
      winged = false,
      bodyColor = 0xFFFFFFFF.toInt(),
      maneColor = 0xFFFF7EB9.toInt(),
      maneAccent = 0xFF7AFCFF.toInt(),
      hornColor = 0xFFFFE066.toInt(),
      gemColor = 0xFFFF65A3.toInt(),
      rainbowMane = true,
      cost = 480,
      requiredTrophies = 3,
      stats = UnicornStats(39.5f, 60.5f, 22.5f, 122f, 1.40f, 19f),
      description = "Radiant rainbow-maned unicorn leaving prism trails behind."
    ),
    UnicornDef(
      id = "celestia_royal",
      name = "Celestia Royal",
      tier = "Legendary Winged",
      winged = true,
      bodyColor = 0xFFFFFCF8.toInt(),
      maneColor = 0xFFF4A4C7.toInt(),
      maneAccent = 0xFFFFF0F5.toInt(),
      hornColor = 0xFFFFD76A.toInt(),
      gemColor = 0xFFFF4081.toInt(),
      wingColor = 0xFFFFFAF5.toInt(),
      wingTipColor = 0xFFF4A4C7.toInt(),
      cost = 650,
      requiredTrophies = 3,
      stats = UnicornStats(41.5f, 64f, 24f, 132f, 1.44f, 21f, 1.56f, 3.4f),
      description = "Legendary white winged unicorn with pink gemstones. Unlocks Magical Flight!"
    ),
    UnicornDef(
      id = "aurora_skywing",
      name = "Aurora Skywing",
      tier = "Legendary Winged",
      winged = true,
      bodyColor = 0xFFF9F5FF.toInt(),
      maneColor = 0xFF9570D9.toInt(),
      maneAccent = 0xFFA8DDF5.toInt(),
      hornColor = 0xFFFFE082.toInt(),
      gemColor = 0xFF7C4DFF.toInt(),
      wingColor = 0xFFF5F0FF.toInt(),
      wingTipColor = 0xFF9570D9.toInt(),
      cost = 900,
      requiredTrophies = 5,
      stats = UnicornStats(43f, 66.5f, 25.5f, 140f, 1.46f, 22f, 1.62f, 3.8f),
      description = "Soars above clouds with twilight-violet feathered wings."
    ),
    UnicornDef(
      id = "solar_empress",
      name = "Solar Empress",
      tier = "Mythic Winged",
      winged = true,
      bodyColor = 0xFFFFF9EE.toInt(),
      maneColor = 0xFFF6D47C.toInt(),
      maneAccent = 0xFFF4A4C7.toInt(),
      hornColor = 0xFFFFEB3B.toInt(),
      gemColor = 0xFFFF6E9C.toInt(),
      wingColor = 0xFFFFFEF8.toInt(),
      wingTipColor = 0xFFF6D47C.toInt(),
      rainbowMane = true,
      cost = 1250,
      requiredTrophies = 7,
      stats = UnicornStats(45f, 70f, 27f, 150f, 1.50f, 24f, 1.70f, 4.2f),
      description = "Champion of the Royal Sky Realm with radiant golden-tipped wings."
    )
  )

  val riders = listOf(
    RiderDef(
      id = "aria",
      name = "Princess Aria",
      title = "Rose Crown",
      dressColor = 0xFFF479B0.toInt(),
      trimColor = 0xFFF6D47C.toInt(),
      hairColor = 0xFF3B2316.toInt(),
      skinColor = 0xFFF4C7A5.toInt(),
      crownGem = 0xFFFF4081.toInt(),
      hasTwinBuns = false,
      perkLabel = "+5% Boost Endurance",
      cost = 0,
      description = "Cheerful royal racer in a blossom-pink petal gown and ruby tiara."
    ),
    RiderDef(
      id = "luna",
      name = "Princess Luna",
      title = "Starlight Rider",
      dressColor = 0xFF9570D9.toInt(),
      trimColor = 0xFFA8DDF5.toInt(),
      hairColor = 0xFF261C3A.toInt(),
      skinColor = 0xFFF8D2B8.toInt(),
      crownGem = 0xFF80D8FF.toInt(),
      hasTwinBuns = true,
      perkLabel = "+6% Stamina Recovery",
      cost = 100,
      description = "Graceful violet-dressed rider with shimmering starlight ribbons."
    ),
    RiderDef(
      id = "chloe",
      name = "Princess Chloe",
      title = "Sunbeam Dancer",
      dressColor = 0xFFF6C95E.toInt(),
      trimColor = 0xFFFFF8F0.toInt(),
      hairColor = 0xFFD99B38.toInt(),
      skinColor = 0xFFF9D5B9.toInt(),
      crownGem = 0xFFFF80AB.toInt(),
      hasTwinBuns = false,
      perkLabel = "+4% Top Speed",
      cost = 160,
      description = "Radiant golden-gown racer with a sunlit braided crown."
    ),
    RiderDef(
      id = "maya",
      name = "Princess Maya",
      title = "Sky Whisperer",
      dressColor = 0xFF6EC6F0.toInt(),
      trimColor = 0xFFF6D47C.toInt(),
      hairColor = 0xFF5C3317.toInt(),
      skinColor = 0xFFE6AD85.toInt(),
      crownGem = 0xFF64FFDA.toInt(),
      hasTwinBuns = false,
      perkLabel = "+5% Acceleration",
      cost = 220,
      description = "Energetic sky-blue rider who excels at brisk starts."
    ),
    RiderDef(
      id = "sofia",
      name = "Princess Sofia",
      title = "Meadow Blossom",
      dressColor = 0xFFFF85A2.toInt(),
      trimColor = 0xFFD4B8FF.toInt(),
      hairColor = 0xFF9B4D2B.toInt(),
      skinColor = 0xFFF6CBB0.toInt(),
      crownGem = 0xFFEA80FC.toInt(),
      hasTwinBuns = false,
      perkLabel = "+10% Coin Bonus",
      cost = 280,
      description = "Flower-loving princess with coral-rose silk skirts."
    ),
    RiderDef(
      id = "zara",
      name = "Princess Zara",
      title = "Celestial Champion",
      dressColor = 0xFFB388FF.toInt(),
      trimColor = 0xFFFFD76A.toInt(),
      hairColor = 0xFF1E1828.toInt(),
      skinColor = 0xFFD99B72.toInt(),
      crownGem = 0xFFFFD740.toInt(),
      hasTwinBuns = true,
      perkLabel = "+8% Flight & Boost",
      cost = 360,
      description = "Royal tournament ace wearing lavender-gold celestial regalia."
    )
  )

  val tracks = listOf(
    TrackDef(
      id = "royal_garden",
      name = "Royal Flower Garden",
      subtitle = "Sunlit Blossom Meadows & Golden Castle",
      difficulty = "Easy",
      length = 1050f,
      cost = 0,
      requiredTrophies = 0,
      skyTopColor = 0xFF8BC8F6.toInt(),
      skyHorizonColor = 0xFFF8B9C6.toInt(),
      fogColor = 0xFFF7C9D4.toInt(),
      trackBaseColor = 0xFFF7D8E8.toInt(),
      borderColor = 0xFFF6D47C.toInt(),
      rewardCoins = listOf(140, 95, 65, 45, 30, 20),
      aiStrength = 0.90f,
      description = "Gallop past pink flower meadows, white royal fences, and butterflies toward the sunset castle."
    ),
    TrackDef(
      id = "rainbow_kingdom",
      name = "Rainbow Kingdom",
      subtitle = "Prism Arches, Crystal Falls & Sparkles",
      difficulty = "Medium",
      length = 1280f,
      cost = 180,
      requiredTrophies = 1,
      skyTopColor = 0xFF6EC3F4.toInt(),
      skyHorizonColor = 0xFFD9B3FF.toInt(),
      fogColor = 0xFFD9C7FF.toInt(),
      trackBaseColor = 0xFFFFFFFF.toInt(),
      borderColor = 0xFFF4A4C7.toInt(),
      rewardCoins = listOf(210, 145, 100, 65, 45, 30),
      aiStrength = 0.98f,
      description = "Dash beneath luminous rainbow arches, crystal clusters, and sparkling waterfalls."
    ),
    TrackDef(
      id = "cloud_palace",
      name = "Cloud Palace",
      subtitle = "Floating Sky Islands & Golden Towers",
      difficulty = "Challenging",
      length = 1480f,
      cost = 350,
      requiredTrophies = 3,
      skyTopColor = 0xFF70A8F5.toInt(),
      skyHorizonColor = 0xFFFFD1B3.toInt(),
      fogColor = 0xFFF3D7EE.toInt(),
      trackBaseColor = 0xFFFFF8F0.toInt(),
      borderColor = 0xFFA8DDF5.toInt(),
      rewardCoins = listOf(300, 200, 140, 95, 65, 45),
      aiStrength = 1.06f,
      description = "Soar across glowing sky bridges between floating islands, clouds, and golden towers."
    )
  )

  val tournaments = listOf(
    TournamentDef(
      id = "garden_cup",
      name = "Blossom Royal Cup",
      requiredTrophies = 0,
      rounds = listOf("royal_garden", "rainbow_kingdom"),
      bonusCoins = 280,
      bonusTrophies = 2,
      description = "A two-stage royal derby across the Flower Garden and Rainbow Kingdom."
    ),
    TournamentDef(
      id = "rainbow_cup",
      name = "Prism Crown Championship",
      requiredTrophies = 2,
      rounds = listOf("rainbow_kingdom", "cloud_palace"),
      bonusCoins = 450,
      bonusTrophies = 3,
      description = "High-speed magical circuits testing boost timing and crystal-ridge racing."
    ),
    TournamentDef(
      id = "celestial_cup",
      name = "Celestial Winged Grand Prix",
      requiredTrophies = 4,
      rounds = listOf("royal_garden", "rainbow_kingdom", "cloud_palace"),
      bonusCoins = 750,
      bonusTrophies = 4,
      description = "The ultimate three-realm Royal Cup for master riders and winged unicorns!"
    )
  )

  val upgrades = listOf(
    UpgradeDef("speed", "Gallop Speed", "Increases base and maximum racing speed.", 5, 90, 85),
    UpgradeDef("acceleration", "Swift Stride", "Reaches top speed faster out of the gate.", 5, 80, 75),
    UpgradeDef("stamina", "Royal Stamina", "Expands stamina capacity and recovery rate.", 5, 85, 80),
    UpgradeDef("boost", "Starlight Boost", "Strengthens speed boost and winged flight thrust.", 5, 100, 95)
  )

  fun unicornById(id: String): UnicornDef = unicorns.find { it.id == id } ?: unicorns.first()
  fun riderById(id: String): RiderDef = riders.find { it.id == id } ?: riders.first()
  fun trackById(id: String): TrackDef = tracks.find { it.id == id } ?: tracks.first()
}
