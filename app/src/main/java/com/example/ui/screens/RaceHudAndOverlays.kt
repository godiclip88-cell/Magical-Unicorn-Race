package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GameUiState
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.formatRaceTime
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.GoldenLight
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.PrincessPink
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import kotlin.math.ceil

@Composable
fun CountdownOverlay(text: String) {
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = RoyalPurple.copy(alpha = 0.72f),
      border = BorderStroke(3.dp, GoldenLight),
      shadowElevation = 14.dp
    ) {
      Text(
        text = text,
        fontSize = 54.sp,
        fontWeight = FontWeight.Black,
        color = PearlWhite,
        modifier = Modifier.padding(horizontal = 36.dp, vertical = 16.dp)
      )
    }
  }
}

@Composable
fun RaceHudOverlay(
  uiState: GameUiState,
  onSteerLeft: (Boolean) -> Unit,
  onSteerRight: (Boolean) -> Unit,
  onBoost: (Boolean) -> Unit,
  onFlight: () -> Unit,
  onPause: () -> Unit
) {
  BackHandler(onBack = onPause)
  val hud = uiState.hud
  val tourn = uiState.activeTournament
  val elim = uiState.activeElimination
  val trackTitle = when {
    elim != null -> {
      val inDanger = hud.rank >= hud.totalRacers
      val zone = if (inDanger) "DANGER" else "SAFE"
      "Round ${elim.currentRound}/3 • ${hud.totalRacers} Left • $zone"
    }
    tourn != null -> "${tourn.cup.name} (${tourn.roundIndex + 1}/${tourn.cup.rounds.size})"
    else -> uiState.activeTrack.name
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    // Top Telemetry Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.Top
    ) {
      HudStatBox(
        label = "RANK",
        value = "${hud.rank} / ${hud.totalRacers}",
        modifier = Modifier.testTag("hud_rank_box")
      )

      Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(16.dp),
        color = PearlWhite.copy(alpha = 0.88f),
        border = BorderStroke(2.dp, GoldenLight),
        shadowElevation = 6.dp
      ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "$trackTitle • CP ${hud.checkpointIndex}/${hud.totalCheckpoints}",
              fontSize = 10.sp,
              fontWeight = FontWeight.ExtraBold,
              color = RoyalPurple,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = formatRaceTime(hud.elapsedTime),
              fontSize = 12.sp,
              fontWeight = FontWeight.Black,
              color = DeepPlum,
              modifier = Modifier.testTag("hud_timer_text")
            )
          }
          Spacer(Modifier.height(6.dp))
          BoxWithConstraints(
            modifier = Modifier
              .fillMaxWidth()
              .height(14.dp),
            contentAlignment = Alignment.CenterStart
          ) {
            val w = maxWidth
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(RoyalPurple.copy(alpha = 0.22f))
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth(hud.progress.coerceIn(0f, 1f))
                  .height(10.dp)
                  .background(Brush.horizontalGradient(listOf(PrincessPink, GoldenLight)))
              )
            }
            // Checkpoint tick markers at 33% and 66%
            for (cp in floatArrayOf(0.33f, 0.66f)) {
              Box(
                modifier = Modifier
                  .offset(x = (w - 3.dp) * cp)
                  .size(width = 3.dp, height = 12.dp)
                  .background(PearlWhite)
              )
            }
            hud.racerDots.forEach { dot ->
              val dotSize = if (dot.isPlayer) 14.dp else 9.dp
              Box(
                modifier = Modifier
                  .offset(x = (w - dotSize) * dot.progress.coerceIn(0f, 1f))
                  .size(dotSize)
                  .clip(CircleShape)
                  .background(if (dot.isPlayer) PrincessPink else RoyalPurple)
              )
            }
            Icon(
              imageVector = Icons.Filled.Castle,
              contentDescription = "Finish",
              tint = RoyalPurple,
              modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(16.dp)
            )
          }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        HudStatBox(
          label = "km/h",
          value = hud.speedKmh.toString(),
          modifier = Modifier.testTag("hud_speed_box")
        )
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = PearlWhite.copy(alpha = 0.92f),
          border = BorderStroke(2.dp, GoldenLight),
          shadowElevation = 6.dp
        ) {
          IconButton(
            onClick = onPause,
            modifier = Modifier
              .size(48.dp)
              .testTag("pause_race_button")
          ) {
            Icon(Icons.Filled.Pause, contentDescription = "Pause Race", tint = DeepPlum)
          }
        }
      }
    }

    // Center Overtake Toast
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
      androidx.compose.animation.AnimatedVisibility(visible = hud.overtaking, enter = fadeIn(), exit = fadeOut()) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = GoldenLight,
          border = BorderStroke(2.dp, PearlWhite),
          shadowElevation = 8.dp
        ) {
          Text(
            text = "Overtake!",
            fontWeight = FontWeight.Black,
            color = DeepPlum,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
          )
        }
      }
    }

    // Bottom Touch Controls + Stamina
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom
    ) {
      // Left / Right Steering Pad
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        HoldTouchCircleButton(
          onHoldChange = onSteerLeft,
          testTag = "steer_left_button"
        ) {
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Steer Left", tint = RoyalPurple, modifier = Modifier.size(34.dp))
        }
        HoldTouchCircleButton(
          onHoldChange = onSteerRight,
          testTag = "steer_right_button"
        ) {
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Steer Right", tint = RoyalPurple, modifier = Modifier.size(34.dp))
        }
      }

      // Stamina + Flight & Boost Cluster
      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = PearlWhite.copy(alpha = 0.9f),
          border = BorderStroke(2.dp, GoldenLight),
          modifier = Modifier.widthIn(min = 175.dp, max = 230.dp)
        ) {
          Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("STAMINA", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = DeepPlum)
              Text("+${hud.coinsCollected} Coins", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = RoyalPurple)
            }
            Spacer(Modifier.height(4.dp))
            val frac = (hud.stamina / hud.maxStamina.coerceAtLeast(1f)).coerceIn(0f, 1f)
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(RoyalPurple.copy(alpha = 0.22f))
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth(frac)
                  .height(10.dp)
                  .background(Brush.horizontalGradient(listOf(PrincessPink, GoldenLight)))
              )
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          if (hud.isWinged) {
            val ready = !hud.isFlying && hud.flightCooldown <= 0f
            val label = when {
              hud.isFlying -> "SOARING"
              hud.flightCooldown > 0f -> "${ceil(hud.flightCooldown).toInt()}s"
              else -> "FLIGHT"
            }
            Surface(
              onClick = onFlight,
              enabled = ready,
              shape = RoundedCornerShape(22.dp),
              border = BorderStroke(3.dp, GoldenLight),
              color = if (ready || hud.isFlying) SkyBlue else Color.LightGray.copy(alpha = 0.7f),
              shadowElevation = 8.dp,
              modifier = Modifier
                .size(width = 88.dp, height = 74.dp)
                .testTag("flight_ability_button")
            ) {
              Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
              ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = "Magical Flight", tint = DeepPlum, modifier = Modifier.size(24.dp))
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Black, color = DeepPlum)
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(3.dp, GoldenLight),
            shadowElevation = 10.dp,
            color = Color.Transparent,
            modifier = Modifier
              .size(width = 96.dp, height = 74.dp)
              .pointerInput(Unit) {
                awaitEachGesture {
                  awaitFirstDown(requireUnconsumed = false)
                  onBoost(true)
                  waitForUpOrCancellation()
                  onBoost(false)
                }
              }
              .testTag("boost_button")
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(PrincessPink, RoyalPurple))),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Icon(Icons.Filled.Bolt, contentDescription = "Speed Boost", tint = PearlWhite, modifier = Modifier.size(26.dp))
              Text("BOOST", fontSize = 13.sp, fontWeight = FontWeight.Black, color = PearlWhite)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HoldTouchCircleButton(
  onHoldChange: (Boolean) -> Unit,
  testTag: String,
  content: @Composable () -> Unit
) {
  Surface(
    shape = CircleShape,
    color = PearlWhite.copy(alpha = 0.88f),
    border = BorderStroke(3.dp, GoldenLight),
    shadowElevation = 8.dp,
    modifier = Modifier
      .size(64.dp)
      .pointerInput(Unit) {
        awaitEachGesture {
          awaitFirstDown(requireUnconsumed = false)
          onHoldChange(true)
          waitForUpOrCancellation()
          onHoldChange(false)
        }
      }
      .testTag(testTag)
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
      content()
    }
  }
}

