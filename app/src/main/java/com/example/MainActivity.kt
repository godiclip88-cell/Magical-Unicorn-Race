package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.GameScreen
import com.example.ui.components.CurrencyTopBar
import com.example.ui.screens.ChampionshipResultsScreen
import com.example.ui.screens.CharacterStudioScreen
import com.example.ui.screens.CountdownOverlay
import com.example.ui.screens.EliminationParticipantsScreen
import com.example.ui.screens.EliminationRoundIntroScreen
import com.example.ui.screens.EliminationRoundResultScreen
import com.example.ui.screens.EliminationSetupScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.PlayerProfileScreen
import com.example.ui.screens.RaceHudOverlay
import com.example.ui.screens.ResultsOverlay
import com.example.ui.screens.RiderSelectionScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TournamentScreen
import com.example.ui.screens.TrackSelectionScreen
import com.example.ui.screens.TrophyRoomScreen
import com.example.ui.screens.UnicornSelectionScreen
import com.example.ui.screens.UpgradesScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  private val gameViewModel: GameViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()
        Scaffold(
          modifier = Modifier.fillMaxSize(),
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
          UnicornRoyalRacingRoot(viewModel = gameViewModel, uiState = uiState)
        }
      }
    }
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
    when (keyCode) {
      KeyEvent.KEYCODE_SPACE -> { gameViewModel.engine.boostPressed = true; return true }
      KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> { gameViewModel.engine.flightRequested = true; return true }
      KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> { gameViewModel.engine.steerLeft = true; return true }
      KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> { gameViewModel.engine.steerRight = true; return true }
      KeyEvent.KEYCODE_ESCAPE -> {
        when (gameViewModel.uiState.value.screen) {
          GameScreen.RACING -> { gameViewModel.pauseRace(); return true }
          GameScreen.PAUSED -> { gameViewModel.resumeRace(); return true }
          else -> Unit
        }
      }
    }
    return super.onKeyDown(keyCode, event)
  }

  override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
    when (keyCode) {
      KeyEvent.KEYCODE_SPACE -> { gameViewModel.engine.boostPressed = false; return true }
      KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> { gameViewModel.engine.steerLeft = false; return true }
      KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> { gameViewModel.engine.steerRight = false; return true }
    }
    return super.onKeyUp(keyCode, event)
  }
}

