package com.example.game.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.GraphicsQuality
import com.example.game.model.PlayerSaveState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "unicorn_royal_racing_prefs")

class GamePreferencesRepository(private val context: Context) {
  private object Keys {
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
  }

  val saveFlow: Flow<PlayerSaveState> = context.dataStore.data.map { prefs ->
    val qualityStr = prefs[Keys.QUALITY] ?: GraphicsQuality.HIGH.name
    val quality = runCatching { GraphicsQuality.valueOf(qualityStr) }.getOrDefault(GraphicsQuality.HIGH)

    val bestMap = mutableMapOf<String, Float>()
    val rawTimes = prefs[Keys.BEST_TIMES_RAW].orEmpty()
    if (rawTimes.isNotBlank()) {
      rawTimes.split(";").forEach { entry ->
        val parts = entry.split("=")
        if (parts.size == 2) {
          parts[1].toFloatOrNull()?.let { bestMap[parts[0]] = it }
        }
      }
    }

    PlayerSaveState(
      coins = prefs[Keys.COINS] ?: 120,
      trophies = prefs[Keys.TROPHIES] ?: 0,
      racesWon = prefs[Keys.RACES_WON] ?: 0,
      racesCompleted = prefs[Keys.RACES_COMPLETED] ?: 0,
      unlockedUnicorns = prefs[Keys.UNLOCKED_UNICORNS]?.takeIf { it.isNotEmpty() } ?: setOf("pearl_rose"),
      unlockedRiders = prefs[Keys.UNLOCKED_RIDERS]?.takeIf { it.isNotEmpty() } ?: setOf("aria"),
      unlockedTracks = prefs[Keys.UNLOCKED_TRACKS]?.takeIf { it.isNotEmpty() } ?: setOf("royal_garden"),
      selectedUnicorn = prefs[Keys.SELECTED_UNICORN] ?: "pearl_rose",
      selectedRider = prefs[Keys.SELECTED_RIDER] ?: "aria",
      selectedTrack = prefs[Keys.SELECTED_TRACK] ?: "royal_garden",
      upgradeSpeed = prefs[Keys.UPG_SPEED] ?: 1,
      upgradeAcceleration = prefs[Keys.UPG_ACCEL] ?: 1,
      upgradeStamina = prefs[Keys.UPG_STAMINA] ?: 1,
      upgradeBoost = prefs[Keys.UPG_BOOST] ?: 1,
      completedTournaments = prefs[Keys.COMPLETED_TOURNAMENTS] ?: emptySet(),
      bestTimes = bestMap,
      musicEnabled = prefs[Keys.MUSIC] ?: true,
      sfxEnabled = prefs[Keys.SFX] ?: true,
      cameraShakeEnabled = prefs[Keys.SHAKE] ?: true,
      graphicsQuality = quality
    )
  }

  suspend fun save(state: PlayerSaveState) {
    context.dataStore.edit { prefs ->
      prefs[Keys.COINS] = state.coins
      prefs[Keys.TROPHIES] = state.trophies
      prefs[Keys.RACES_WON] = state.racesWon
      prefs[Keys.RACES_COMPLETED] = state.racesCompleted
      prefs[Keys.UNLOCKED_UNICORNS] = state.unlockedUnicorns
      prefs[Keys.UNLOCKED_RIDERS] = state.unlockedRiders
      prefs[Keys.UNLOCKED_TRACKS] = state.unlockedTracks
      prefs[Keys.SELECTED_UNICORN] = state.selectedUnicorn
      prefs[Keys.SELECTED_RIDER] = state.selectedRider
      prefs[Keys.SELECTED_TRACK] = state.selectedTrack
      prefs[Keys.UPG_SPEED] = state.upgradeSpeed
      prefs[Keys.UPG_ACCEL] = state.upgradeAcceleration
      prefs[Keys.UPG_STAMINA] = state.upgradeStamina
      prefs[Keys.UPG_BOOST] = state.upgradeBoost
      prefs[Keys.COMPLETED_TOURNAMENTS] = state.completedTournaments
      prefs[Keys.BEST_TIMES_RAW] = state.bestTimes.entries.joinToString(";") { "${it.key}=${it.value}" }
      prefs[Keys.MUSIC] = state.musicEnabled
      prefs[Keys.SFX] = state.sfxEnabled
      prefs[Keys.SHAKE] = state.cameraShakeEnabled
      prefs[Keys.QUALITY] = state.graphicsQuality.name
    }
  }

  suspend fun reset() {
    save(PlayerSaveState())
  }
}
