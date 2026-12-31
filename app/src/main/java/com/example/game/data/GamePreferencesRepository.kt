package com.example.game.data

import android.app.ActivityManager
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.EliminationChampionshipState
import com.example.game.model.GameCatalog
import com.example.game.model.GraphicsQuality
import com.example.game.model.HairStyle
import com.example.game.model.HornDesign
import com.example.game.model.OutfitStyle
import com.example.game.model.PlayerSaveState
import com.example.game.model.RiderCustomization
import com.example.game.model.TrailStyle
import com.example.game.model.UnicornCustomization
import com.example.game.model.WingStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "unicorn_royal_racing_prefs")

class GamePreferencesRepository(private val context: Context) {
  private object Keys {
    // Existing v1 keys preserved verbatim for seamless backward compatibility
    val COINS = intPreferencesKey("coins")
    val TROPHIES = intPreferencesKey("trophies")
    val RACES_WON = intPreferencesKey("races_won")
    val RACES_COMPLETED = intPreferencesKey("races_completed")
    val UNLOCKED_UNICORNS = stringSetPreferencesKey("unlocked_unicorns")
    val UNLOCKED_RIDERS = stringSetPreferencesKey("unlocked_riders")
    val UNLOCKED_TRACKS = stringSetPreferencesKey("unlocked_tracks")
    val SELECTED_UNICORN = stringPreferencesKey("selected_unicorn")
    val SELECTED_RIDER = stringPreferencesKey("selected_rider")
    val SELECTED_TRACK = stringPreferencesKey("selected_track")
    val UPG_SPEED = intPreferencesKey("upg_speed")
    val UPG_ACCEL = intPreferencesKey("upg_accel")
    val UPG_STAMINA = intPreferencesKey("upg_stamina")
    val UPG_BOOST = intPreferencesKey("upg_boost")
    val COMPLETED_TOURNAMENTS = stringSetPreferencesKey("completed_tournaments")
    val BEST_TIMES_RAW = stringPreferencesKey("best_times_raw")
    val MUSIC = booleanPreferencesKey("music_enabled")
    val SFX = booleanPreferencesKey("sfx_enabled")
    val SHAKE = booleanPreferencesKey("camera_shake")
    val QUALITY = stringPreferencesKey("graphics_quality")

    // New v2 keys
    val UPG_RECOVERY = intPreferencesKey("upg_recovery")
    val UPG_AGILITY = intPreferencesKey("upg_agility")
    val UPG_FLIGHT = intPreferencesKey("upg_flight")
    val TOTAL_XP = intPreferencesKey("total_xp")
    val UNICORN_XP_RAW = stringPreferencesKey("unicorn_xp_raw")
    val GOLD_MEDALS = intPreferencesKey("gold_medals")
    val SILVER_MEDALS = intPreferencesKey("silver_medals")
    val BRONZE_MEDALS = intPreferencesKey("bronze_medals")
    val CHAMP_WINS = intPreferencesKey("champ_wins")
    val CLAIMED_CHAMP_REWARDS = stringSetPreferencesKey("claimed_champ_rewards")
    val ACTIVE_CHAMPIONSHIP_RAW = stringPreferencesKey("active_championship_raw")
    val ACHIEVEMENTS = stringSetPreferencesKey("achievements")
    val RIDER_CUSTOM = stringPreferencesKey("rider_custom_raw")
    val UNICORN_CUSTOM = stringPreferencesKey("unicorn_custom_raw")

    // Phase 7 economy & progression keys (additive, preserves all v1/v2 keys)
    val CLAIMED_LEVEL_MILESTONES = stringSetPreferencesKey("claimed_level_milestones")
    val CLAIMED_ACH_REWARDS = stringSetPreferencesKey("claimed_achievement_rewards")
    val LAST_DAILY_CLAIM_DAY = longPreferencesKey("last_daily_claim_epoch_day")
    val DAILY_REWARD_STREAK = intPreferencesKey("daily_reward_streak")
    val PROCESSED_ECONOMY_TX_IDS = stringSetPreferencesKey("processed_economy_tx_ids")
  }

