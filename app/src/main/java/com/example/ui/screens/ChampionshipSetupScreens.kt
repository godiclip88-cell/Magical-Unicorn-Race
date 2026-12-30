package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GameUiState
import com.example.game.engine.EliminationLogic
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
  onResumeChampionship: () -> Unit,
  onAbandonChampionship: () -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val picked = uiState.selectedEliminationTrackIds
  val canStart = picked.size == EliminationLogic.TOTAL_ROUNDS
  val saved = uiState.savedChampionship?.takeIf { !it.isComplete }

  Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
    RoyalCard(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(16.dp)) {
        SubScreenHeader("Royal Elimination Championship", onBack)

        if (saved != null) {
          val activeCount = EliminationLogic.activeCompetitors(saved).size
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = GoldenLight.copy(alpha = 0.28f),
            border = BorderStroke(2.dp, GoldenLight),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(Icons.Filled.Restore, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(26.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  "Championship in Progress — Round ${saved.currentRound} of 3",
                  fontWeight = FontWeight.Black,
                  color = RoyalPurple,
                  fontSize = 13.sp
                )
                Text(
                  "$activeCount racers remaining • Saved progress ready",
                  fontSize = 11.sp,
                  color = DeepPlum.copy(alpha = 0.85f)
                )
              }
              RoyalGradientButton(
                onClick = onResumeChampionship,
                isPrimary = true,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("resume_championship_button")
              ) { Text("Resume", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) }
              RoyalGradientButton(
                onClick = onAbandonChampionship,
                isPrimary = false,
                isDanger = true,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.testTag("abandon_championship_button")
              ) { Text("Clear", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
            }
          }
          Spacer(Modifier.height(10.dp))
        }

        RoyalCard(highlighted = true) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
              "3 Rounds • 6 -> 5 -> 4 -> 3 Final Podium • Free Entry",
              fontWeight = FontWeight.Black,
              color = RoyalPurple,
              fontSize = 13.sp
            )
            Text(
              "Round 1 eliminates 6th (5 advance) • Round 2 eliminates 5th (4 advance) • Round 3 eliminates 4th (Top 3 win Gold, Silver & Bronze!). No 4th race.",
              fontSize = 11.sp,
              color = DeepPlum.copy(alpha = 0.85f),
              lineHeight = 15.sp
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              RewardChip("1st • ${EliminationLogic.GOLD_BONUS_COINS} + 2T", Color(0xFFFFD54F), Modifier.weight(1f))
              RewardChip("2nd • ${EliminationLogic.SILVER_BONUS_COINS} + 1T", Color(0xFFCFD8DC), Modifier.weight(1f))
              RewardChip("3rd • ${EliminationLogic.BRONZE_BONUS_COINS}", Color(0xFFD7A98C), Modifier.weight(1f))
            }
            Text(
              "Scoring: 1st=100, 2nd=80, 3rd=60, 4th=40, 5th=20, 6th=10 • Tie-break: Points -> Time -> Best Rank",
              fontSize = 10.sp,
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
          Text("Choose 3 Distinct Tracks (${picked.size}/3)", fontWeight = FontWeight.ExtraBold, color = DeepPlum, fontSize = 13.sp)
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
                  Text("${t.difficulty} • ${t.subtitle}", fontSize = 11.sp, color = DeepPlum.copy(alpha = 0.78f))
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
          Icon(Icons.Filled.Group, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("REVIEW 6 PARTICIPANTS & START", fontWeight = FontWeight.Black, fontSize = 14.sp)
        }
      }
    }
  }
}

@Composable
private fun RewardChip(label: String, tint: Color, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = tint.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, tint)
  ) {
    Text(
      text = label,
      fontSize = 10.sp,
      fontWeight = FontWeight.Black,
      color = DeepPlum,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
    )
  }
}

