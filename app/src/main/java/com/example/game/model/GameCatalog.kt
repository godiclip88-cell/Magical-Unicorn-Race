package com.example.game.model

object GameCatalog {
  val unicorns = listOf(
    UnicornDef(
      id = "pearl_rose",
      name = "Pearl Rose",
      rarity = UnicornRarity.COMMON,
      tier = "Common",
      winged = false,
      bodyColor = 0xFFFFF8F2.toInt(),
      maneColor = 0xFFF48FB1.toInt(),
      maneAccent = 0xFFFFD1DC.toInt(),
      hornColor = 0xFFF6D47C.toInt(),
      gemColor = 0xFFFF5C9E.toInt(),
      cost = 0,
      requiredTrophies = 0,
      stats = UnicornStats(35f, 54f, 18.5f, 110f, 1.32f, 16f, 1.0f),
      description = "Graceful pearl-white unicorn with a flowing blossom-pink mane."
    ),
    UnicornDef(
      id = "amethyst_star",
      name = "Amethyst Star",
      rarity = UnicornRarity.UNCOMMON,
      tier = "Uncommon",
      winged = false,
      bodyColor = 0xFFFBF5FF.toInt(),
      maneColor = 0xFF9570D9.toInt(),
      maneAccent = 0xFFD4B8FF.toInt(),
      hornColor = 0xFFF6D47C.toInt(),
      gemColor = 0xFFB388FF.toInt(),
      cost = 120,
      requiredTrophies = 0,
      stats = UnicornStats(36.5f, 56f, 19.5f, 118f, 1.34f, 17f, 1.04f),
      description = "Royal white steed crowned with shimmering lavender locks."
    ),
    UnicornDef(
      id = "sunbeam_cream",
      name = "Sunbeam Cream",
      rarity = UnicornRarity.UNCOMMON,
      tier = "Uncommon",
      winged = false,
      bodyColor = 0xFFFFF0D6.toInt(),
      maneColor = 0xFFF6C453.toInt(),
      maneAccent = 0xFFFFF2A6.toInt(),
      hornColor = 0xFFFFD54F.toInt(),
      gemColor = 0xFFFF9E80.toInt(),
      cost = 220,
      requiredTrophies = 1,
      stats = UnicornStats(37.5f, 58f, 20.5f, 122f, 1.36f, 18f, 1.08f),
      description = "Warm golden-cream racer blessed by afternoon sunbeams."
    ),
    UnicornDef(
      id = "silver_frost",
      name = "Silver Frost",
      rarity = UnicornRarity.RARE,
      tier = "Rare",
      winged = false,
      bodyColor = 0xFFEAF2F8.toInt(),
      maneColor = 0xFF6EC6FF.toInt(),
      maneAccent = 0xFFC2E9FB.toInt(),
      hornColor = 0xFFF6D47C.toInt(),
      gemColor = 0xFF4FC3F7.toInt(),
      cost = 340,
      requiredTrophies = 2,
      stats = UnicornStats(39f, 60f, 21.5f, 128f, 1.38f, 19f, 1.12f),
      description = "Sleek silver-coated runner with an icy sky-blue mane."
    ),
    UnicornDef(
      id = "prism_dash",
      name = "Prism Dash",
      rarity = UnicornRarity.EPIC,
      tier = "Epic",
      winged = false,
      bodyColor = 0xFFFFFFFF.toInt(),
      maneColor = 0xFFFF7EB9.toInt(),
      maneAccent = 0xFF7AFCFF.toInt(),
      hornColor = 0xFFFFE066.toInt(),
      gemColor = 0xFFFF65A3.toInt(),
      rainbowMane = true,
      cost = 480,
      requiredTrophies = 3,
      stats = UnicornStats(40.5f, 62.5f, 22.8f, 134f, 1.41f, 20f, 1.16f),
      description = "Radiant rainbow-maned unicorn leaving prism trails behind."
    ),
    UnicornDef(
      id = "celestia_royal",
      name = "Celestia Royal",
      rarity = UnicornRarity.LEGENDARY,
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
      stats = UnicornStats(42.5f, 65f, 24f, 142f, 1.44f, 22f, 1.2f, 1.56f, 3.6f),
      description = "Legendary white winged unicorn with pink gemstones. Unlocks Magical Flight!"
    ),
    UnicornDef(
      id = "aurora_skywing",
      name = "Aurora Skywing",
      rarity = UnicornRarity.LEGENDARY,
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
      stats = UnicornStats(44f, 67.5f, 25.5f, 150f, 1.46f, 23f, 1.24f, 1.62f, 4.0f),
      description = "Soars above clouds with twilight-violet feathered wings."
    ),
    UnicornDef(
      id = "solar_empress",
      name = "Solar Empress",
      rarity = UnicornRarity.LEGENDARY,
      tier = "Mythic Legendary",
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
      stats = UnicornStats(46f, 71f, 27f, 160f, 1.50f, 25f, 1.28f, 1.70f, 4.4f),
      description = "Champion of the Royal Sky Realm with radiant golden-tipped wings."
    )
  )