  val saveFlow: Flow<PlayerSaveState> = context.dataStore.data.map { prefs ->
    val savedQualityRaw = prefs[Keys.QUALITY]
    val quality = if (savedQualityRaw != null) {
      runCatching { GraphicsQuality.valueOf(savedQualityRaw) }
        .getOrDefault(detectRecommendedQuality(context))
    } else {
      detectRecommendedQuality(context)
    }

    val bestMap = parseFloatMap(prefs[Keys.BEST_TIMES_RAW].orEmpty())
    val xpMap = parseIntMap(prefs[Keys.UNICORN_XP_RAW].orEmpty())
    val unlockedTracks = (prefs[Keys.UNLOCKED_TRACKS] ?: setOf("royal_garden")) + setOf("royal_garden", "rainbow_kingdom")

    PlayerSaveState(
      coins = prefs[Keys.COINS] ?: 200,
      trophies = prefs[Keys.TROPHIES] ?: 0,
      goldMedals = prefs[Keys.GOLD_MEDALS] ?: 0,
      silverMedals = prefs[Keys.SILVER_MEDALS] ?: 0,
      bronzeMedals = prefs[Keys.BRONZE_MEDALS] ?: 0,
      racesWon = prefs[Keys.RACES_WON] ?: 0,
      racesCompleted = prefs[Keys.RACES_COMPLETED] ?: 0,
      totalXp = prefs[Keys.TOTAL_XP] ?: 0,
      unlockedUnicorns = prefs[Keys.UNLOCKED_UNICORNS]?.takeIf { it.isNotEmpty() } ?: setOf("pearl_rose"),
      unlockedRiders = prefs[Keys.UNLOCKED_RIDERS]?.takeIf { it.isNotEmpty() } ?: setOf("aria"),
      unlockedTracks = unlockedTracks,
      selectedUnicorn = prefs[Keys.SELECTED_UNICORN] ?: "pearl_rose",
      selectedRider = prefs[Keys.SELECTED_RIDER] ?: "aria",
      selectedTrack = prefs[Keys.SELECTED_TRACK] ?: "royal_garden",
      upgradeSpeed = (prefs[Keys.UPG_SPEED] ?: 1).coerceIn(1, 30),
      upgradeAcceleration = (prefs[Keys.UPG_ACCEL] ?: 1).coerceIn(1, 30),
      upgradeStamina = (prefs[Keys.UPG_STAMINA] ?: 1).coerceIn(1, 30),
      upgradeRecovery = (prefs[Keys.UPG_RECOVERY] ?: 1).coerceIn(1, 30),
      upgradeBoost = (prefs[Keys.UPG_BOOST] ?: 1).coerceIn(1, 30),
      upgradeAgility = (prefs[Keys.UPG_AGILITY] ?: 1).coerceIn(1, 30),
      upgradeFlight = (prefs[Keys.UPG_FLIGHT] ?: 1).coerceIn(1, 30),
      unicornXp = xpMap,
      riderCustom = decodeRiderCustom(prefs[Keys.RIDER_CUSTOM].orEmpty()),
      unicornCustom = decodeUnicornCustom(prefs[Keys.UNICORN_CUSTOM].orEmpty()),
      completedTournaments = prefs[Keys.COMPLETED_TOURNAMENTS] ?: emptySet(),
      championshipWins = prefs[Keys.CHAMP_WINS] ?: 0,
      claimedChampionshipRewardIds = prefs[Keys.CLAIMED_CHAMP_REWARDS] ?: emptySet(),
      achievements = GameCatalog.migrateAchievementIds(prefs[Keys.ACHIEVEMENTS] ?: emptySet()),
      bestTimes = bestMap,
      musicEnabled = prefs[Keys.MUSIC] ?: true,
      sfxEnabled = prefs[Keys.SFX] ?: true,
      cameraShakeEnabled = prefs[Keys.SHAKE] ?: true,
      graphicsQuality = quality,
      claimedLevelMilestones = (prefs[Keys.CLAIMED_LEVEL_MILESTONES] ?: emptySet())
        .mapNotNull { it.toIntOrNull() }
        .toSet(),
      claimedAchievementRewardIds = GameCatalog.migrateAchievementIds(
        prefs[Keys.CLAIMED_ACH_REWARDS] ?: emptySet()
      ),
      lastDailyClaimEpochDay = prefs[Keys.LAST_DAILY_CLAIM_DAY] ?: -1L,
      dailyRewardStreak = (prefs[Keys.DAILY_REWARD_STREAK] ?: 0).coerceAtLeast(0),
      processedTransactionIds = prefs[Keys.PROCESSED_ECONOMY_TX_IDS] ?: emptySet()
    )
  }

