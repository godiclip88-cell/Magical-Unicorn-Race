package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GameUiState
import com.example.game.model.GameCatalog
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.formatRaceTime
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.GoldenLight
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.PrincessPink
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue

@Composable
fun EliminationSetupScreen(
  uiState: GameUiState,
  onToggleTrack: (String) -> Unit,
  onRandomizeTracks: () -> Unit,
  onStartChampionship: () -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val picked = uiState.selectedEliminationTrackIds
  val canStart = picked.size == 3

  Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
    RoyalCard(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(16.dp)) {
        SubScreenHeader("Royal Elimination Championship", onBack)

        RoyalCard(highlighted = true) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("3 Rounds • 6 -> 5 -> 4 -> 3 Podium", fontWeight = FontWeight.Black, color = RoyalPurple, fontSize = 14.sp)
            Text(
              "Round 1 eliminates 6th (5 advance) • Round 2 eliminates 5th (4 advance) • Round 3 eliminates 4th (Top 3 win Gold, Silver & Bronze!). No 4th race.",
              fontSize = 11.sp,
              color = DeepPlum.copy(alpha = 0.85f),
              lineHeight = 15.sp
            )
            Text(
              "Scoring: 1st=100, 2nd=80, 3rd=60, 4th=40, 5th=20, 6th=10 • Tie-break: Points -> Time -> Best Rank",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = RoyalPurple
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Choose 3 Tracks (${picked.size}/3)", fontWeight = FontWeight.ExtraBold, color = DeepPlum, fontSize = 13.sp)
          RoyalGradientButton(
            onClick = onRandomizeTracks,
            isPrimary = false,
            isGold = true,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.widthIn(min = 120.dp).testTag("elim_random_button")
          ) {
            Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Random 3", fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
          items(GameCatalog.tracks, key = { it.id }) { t ->
            val orderIdx = picked.indexOf(t.id)
            val isSelected = orderIdx >= 0
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = if (isSelected) PrincessPink.copy(alpha = 0.25f) else PearlWhite.copy(alpha = 0.9f),
              border = BorderStroke(if (isSelected) 2.5.dp else 1.5.dp, if (isSelected) GoldenLight else RoyalPurple.copy(alpha = 0.25f)),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable { onToggleTrack(t.id) }
                .testTag("elim_track_${t.id}")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${t.number}. ${t.name}", fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 14.sp)
                  Text("${t.difficulty} • ${(t.length).toInt()}m (3x Extended)", fontSize = 11.sp, color = DeepPlum.copy(alpha = 0.78f))
                }
                if (isSelected) {
                  Surface(shape = CircleShape, color = RoyalPurple, modifier = Modifier.size(30.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                      Text("R${orderIdx + 1}", fontWeight = FontWeight.Black, color = PearlWhite, fontSize = 11.sp)
                    }
                  }
                } else {
                  Icon(Icons.Filled.CheckCircle, contentDescription = "Not Selected", tint = DeepPlum.copy(alpha = 0.2f), modifier = Modifier.size(22.dp))
                }
              }
            }
          }
        }

        Spacer(Modifier.height(10.dp))
        RoyalGradientButton(
          onClick = onStartChampionship,
          enabled = canStart,
          isPrimary = true,
          modifier = Modifier.fillMaxWidth().testTag("start_elimination_button")
        ) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("START 3-ROUND CHAMPIONSHIP", fontWeight = FontWeight.Black, fontSize = 14.sp)
        }
      }
    }
  }
}

@Composable
fun EliminationRoundResultScreen(
  uiState: GameUiState,
  onProceed: () -> Unit,
  onQuit: () -> Unit
) {
  BackHandler(onBack = onQuit)
  val champ = uiState.activeElimination ?: return
  val round = champ.lastRoundResult ?: return
  var reveal by remember(round.roundNumber) { mutableStateOf(false) }
  LaunchedEffect(round.roundNumber) { reveal = true }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(DeepPlum.copy(alpha = 0.42f))
      .padding(14.dp),
    contentAlignment = Alignment.Center
  ) {
    AnimatedVisibility(visible = reveal, enter = fadeIn() + scaleIn()) {
      RoyalCard(modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = "Round ${round.roundNumber} of 3 Complete!",
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            color = RoyalPurple,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
          )
          Text(
            text = "Track: ${round.track.name}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = DeepPlum.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
          )

          round.eliminated?.let { elim ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = Color(0xFFFFE0E6),
              border = BorderStroke(2.dp, Color(0xFFE53935)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Eliminated", tint = Color(0xFFE53935), modifier = Modifier.size(22.dp))
                Column {
                  Text(
                    text = if (elim.isPlayer) "You Have Been Eliminated!" else "Eliminated: ${elim.name}",
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFB71C1C),
                    fontSize = 13.sp
                  )
                  Text("Total ${elim.totalPoints} pts • Time ${formatRaceTime(elim.cumulativeTime)}", fontSize = 11.sp, color = DeepPlum)
                }
              }
            }
          }

          Text("Advancing Standings (${round.advancing.size} Remain)", fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 13.sp)

          Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            round.standings.forEachIndexed { idx, comp ->
              val isOut = comp.id == round.eliminated?.id
              val roundPts = comp.roundPoints.lastOrNull() ?: 0
              val roundTime = comp.roundTimes.lastOrNull() ?: 0f
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                  isOut -> Color(0xFFFFEBEE)
                  comp.isPlayer -> GoldenLight.copy(alpha = 0.4f)
                  else -> PearlWhite.copy(alpha = 0.85f)
                },
                border = BorderStroke(1.5.dp, if (comp.isPlayer) GoldenLight else RoyalPurple.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "${idx + 1}. ${comp.name}${if (comp.isPlayer) " (You)" else ""}",
                    fontWeight = if (comp.isPlayer) FontWeight.Black else FontWeight.Bold,
                    color = if (isOut) Color(0xFFB71C1C) else DeepPlum,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                  )
                  Text(
                    text = "${formatRaceTime(roundTime)}  •  +$roundPts (${comp.totalPoints} pts)",
                    fontWeight = FontWeight.Bold,
                    color = RoyalPurple,
                    fontSize = 11.sp
                  )
                }
              }
            }
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoyalGradientButton(
              onClick = onQuit,
              isPrimary = false,
              modifier = Modifier.weight(1f)
            ) { Text("Exit", fontWeight = FontWeight.Bold, fontSize = 13.sp) }

            RoyalGradientButton(
              onClick = onProceed,
              isPrimary = true,
              modifier = Modifier.weight(1.6f).testTag("elim_proceed_button")
            ) {
              val label = when {
                champ.isComplete && round.playerEliminated -> "View Final Summary"
                champ.isComplete -> "View Final Podium!"
                else -> "Start Round ${champ.currentRound} of 3"
              }
              Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
          }
        }
      }
    }
  }
}