  val riders = listOf(
    RiderDef("aria", "Princess Aria", "Rose Crown", 0xFFF479B0.toInt(), 0xFFF6D47C.toInt(), 0xFF3B2316.toInt(), 0xFFF4C7A5.toInt(), 0xFFFF4081.toInt(), false, HairStyle.CURLS, "+5% Boost Endurance", 0, "Cheerful royal racer in a blossom-pink petal gown and ruby tiara."),
    RiderDef("luna", "Princess Luna", "Starlight Rider", 0xFF9570D9.toInt(), 0xFFA8DDF5.toInt(), 0xFF261C3A.toInt(), 0xFFF8D2B8.toInt(), 0xFF80D8FF.toInt(), true, HairStyle.TWIN_BUNS, "+6% Stamina Recovery", 100, "Graceful violet-dressed rider with shimmering starlight ribbons."),
    RiderDef("chloe", "Princess Chloe", "Sunbeam Dancer", 0xFFF6C95E.toInt(), 0xFFFFF8F0.toInt(), 0xFFD99B38.toInt(), 0xFFF9D5B9.toInt(), 0xFFFF80AB.toInt(), false, HairStyle.BRAID, "+4% Top Speed", 160, "Radiant golden-gown racer with a sunlit braided crown."),
    RiderDef("maya", "Princess Maya", "Sky Whisperer", 0xFF6EC6F0.toInt(), 0xFFF6D47C.toInt(), 0xFF5C3317.toInt(), 0xFFE6AD85.toInt(), 0xFF64FFDA.toInt(), false, HairStyle.PONYTAIL, "+5% Acceleration", 220, "Energetic sky-blue rider who excels at brisk starts."),
    RiderDef("sofia", "Princess Sofia", "Meadow Blossom", 0xFFFF85A2.toInt(), 0xFFD4B8FF.toInt(), 0xFF9B4D2B.toInt(), 0xFFF6CBB0.toInt(), 0xFFEA80FC.toInt(), false, HairStyle.CURLS, "+10% Coin Bonus", 280, "Flower-loving princess with coral-rose silk skirts."),
    RiderDef("zara", "Princess Zara", "Celestial Champion", 0xFFB388FF.toInt(), 0xFFFFD76A.toInt(), 0xFF1E1828.toInt(), 0xFFD99B72.toInt(), 0xFFFFD740.toInt(), true, HairStyle.TWIN_BUNS, "+8% Flight & Boost", 360, "Royal tournament ace wearing lavender-gold celestial regalia.")
  )