  suspend fun save(state: PlayerSaveState) {
    context.dataStore.edit { prefs ->
      prefs[Keys.COINS] = state.coins
      prefs[Keys.TROPHIES] = state.trophies
      prefs[Keys.GOLD_MEDALS] = state.goldMedals
      prefs[Keys.SILVER_MEDALS] = state.silverMedals
      prefs[Keys.BRONZE_MEDALS] = state.bronzeMedals
      prefs[Keys.RACES_WON] = state.racesWon
      prefs[Keys.RACES_COMPLETED] = state.racesCompleted
      prefs[Keys.TOTAL_XP] = state.totalXp
      prefs[Keys.UNLOCKED_UNICORNS] = state.unlockedUnicorns
      prefs[Keys.UNLOCKED_RIDERS] = state.unlockedRiders
      prefs[Keys.UNLOCKED_TRACKS] = state.unlockedTracks
      prefs[Keys.SELECTED_UNICORN] = state.selectedUnicorn
      prefs[Keys.SELECTED_RIDER] = state.selectedRider
      prefs[Keys.SELECTED_TRACK] = state.selectedTrack
      prefs[Keys.UPG_SPEED] = state.upgradeSpeed.coerceIn(1, 30)
      prefs[Keys.UPG_ACCEL] = state.upgradeAcceleration.coerceIn(1, 30)
      prefs[Keys.UPG_STAMINA] = state.upgradeStamina.coerceIn(1, 30)
      prefs[Keys.UPG_RECOVERY] = state.upgradeRecovery.coerceIn(1, 30)
      prefs[Keys.UPG_BOOST] = state.upgradeBoost.coerceIn(1, 30)
      prefs[Keys.UPG_AGILITY] = state.upgradeAgility.coerceIn(1, 30)
      prefs[Keys.UPG_FLIGHT] = state.upgradeFlight.coerceIn(1, 30)
      prefs[Keys.UNICORN_XP_RAW] = state.unicornXp.entries.joinToString(";") { "${it.key}=${it.value}" }
      prefs[Keys.RIDER_CUSTOM] = encodeRiderCustom(state.riderCustom)
      prefs[Keys.UNICORN_CUSTOM] = encodeUnicornCustom(state.unicornCustom)
      prefs[Keys.COMPLETED_TOURNAMENTS] = state.completedTournaments
      prefs[Keys.CHAMP_WINS] = state.championshipWins
      prefs[Keys.CLAIMED_CHAMP_REWARDS] = state.claimedChampionshipRewardIds
      prefs[Keys.ACHIEVEMENTS] = state.achievements
      prefs[Keys.BEST_TIMES_RAW] = state.bestTimes.entries.joinToString(";") { "${it.key}=${it.value}" }
      prefs[Keys.MUSIC] = state.musicEnabled
      prefs[Keys.SFX] = state.sfxEnabled
      prefs[Keys.SHAKE] = state.cameraShakeEnabled
      prefs[Keys.QUALITY] = state.graphicsQuality.name
      prefs[Keys.CLAIMED_LEVEL_MILESTONES] = state.claimedLevelMilestones.map { it.toString() }.toSet()
      prefs[Keys.CLAIMED_ACH_REWARDS] = state.claimedAchievementRewardIds
      prefs[Keys.LAST_DAILY_CLAIM_DAY] = state.lastDailyClaimEpochDay
      prefs[Keys.DAILY_REWARD_STREAK] = state.dailyRewardStreak.coerceAtLeast(0)
      prefs[Keys.PROCESSED_ECONOMY_TX_IDS] = state.processedTransactionIds
    }
  }

  suspend fun loadActiveChampionship(): EliminationChampionshipState? {
    val raw = context.dataStore.data.first()[Keys.ACTIVE_CHAMPIONSHIP_RAW].orEmpty()
    return ChampionshipSerializer.decode(raw)
  }

  suspend fun saveActiveChampionship(state: EliminationChampionshipState?) {
    context.dataStore.edit { prefs ->
      if (state == null) {
        prefs.remove(Keys.ACTIVE_CHAMPIONSHIP_RAW)
      } else {
        prefs[Keys.ACTIVE_CHAMPIONSHIP_RAW] = ChampionshipSerializer.encode(state)
      }
    }
  }

