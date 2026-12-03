package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.GameScreen
import com.example.ui.components.CurrencyTopBar
import com.example.ui.screens.CountdownOverlay
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.RaceHudOverlay
import com.example.ui.screens.ResultsOverlay
import com.example.ui.screens.RiderSelectionScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TournamentScreen
import com.example.ui.screens.TrackSelectionScreen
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
          UnicornRoyalRacingRoot(
            viewModel = gameViewModel,
            uiState = uiState
          )
        }
      }
    }
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
    when (keyCode) {
      KeyEvent.KEYCODE_SPACE -> {
        gameViewModel.engine.boostPressed = true
        return true
      }
      KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> {
        gameViewModel.engine.flightRequested = true
        return true
      }
      KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> {
        gameViewModel.engine.steerLeft = true
        return true
      }
      KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> {
        gameViewModel.engine.steerRight = true
        return true
      }
      KeyEvent.KEYCODE_ESCAPE -> {
        when (gameViewModel.uiState.value.screen) {
          GameScreen.RACING -> {
            gameViewModel.pauseRace()
            return true
          }
          GameScreen.PAUSED -> {
            gameViewModel.resumeRace()
            return true
          }
          else -> Unit
        }
      }
    }
    return super.onKeyDown(keyCode, event)
  }

  override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
    when (keyCode) {
      KeyEvent.KEYCODE_SPACE -> {
        gameViewModel.engine.boostPressed = false
        return true
      }
      KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> {
        gameViewModel.engine.steerLeft = false
        return true
      }
      KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> {
        gameViewModel.engine.steerRight = false
        return true
      }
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

  DisposableEffect(lifecycleOwner, glView) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          glView.onResume()
          if (uiState.save.musicEnabled) viewModel.sound.startMusic()
        }
        Lifecycle.Event.ON_PAUSE -> {
          glView.onPause()
          viewModel.sound.stopMusic()
          if (uiState.screen == GameScreen.RACING) {
            viewModel.pauseRace()
          }
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    // Full-bleed OpenGL ES 3D Canvas
    AndroidView(
      factory = { glView },
      modifier = Modifier
        .fillMaxSize()
        .testTag("game_gl_surface")
    )

    // Safe-drawing Jetpack Compose Overlay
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
            onNavigate = viewModel::navigateTo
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
          GameScreen.FINISHED -> Unit // Cinematic 3D finish orbit plays cleanly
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