@Composable
fun ChampionshipResultsScreen(
  uiState: GameUiState,
  onPlayAgain: () -> Unit,
  onTrophyRoom: () -> Unit,
  onMainMenu: () -> Unit
) {
  BackHandler(onBack = onMainMenu)
  val champ = uiState.activeElimination ?: return
  val podium = champ.finalPodium
  val medals = listOf(Color(0xFFFFD54F), Color(0xFFCFD8DC), Color(0xFFD7A98C))
  val titles = listOf("1st • GOLD", "2nd • SILVER", "3rd • BRONZE")

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(DeepPlum.copy(alpha = 0.35f))
      .padding(14.dp),
    contentAlignment = Alignment.Center
  ) {
    RoyalCard(modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldenLight, modifier = Modifier.size(48.dp))
        Text("Championship Final Podium", fontSize = 23.sp, fontWeight = FontWeight.Black, color = RoyalPurple, textAlign = TextAlign.Center)
        Text("3 Consecutive Rounds Complete • Final Top 3", fontSize = 12.sp, color = DeepPlum.copy(alpha = 0.8f))

        if (podium.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            podium.forEachIndexed { idx, comp ->
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (comp.isPlayer) GoldenLight.copy(alpha = 0.42f) else PearlWhite.copy(alpha = 0.92f),
                border = BorderStroke(2.dp, medals.getOrElse(idx) { GoldenLight }),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Surface(shape = CircleShape, color = medals.getOrElse(idx) { GoldenLight }, modifier = Modifier.size(38.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(Icons.Filled.Star, contentDescription = null, tint = DeepPlum, modifier = Modifier.size(20.dp))
                    }
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text("${titles.getOrElse(idx) { "#${idx + 1}" }}  —  ${comp.name}", fontWeight = FontWeight.Black, color = RoyalPurple, fontSize = 14.sp)
                    Text(
                      "Round Pts: ${comp.roundPoints.joinToString(" / ")}  •  Total Time: ${formatRaceTime(comp.cumulativeTime)}",
                      fontSize = 11.sp,
                      color = DeepPlum
                    )
                  }
                  Text("${comp.totalPoints} pts", fontWeight = FontWeight.Black, color = DeepPlum, fontSize = 15.sp)
                }
              }
            }
          }
        } else {
          Surface(shape = RoundedCornerShape(14.dp), color = SkyBlue.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
            Text(
              "You finished in Round ${champ.lastRoundResult?.roundNumber ?: 1}. Upgrade your unicorn and try again for the Royal Podium!",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = DeepPlum,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(12.dp)
            )
          }
        }

        if (champ.bonusCoins > 0 || champ.trophyAwarded.isNotBlank()) {
          Surface(shape = RoundedCornerShape(12.dp), color = GoldenLight.copy(alpha = 0.45f), border = BorderStroke(1.5.dp, GoldenLight)) {
            Text(
              text = "Reward: +${champ.bonusCoins} Coins${if (champ.trophyAwarded.isNotBlank()) " • ${champ.trophyAwarded}" else ""}",
              fontSize = 12.sp,
              fontWeight = FontWeight.Black,
              color = DeepPlum,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          RoyalGradientButton(onClick = onPlayAgain, isPrimary = true, modifier = Modifier.weight(1f).testTag("champ_replay_button")) {
            Text("New Champ", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
          }
          RoyalGradientButton(onClick = onTrophyRoom, isPrimary = false, isGold = true, modifier = Modifier.weight(1f)) {
            Text("Trophy Room", fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }
          RoyalGradientButton(onClick = onMainMenu, isPrimary = false, modifier = Modifier.weight(1f)) {
            Text("Menu", fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }
        }
      }
    }
  }
}