  // EXACTLY 10 TRACKS — all extended to 3x their original distance!
  val tracks = listOf(
    TrackDef(
      id = "royal_garden", number = 1,
      name = "Royal Flower Garden", subtitle = "Pink Meadows, Fences & Sunset Castle",
      difficulty = "Easy", length = 3150f, cost = 0, requiredTrophies = 0,
      skyTopColor = 0xFF8BC8F6.toInt(), skyHorizonColor = 0xFFF8B9C6.toInt(), fogColor = 0xFFF7C9D4.toInt(),
      groundColor = 0xFF82CC89.toInt(), trackBaseColor = 0xFFF7D8E8.toInt(), borderColor = 0xFFF6D47C.toInt(),
      accentColor = 0xFFFF85B3.toInt(), sunColor = 0xFFFFE49E.toInt(),
      rewardCoins = listOf(220, 150, 100, 70, 50, 35), aiStrength = 0.88f,
      description = "3x extended meadow derby past blooming pink flowers, white fences, butterflies, and golden castle spires."
    ),
    TrackDef(
      id = "rainbow_kingdom", number = 2,
      name = "Rainbow Kingdom", subtitle = "Rainbow Arches, Waterfalls & Crystals",
      difficulty = "Easy", length = 3840f, cost = 0, requiredTrophies = 0,
      skyTopColor = 0xFF6EC3F4.toInt(), skyHorizonColor = 0xFFD9B3FF.toInt(), fogColor = 0xFFD9C7FF.toInt(),
      groundColor = 0xFFAD98DE.toInt(), trackBaseColor = 0xFFFFFFFF.toInt(), borderColor = 0xFFF4A4C7.toInt(),
      accentColor = 0xFF6EC6FF.toInt(), sunColor = 0xFFFFF1A8.toInt(),
      rewardCoins = listOf(260, 180, 125, 85, 60, 40), aiStrength = 0.92f,
      description = "3x extended rainbow circuit beneath luminous prism arches, sparkling waterfalls, and crystal clusters."
    ),
    TrackDef(
      id = "cloud_palace", number = 3,
      name = "Cloud Palace", subtitle = "Floating Islands & Golden Sky Towers",
      difficulty = "Medium", length = 4440f, cost = 220, requiredTrophies = 1,
      skyTopColor = 0xFF70A8F5.toInt(), skyHorizonColor = 0xFFFFD1B3.toInt(), fogColor = 0xFFF3D7EE.toInt(),
      groundColor = 0xFFFFEAF6.toInt(), trackBaseColor = 0xFFFFF8F0.toInt(), borderColor = 0xFFA8DDF5.toInt(),
      accentColor = 0xFFF6D47C.toInt(), sunColor = 0xFFFFE082.toInt(),
      rewardCoins = listOf(310, 210, 145, 100, 70, 45), aiStrength = 0.96f,
      description = "3x extended sky-bridge race among floating islands, glowing clouds, and golden towers."
    ),
    TrackDef(
      id = "enchanted_forest", number = 4,
      name = "Enchanted Forest", subtitle = "Ancient Trees & Glowing Flora",
      difficulty = "Medium", length = 3600f, cost = 260, requiredTrophies = 2,
      skyTopColor = 0xFF4CA8A8.toInt(), skyHorizonColor = 0xFFC7EFC8.toInt(), fogColor = 0xFFBDE6CE.toInt(),
      groundColor = 0xFF4E9966.toInt(), trackBaseColor = 0xFFE9F2DA.toInt(), borderColor = 0xFF95E1B8.toInt(),
      accentColor = 0xFFF4A4C7.toInt(), sunColor = 0xFFFFF2B2.toInt(),
      rewardCoins = listOf(330, 225, 155, 105, 75, 50), aiStrength = 0.99f,
      description = "Mystical emerald canopy lined with glowing blossoms, ancient trunks, and shimmering fairy fireflies."
    ),
    TrackDef(
      id = "golden_desert", number = 5,
      name = "Golden Desert", subtitle = "Sunlit Dunes & Desert Palaces",
      difficulty = "Medium", length = 3900f, cost = 300, requiredTrophies = 3,
      skyTopColor = 0xFF66B2F2.toInt(), skyHorizonColor = 0xFFFFD58F.toInt(), fogColor = 0xFFF8D6A4.toInt(),
      groundColor = 0xFFECC17A.toInt(), trackBaseColor = 0xFFFFE8BF.toInt(), borderColor = 0xFFF6C453.toInt(),
      accentColor = 0xFFFF9E80.toInt(), sunColor = 0xFFFFE99A.toInt(),
      rewardCoins = listOf(360, 245, 170, 115, 80, 55), aiStrength = 1.02f,
      description = "Warm golden sand dunes stretching past royal sandstone domes, oasis palms, and desert arches."
    ),
    TrackDef(
      id = "crystal_ice", number = 6,
      name = "Crystal Ice Kingdom", subtitle = "Snow Paths, Blue Crystals & Frozen Falls",
      difficulty = "Challenging", length = 4050f, cost = 350, requiredTrophies = 4,
      skyTopColor = 0xFF70B9F5.toInt(), skyHorizonColor = 0xFFD9F3FF.toInt(), fogColor = 0xFFD6EFFF.toInt(),
      groundColor = 0xFFECF7FF.toInt(), trackBaseColor = 0xFFCDEEFF.toInt(), borderColor = 0xFF90CAF9.toInt(),
      accentColor = 0xFF64B5F6.toInt(), sunColor = 0xFFFFFFFF.toInt(),
      rewardCoins = listOf(390, 270, 185, 125, 85, 60), aiStrength = 1.04f,
      description = "Glittering frost paths flanked by sapphire ice spires, frozen waterfalls, and drifting snow sparkles."
    ),
    TrackDef(
      id = "crystal_ocean", number = 7,
      name = "Crystal Ocean", subtitle = "Underwater Tunnels & Turquoise Reefs",
      difficulty = "Challenging", length = 4200f, cost = 400, requiredTrophies = 5,
      skyTopColor = 0xFF1F9BB5.toInt(), skyHorizonColor = 0xFF8EF0E6.toInt(), fogColor = 0xFF6ED5D9.toInt(),
      groundColor = 0xFF39A9B5.toInt(), trackBaseColor = 0xFFD4F8F7.toInt(), borderColor = 0xFF64FFDA.toInt(),
      accentColor = 0xFFFF9EC4.toInt(), sunColor = 0xFFC4FFF9.toInt(),
      rewardCoins = listOf(420, 290, 200, 135, 95, 65), aiStrength = 1.06f,
      description = "Magical aquatic circuit through translucent glass-like arches, glowing corals, and rising bubbles."
    ),
    TrackDef(
      id = "sakura_kingdom", number = 8,
      name = "Sakura Kingdom", subtitle = "Cherry Blossoms & Lantern Gardens",
      difficulty = "Challenging", length = 3750f, cost = 440, requiredTrophies = 6,
      skyTopColor = 0xFFA2D4F8.toInt(), skyHorizonColor = 0xFFFFCAD9.toInt(), fogColor = 0xFFFCD2DF.toInt(),
      groundColor = 0xFF9DD99E.toInt(), trackBaseColor = 0xFFFFE6EE.toInt(), borderColor = 0xFFF48FB1.toInt(),
      accentColor = 0xFFE91E63.toInt(), sunColor = 0xFFFFE6B8.toInt(),
      rewardCoins = listOf(450, 310, 215, 145, 100, 70), aiStrength = 1.08f,
      description = "Petal-strewn sanctuary beneath sweeping sakura canopies, vermilion torii gates, and royal pagodas."
    ),
    TrackDef(
      id = "celestial_kingdom", number = 9,
      name = "Celestial Kingdom", subtitle = "Golden Sky Castles & Star Bridges",
      difficulty = "Expert", length = 4500f, cost = 520, requiredTrophies = 7,
      skyTopColor = 0xFF4F5FD9.toInt(), skyHorizonColor = 0xFFF6A8DC.toInt(), fogColor = 0xFFD3A8EB.toInt(),
      groundColor = 0xFFC4B0F0.toInt(), trackBaseColor = 0xFFFBF5FF.toInt(), borderColor = 0xFFF6D47C.toInt(),
      accentColor = 0xFFFFE066.toInt(), sunColor = 0xFFFFF0A6.toInt(),
      rewardCoins = listOf(520, 360, 250, 170, 115, 80), aiStrength = 1.11f,
      description = "High-altitude royal circuit suspended between golden astral castles and twilight nebula clouds."
    ),
    TrackDef(
      id = "royal_grand_arena", number = 10,
      name = "Royal Grand Arena", subtitle = "Championship Stadium & Royal Flags",
      difficulty = "Expert", length = 4800f, cost = 620, requiredTrophies = 8,
      skyTopColor = 0xFF7B6ED9.toInt(), skyHorizonColor = 0xFFF4A4C7.toInt(), fogColor = 0xFFEBC0DD.toInt(),
      groundColor = 0xFF7EC882.toInt(), trackBaseColor = 0xFFFFF4E6.toInt(), borderColor = 0xFFF6D47C.toInt(),
      accentColor = 0xFF9570D9.toInt(), sunColor = 0xFFFFE599.toInt(),
      rewardCoins = listOf(650, 450, 310, 210, 145, 95), aiStrength = 1.14f,
      description = "The grand championship colosseum with towering spectator stands, royal banners, and a golden triumph gate."
    )
  )

