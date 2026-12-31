package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.SoundEngine
import com.example.game.data.GamePreferencesRepository
import com.example.game.engine.ChampionshipProgression
import com.example.game.engine.EliminationLogic
import com.example.game.engine.RaceEngine
import com.example.game.model.ActiveTournament
import com.example.game.model.ChampionshipPhase
import com.example.game.model.EliminationChampionshipState
import com.example.game.model.GameCatalog
import com.example.game.model.GameScreen
import com.example.game.model.GraphicsQuality
import com.example.game.model.HudSnapshot
import com.example.game.model.PlayerSaveState
import com.example.game.model.RaceResult
import com.example.game.model.RiderCustomization
import com.example.game.model.TournamentDef
import com.example.game.model.TrackDef
import com.example.game.model.UnicornCustomization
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
  val activeElimination: EliminationChampionshipState? = null,
  val savedChampionship: EliminationChampionshipState? = null,
  val draftRiderCustom: RiderCustomization = RiderCustomization(),
  val draftUnicornCustom: UnicornCustomization = UnicornCustomization(),
  val studioShowBefore: Boolean = false,
  val studioZoom: Float = 1.0f,
  val selectedEliminationTrackIds: List<String> = listOf("royal_garden", "rainbow_kingdom", "cloud_palace"),
  val selectedChampionshipTierId: String = ChampionshipProgression.BEGINNER_TIER_ID,
  val raceResult: RaceResult? = null,
  val isMutedAll: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
  private val repo = GamePreferencesRepository(application)
  val sound = SoundEngine()

  private val _uiState = MutableStateFlow(GameUiState())
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  private var countdownJob: Job? = null
  private var raceFinishHandled = false

  val engine = RaceEngine(
    sound = sound,
    onHudUpdate = { snapshot -> _uiState.update { it.copy(hud = snapshot) } },
    onRaceFinished = { rawResult -> handleRaceFinished(rawResult) },
    assetManager = application.assets
  )

  init {
    viewModelScope.launch {
      val loaded = repo.saveFlow.first()
      val restoredChamp = repo.loadActiveChampionship()?.takeIf { !it.isComplete }
      sound.musicEnabled = loaded.musicEnabled
      sound.sfxEnabled = loaded.sfxEnabled
      engine.applyQuality(loaded.graphicsQuality, loaded.cameraShakeEnabled)
      engine.setShowcaseTrack(loaded.selectedTrack)
      engine.showShowcase(
        GameCatalog.unicornById(loaded.selectedUnicorn),
        GameCatalog.riderById(loaded.selectedRider),
        loaded.riderCustom,
        loaded.unicornCustom,
        trackId = loaded.selectedTrack
      )
      _uiState.update {
        it.copy(
          save = loaded,
          savedChampionship = restoredChamp,
          draftRiderCustom = loaded.riderCustom,
          draftUnicornCustom = loaded.unicornCustom,
          selectedChampionshipTierId = ChampionshipProgression.highestUnlockedTier(loaded).id,
          loadingProgress = 0.65f
        )
      }
      delay(300)
      _uiState.update { it.copy(loadingProgress = 1.0f) }
      delay(180)
      _uiState.update { it.copy(screen = GameScreen.MENU) }
      if (loaded.musicEnabled) sound.startMusic()
    }
  }

  fun navigateTo(screen: GameScreen) {
    countdownJob?.cancel()
    sound.playButton()
    val save = _uiState.value.save
    when (screen) {
      GameScreen.CHARACTER_STUDIO -> {
        _uiState.update {
          it.copy(
            draftRiderCustom = save.riderCustom,
            draftUnicornCustom = save.unicornCustom,
            studioShowBefore = false,
            studioZoom = 1.0f,
            screen = screen
          )
        }
        engine.studioShowBefore = false
        engine.studioZoom = 1.0f
        engine.showShowcase(
          GameCatalog.unicornById(save.selectedUnicorn),
          GameCatalog.riderById(save.selectedRider),
          save.riderCustom,
          save.unicornCustom,
          studioMode = true,
          trackId = save.selectedTrack
        )
        return
      }
      GameScreen.MENU, GameScreen.UNICORNS, GameScreen.RIDERS -> {
        engine.showShowcase(
          GameCatalog.unicornById(save.selectedUnicorn),
          GameCatalog.riderById(save.selectedRider),
          save.riderCustom,
          save.unicornCustom,
          studioMode = false,
          trackId = save.selectedTrack
        )
      }
      GameScreen.TRACKS -> {
        engine.setShowcaseTrack(save.selectedTrack)
      }
      else -> {}
    }
    _uiState.update { it.copy(screen = screen) }
  }

  fun toggleQuickMute() {
    val next = !_uiState.value.isMutedAll
    sound.mutedAll = next
    sound.playButton()
    _uiState.update { it.copy(isMutedAll = next) }
  }

  // ---- Character Studio Actions ----
  fun updateDraftRider(transform: (RiderCustomization) -> RiderCustomization) {
    val cur = _uiState.value
    val nextR = transform(cur.draftRiderCustom)
    _uiState.update { it.copy(draftRiderCustom = nextR) }
    engine.updateStudioPreview(
      GameCatalog.unicornById(cur.save.selectedUnicorn),
      GameCatalog.riderById(cur.save.selectedRider),
      nextR,
      cur.draftUnicornCustom
    )
  }

  fun updateDraftUnicorn(transform: (UnicornCustomization) -> UnicornCustomization) {
    val cur = _uiState.value
    val nextU = transform(cur.draftUnicornCustom)
    _uiState.update { it.copy(draftUnicornCustom = nextU) }
    engine.updateStudioPreview(
      GameCatalog.unicornById(cur.save.selectedUnicorn),
      GameCatalog.riderById(cur.save.selectedRider),
      cur.draftRiderCustom,
      nextU
    )
  }

  fun rotateStudio(deltaDeg: Float) {
    engine.studioYawDeg = (engine.studioYawDeg + deltaDeg) % 360f
  }

  fun setStudioZoom(zoom: Float) {
    val clamped = zoom.coerceIn(0.7f, 1.75f)
    engine.studioZoom = clamped
    _uiState.update { it.copy(studioZoom = clamped) }
  }

  fun toggleStudioBeforeAfter() {
    sound.playButton()
    val next = !_uiState.value.studioShowBefore
    engine.studioShowBefore = next
    _uiState.update { it.copy(studioShowBefore = next) }
  }

  fun saveStudioCustomization() {
    sound.playCoin()
    val cur = _uiState.value
    var nextSave = cur.save.copy(
      riderCustom = cur.draftRiderCustom,
      unicornCustom = cur.draftUnicornCustom
    )
    nextSave = nextSave.copy(achievements = evaluateAchievements(nextSave, hadCustomSave = true))
    persistSave(nextSave)
    engine.studioShowBefore = false
    _uiState.update { it.copy(studioShowBefore = false) }
  }

  fun restoreStudioDefaults() {
    sound.playButton()
    val defR = RiderCustomization()
    val defU = UnicornCustomization()
    val cur = _uiState.value
    _uiState.update { it.copy(draftRiderCustom = defR, draftUnicornCustom = defU, studioShowBefore = false) }
    engine.studioShowBefore = false
    engine.updateStudioPreview(
      GameCatalog.unicornById(cur.save.selectedUnicorn),
      GameCatalog.riderById(cur.save.selectedRider),
      defR, defU
    )
  }

  fun updatePlayerName(name: String) {
    val clean = name.trim().take(22)
    val save = _uiState.value.save
    persistSave(save.copy(riderCustom = save.riderCustom.copy(customName = clean)))
  }

  // ---- Stable / Riders / Tracks ----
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
        val s = save.copy(
          coins = save.coins - u.cost,
          unlockedUnicorns = save.unlockedUnicorns + id,
          selectedUnicorn = id
        )
        s.copy(achievements = evaluateAchievements(s))
      }
      else -> return
    }
    persistSave(nextSave)
    engine.showShowcase(u, GameCatalog.riderById(nextSave.selectedRider), nextSave.riderCustom, nextSave.unicornCustom)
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
    engine.showShowcase(GameCatalog.unicornById(nextSave.selectedUnicorn), r, nextSave.riderCustom, nextSave.unicornCustom)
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
        val s = save.copy(
          coins = save.coins - t.cost,
          unlockedTracks = save.unlockedTracks + id,
          selectedTrack = id
        )
        s.copy(achievements = evaluateAchievements(s))
      }
      else -> return
    }
    persistSave(nextSave)
    engine.setShowcaseTrack(id)
    if (startImmediately && id in nextSave.unlockedTracks) startQuickRace(t)
  }

  // ---- 7-Attribute, Level 1-30 Unicorn Upgrade Center ----
  fun purchaseUpgrade(key: String) {
    val def = GameCatalog.upgrades.find { it.key == key } ?: return
    val save = _uiState.value.save
    val lvl = save.upgradeLevel(key)
    if (lvl >= def.maxLevel) return
    val cost = save.upgradeCost(def)
    if (save.coins < cost) return

    sound.playCoin()
    val updated = when (key) {
      "speed" -> save.copy(coins = save.coins - cost, upgradeSpeed = lvl + 1)
      "acceleration" -> save.copy(coins = save.coins - cost, upgradeAcceleration = lvl + 1)
      "stamina" -> save.copy(coins = save.coins - cost, upgradeStamina = lvl + 1)
      "recovery" -> save.copy(coins = save.coins - cost, upgradeRecovery = lvl + 1)
      "boost" -> save.copy(coins = save.coins - cost, upgradeBoost = lvl + 1)
      "agility" -> save.copy(coins = save.coins - cost, upgradeAgility = lvl + 1)
      "flight" -> save.copy(coins = save.coins - cost, upgradeFlight = lvl + 1)
      else -> save
    }
    persistSave(updated.copy(achievements = evaluateAchievements(updated)))
  }

  // ---- Royal Tournament ----
  fun startTournament(cup: TournamentDef) {
    val save = _uiState.value.save
    if (save.trophies < cup.requiredTrophies) return
    sound.playButton()
    val tourn = ActiveTournament(cup, roundIndex = 0, points = 0)
    val firstTrack = GameCatalog.trackById(cup.rounds.first())
    _uiState.update { it.copy(activeTournament = tourn, activeElimination = null) }
    launchRace(firstTrack, aiScale = 1.0f)
  }

  // ---- Progressive Championship Tiers & Royal Elimination (3 rounds, 6->5->4->3, NO 4th race) ----
  fun selectChampionshipTier(tierId: String) {
    val tier = ChampionshipProgression.tiers.find { it.id == tierId } ?: return
    val save = _uiState.value.save
    sound.playButton()
    val unlocked = ChampionshipProgression.canEnterTier(tierId, save)
    _uiState.update {
      it.copy(
        selectedChampionshipTierId = tierId,
        selectedEliminationTrackIds = if (unlocked) tier.recommendedTrackIds else it.selectedEliminationTrackIds
      )
    }
  }

  fun toggleEliminationTrackSelection(trackId: String) {
    val cur = _uiState.value.selectedEliminationTrackIds.toMutableList()
    if (trackId in cur) {
      if (cur.size > 1) cur.remove(trackId)
    } else if (cur.size < EliminationLogic.TOTAL_ROUNDS) {
      cur.add(trackId)
    } else {
      cur.removeAt(0)
      cur.add(trackId)
    }
    sound.playButton()
    _uiState.update { it.copy(selectedEliminationTrackIds = cur) }
  }

  fun randomizeEliminationTracks() {
    sound.playButton()
    val picked = GameCatalog.tracks.shuffled().take(EliminationLogic.TOTAL_ROUNDS).map { it.id }
    _uiState.update { it.copy(selectedEliminationTrackIds = picked) }
  }

  fun prepareEliminationParticipants() {
    val state = _uiState.value
    val save = state.save
    val tier = ChampionshipProgression.tierByIdOrBeginner(state.selectedChampionshipTierId)
    val tracks = state.selectedEliminationTrackIds.map { GameCatalog.trackById(it) }
    val champ = EliminationLogic.createChampionshipIfUnlocked(
      tier = tier,
      tracks = tracks,
      playerUnicorn = GameCatalog.unicornById(save.selectedUnicorn),
      playerRider = GameCatalog.riderById(save.selectedRider),
      playerCustomName = save.riderCustom.customName,
      save = save
    ) ?: return
    sound.playButton()
    engine.showShowcase(
      GameCatalog.unicornById(save.selectedUnicorn),
      GameCatalog.riderById(save.selectedRider),
      save.riderCustom,
      save.unicornCustom,
      studioMode = false,
      trackId = champ.tracks.first().id
    )
    persistChampionship(champ)
    _uiState.update {
      it.copy(
        activeTournament = null,
        activeElimination = champ,
        savedChampionship = champ,
        screen = GameScreen.ELIMINATION_PARTICIPANTS
      )
    }
  }

  fun resumeSavedChampionship() {
    val saved = _uiState.value.savedChampionship ?: return
    if (saved.isComplete) return
    sound.playButton()
    val save = _uiState.value.save
    val nextScreen = when (saved.phase) {
      ChampionshipPhase.PARTICIPANTS -> GameScreen.ELIMINATION_PARTICIPANTS
      ChampionshipPhase.ROUND_RESULTS -> GameScreen.ELIMINATION_ROUND_RESULT
      else -> GameScreen.ELIMINATION_ROUND_INTRO
    }
    val previewTrack = saved.tracks[(saved.currentRound - 1).coerceIn(0, saved.tracks.lastIndex)]
    engine.showShowcase(
      GameCatalog.unicornById(save.selectedUnicorn),
      GameCatalog.riderById(save.selectedRider),
      save.riderCustom,
      save.unicornCustom,
      studioMode = false,
      trackId = previewTrack.id
    )
    _uiState.update {
      it.copy(
        activeTournament = null,
        activeElimination = saved,
        screen = nextScreen
      )
    }
  }

  fun abandonSavedChampionship() {
    sound.playButton()
    persistChampionship(null)
    _uiState.update { it.copy(activeElimination = null, savedChampionship = null) }
  }

  fun openChampionshipRoundIntro() {
    val current = _uiState.value.activeElimination ?: return
    sound.playButton()
    val updated = EliminationLogic.openRoundIntro(current)
    val track = updated.tracks[(updated.currentRound - 1).coerceIn(0, updated.tracks.lastIndex)]
    val save = _uiState.value.save
    engine.showShowcase(
      GameCatalog.unicornById(save.selectedUnicorn),
      GameCatalog.riderById(save.selectedRider),
      save.riderCustom,
      save.unicornCustom,
      studioMode = false,
      trackId = track.id
    )
    persistChampionship(updated)
    _uiState.update {
      it.copy(
        activeElimination = updated,
        savedChampionship = updated,
        activeTrack = track,
        screen = GameScreen.ELIMINATION_ROUND_INTRO
      )
    }
  }

  fun startEliminationChampionship() {
    prepareEliminationParticipants()
  }

  fun beginCurrentChampionshipRoundRace() {
    val champ = _uiState.value.activeElimination ?: return
    if (champ.isComplete || champ.currentRound > EliminationLogic.TOTAL_ROUNDS) return
    sound.playButton()
    val racingState = EliminationLogic.beginRoundRace(champ)
    val nextTrack = racingState.tracks[(racingState.currentRound - 1).coerceIn(0, racingState.tracks.lastIndex)]
    val tier = ChampionshipProgression.tierById(racingState.tierId)
    val aiScale = tier.aiStrengthScale + (racingState.currentRound - 1) * 0.04f
    persistChampionship(racingState)
    _uiState.update { it.copy(activeElimination = racingState, savedChampionship = racingState) }
    launchRace(nextTrack, aiScale = aiScale, elimination = racingState)
  }

  fun proceedFromEliminationRound() {
    sound.playButton()
    val champ = _uiState.value.activeElimination ?: return
    if (champ.isComplete) {
      val completed = EliminationLogic.advanceAfterRoundResults(champ)
      persistChampionship(null)
      _uiState.update {
        it.copy(
          activeElimination = completed,
          savedChampionship = null,
          screen = GameScreen.CHAMPIONSHIP_RESULTS
        )
      }
    } else {
      openChampionshipRoundIntro()
    }
  }

  // ---- Quick Race / Controls ----
  fun startQuickRace(track: TrackDef = GameCatalog.trackById(_uiState.value.save.selectedTrack)) {
    sound.playButton()
    _uiState.update { it.copy(activeTournament = null, activeElimination = null) }
    launchRace(track, aiScale = 1.0f)
  }

  fun replayCurrentRace() {
    sound.playButton()
    val state = _uiState.value
    val elim = state.activeElimination
    val scale = when {
      elim != null -> ChampionshipProgression.tierById(elim.tierId).aiStrengthScale + (elim.currentRound - 1) * 0.04f
      state.activeTournament != null -> 1f + state.activeTournament.roundIndex * 0.04f
      else -> 1f
    }
    launchRace(state.activeTrack, scale, elim)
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

  private fun launchRace(
    track: TrackDef,
    aiScale: Float,
    elimination: EliminationChampionshipState? = null
  ) {
    countdownJob?.cancel()
    raceFinishHandled = false
    val save = _uiState.value.save
    val activeRoster = elimination?.let { EliminationLogic.activeCompetitors(it) }
    engine.prepareRace(
      track = track,
      save = save,
      aiStrengthScale = aiScale,
      eliminationCompetitors = activeRoster,
      difficultyTierId = elimination?.tierId
    )
    _uiState.update {
      it.copy(
        screen = GameScreen.COUNTDOWN,
        activeTrack = track,
        countdownText = "3",
        hud = HudSnapshot(
          totalRacers = activeRoster?.size ?: 6,
          isWinged = GameCatalog.unicornById(save.selectedUnicorn).winged
        )
      )
    }

    countdownJob = viewModelScope.launch {
      sound.playCountdown(false); delay(780)
      _uiState.update { it.copy(countdownText = "2") }
      sound.playCountdown(false); delay(780)
      _uiState.update { it.copy(countdownText = "1") }
      sound.playCountdown(false); delay(780)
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
    val activeChamp = _uiState.value.activeElimination
    val keepSaved = activeChamp?.takeIf { !it.isComplete }
    if (keepSaved != null) {
      // Save recovery checkpoint at round intro (safe non-racing phase) so player can resume
      val safeState = if (keepSaved.phase == ChampionshipPhase.RACING) {
        keepSaved.copy(phase = ChampionshipPhase.ROUND_INTRO)
      } else {
        keepSaved
      }
      persistChampionship(safeState)
      _uiState.update { it.copy(activeTournament = null, activeElimination = null, savedChampionship = safeState) }
    } else {
      _uiState.update { it.copy(activeTournament = null, activeElimination = null) }
    }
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
      engine.showShowcase(GameCatalog.unicorns.first(), GameCatalog.riders.first(), fresh.riderCustom, fresh.unicornCustom)
      _uiState.update {
        it.copy(
          save = fresh,
          draftRiderCustom = fresh.riderCustom,
          draftUnicornCustom = fresh.unicornCustom,
          screen = GameScreen.MENU,
          activeTournament = null,
          activeElimination = null,
          savedChampionship = null,
          selectedChampionshipTierId = ChampionshipProgression.BEGINNER_TIER_ID,
          selectedEliminationTrackIds = ChampionshipProgression.beginnerTier.recommendedTrackIds
        )
      }
    }
  }

  private fun handleRaceFinished(raw: RaceResult) {
    if (raceFinishHandled) return
    raceFinishHandled = true
    val state = _uiState.value
    val save = state.save
    val track = state.activeTrack
    val rider = GameCatalog.riderById(save.selectedRider)

    val basePrize = track.rewardCoins.getOrElse(raw.rank - 1) { 35 }
    val coinMult = if (rider.id == "sofia") 1.1f else 1.0f
    var totalCoins = ((basePrize + raw.collectedTrackCoins) * coinMult).toInt()
    var trophiesEarned = if (raw.rank == 1) 1 else 0
    val xpEarned = 110 + (7 - raw.rank).coerceAtLeast(1) * 35

    val updatedTimes = save.bestTimes.toMutableMap()
    val prevBest = updatedTimes[track.id]
    if (prevBest == null || raw.completionTime < prevBest) updatedTimes[track.id] = raw.completionTime

    val updatedUniXp = save.unicornXp.toMutableMap()
    updatedUniXp[save.selectedUnicorn] = (updatedUniXp[save.selectedUnicorn] ?: 0) + xpEarned

    // Elimination Championship mode handling (guarded against duplicate round/reward claims)
    val elim = state.activeElimination
    if (elim != null) {
      val afterRound = EliminationLogic.applyRoundResults(elim, raw.finisherEntries, elim.currentRound)
      var gold = save.goldMedals
      var silver = save.silverMedals
      var bronze = save.bronzeMedals
      var champWins = save.championshipWins
      var claimedIds = save.claimedChampionshipRewardIds
      var updatedElim = afterRound

      if (afterRound.isComplete) {
        val (claimedState, rewardToGrant) = EliminationLogic.claimFinalReward(afterRound, claimedIds)
        updatedElim = claimedState
        if (rewardToGrant != null) {
          totalCoins += rewardToGrant.bonusCoins
          trophiesEarned += rewardToGrant.bonusTrophies
          when (rewardToGrant.medalTier) {
            "GOLD" -> {
              gold++
              if (rewardToGrant.unlocksChampionAchievement) champWins++
            }
            "SILVER" -> silver++
            "BRONZE" -> bronze++
          }
          claimedIds = claimedIds + rewardToGrant.championshipId
        }
        persistChampionship(null)
      } else {
        persistChampionship(updatedElim)
      }

      var nextSave = save.copy(
        coins = save.coins + totalCoins,
        trophies = save.trophies + trophiesEarned,
        goldMedals = gold,
        silverMedals = silver,
        bronzeMedals = bronze,
        racesCompleted = save.racesCompleted + 1,
        racesWon = save.racesWon + (if (raw.rank == 1) 1 else 0),
        totalXp = save.totalXp + xpEarned,
        unicornXp = updatedUniXp,
        championshipWins = champWins,
        claimedChampionshipRewardIds = claimedIds,
        bestTimes = updatedTimes
      )
      nextSave = nextSave.copy(achievements = evaluateAchievements(nextSave))
      persistSave(nextSave)

      viewModelScope.launch {
        _uiState.update {
          it.copy(
            screen = GameScreen.FINISHED,
            activeElimination = updatedElim,
            savedChampionship = if (updatedElim.isComplete) null else updatedElim,
            raceResult = raw.copy(totalCoinsEarned = totalCoins, trophiesEarned = trophiesEarned, xpEarned = xpEarned)
          )
        }
        delay(1400)
        _uiState.update { it.copy(screen = GameScreen.ELIMINATION_ROUND_RESULT) }
      }
      return
    }

    // Standard Quick Race or Royal Tournament handling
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

    var nextSave = save.copy(
      coins = save.coins + totalCoins,
      trophies = save.trophies + trophiesEarned,
      racesCompleted = save.racesCompleted + 1,
      racesWon = save.racesWon + (if (raw.rank == 1) 1 else 0),
      totalXp = save.totalXp + xpEarned,
      unicornXp = updatedUniXp,
      completedTournaments = completedCups,
      bestTimes = updatedTimes
    )
    nextSave = nextSave.copy(achievements = evaluateAchievements(nextSave))
    persistSave(nextSave)

    val finalResult = raw.copy(
      totalCoinsEarned = totalCoins,
      trophiesEarned = trophiesEarned,
      xpEarned = xpEarned,
      tournamentNote = tournNote,
      hasNextTournamentStage = hasNextStage
    )

    viewModelScope.launch {
      _uiState.update { it.copy(screen = GameScreen.FINISHED, activeTournament = updatedTourn, raceResult = finalResult) }
      delay(1400)
      _uiState.update { it.copy(screen = GameScreen.RESULTS) }
    }
  }

  private fun evaluateAchievements(save: PlayerSaveState, hadCustomSave: Boolean = false): Set<String> {
    val out = GameCatalog.migrateAchievementIds(save.achievements).toMutableSet()
    if (save.racesCompleted >= 1) out.add("first_race")
    if (save.racesWon >= 1) out.add("first_win")
    if (save.racesWon >= 5) out.add("five_wins")
    val hasWinged = save.unlockedUnicorns.any { GameCatalog.unicornById(it).winged }
    if (hasWinged) out.add("winged_owner")
    if (hadCustomSave) out.add("studio_artist")
    if (save.averageUpgradeLevel() >= 5) out.add("upgrade_pro")
    if (save.championshipWins >= 1) out.add("champ_winner")
    if (save.unlockedTracks.size >= 6) out.add("all_tracks")
    return out
  }

  private fun persistSave(next: PlayerSaveState) {
    _uiState.update { it.copy(save = next) }
    viewModelScope.launch { repo.save(next) }
  }

  private fun persistChampionship(state: EliminationChampionshipState?) {
    viewModelScope.launch { repo.saveActiveChampionship(state) }
  }

  override fun onCleared() {
    super.onCleared()
    sound.release()
  }
}