  suspend fun reset() {
    saveActiveChampionship(null)
    save(PlayerSaveState(graphicsQuality = detectRecommendedQuality(context)))
  }

  private fun detectRecommendedQuality(ctx: Context): GraphicsQuality {
    val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      ?: return GraphicsQuality.MEDIUM
    if (am.isLowRamDevice) return GraphicsQuality.LOW
    val memInfo = ActivityManager.MemoryInfo()
    am.getMemoryInfo(memInfo)
    val totalMb = memInfo.totalMem / (1024L * 1024L)
    return when {
      totalMb <= 0L -> GraphicsQuality.MEDIUM
      totalMb <= 3300L -> GraphicsQuality.LOW
      totalMb <= 4800L -> GraphicsQuality.MEDIUM
      else -> GraphicsQuality.HIGH
    }
  }

  private fun parseFloatMap(raw: String): Map<String, Float> {
    val map = mutableMapOf<String, Float>()
    if (raw.isNotBlank()) {
      raw.split(";").forEach { entry ->
        val parts = entry.split("=")
        if (parts.size == 2) parts[1].toFloatOrNull()?.let { map[parts[0]] = it }
      }
    }
    return map
  }

  private fun parseIntMap(raw: String): Map<String, Int> {
    val map = mutableMapOf<String, Int>()
    if (raw.isNotBlank()) {
      raw.split(";").forEach { entry ->
        val parts = entry.split("=")
        if (parts.size == 2) parts[1].toIntOrNull()?.let { map[parts[0]] = it }
      }
    }
    return map
  }

  private fun encodeRiderCustom(c: RiderCustomization): String {
    val safeName = c.customName.replace("|", " ").take(24)
    return listOf(
      safeName, c.racingNumber, c.hairStyle.name, c.hairColor, c.eyeColor, c.skinColor,
      c.outfitStyle.name, c.dressColor, c.trimColor, c.bootColor, c.gloveColor,
      c.crownGemColor, c.showCrown
    ).joinToString("|")
  }

  private fun decodeRiderCustom(raw: String): RiderCustomization {
    val p = raw.split("|")
    if (p.size < 13) return RiderCustomization()
    return runCatching {
      RiderCustomization(
        customName = p[0].ifBlank { "Princess Aria" },
        racingNumber = p[1].toInt(),
        hairStyle = HairStyle.valueOf(p[2]),
        hairColor = p[3].toInt(),
        eyeColor = p[4].toInt(),
        skinColor = p[5].toInt(),
        outfitStyle = OutfitStyle.valueOf(p[6]),
        dressColor = p[7].toInt(),
        trimColor = p[8].toInt(),
        bootColor = p[9].toInt(),
        gloveColor = p[10].toInt(),
        crownGemColor = p[11].toInt(),
        showCrown = p[12].toBoolean()
      )
    }.getOrDefault(RiderCustomization())
  }

  private fun encodeUnicornCustom(c: UnicornCustomization): String = listOf(
    c.bodyColor, c.maneColor, c.tailColor, c.hornDesign.name, c.hornColor,
    c.eyeColor, c.wingStyle.name, c.wingColor, c.saddleColor, c.bridleColor,
    c.armorColor, c.hasArmor, c.gemColor, c.trailStyle.name, c.particleAura
  ).joinToString("|")

  private fun decodeUnicornCustom(raw: String): UnicornCustomization {
    val p = raw.split("|")
    if (p.size < 15) return UnicornCustomization()
    return runCatching {
      UnicornCustomization(
        bodyColor = p[0].toInt(),
        maneColor = p[1].toInt(),
        tailColor = p[2].toInt(),
        hornDesign = HornDesign.valueOf(p[3]),
        hornColor = p[4].toInt(),
        eyeColor = p[5].toInt(),
        wingStyle = WingStyle.valueOf(p[6]),
        wingColor = p[7].toInt(),
        saddleColor = p[8].toInt(),
        bridleColor = p[9].toInt(),
        armorColor = p[10].toInt(),
        hasArmor = p[11].toBoolean(),
        gemColor = p[12].toInt(),
        trailStyle = TrailStyle.valueOf(p[13]),
        particleAura = p[14].toBoolean()
      )
    }.getOrDefault(UnicornCustomization())
  }
}