  val tournaments = listOf(
    TournamentDef("garden_cup", "Blossom Royal Cup", 0, listOf("royal_garden", "rainbow_kingdom"), 320, 2, "A welcoming two-stage royal derby across the Flower Garden and Rainbow Kingdom."),
    TournamentDef("nature_cup", "Mystic Realm Cup", 2, listOf("enchanted_forest", "sakura_kingdom"), 480, 3, "Enchanted trees and cherry blossom petals await skilled riders."),
    TournamentDef("elemental_cup", "Dunes & Frost Cup", 4, listOf("golden_desert", "crystal_ice", "crystal_ocean"), 680, 4, "Master sand, sapphire ice, and glowing ocean tunnels."),
    TournamentDef("celestial_cup", "Grand Arena Masters", 6, listOf("cloud_palace", "celestial_kingdom", "royal_grand_arena"), 950, 5, "The ultimate three-realm Royal Grand Finale!")
  )

  // 7 Upgrade Attributes, Level 1 to 30
  val upgrades = listOf(
    UpgradeDef("speed", "Speed", "Increases maximum galloping speed.", 30, 80, 45),
    UpgradeDef("acceleration", "Acceleration", "Boosts speed increase rate out of the gate.", 30, 75, 42),
    UpgradeDef("stamina", "Stamina", "Expands maximum racing energy.", 30, 75, 42),
    UpgradeDef("recovery", "Recovery", "Improves stamina regeneration rate.", 30, 70, 40),
    UpgradeDef("boost", "Boost Power", "Strengthens temporary boost thrust.", 30, 85, 48),
    UpgradeDef("agility", "Agility", "Improves lane-changing responsiveness.", 30, 70, 38),
    UpgradeDef("flight", "Flight", "Enhances winged unicorn flight speed & duration.", 30, 90, 50)
  )

