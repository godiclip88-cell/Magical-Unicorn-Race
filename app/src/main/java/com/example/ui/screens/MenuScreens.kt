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
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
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
import com.example.game.economy.UpgradeEconomy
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
      Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = CircleShape, border = BorderStroke(4.dp, GoldenLight), modifier = Modifier.size(124.dp)) {
          Image(
            painter = painterResource(R.drawable.hero_unicorn_1),
            contentDescription = "Unicorn Royal Racing Crest",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
        }
        Spacer(Modifier.height(14.dp))
        Text("Unicorn Royal Racing", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = RoyalPurple, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text("Loading v2.0 realms, PBR lighting & 10 grand tracks...", style = MaterialTheme.typography.bodyMedium, color = DeepPlum.copy(alpha = 0.8f), textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(999.dp)),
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
  onNavigate: (GameScreen) -> Unit,
  onClaimDailyReward: () -> Unit = {}
) {
  val selectedUnicorn = GameCatalog.unicornById(uiState.save.selectedUnicorn)
  val selectedRider = GameCatalog.riderById(uiState.save.selectedRider)
  val selectedTrack = GameCatalog.trackById(uiState.save.selectedTrack)

  Box(
    modifier = Modifier.fillMaxSize().padding(12.dp),
    contentAlignment = Alignment.BottomCenter
  ) {
    RoyalCard(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Surface(shape = RoundedCornerShape(18.dp), border = BorderStroke(3.dp, GoldenLight), modifier = Modifier.size(66.dp)) {
            Image(
              painter = painterResource(R.drawable.hero_unicorn_2),
              contentDescription = "Princess Rider and Winged Unicorn",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize()
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Surface(shape = RoundedCornerShape(999.dp), color = GoldenLight.copy(alpha = 0.45f), border = BorderStroke(1.dp, GoldenLight)) {
              Text(
                text = "Royal Edition v2.0 • 10 Tracks",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPlum,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
              )
            }
            Text("Unicorn Royal Racing", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = RoyalPurple)
            Text(
              text = "${selectedUnicorn.name} (Lv ${uiState.save.unicornLevel(selectedUnicorn.id)}) • ${uiState.save.riderCustom.customName.ifBlank { selectedRider.name }}",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = DeepPlum
            )
            Text("Track: ${selectedTrack.name} (${selectedTrack.length.toInt()}m)", fontSize = 11.sp, color = DeepPlum.copy(alpha = 0.78f))
          }
        }

        // Primary CTA Row: Quick Race + Royal Elimination Championship
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          RoyalGradientButton(
            onClick = onPlay,
            isPrimary = true,
            modifier = Modifier.weight(1.25f).testTag("play_race_button"),
            contentPadding = PaddingValues(vertical = 12.dp)
          ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(4.dp))
            Text("RACE NOW", fontWeight = FontWeight.Black, fontSize = 14.sp)
          }
          val royalStatus = com.example.game.engine.ChampionshipProgression.evaluateTierStatus(
            com.example.game.engine.ChampionshipProgression.royalTier,
            uiState.save
          )
          val playerLvl = uiState.save.playerLevel()
          RoyalGradientButton(
            onClick = { onNavigate(GameScreen.ELIMINATION_SETUP) },
            isPrimary = false,
            isGold = true,
            modifier = Modifier.weight(1.1f).testTag("nav_elimination_button"),
            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp)
          ) {
            Icon(Icons.Filled.MilitaryTech, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Championships", fontWeight = FontWeight.Black, fontSize = 12.sp, maxLines = 1)
              Text(
                text = if (royalStatus.isUnlocked) "Royal Open • Lv $playerLvl" else "Royal Lv ${royalStatus.tier.minPlayerLevel} • You Lv $playerLvl",
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1
              )
            }
          }
        }

        // Row 2: Stable, Riders, Character Studio
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          MenuMiniBtn("Unicorns", Icons.Filled.AutoAwesome, "nav_unicorns_button", Modifier.weight(1f)) { onNavigate(GameScreen.UNICORNS) }
          MenuMiniBtn("Riders", Icons.Filled.Face, "nav_riders_button", Modifier.weight(1f)) { onNavigate(GameScreen.RIDERS) }
          MenuMiniBtn("Studio", Icons.Filled.Brush, "nav_studio_button", Modifier.weight(1f)) { onNavigate(GameScreen.CHARACTER_STUDIO) }
        }

        // Row 3: Tracks, Upgrades, Tournament
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          MenuMiniBtn("10 Tracks", Icons.Filled.Landscape, "nav_tracks_button", Modifier.weight(1f)) { onNavigate(GameScreen.TRACKS) }
          MenuMiniBtn("Upgrades", Icons.Filled.Bolt, "nav_upgrades_button", Modifier.weight(1f)) { onNavigate(GameScreen.UPGRADES) }
          MenuMiniBtn("Cups", Icons.Filled.EmojiEvents, "nav_tournament_button", Modifier.weight(1f)) { onNavigate(GameScreen.TOURNAMENT) }
        }

        // Row 4: Trophy Room, Profile, Settings
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          MenuMiniBtn("Trophies", Icons.Filled.WorkspacePremium, "nav_trophy_room_button", Modifier.weight(1f)) { onNavigate(GameScreen.TROPHY_ROOM) }
          MenuMiniBtn("Profile", Icons.Filled.Person, "nav_profile_button", Modifier.weight(1f)) { onNavigate(GameScreen.PLAYER_PROFILE) }
          MenuMiniBtn("Settings", Icons.Filled.Settings, "nav_settings_button", Modifier.weight(1f)) { onNavigate(GameScreen.SETTINGS) }
        }

        // Compact Daily Reward status / claim action
        val daily = uiState.dailyRewardStatus
        if (daily != null) {
          val trophyTxt = if (daily.nextReward.trophies > 0) " +${daily.nextReward.trophies}T" else ""
          val dailyLabel = if (daily.canClaim) {
            "Daily Day ${daily.nextDayNumber}: Claim +${daily.nextReward.coins}c +${daily.nextReward.xp} XP$trophyTxt"
          } else {
            "Daily Claimed • Streak ${daily.currentStreak}/7"
          }
          RoyalGradientButton(
            onClick = onClaimDailyReward,
            enabled = daily.canClaim,
            isPrimary = false,
            isGold = daily.canClaim,
            modifier = Modifier.fillMaxWidth().testTag("daily_reward_button"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
          ) {
            Text(dailyLabel, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, maxLines = 1)
          }
        }

        if (uiState.recentRewardNote.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = SkyBlue.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = uiState.recentRewardNote,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = DeepPlum,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MenuMiniBtn(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  testTag: String,
  modifier: Modifier,
  onClick: () -> Unit
) {
  RoyalGradientButton(
    onClick = onClick,
    isPrimary = false,
    modifier = modifier.testTag(testTag),
    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp)
  ) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
    Spacer(Modifier.width(4.dp))
    Text(label, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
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
        SubScreenHeader("Unicorn Stable", onBack)
        val selUni = GameCatalog.unicornById(save.selectedUnicorn)
        val selUniXp = save.unicornXp[save.selectedUnicorn] ?: 0
        Text(
          text = "Unlocked: ${save.unlockedUnicorns.size}/${GameCatalog.unicorns.size} • ${selUni.name}: Lv ${save.unicornLevel(selUni.id)} ($selUniXp XP) • Player Lv ${save.playerLevel()}",
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = DeepPlum.copy(alpha = 0.85f),
          modifier = Modifier.padding(bottom = 8.dp)
        )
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
            val lvl = save.unicornLevel(u.id)
            val xp = (save.unicornXp[u.id] ?: 0) % 120

            RoyalCard(highlighted = selected || u.winged) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Surface(shape = CircleShape, color = Color(u.maneColor), border = BorderStroke(2.5.dp, GoldenLight), modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(if (u.winged) Icons.Filled.AutoAwesome else Icons.Filled.DirectionsRun, contentDescription = null, tint = PearlWhite, modifier = Modifier.size(20.dp))
                    }
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(u.name, fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 15.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                      Surface(shape = RoundedCornerShape(6.dp), color = Color(u.rarity.badgeColorHex)) {
                        Text(u.rarity.label, fontSize = 9.sp, fontWeight = FontWeight.Black, color = PearlWhite, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                      }
                      Text("Lv $lvl/30", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepPlum)
                    }
                  }
                }
                LinearProgressIndicator(
                  progress = { xp / 120f },
                  modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                  color = RoyalPurple,
                  trackColor = GoldenLight.copy(alpha = 0.3f)
                )
                Text(u.description, fontSize = 11.sp, color = DeepPlum.copy(alpha = 0.85f), lineHeight = 15.sp)
                Surface(shape = RoundedCornerShape(10.dp), color = SkyBlue.copy(alpha = 0.35f)) {
                  Text(
                    text = "Spd ${u.stats.maxSpeed.toInt()} • Stm ${u.stats.stamina.toInt()} • Agi ${"%.2f".format(u.stats.agility)} • Bst x${"%.2f".format(u.stats.boostPower)}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPlum,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
                  Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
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
                  Surface(shape = CircleShape, color = Color(r.dressColor), border = BorderStroke(2.5.dp, GoldenLight), modifier = Modifier.size(40.dp)) {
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
                  Text("Perk: ${r.perkLabel}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepPlum, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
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
        SubScreenHeader("10 Magical Racing Tracks (3x)", onBack)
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
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                  Text("${t.number}. ${t.name}", fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 15.sp, modifier = Modifier.weight(1f))
                  Surface(shape = RoundedCornerShape(6.dp), color = Color(t.accentColor)) {
                    Text("${t.length.toInt()}m", fontSize = 10.sp, fontWeight = FontWeight.Black, color = PearlWhite, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                  }
                }
                Text("${t.difficulty} • 1st Prize: ${t.rewardCoins.first()} Coins", fontWeight = FontWeight.Bold, color = DeepPlum.copy(alpha = 0.72f), fontSize = 11.sp)
                Text(t.description, fontSize = 11.sp, color = DeepPlum.copy(alpha = 0.85f), lineHeight = 15.sp)
                Surface(shape = RoundedCornerShape(10.dp), color = SkyBlue.copy(alpha = 0.35f)) {
                  Text(
                    text = best?.let { rec -> "Best Time: ${formatRaceTime(rec)}" } ?: "No record yet • 3 Checkpoints",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPlum,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
                  Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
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
    RoyalCard(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(16.dp)) {
        SubScreenHeader("Unicorn Upgrade Center (Lv 1-30)", onBack)
        Text(
          text = "Avg Power Level: ${save.averageUpgradeLevel()}/30 • ${GameCatalog.skillUnlockForLevel(save.averageUpgradeLevel())}",
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = DeepPlum,
          modifier = Modifier.padding(bottom = 8.dp)
        )
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 250.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize()
        ) {
          items(GameCatalog.upgrades, key = { it.key }) { upg ->
            val lvl = save.upgradeLevel(upg.key)
            val isMax = lvl >= upg.maxLevel
            val cost = UpgradeEconomy.costForNextLevel(upg, lvl)
            val canAfford = save.coins >= cost
            val nextBonusPct = UpgradeEconomy.effectLabelForKey(upg.key)

            RoyalCard(highlighted = lvl >= 10) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                  Text(upg.name, fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 15.sp)
                  Text("Lv $lvl/${upg.maxLevel}", fontWeight = FontWeight.Black, color = DeepPlum, fontSize = 13.sp)
                }
                Text(upg.description, fontSize = 11.sp, color = DeepPlum.copy(alpha = 0.85f))
                LinearProgressIndicator(
                  progress = { lvl.toFloat() / upg.maxLevel },
                  modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(999.dp)),
                  color = GoldenLight,
                  trackColor = RoyalPurple.copy(alpha = 0.2f)
                )
                Text(
                  text = if (isMax) "Attribute Mastered!" else "Preview Lv ${lvl + 1}: $nextBonusPct boost",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = RoyalPurple
                )
                RoyalGradientButton(
                  onClick = { onUpgrade(upg.key) },
                  enabled = !isMax && canAfford,
                  isPrimary = !isMax && canAfford,
                  isGold = isMax,
                  modifier = Modifier.fillMaxWidth().testTag("upgrade_btn_${upg.key}")
                ) {
                  Text(if (isMax) "MAX LEVEL" else "Upgrade ($cost Coins)", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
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
                Text(if (wonBefore) "Crown Won" else "Requires ${cup.requiredTrophies} Trophies", fontWeight = FontWeight.Bold, color = DeepPlum.copy(alpha = 0.72f), fontSize = 12.sp)
                Text(cup.description, fontSize = 12.sp, color = DeepPlum.copy(alpha = 0.85f))
                Surface(shape = RoundedCornerShape(10.dp), color = SkyBlue.copy(alpha = 0.35f)) {
                  Text(
                    text = "Stages: $roundNames\nCup Bonus (Top-2 avg): +${cup.bonusCoins} Coins & +${cup.bonusTrophies} Trophies\nStage rewards include difficulty & level bonuses",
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
    RoyalCard(modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SubScreenHeader("Royal Settings", onBack)
        SettingSwitchRow("Magical Music", s.musicEnabled) { onUpdateSettings(it, null, null, null) }
        SettingSwitchRow("Sound Effects", s.sfxEnabled) { onUpdateSettings(null, it, null, null) }
        SettingSwitchRow("Dynamic Camera Shake", s.cameraShakeEnabled) { onUpdateSettings(null, null, it, null) }

        RoyalCard {
          Column(modifier = Modifier.padding(12.dp)) {
            Text("Graphics Quality (PBR / Post-FX / Props)", fontWeight = FontWeight.Bold, color = DeepPlum, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
              GraphicsQuality.entries.forEach { q ->
                val active = s.graphicsQuality == q
                RoyalGradientButton(
                  onClick = { onUpdateSettings(null, null, null, q) },
                  isPrimary = active,
                  modifier = Modifier.weight(1f).testTag("quality_btn_${q.name.lowercase()}"),
                  contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                ) { Text(q.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
              }
            }
          }
        }

        RoyalGradientButton(
          onClick = { showConfirm = true },
          isPrimary = false,
          isDanger = true,
          modifier = Modifier.fillMaxWidth().testTag("reset_progress_button")
        ) { Text("Reset Progress", fontWeight = FontWeight.ExtraBold) }
      }
    }
  }

  if (showConfirm) {
    AlertDialog(
      onDismissRequest = { showConfirm = false },
      title = { Text("Reset Progress?") },
      text = { Text("This clears all coins, trophies, medals, customizations, and upgrades.") },
      confirmButton = {
        TextButton(onClick = { showConfirm = false; onResetProgress() }) { Text("Reset") }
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
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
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
