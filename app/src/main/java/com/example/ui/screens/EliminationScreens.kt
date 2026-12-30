package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GameUiState
import com.example.game.engine.ChampionshipProgression
import com.example.game.engine.EliminationLogic
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.formatRaceTime
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.GoldenLight
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue

@Composable
fun EliminationRoundResultScreen(
  uiState: GameUiState,
  onProceed: () -> Unit,
  onQuit: () -> Unit
) {
  BackHandler(onBack = onQuit)
  val champ = uiState.activeElimination ?: return
  val round = champ.lastRoundResult ?: return
  val previouslyEliminated = champ.competitors.filter {
    it.eliminatedInRound != null && it.eliminatedInRound < round.roundNumber
  }.sortedByDescending { it.eliminatedInRound ?: 0 }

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
      RoyalCard(modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth()) {
        Column(
          modifier = Modifier
            .padding(18.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          val tier = ChampionshipProgression.tierById(champ.tierId)
          Text(
            text = "${tier.name} • Round ${round.roundNumber} of 3",
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            color = RoyalPurple,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
          )
          Text(
            text = "Track: ${round.track.name} • ${tier.difficultyLabel} AI",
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

          Text("Qualified & Round Standings (${round.advancing.size} Advance)", fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 13.sp)

          Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            round.standings.forEachIndexed { idx, comp ->
              val isOut = comp.id == round.eliminated?.id
              val roundPts = comp.roundPoints.lastOrNull() ?: 0
              val roundTime = comp.roundTimes.lastOrNull() ?: 0f
              val roundRank = comp.roundRanks.lastOrNull() ?: (idx + 1)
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
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "${idx + 1}. ${comp.name}${if (comp.isPlayer) " (You)" else ""}",
                      fontWeight = if (comp.isPlayer) FontWeight.Black else FontWeight.Bold,
                      color = if (isOut) Color(0xFFB71C1C) else DeepPlum,
                      fontSize = 12.sp
                    )
                    Text(
                      text = "Finished #${roundRank} • ${if (isOut) "ELIMINATED" else "QUALIFIED"}",
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold,
                      color = if (isOut) Color(0xFFB71C1C) else Color(0xFF2E7D32)
                    )
                  }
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

          if (previouslyEliminated.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text("Previously Eliminated", fontWeight = FontWeight.Bold, color = DeepPlum.copy(alpha = 0.65f), fontSize = 11.sp)
              previouslyEliminated.forEach { prev ->
                Text(
                  text = "• ${prev.name} (Out R${prev.eliminatedInRound}) — ${prev.totalPoints} pts • ${formatRaceTime(prev.cumulativeTime)}",
                  fontSize = 10.sp,
                  color = DeepPlum.copy(alpha = 0.72f)
                )
              }
            }
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoyalGradientButton(
              onClick = onQuit,
              isPrimary = false,
              modifier = Modifier.weight(1f)
            ) { Text("Save & Menu", fontWeight = FontWeight.Bold, fontSize = 12.sp) }

            RoyalGradientButton(
              onClick = onProceed,
              isPrimary = true,
              modifier = Modifier.weight(1.6f).testTag("elim_proceed_button")
            ) {
              val label = when {
                champ.isComplete && round.playerEliminated -> "View Final Summary"
                champ.isComplete -> "View Final Podium!"
                else -> "Round ${champ.currentRound} Intro"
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
  val eliminated = EliminationLogic.eliminatedCompetitors(champ)
  val medals = listOf(Color(0xFFFFD54F), Color(0xFFCFD8DC), Color(0xFFD7A98C))
  val titles = listOf("1st • CHAMPION", "2nd • RUNNER-UP", "3rd • THIRD PLACE")

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(DeepPlum.copy(alpha = 0.35f))
      .padding(14.dp),
    contentAlignment = Alignment.Center
  ) {
    RoyalCard(modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth()) {
      Column(
        modifier = Modifier
          .padding(18.dp)
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        val finalTier = ChampionshipProgression.tierById(champ.tierId)
        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldenLight, modifier = Modifier.size(48.dp))
        Text("${finalTier.shortName} Final Podium", fontSize = 23.sp, fontWeight = FontWeight.Black, color = RoyalPurple, textAlign = TextAlign.Center)
        Text("${finalTier.name} • Ranked by Points -> Time -> Best Rank", fontSize = 11.sp, color = DeepPlum.copy(alpha = 0.8f), textAlign = TextAlign.Center)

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
                    Text("${titles.getOrElse(idx) { "#${idx + 1}" }}  —  ${comp.name}", fontWeight = FontWeight.Black, color = RoyalPurple, fontSize = 13.sp)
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
              "Eliminated in Round ${champ.lastRoundResult?.roundNumber ?: 1}. Upgrade your unicorn and re-enter the Royal Championship!",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = DeepPlum,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(12.dp)
            )
          }
        }

        if (eliminated.isNotEmpty()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = PearlWhite.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text("Eliminated History", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = RoyalPurple)
              eliminated.forEach { e ->
                Text(
                  text = "Out R${e.eliminatedInRound}: ${e.name}${if (e.isPlayer) " (You)" else ""} • ${e.totalPoints} pts • ${formatRaceTime(e.cumulativeTime)}",
                  fontSize = 10.sp,
                  color = DeepPlum.copy(alpha = 0.82f)
                )
              }
            }
          }
        }

        val rw = champ.reward
        if (rw.bonusCoins > 0 || rw.trophyName.isNotBlank()) {
          Surface(shape = RoundedCornerShape(12.dp), color = GoldenLight.copy(alpha = 0.45f), border = BorderStroke(1.5.dp, GoldenLight)) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(Icons.Filled.CheckCircle, contentDescription = "Reward Claimed", tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
              Text(
                text = "Claimed: +${rw.bonusCoins} Coins${if (rw.bonusTrophies > 0) " • +${rw.bonusTrophies} Trophies" else ""}${if (rw.trophyName.isNotBlank()) " • ${rw.trophyName}" else ""}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                color = DeepPlum
              )
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          RoyalGradientButton(onClick = onPlayAgain, isPrimary = true, modifier = Modifier.weight(1f).testTag("champ_replay_button")) {
            Text("Championship", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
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