  val achievements = listOf(
    AchievementDef("first_race", "Royal Debut", "Complete your first race.", "1 Race"),
    AchievementDef("first_win", "Golden Crown", "Finish in 1st place.", "1 Win"),
    AchievementDef("five_wins", "Derby Legend", "Win 5 royal races.", "5 Wins"),
    AchievementDef("winged_owner", "Keeper of Wings", "Unlock a Legendary Winged unicorn.", "1 Winged"),
    AchievementDef("studio_artist", "Royal Stylist", "Save a custom look in Character Studio.", "Customize"),
    AchievementDef("upgrade_pro", "Master Trainer", "Reach Level 5 average upgrades.", "Avg Lv 5"),
    AchievementDef("champ_winner", "Elimination Champion", "Win Gold in the Royal Elimination Championship.", "1 Gold"),
    AchievementDef("all_tracks", "Kingdom Explorer", "Unlock 6 or more tracks.", "6 Tracks"),
    AchievementDef("ten_races", "Dedicated Racer", "Complete 10 royal races.", "10 Races"),
    AchievementDef("first_cup", "Cup Victor", "Win your first Royal Tournament Cup.", "1 Cup"),
    AchievementDef("track_master", "Track Master", "Set personal best records on 5 tracks.", "5 Records"),
    AchievementDef("level_five", "Royal Level 5", "Reach Player Level 5.", "Lv 5")
  )

  val legacyAchievementAliases: Map<String, String> = mapOf(
    "first_victory" to "first_win",
    "fashion_icon" to "studio_artist",
    "upg_master" to "upgrade_pro",
    "elim_champion" to "champ_winner"
  )

  /**
   * Migrates any legacy saved achievement IDs to their canonical GameCatalog identifiers.
   * Unknown or historical IDs are preserved untouched so player progress is never lost.
   */
  fun migrateAchievementIds(savedIds: Set<String>): Set<String> {
    if (savedIds.isEmpty()) return emptySet()
    val migrated = LinkedHashSet<String>(savedIds.size)
    for (id in savedIds) {
      migrated.add(legacyAchievementAliases[id] ?: id)
    }
    return migrated
  }

  fun unicornById(id: String): UnicornDef = unicorns.find { it.id == id } ?: unicorns.first()
  fun riderById(id: String): RiderDef = riders.find { it.id == id } ?: riders.first()
  fun trackById(id: String): TrackDef = tracks.find { it.id == id } ?: tracks.first()

  fun skillUnlockForLevel(level: Int): String? = when {
    level >= 30 -> "Mythic Aura Unlocked"
    level >= 25 -> "Grand Stride Mastery"
    level >= 20 -> "Royal Slipstream"
    level >= 15 -> "Featherlight Turns"
    level >= 10 -> "Starlight Surge"
    level >= 5 -> "Swift Gate Launch"
    else -> null
  }
}