@Composable
fun EliminationParticipantsScreen(
  uiState: GameUiState,
  onProceedToRound: () -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val champ = uiState.activeElimination ?: return
  val customUni = uiState.save.unicornCustom

  Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
    RoyalCard(modifier = Modifier.widthIn(max = 680.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(16.dp)) {
        SubScreenHeader("Championship Lineup (6 Racers)", onBack)
        Text(
          text = "Your customized unicorn & rider appear live behind. Round 1 starts on ${champ.tracks.first().name}.",
          fontSize = 11.sp,
          color = DeepPlum.copy(alpha = 0.85f)
        )
        Spacer(Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
          items(champ.competitors, key = { it.id }) { comp ->
            val uniBody = if (comp.isPlayer) Color(customUni.bodyColor) else Color(comp.unicorn.bodyColor)
            val uniMane = if (comp.isPlayer) Color(customUni.maneColor) else Color(comp.unicorn.maneColor)
            val dressCol = if (comp.isPlayer) Color(uiState.save.riderCustom.dressColor) else Color(comp.rider.dressColor)
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = if (comp.isPlayer) GoldenLight.copy(alpha = 0.28f) else PearlWhite.copy(alpha = 0.90f),
              border = BorderStroke(if (comp.isPlayer) 2.5.dp else 1.5.dp, if (comp.isPlayer) GoldenLight else RoyalPurple.copy(alpha = 0.25f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(uniBody, uniMane, dressCol))),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = if (comp.unicorn.winged) Icons.Filled.AutoAwesome else Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = DeepPlum,
                    modifier = Modifier.size(20.dp)
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = comp.name + (if (comp.isPlayer) " (You)" else ""),
                    fontWeight = FontWeight.Black,
                    color = RoyalPurple,
                    fontSize = 14.sp
                  )
                  Text(
                    text = "${comp.unicorn.name} • ${comp.unicorn.rarity.label}${if (comp.unicorn.winged) " Winged" else ""}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPlum.copy(alpha = 0.85f)
                  )
                  Text(
                    text = if (comp.isPlayer) "Custom Style • ${comp.rider.perkLabel}" else comp.rider.perkLabel,
                    fontSize = 10.sp,
                    color = DeepPlum.copy(alpha = 0.72f)
                  )
                }
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (comp.isPlayer) PrincessPink.copy(alpha = 0.35f) else SkyBlue.copy(alpha = 0.35f)
                ) {
                  Text(
                    text = if (comp.isPlayer) "PLAYER" else "AI",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = DeepPlum,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
              }
            }
          }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          RoyalGradientButton(onClick = onBack, isPrimary = false, modifier = Modifier.weight(1f)) {
            Text("Edit Tracks", fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
          RoyalGradientButton(
            onClick = onProceedToRound,
            isPrimary = true,
            modifier = Modifier.weight(1.7f).testTag("proceed_to_round_intro_button")
          ) {
            Icon(Icons.Filled.Flag, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("ENTER ROUND 1", fontWeight = FontWeight.Black, fontSize = 14.sp)
          }
        }
      }
    }
  }
}

@Composable
fun EliminationRoundIntroScreen(
  uiState: GameUiState,
  onBeginRace: () -> Unit,
  onQuit: () -> Unit
) {
  BackHandler(onBack = onQuit)
  val champ = uiState.activeElimination ?: return
  val roundNum = champ.currentRound.coerceIn(1, EliminationLogic.TOTAL_ROUNDS)
  val track = champ.tracks[(roundNum - 1).coerceIn(0, champ.tracks.lastIndex)]
  val active = EliminationLogic.activeCompetitors(champ).sortedWith(EliminationLogic.standingComparator)
  val activeCount = active.size
  val qualifyingSlots = (activeCount - 1).coerceAtLeast(3)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(DeepPlum.copy(alpha = 0.28f))
      .padding(14.dp),
    contentAlignment = Alignment.Center
  ) {
    RoyalCard(modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Surface(shape = RoundedCornerShape(999.dp), color = RoyalPurple) {
          Text(
            text = "ROUND $roundNum OF 3",
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            color = PearlWhite,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
          )
        }

        Text(
          text = track.name,
          fontSize = 24.sp,
          fontWeight = FontWeight.Black,
          color = RoyalPurple,
          textAlign = TextAlign.Center
        )
        Text(
          text = "${track.subtitle} • ${track.difficulty}",
          fontSize = 12.sp,
          color = DeepPlum.copy(alpha = 0.8f),
          textAlign = TextAlign.Center
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          IntroStatPill("RACERS", "$activeCount Active", Modifier.weight(1f))
          IntroStatPill("QUALIFY", "Top $qualifyingSlots Advance", Modifier.weight(1f))
          IntroStatPill("ELIMINATED", "${activeCount}th Place", Modifier.weight(1f))
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = GoldenLight.copy(alpha = 0.30f),
          border = BorderStroke(1.5.dp, GoldenLight),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = if (roundNum == EliminationLogic.TOTAL_ROUNDS) {
              "Final Round Objective: Finish Top 3 to reach the Final Podium! Winners are crowned by cumulative points across all 3 rounds."
            } else {
              "Objective: Finish $qualifyingSlots" + (if (qualifyingSlots == 5) "th" else "th") + " or higher to stay in the Championship and advance to Round ${roundNum + 1}."
            },
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = DeepPlum,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(10.dp)
          )
        }

        if (roundNum > 1) {
          Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Current Standings", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = RoyalPurple)
            active.forEachIndexed { idx, c ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "${idx + 1}. ${c.name}${if (c.isPlayer) " (You)" else ""}",
                  fontSize = 11.sp,
                  fontWeight = if (c.isPlayer) FontWeight.Black else FontWeight.SemiBold,
                  color = DeepPlum
                )
                Text(
                  text = "${c.totalPoints} pts • ${formatRaceTime(c.cumulativeTime)}",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = RoyalPurple
                )
              }
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          RoyalGradientButton(onClick = onQuit, isPrimary = false, modifier = Modifier.weight(1f)) {
            Text("Save & Menu", fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }
          RoyalGradientButton(
            onClick = onBeginRace,
            isPrimary = true,
            modifier = Modifier.weight(1.7f).testTag("begin_round_race_button")
          ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("RACE ROUND $roundNum", fontWeight = FontWeight.Black, fontSize = 14.sp)
          }
        }
      }
    }
  }
}

@Composable
private fun IntroStatPill(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = PearlWhite.copy(alpha = 0.92f),
    border = BorderStroke(1.5.dp, RoyalPurple.copy(alpha = 0.25f))
  ) {
    Column(
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(label, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = RoyalPurple)
      Text(value, fontSize = 11.sp, fontWeight = FontWeight.Black, color = DeepPlum, textAlign = TextAlign.Center)
    }
  }
}