@Composable
fun UnicornRoyalRacingRoot(
  viewModel: GameViewModel,
  uiState: GameUiState
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val glView = remember {
    GLSurfaceView(context).apply {
      setEGLContextClientVersion(2)
      setRenderer(viewModel.engine)
      renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
    }
  }

  var surfaceBaseW by remember { mutableIntStateOf(0) }
  var surfaceBaseH by remember { mutableIntStateOf(0) }
  // -1 represents default layout-managed sizing (setSizeFromLayout)
  var lastAppliedW by remember { mutableIntStateOf(-1) }
  var lastAppliedH by remember { mutableIntStateOf(-1) }

  val currentUiState by rememberUpdatedState(uiState)

  LaunchedEffect(glView, uiState.save.graphicsQuality, surfaceBaseW, surfaceBaseH) {
    if (surfaceBaseW <= 0 || surfaceBaseH <= 0) return@LaunchedEffect
    val target = computeScaledSurfaceSize(surfaceBaseW, surfaceBaseH, uiState.save.graphicsQuality.renderScale)
    if (target == null) {
      if (lastAppliedW != -1 || lastAppliedH != -1) {
        glView.holder.setSizeFromLayout()
        lastAppliedW = -1
        lastAppliedH = -1
      }
    } else {
      val (scaledW, scaledH) = target
      if (scaledW != lastAppliedW || scaledH != lastAppliedH) {
        glView.holder.setFixedSize(scaledW, scaledH)
        lastAppliedW = scaledW
        lastAppliedH = scaledH
      }
    }
  }

  DisposableEffect(lifecycleOwner, glView) {
    val layoutListener = View.OnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
      val w = right - left
      val h = bottom - top
      if (w > 0 && h > 0 && (w != surfaceBaseW || h != surfaceBaseH)) {
        surfaceBaseW = w
        surfaceBaseH = h
      }
    }
    glView.addOnLayoutChangeListener(layoutListener)
    val observer = LifecycleEventObserver { _, event ->
      val latestState = currentUiState
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          glView.onResume()
          viewModel.refreshDailyRewardStatus()
          if (latestState.save.musicEnabled) viewModel.sound.startMusic()
        }
        Lifecycle.Event.ON_PAUSE -> {
          glView.onPause()
          viewModel.sound.stopMusic()
          if (latestState.screen == GameScreen.RACING) viewModel.pauseRace()
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      glView.removeOnLayoutChangeListener(layoutListener)
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val studioDragModifier = if (uiState.screen == GameScreen.CHARACTER_STUDIO) {
    Modifier.pointerInput(Unit) {
      detectHorizontalDragGestures { _, dragAmount ->
        viewModel.rotateStudio(-dragAmount * 0.48f)
      }
    }
  } else Modifier

  Box(modifier = Modifier.fillMaxSize()) {
    // Full-bleed OpenGL ES 3D Canvas (supports 360° drag rotation in Character Studio)
    AndroidView(
      factory = { glView },
      modifier = Modifier
        .fillMaxSize()
        .then(studioDragModifier)
        .testTag("game_gl_surface")
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
      val showTopBar = uiState.screen in listOf(
        GameScreen.MENU,
        GameScreen.UNICORNS,
        GameScreen.RIDERS,
        GameScreen.TRACKS,
        GameScreen.UPGRADES,
        GameScreen.TOURNAMENT,
        GameScreen.ELIMINATION_SETUP,
        GameScreen.ELIMINATION_PARTICIPANTS,
        GameScreen.TROPHY_ROOM,
        GameScreen.PLAYER_PROFILE,
        GameScreen.SETTINGS
      )

      if (showTopBar) {
        CurrencyTopBar(
          coins = uiState.save.coins,
          trophies = uiState.save.trophies,
          isMuted = uiState.isMutedAll,
          onToggleMute = viewModel::toggleQuickMute
        )
      }

      Box(modifier = Modifier.weight(1f).fillMaxSize()) {
        when (uiState.screen) {
          GameScreen.LOADING -> LoadingScreen(progress = uiState.loadingProgress)
          GameScreen.MENU -> MainMenuScreen(
            uiState = uiState,
            onPlay = { viewModel.startQuickRace() },
            onNavigate = viewModel::navigateTo,
            onClaimDailyReward = viewModel::claimDailyReward
          )
          GameScreen.UNICORNS -> UnicornSelectionScreen(
            uiState = uiState,
            onSelectOrUnlock = viewModel::selectOrUnlockUnicorn,
            onBack = { viewModel.navigateTo(GameScreen.MENU) }
          )
          GameScreen.RIDERS -> RiderSelectionScreen(
            uiState = uiState,
            onSelectOrUnlock = viewModel::selectOrUnlockRider,
            onBack = { viewModel.navigateTo(GameScreen.MENU) }
          )
          GameScreen.CHARACTER_STUDIO -> CharacterStudioScreen(
            uiState = uiState,
            onUpdateRider = viewModel::updateDraftRider,
            onUpdateUnicorn = viewModel::updateDraftUnicorn,
            onZoomChange = viewModel::setStudioZoom,
            onToggleBeforeAfter = viewModel::toggleStudioBeforeAfter,
            onSave = viewModel::saveStudioCustomization,
            onRestoreDefaults = viewModel::restoreStudioDefaults,
            onBack = { viewModel.navigateTo(GameScreen.MENU) }
          )
          GameScreen.TRACKS -> TrackSelectionScreen(
            uiState = uiState,
            onSelectOrUnlock = viewModel::selectOrUnlockTrack,
            onBack = { viewModel.navigateTo(GameScreen.MENU) }
          )
          GameScreen.UPGRADES -> UpgradesScreen(
            uiState = uiState,
            onUpgrade = viewModel::purchaseUpgrade,
            onBack = { viewModel.navigateTo(GameScreen.MENU) }
          )
          GameScreen.TOURNAMENT -> TournamentScreen(
            uiState = uiState,
            onStartTournament = viewModel::startTournament,
            onBack = { viewModel.navigateTo(GameScreen.MENU) }
          )
          GameScreen.ELIMINATION_SETUP -> EliminationSetupScreen(
            uiState = uiState,
            onSelectTier = viewModel::selectChampionshipTier,
            onToggleTrack = viewModel::toggleEliminationTrackSelection,
            onRandomizeTracks = viewModel::randomizeEliminationTracks,
            onStartChampionship = viewModel::prepareEliminationParticipants,
            onResumeChampionship = viewModel::resumeSavedChampionship,
            onAbandonChampionship = viewModel::abandonSavedChampionship,
            onBack = { viewModel.navigateTo(GameScreen.MENU) }
          )
          GameScreen.ELIMINATION_PARTICIPANTS -> EliminationParticipantsScreen(
            uiState = uiState,
            onProceedToRound = viewModel::openChampionshipRoundIntro,
            onBack = { viewModel.navigateTo(GameScreen.ELIMINATION_SETUP) }
          )
          GameScreen.ELIMINATION_ROUND_INTRO -> EliminationRoundIntroScreen(
            uiState = uiState,
            onBeginRace = viewModel::beginCurrentChampionshipRoundRace,
            onQuit = viewModel::quitToMenu
          )
          GameScreen.ELIMINATION_ROUND_RESULT -> EliminationRoundResultScreen(
            uiState = uiState,
            onProceed = viewModel::proceedFromEliminationRound,
            onQuit = viewModel::quitToMenu
          )
          GameScreen.CHAMPIONSHIP_RESULTS -> ChampionshipResultsScreen(
            uiState = uiState,
            onPlayAgain = { viewModel.navigateTo(GameScreen.ELIMINATION_SETUP) },
            onTrophyRoom = { viewModel.navigateTo(GameScreen.TROPHY_ROOM) },
            onMainMenu = viewModel::quitToMenu
          )
          GameScreen.TROPHY_ROOM -> TrophyRoomScreen(
            uiState = uiState,
            onClaimAchievement = viewModel::claimAchievementReward,
            onBack = { viewModel.navigateTo(GameScreen.MENU) }
          )
          GameScreen.PLAYER_PROFILE -> PlayerProfileScreen(
            uiState = uiState,
            onSaveName = viewModel::updatePlayerName,
            onClaimMilestone = viewModel::claimLevelMilestone,
            onClaimDailyReward = viewModel::claimDailyReward,
            onBack = { viewModel.navigateTo(GameScreen.MENU) }
          )
          GameScreen.SETTINGS -> SettingsScreen(
            uiState = uiState,
            onUpdateSettings = viewModel::updateSettings,
            onResetProgress = viewModel::resetAllProgress,
            onBack = { viewModel.navigateTo(GameScreen.MENU) }
          )
          GameScreen.COUNTDOWN -> CountdownOverlay(text = uiState.countdownText)
          GameScreen.RACING -> RaceHudOverlay(
            uiState = uiState,
            onSteerLeft = { viewModel.engine.steerLeft = it },
            onSteerRight = { viewModel.engine.steerRight = it },
            onBoost = { viewModel.engine.boostPressed = it },
            onFlight = { viewModel.engine.flightRequested = true },
            onPause = viewModel::pauseRace
          )
          GameScreen.PAUSED -> PauseOverlay(
            onResume = viewModel::resumeRace,
            onRestart = viewModel::replayCurrentRace,
            onToggleMute = viewModel::toggleQuickMute,
            onMainMenu = viewModel::quitToMenu
          )
          GameScreen.FINISHED -> Unit
          GameScreen.RESULTS -> ResultsOverlay(
            uiState = uiState,
            onReplay = viewModel::replayCurrentRace,
            onNextRace = viewModel::nextRaceFromResults,
            onMainMenu = viewModel::quitToMenu
          )
        }
      }
    }
  }
}

/**
 * Computes an aspect-preserving fixed backing surface size for [renderScale].
 * Returns null when native layout-managed sizing should be used (scale >= 0.999f).
 */
internal fun computeScaledSurfaceSize(
  baseW: Int,
  baseH: Int,
  renderScale: Float,
  minDim: Int = 320
): Pair<Int, Int>? {
  if (baseW <= 0 || baseH <= 0) return null
  val clampedScale = renderScale.coerceIn(0.5f, 1.0f)
  if (clampedScale >= 0.999f) return null
  val baseMin = minOf(baseW, baseH)
  val effectiveScale = if (baseMin > 0 && baseMin * clampedScale < minDim) {
    (minDim.toFloat() / baseMin.toFloat()).coerceAtMost(1.0f)
  } else {
    clampedScale
  }
  if (effectiveScale >= 0.999f) return null
  return Pair(
    (baseW * effectiveScale).roundToInt().coerceAtLeast(1),
    (baseH * effectiveScale).roundToInt().coerceAtLeast(1)
  )
}