@Composable
private fun HudStatBox(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = PearlWhite.copy(alpha = 0.90f),
    border = BorderStroke(2.dp, GoldenLight),
    shadowElevation = 6.dp
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(label, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = RoyalPurple)
      Text(value, fontSize = 16.sp, fontWeight = FontWeight.Black, color = DeepPlum)
    }
  }
}

@Composable
fun PauseOverlay(
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onToggleMute: () -> Unit,
  onMainMenu: () -> Unit
) {
  BackHandler(onBack = onResume)
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(DeepPlum.copy(alpha = 0.4f))
      .padding(20.dp),
    contentAlignment = Alignment.Center
  ) {
    RoyalCard(modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text("Race Paused", fontSize = 24.sp, fontWeight = FontWeight.Black, color = RoyalPurple)
        Text("Take a breath in the royal meadow", fontSize = 13.sp, color = DeepPlum.copy(alpha = 0.78f))
        RoyalGradientButton(onClick = onResume, isPrimary = true, modifier = Modifier.fillMaxWidth().testTag("resume_button")) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Resume Race", fontWeight = FontWeight.ExtraBold)
        }
        RoyalGradientButton(onClick = onRestart, isPrimary = false, modifier = Modifier.fillMaxWidth().testTag("restart_button")) {
          Icon(Icons.Filled.Refresh, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Restart Race", fontWeight = FontWeight.Bold)
        }
        RoyalGradientButton(onClick = onToggleMute, isPrimary = false, modifier = Modifier.fillMaxWidth()) {
          Text("Toggle Sound", fontWeight = FontWeight.Bold)
        }
        RoyalGradientButton(onClick = onMainMenu, isPrimary = false, isDanger = true, modifier = Modifier.fillMaxWidth().testTag("quit_menu_button")) {
          Text("Main Menu", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun ResultsOverlay(
  uiState: GameUiState,
  onReplay: () -> Unit,
  onNextRace: () -> Unit,
  onMainMenu: () -> Unit
) {
  BackHandler(onBack = onMainMenu)
  val res = uiState.raceResult ?: return
  val ordinals = listOf("1st", "2nd", "3rd", "4th", "5th", "6th")
  val ord = ordinals.getOrElse(res.rank - 1) { "${res.rank}th" }
  val showNext = uiState.activeTournament == null || res.hasNextTournamentStage

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(DeepPlum.copy(alpha = 0.35f))
      .padding(16.dp),
    contentAlignment = Alignment.Center
  ) {
    RoyalCard(modifier = Modifier.widthIn(max = 430.dp).fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(
          imageVector = Icons.Filled.EmojiEvents,
          contentDescription = null,
          tint = if (res.rank == 1) GoldenLight else RoyalPurple,
          modifier = Modifier.size(48.dp)
        )
        Text("$ord Place!", fontSize = 28.sp, fontWeight = FontWeight.Black, color = RoyalPurple)
        Text(
          text = when {
            res.rank == 1 -> "Victory across the magical kingdom!"
            res.rank <= 3 -> "Podium finish! Well ridden!"
            else -> "Great gallop! Upgrade your unicorn to soar faster!"
          },
          fontSize = 13.sp,
          color = DeepPlum.copy(alpha = 0.8f)
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ResultStatCell("Time", formatRaceTime(res.completionTime), Modifier.weight(1f))
          ResultStatCell("Top / Avg", "${res.topSpeedKmh} / ${res.avgSpeedKmh} km/h", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ResultStatCell("Coins Earned", "+${res.totalCoinsEarned}", Modifier.weight(1f))
          ResultStatCell("XP Earned", "+${res.xpEarned} XP", Modifier.weight(1f))
          ResultStatCell("Trophies", "+${res.trophiesEarned}", Modifier.weight(0.85f))
        }

        if (res.rewardBreakdownNote.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = SkyBlue.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = res.rewardBreakdownNote,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = DeepPlum,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
          }
        }

        if (res.tournamentNote.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = GoldenLight.copy(alpha = 0.45f),
            border = BorderStroke(1.5.dp, GoldenLight)
          ) {
            Text(
              text = res.tournamentNote,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = DeepPlum,
              modifier = Modifier.padding(10.dp)
            )
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          RoyalGradientButton(onClick = onReplay, isPrimary = false, modifier = Modifier.weight(1f).testTag("replay_button")) {
            Text("Replay", fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
          if (showNext) {
            RoyalGradientButton(onClick = onNextRace, isPrimary = true, modifier = Modifier.weight(1.2f).testTag("next_race_button")) {
              Text(if (res.hasNextTournamentStage) "Next Stage" else "Next Track", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
          }
          RoyalGradientButton(onClick = onMainMenu, isPrimary = false, isGold = true, modifier = Modifier.weight(1f).testTag("results_menu_button")) {
            Text("Menu", fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
        }
      }
    }
  }
}

@Composable
private fun ResultStatCell(label: String, value: String, modifier: Modifier = Modifier) {
  RoyalCard(modifier = modifier) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepPlum.copy(alpha = 0.7f))
      Spacer(Modifier.height(2.dp))
      Text(value, fontSize = 14.sp, fontWeight = FontWeight.Black, color = RoyalPurple)
    }
  }
}
