package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.SoundEngine
import com.example.game.data.GamePreferencesRepository
import com.example.game.engine.RaceEngine
import com.example.game.model.ActiveTournament
import com.example.game.model.GameCatalog
import com.example.game.model.GameScreen
import com.example.game.model.GraphicsQuality
import com.example.game.model.HudSnapshot
import com.example.game.model.PlayerSaveState
import com.example.game.model.RaceResult
import com.example.game.model.TournamentDef
import com.example.game.model.TrackDef
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameUiState(
  val screen: GameScreen = GameScreen.LOADING,
  val loadingProgress: Float = 0.2f,
  val save: PlayerSaveState = PlayerSaveState(),
  val hud: HudSnapshot = HudSnapshot(),
  val countdownText: String = "3",
  val activeTrack: TrackDef = GameCatalog.tracks.first(),
  val activeTournament: ActiveTournament? = null,
  val raceResult: RaceResult? = null,
  val isMutedAll: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
  private val repo = GamePreferencesRepository(application)
  val sound = SoundEngine()

  private val _uiState = MutableStateFlow(GameUiState())
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  private var countdownJob: Job? = null

  val engine = RaceEngine(
    sound = sound,
    onHudUpdate = { snapshot ->
      _uiState.update { it.copy(hud = snapshot) }
    },
    onRaceFinished = { rawResult ->
      handleRaceFinished(rawResult)
    }
  )

  init {
    viewModelScope.launch {
      val loaded = repo.saveFlow.first()
      sound.musicEnabled = loaded.musicEnabled
      sound.sfxEnabled = loaded.sfxEnabled
      engine.applyQuality(loaded.graphicsQuality, loaded.cameraShakeEnabled)
      engine.showShowcase(
        GameCatalog.unicornById(loaded.selectedUnicorn),
        GameCatalog.riderById(loaded.selectedRider)
      )
      _uiState.update { it.copy(save = loaded, loadingProgress = 0.6f) }
      delay(350)
      _uiState.update { it.copy(loadingProgress = 1.0f) }
      delay(220)
      _uiState.update { it.copy(screen = GameScreen.MENU) }
      if (loaded.musicEnabled) sound.startMusic()
    }
  }

  fun navigateTo(screen: GameScreen) {
    countdownJob?.cancel()
    sound.playButton()
    val save = _uiState.value.save
    if (screen == GameScreen.MENU) {
      engine.showShowcase(
        GameCatalog.unicornById(save.selectedUnicorn),
        GameCatalog.riderById(save.selectedRider)
      )
    }
    _uiState.update { it.copy(screen = screen) }
  }

  fun toggleQuickMute() {
    val next = !_uiState.value.isMutedAll
    sound.mutedAll = next
    sound.playButton()
    _uiState.update { it.copy(isMutedAll = next) }
  }

  fun selectOrUnlockUnicorn(id: String) {
    val u = GameCatalog.unicornById(id)
    val save = _uiState.value.save
    val nextSave = when {
      id in save.unlockedUnicorns -> {
        sound.playButton()
        save.copy(selectedUnicorn = id)
      }
      save.trophies >= u.requiredTrophies && save.coins >= u.cost -> {
        sound.playCoin()
        save.copy(
          coins = save.coins - u.cost,
          unlockedUnicorns = save.unlockedUnicorns + id,
          selectedUnicorn = id
        )
      }
      else -> return
    }
    persistSave(nextSave)
    engine.showShowcase(u, GameCatalog.riderById(nextSave.selectedRider))
  }

  fun selectOrUnlockRider(id: String) {
    val r = GameCatalog.riderById(id)
    val save = _uiState.value.save
    val nextSave = when {
      id in save.unlockedRiders -> {
        sound.playButton()
        save.copy(selectedRider = id)
      }
      save.coins >= r.cost -> {
        sound.playCoin()
        save.copy(
          coins = save.coins - r.cost,
          unlockedRiders = save.unlockedRiders + id,
          selectedRider = id
        )
      }
      else -> return
    }
    persistSave(nextSave)
    engine.showShowcase(GameCatalog.unicornById(nextSave.selectedUnicorn), r)
  }

  fun selectOrUnlockTrack(id: String, startImmediately: Boolean = false) {
    val t = GameCatalog.trackById(id)
    val save = _uiState.value.save
    val nextSave = when {
      id in save.unlockedTracks -> {
        sound.playButton()
        save.copy(selectedTrack = id)
      }
      save.trophies >= t.requiredTrophies && save.coins >= t.cost -> {
        sound.playCoin()
        save.copy(
          coins = save.coins - t.cost,
          unlockedTracks = save.unlockedTracks + id,
          selectedTrack = id
        )
      }
      else -> return
    }
    persistSave(nextSave)
    if (startImmediately && id in nextSave.unlockedTracks) {
      startQuickRace(t)
    }
  }

  fun purchaseUpgrade(key: String) {
    val def = GameCatalog.upgrades.find { it.key == key } ?: return
    val save = _uiState.value.save
    val lvl = save.upgradeLevel(key)
    if (lvl >= def.maxLevel) return
    val cost = def.baseCost + (lvl - 1) * def.stepCost
    if (save.coins < cost) return

    sound.playCoin()
    val nextSave = when (key) {
      "speed" -> save.copy(coins = save.coins - cost, upgradeSpeed = lvl + 1)
      "acceleration" -> save.copy(coins = save.coins - cost, upgradeAcceleration = lvl + 1)
      "stamina" -> save.copy(coins = save.coins - cost, upgradeStamina = lvl + 1)
      "boost" -> save.copy(coins = save.coins - cost, upgradeBoost = lvl + 1)
      else -> save
    }
    persistSave(nextSave)
  }

  fun startTournament(cup: TournamentDef) {
    val save = _uiState.value.save
    if (save.trophies < cup.requiredTrophies) return
    sound.playButton()
    val tourn = ActiveTournament(cup, roundIndex = 0, points = 0)
    val firstTrack = GameCatalog.trackById(cup.rounds.first())
    _uiState.update { it.copy(activeTournament = tourn) }
    launchRace(firstTrack, aiScale = 1.0f)
  }

  fun startQuickRace(track: TrackDef = GameCatalog.trackById(_uiState.value.save.selectedTrack)) {
    sound.playButton()
    _uiState.update { it.copy(activeTournament = null) }
    launchRace(track, aiScale = 1.0f)
  }

  fun replayCurrentRace() {
    sound.playButton()
    val state = _uiState.value
    val scale = state.activeTournament?.let { 1f + it.roundIndex * 0.04f } ?: 1f
    launchRace(state.activeTrack, scale)
  }

  fun nextRaceFromResults() {
    sound.playButton()
    val state = _uiState.value
    val tourn = state.activeTournament
    if (tourn != null) {
      val nextIdx = tourn.roundIndex + 1
      if (nextIdx < tourn.cup.rounds.size) {
        val nextTourn = tourn.copy(roundIndex = nextIdx)
        val nextTrack = GameCatalog.trackById(tourn.cup.rounds[nextIdx])
        _uiState.update { it.copy(activeTournament = nextTourn) }
        launchRace(nextTrack, aiScale = 1f + nextIdx * 0.04f)
        return
      }
    }
    val idx = GameCatalog.tracks.indexOfFirst { it.id == state.activeTrack.id }
    val nextTrack = GameCatalog.tracks[(idx + 1) % GameCatalog.tracks.size]
    if (nextTrack.id in state.save.unlockedTracks) {
      persistSave(state.save.copy(selectedTrack = nextTrack.id))
      startQuickRace(nextTrack)
    } else {
      navigateTo(GameScreen.TRACKS)
    }
  }

  private fun launchRace(track: TrackDef, aiScale: Float) {
    countdownJob?.cancel()
    val save = _uiState.value.save
    engine.prepareRace(track, save, aiScale)
    _uiState.update {
      it.copy(
        screen = GameScreen.COUNTDOWN,
        activeTrack = track,
        countdownText = "3",
        hud = HudSnapshot(isWinged = GameCatalog.unicornById(save.selectedUnicorn).winged)
      )
    }

    countdownJob = viewModelScope.launch {
      sound.playCountdown(false)
      delay(800)
      _uiState.update { it.copy(countdownText = "2") }
      sound.playCountdown(false)
      delay(800)
      _uiState.update { it.copy(countdownText = "1") }
      sound.playCountdown(false)
      delay(800)
      _uiState.update { it.copy(countdownText = "GALLOP!", screen = GameScreen.RACING) }
      sound.playCountdown(true)
      engine.beginRacing()
    }
  }

  fun pauseRace() {
    if (_uiState.value.screen != GameScreen.RACING) return
    sound.playButton()
    engine.pause()
    _uiState.update { it.copy(screen = GameScreen.PAUSED) }
  }

  fun resumeRace() {
    if (_uiState.value.screen != GameScreen.PAUSED) return
    sound.playButton()
    engine.resume()
    _uiState.update { it.copy(screen = GameScreen.RACING) }
  }

  fun quitToMenu() {
    _uiState.update { it.copy(activeTournament = null) }
    navigateTo(GameScreen.MENU)
  }

  fun updateSettings(
    music: Boolean? = null,
    sfx: Boolean? = null,
    shake: Boolean? = null,
    quality: GraphicsQuality? = null
  ) {
    val cur = _uiState.value.save
    val next = cur.copy(
      musicEnabled = music ?: cur.musicEnabled,
      sfxEnabled = sfx ?: cur.sfxEnabled,
      cameraShakeEnabled = shake ?: cur.cameraShakeEnabled,
      graphicsQuality = quality ?: cur.graphicsQuality
    )
    sound.musicEnabled = next.musicEnabled
    sound.sfxEnabled = next.sfxEnabled
    if (next.musicEnabled) sound.startMusic() else sound.stopMusic()
    engine.applyQuality(next.graphicsQuality, next.cameraShakeEnabled)
    persistSave(next)
  }

  fun resetAllProgress() {
    viewModelScope.launch {
      repo.reset()
      val fresh = PlayerSaveState()
      sound.musicEnabled = fresh.musicEnabled
      sound.sfxEnabled = fresh.sfxEnabled
      engine.applyQuality(fresh.graphicsQuality, fresh.cameraShakeEnabled)
      engine.showShowcase(GameCatalog.unicorns.first(), GameCatalog.riders.first())
      _uiState.update { it.copy(save = fresh, screen = GameScreen.MENU, activeTournament = null) }
    }
  }

  private fun handleRaceFinished(raw: RaceResult) {
    val state = _uiState.value
    val save = state.save
    val track = state.activeTrack
    val rider = GameCatalog.riderById(save.selectedRider)

    val basePrize = track.rewardCoins.getOrElse(raw.rank - 1) { 25 }
    val coinMult = if (rider.id == "sofia") 1.1f else 1.0f
    var totalCoins = ((basePrize + raw.collectedTrackCoins) * coinMult).toInt()
    var trophiesEarned = if (raw.rank == 1) 1 else 0

    val updatedTimes = save.bestTimes.toMutableMap()
    val prevBest = updatedTimes[track.id]
    if (prevBest == null || raw.completionTime < prevBest) {
      updatedTimes[track.id] = raw.completionTime
    }

    var tournNote = ""
    var hasNextStage = false
    var updatedTourn = state.activeTournament
    var completedCups = save.completedTournaments

    if (updatedTourn != null) {
      val pts = (7 - raw.rank).coerceAtLeast(1)
      val newPts = updatedTourn.points + pts
      val cup = updatedTourn.cup
      val isLast = updatedTourn.roundIndex >= cup.rounds.lastIndex
      updatedTourn = updatedTourn.copy(points = newPts)
      if (!isLast) {
        hasNextStage = true
        tournNote = "${cup.name}: Stage ${updatedTourn.roundIndex + 1} complete (+$pts Cup Pts)"
      } else if (newPts >= cup.rounds.size * 4) {
        totalCoins += cup.bonusCoins
        trophiesEarned += cup.bonusTrophies
        completedCups = completedCups + cup.id
        tournNote = "${cup.name} Champion! Bonus +${cup.bonusCoins} Coins & +${cup.bonusTrophies} Trophies!"
      } else {
        tournNote = "${cup.name} finished with $newPts pts. Aim for Top 2 each stage to win the Cup!"
      }
    }

    val nextSave = save.copy(
      coins = save.coins + totalCoins,
      trophies = save.trophies + trophiesEarned,
      racesCompleted = save.racesCompleted + 1,
      racesWon = save.racesWon + (if (raw.rank == 1) 1 else 0),
      completedTournaments = completedCups,
      bestTimes = updatedTimes
    )
    persistSave(nextSave)

    val finalResult = raw.copy(
      totalCoinsEarned = totalCoins,
      trophiesEarned = trophiesEarned,
      tournamentNote = tournNote,
      hasNextTournamentStage = hasNextStage
    )

    viewModelScope.launch {
      _uiState.update { it.copy(screen = GameScreen.FINISHED, activeTournament = updatedTourn, raceResult = finalResult) }
      delay(1500)
      _uiState.update { it.copy(screen = GameScreen.RESULTS) }
    }
  }

  private fun persistSave(next: PlayerSaveState) {
    _uiState.update { it.copy(save = next) }
    viewModelScope.launch { repo.save(next) }
  }

  override fun onCleared() {
    super.onCleared()
    sound.stopMusic()
  }
}
