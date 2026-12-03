package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GameUiState
import com.example.R
import com.example.game.model.GameCatalog
import com.example.game.model.GameScreen
import com.example.game.model.GraphicsQuality
import com.example.game.model.TournamentDef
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
fun LoadingScreen(progress: Float) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(PrincessPink.copy(alpha = 0.85f))
      .padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    RoyalCard(modifier = Modifier.widthIn(max = 380.dp)) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Surface(
          shape = CircleShape,
          border = BorderStroke(4.dp, GoldenLight),
          modifier = Modifier.size(124.dp)
        ) {
          Image(
            painter = painterResource(R.drawable.hero_unicorn_1),
            contentDescription = "Unicorn Royal Racing Crest",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
        }
        Spacer(Modifier.height(14.dp))
        Text(
          text = "Unicorn Royal Racing",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Black,
          color = RoyalPurple,
          textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = "Saddling magical steeds & polishing golden horns...",
          style = MaterialTheme.typography.bodyMedium,
          color = DeepPlum.copy(alpha = 0.8f),
          textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(999.dp)),
          color = RoyalPurple,
          trackColor = GoldenLight.copy(alpha = 0.35f)
        )
      }
    }
  }
}

@Composable
fun MainMenuScreen(
  uiState: GameUiState,
  onPlay: () -> Unit,
  onNavigate: (GameScreen) -> Unit
) {
  val selectedUnicorn = GameCatalog.unicornById(uiState.save.selectedUnicorn)
  val selectedRider = GameCatalog.riderById(uiState.save.selectedRider)
  val selectedTrack = GameCatalog.trackById(uiState.save.selectedTrack)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(14.dp),
    contentAlignment = Alignment.BottomCenter
  ) {
    RoyalCard(
      modifier = Modifier
        .widthIn(max = 560.dp)
        .fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(3.dp, GoldenLight),
            modifier = Modifier.size(74.dp)
          ) {
            Image(
              painter = painterResource(R.drawable.hero_unicorn_2),
              contentDescription = "Princess Rider and Winged Unicorn",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize()
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = GoldenLight.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, GoldenLight)
            ) {
              Text(
                text = "Royal Fantasy Derby",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPlum,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
              )
            }
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Unicorn Royal Racing",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Black,
              color = RoyalPurple
            )
            Text(
              text = "${selectedUnicorn.name}${if (selectedUnicorn.winged) " (Winged)" else ""} • ${selectedRider.name}",
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              color = DeepPlum
            )
            Text(
              text = "Track: ${selectedTrack.name}",
              fontSize = 12.sp,
              color = DeepPlum.copy(alpha = 0.78f)
            )
          }
        }

        Spacer(Modifier.height(12.dp))

        RoyalGradientButton(
          onClick = onPlay,
          isPrimary = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("play_race_button"),
          contentPadding = PaddingValues(vertical = 14.dp)
        ) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
          Spacer(Modifier.width(6.dp))
          Text("GALLOP & RACE!", fontWeight = FontWeight.Black, fontSize = 17.sp)
        }

        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          RoyalGradientButton(
            onClick = { onNavigate(GameScreen.UNICORNS) },
            isPrimary = false,
            modifier = Modifier
              .weight(1f)
              .testTag("nav_unicorns_button")
          ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Unicorns", fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
          RoyalGradientButton(
            onClick = { onNavigate(GameScreen.RIDERS) },
            isPrimary = false,
            modifier = Modifier
              .weight(1f)
              .testTag("nav_riders_button")
          ) {
            Icon(Icons.Filled.Face, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Riders", fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
          RoyalGradientButton(
            onClick = { onNavigate(GameScreen.TRACKS) },
            isPrimary = false,
            modifier = Modifier
              .weight(1f)
              .testTag("nav_tracks_button")
          ) {
            Icon(Icons.Filled.Landscape, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Tracks", fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
        }

        Spacer(Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          RoyalGradientButton(
            onClick = { onNavigate(GameScreen.TOURNAMENT) },
            isPrimary = false,
            isGold = true,
            modifier = Modifier
              .weight(1f)
              .testTag("nav_tournament_button")
          ) {
            Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Tournament", fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
          RoyalGradientButton(
            onClick = { onNavigate(GameScreen.UPGRADES) },
            isPrimary = false,
            modifier = Modifier
              .weight(1f)
              .testTag("nav_upgrades_button")
          ) {
            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Upgrades", fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
          RoyalGradientButton(
            onClick = { onNavigate(GameScreen.SETTINGS) },
            isPrimary = false,
            modifier = Modifier
              .weight(1f)
              .testTag("nav_settings_button")
          ) {
            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Settings", fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
        }
      }
    }
  }
}

@Composable
fun UnicornSelectionScreen(
  uiState: GameUiState,
  onSelectOrUnlock: (String) -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val save = uiState.save

  Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
    RoyalCard(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(16.dp)) {
        SubScreenHeader("Royal Stables • Unicorns", onBack)
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 230.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize()
        ) {
          items(GameCatalog.unicorns, key = { it.id }) { u ->
            val unlocked = u.id in save.unlockedUnicorns
            val selected = save.selectedUnicorn == u.id
            val canTrophy = save.trophies >= u.requiredTrophies
            val canAfford = save.coins >= u.cost

            RoyalCard(highlighted = selected || u.winged) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Surface(
                    shape = CircleShape,
                    color = Color(u.maneColor),
                    border = BorderStroke(2.5.dp, GoldenLight),
                    modifier = Modifier.size(40.dp)
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = if (u.winged) Icons.Filled.AutoAwesome else Icons.Filled.DirectionsRun,
                        contentDescription = null,
                        tint = PearlWhite,
                        modifier = Modifier.size(20.dp)
                      )
                    }
                  }
                  Column {
                    Text(u.name, fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 15.sp)
                    Text(u.tier, fontWeight = FontWeight.Bold, color = DeepPlum.copy(alpha = 0.72f), fontSize = 12.sp)
                  }
                }
                Text(u.description, fontSize = 12.sp, color = DeepPlum.copy(alpha = 0.85f), lineHeight = 16.sp)
                Surface(shape = RoundedCornerShape(10.dp), color = SkyBlue.copy(alpha = 0.35f)) {
                  Text(
                    text = "Speed ${u.stats.maxSpeed.toInt()} • Stamina ${u.stats.stamina.toInt()} • Boost x${"%.2f".format(u.stats.boostPower)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPlum,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                  )
                }

                RoyalGradientButton(
                  onClick = { onSelectOrUnlock(u.id) },
                  enabled = selected || unlocked || (canTrophy && canAfford),
                  isPrimary = !unlocked && canTrophy && canAfford,
                  isGold = selected,
                  modifier = Modifier.fillMaxWidth().testTag("unicorn_btn_${u.id}")
                ) {
                  val label = when {
                    selected -> "Selected"
                    unlocked -> "Select Unicorn"
                    !canTrophy -> "Needs ${u.requiredTrophies} Trophies"
                    else -> "Unlock ${u.cost} Coins"
                  }
                  Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun RiderSelectionScreen(
  uiState: GameUiState,
  onSelectOrUnlock: (String) -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val save = uiState.save

  Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
    RoyalCard(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(16.dp)) {
        SubScreenHeader("Princess Riders", onBack)
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 230.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize()
        ) {
          items(GameCatalog.riders, key = { it.id }) { r ->
            val unlocked = r.id in save.unlockedRiders
            val selected = save.selectedRider == r.id
            val canAfford = save.coins >= r.cost

            RoyalCard(highlighted = selected) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Surface(
                    shape = CircleShape,
                    color = Color(r.dressColor),
                    border = BorderStroke(2.5.dp, GoldenLight),
                    modifier = Modifier.size(40.dp)
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(Icons.Filled.Face, contentDescription = null, tint = PearlWhite, modifier = Modifier.size(20.dp))
                    }
                  }
                  Column {
                    Text(r.name, fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 15.sp)
                    Text(r.title, fontWeight = FontWeight.Bold, color = DeepPlum.copy(alpha = 0.72f), fontSize = 12.sp)
                  }
                }
                Text(r.description, fontSize = 12.sp, color = DeepPlum.copy(alpha = 0.85f), lineHeight = 16.sp)
                Surface(shape = RoundedCornerShape(10.dp), color = SkyBlue.copy(alpha = 0.35f)) {
                  Text(
                    text = "Perk: ${r.perkLabel}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPlum,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                  )
                }

                RoyalGradientButton(
                  onClick = { onSelectOrUnlock(r.id) },
                  enabled = selected || unlocked || canAfford,
                  isPrimary = !unlocked && canAfford,
                  isGold = selected,
                  modifier = Modifier.fillMaxWidth().testTag("rider_btn_${r.id}")
                ) {
                  val label = when {
                    selected -> "Selected"
                    unlocked -> "Choose Rider"
                    else -> "Unlock ${r.cost} Coins"
                  }
                  Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun TrackSelectionScreen(
  uiState: GameUiState,
  onSelectOrUnlock: (String, Boolean) -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val save = uiState.save

  Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
    RoyalCard(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(16.dp)) {
        SubScreenHeader("Magical Racing Realms", onBack)
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 240.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize()
        ) {
          items(GameCatalog.tracks, key = { it.id }) { t ->
            val unlocked = t.id in save.unlockedTracks
            val selected = save.selectedTrack == t.id
            val best = save.bestTimes[t.id]
            val canTrophy = save.trophies >= t.requiredTrophies
            val canAfford = save.coins >= t.cost

            RoyalCard(highlighted = selected) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t.name, fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 16.sp)
                Text("${t.difficulty} • 1st Prize: ${t.rewardCoins.first()} Coins", fontWeight = FontWeight.Bold, color = DeepPlum.copy(alpha = 0.72f), fontSize = 12.sp)
                Text(t.description, fontSize = 12.sp, color = DeepPlum.copy(alpha = 0.85f), lineHeight = 16.sp)
                Surface(shape = RoundedCornerShape(10.dp), color = SkyBlue.copy(alpha = 0.35f)) {
                  Text(
                    text = best?.let { rec -> "Best Time: ${formatRaceTime(rec)}" } ?: "No race record yet",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPlum,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                  )
                }

                RoyalGradientButton(
                  onClick = { onSelectOrUnlock(t.id, unlocked) },
                  enabled = unlocked || (canTrophy && canAfford),
                  isPrimary = !unlocked && canTrophy && canAfford,
                  isGold = selected,
                  modifier = Modifier.fillMaxWidth().testTag("track_btn_${t.id}")
                ) {
                  val label = when {
                    selected -> "Selected — Race Now!"
                    unlocked -> "Select & Race"
                    !canTrophy -> "Needs ${t.requiredTrophies} Trophies"
                    else -> "Unlock ${t.cost} Coins"
                  }
                  Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun UpgradesScreen(
  uiState: GameUiState,
  onUpgrade: (String) -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val save = uiState.save

  Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
    RoyalCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(16.dp)) {
        SubScreenHeader("Unicorn Training & Upgrades", onBack)
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 250.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize()
        ) {
          items(GameCatalog.upgrades, key = { it.key }) { upg ->
            val lvl = save.upgradeLevel(upg.key)
            val isMax = lvl >= upg.maxLevel
            val cost = upg.baseCost + (lvl - 1) * upg.stepCost
            val canAfford = save.coins >= cost

            RoyalCard {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${upg.name} (Lv $lvl/${upg.maxLevel})", fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 15.sp)
                Text(upg.description, fontSize = 12.sp, color = DeepPlum.copy(alpha = 0.85f))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                  repeat(upg.maxLevel) { idx ->
                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (idx < lvl) GoldenLight else RoyalPurple.copy(alpha = 0.18f))
                    )
                  }
                }
                RoyalGradientButton(
                  onClick = { onUpgrade(upg.key) },
                  enabled = !isMax && canAfford,
                  isPrimary = !isMax && canAfford,
                  isGold = isMax,
                  modifier = Modifier.fillMaxWidth().testTag("upgrade_btn_${upg.key}")
                ) {
                  Text(if (isMax) "Max Level" else "Upgrade ($cost Coins)", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun TournamentScreen(
  uiState: GameUiState,
  onStartTournament: (TournamentDef) -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val save = uiState.save

  Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
    RoyalCard(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(16.dp)) {
        SubScreenHeader("Royal Tournaments", onBack)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
          items(GameCatalog.tournaments, key = { it.id }) { cup ->
            val unlocked = save.trophies >= cup.requiredTrophies
            val wonBefore = cup.id in save.completedTournaments
            val roundNames = cup.rounds.joinToString(" -> ") { GameCatalog.trackById(it).name }

            RoyalCard(highlighted = wonBefore) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(cup.name, fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 16.sp)
                Text(
                  text = if (wonBefore) "Crown Won" else "Requires ${cup.requiredTrophies} Trophies",
                  fontWeight = FontWeight.Bold,
                  color = DeepPlum.copy(alpha = 0.72f),
                  fontSize = 12.sp
                )
                Text(cup.description, fontSize = 12.sp, color = DeepPlum.copy(alpha = 0.85f))
                Surface(shape = RoundedCornerShape(10.dp), color = SkyBlue.copy(alpha = 0.35f)) {
                  Text(
                    text = "Stages: $roundNames\nCup Bonus: +${cup.bonusCoins} Coins & +${cup.bonusTrophies} Trophies",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPlum,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                  )
                }

                RoyalGradientButton(
                  onClick = { onStartTournament(cup) },
                  enabled = unlocked,
                  isPrimary = unlocked,
                  modifier = Modifier.fillMaxWidth().testTag("tournament_btn_${cup.id}")
                ) {
                  val label = when {
                    !unlocked -> "Locked (${cup.requiredTrophies} Trophies Needed)"
                    wonBefore -> "Replay Cup"
                    else -> "Enter Tournament"
                  }
                  Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun SettingsScreen(
  uiState: GameUiState,
  onUpdateSettings: (Boolean?, Boolean?, Boolean?, GraphicsQuality?) -> Unit,
  onResetProgress: () -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val s = uiState.save
  var showConfirm by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
    RoyalCard(modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SubScreenHeader("Royal Settings", onBack)

        SettingSwitchRow("Magical Music", s.musicEnabled) { onUpdateSettings(it, null, null, null) }
        SettingSwitchRow("Sound Effects", s.sfxEnabled) { onUpdateSettings(null, it, null, null) }
        SettingSwitchRow("Dynamic Camera Shake", s.cameraShakeEnabled) { onUpdateSettings(null, null, it, null) }

        RoyalCard {
          Column(modifier = Modifier.padding(12.dp)) {
            Text("Graphics Quality", fontWeight = FontWeight.Bold, color = DeepPlum, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
              GraphicsQuality.entries.forEach { q ->
                val active = s.graphicsQuality == q
                RoyalGradientButton(
                  onClick = { onUpdateSettings(null, null, null, q) },
                  isPrimary = active,
                  modifier = Modifier.weight(1f),
                  contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                ) {
                  Text(q.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
              }
            }
          }
        }

        RoyalGradientButton(
          onClick = { showConfirm = true },
          isPrimary = false,
          isDanger = true,
          modifier = Modifier.fillMaxWidth().testTag("reset_progress_button")
        ) {
          Text("Reset Progress", fontWeight = FontWeight.ExtraBold)
        }
      }
    }
  }

  if (showConfirm) {
    AlertDialog(
      onDismissRequest = { showConfirm = false },
      title = { Text("Reset Progress?") },
      text = { Text("This clears all coins, trophies, unlocked unicorns, riders, and upgrades.") },
      confirmButton = {
        TextButton(onClick = {
          showConfirm = false
          onResetProgress()
        }) { Text("Reset") }
      },
      dismissButton = {
        TextButton(onClick = { showConfirm = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  RoyalCard {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(label, fontWeight = FontWeight.Bold, color = DeepPlum, fontSize = 14.sp)
      Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(checkedThumbColor = PearlWhite, checkedTrackColor = RoyalPurple)
      )
    }
  }
}
