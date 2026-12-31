package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GameUiState
import com.example.game.economy.EconomyConfig
import com.example.game.model.GameCatalog
import com.example.game.model.HairStyle
import com.example.game.model.HornDesign
import com.example.game.model.OutfitStyle
import com.example.game.model.RiderCustomization
import com.example.game.model.TrailStyle
import com.example.game.model.UnicornCustomization
import com.example.game.model.WingStyle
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

private val STUDIO_COLORS = listOf(
  0xFFFFF8F2.toInt(), 0xFFF48FB1.toInt(), 0xFFF479B0.toInt(), 0xFF9570D9.toInt(),
  0xFF6EC6FF.toInt(), 0xFF7BE495.toInt(), 0xFFF6D47C.toInt(), 0xFFFFB347.toInt(),
  0xFF3B2316.toInt(), 0xFFE53935.toInt(), 0xFF1E88E5.toInt(), 0xFFD4B8FF.toInt()
)

private val SKIN_COLORS = listOf(
  0xFFFDE0C8.toInt(), 0xFFF4C7A5.toInt(), 0xFFE0A37E.toInt(),
  0xFFC2825A.toInt(), 0xFF8D5524.toInt(), 0xFF5D3A1A.toInt()
)

@Composable
fun CharacterStudioScreen(
  uiState: GameUiState,
  onUpdateRider: ((RiderCustomization) -> RiderCustomization) -> Unit,
  onUpdateUnicorn: ((UnicornCustomization) -> UnicornCustomization) -> Unit,
  onZoomChange: (Float) -> Unit,
  onToggleBeforeAfter: () -> Unit,
  onSave: () -> Unit,
  onRestoreDefaults: () -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Rider, 1 = Unicorn
  var savedBanner by remember { mutableStateOf(false) }

  val rDraft = uiState.draftRiderCustom
  val uDraft = uiState.draftUnicornCustom

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    // Minimal header so upper viewport stays open for 360° draggable 3D preview
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = PearlWhite.copy(alpha = 0.92f),
          border = BorderStroke(2.dp, GoldenLight),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onBack)
            .testTag("studio_back_button")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("Back", fontWeight = FontWeight.Bold, color = DeepPlum, fontSize = 13.sp)
          }
        }

        Surface(
          shape = RoundedCornerShape(999.dp),
          color = PearlWhite.copy(alpha = 0.88f),
          border = BorderStroke(1.5.dp, GoldenLight)
        ) {
          Text(
            text = if (uiState.studioShowBefore) "PREVIEW: ORIGINAL" else "Drag 3D Model to Rotate",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = RoyalPurple,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
          )
        }

        RoyalGradientButton(
          onClick = onToggleBeforeAfter,
          isPrimary = uiState.studioShowBefore,
          isGold = !uiState.studioShowBefore,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier
            .widthIn(min = 96.dp)
            .testTag("studio_compare_button")
        ) {
          Icon(Icons.Filled.Compare, contentDescription = "Compare Before and After", modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(if (uiState.studioShowBefore) "After" else "Before", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
      }
    }

    // Bottom Customization Sheet
    RoyalCard(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 318.dp)
        .widthIn(max = 640.dp)
        .align(Alignment.CenterHorizontally)
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        // Tabs + Zoom Slider
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          RoyalGradientButton(
            onClick = { selectedTab = 0 },
            isPrimary = selectedTab == 0,
            modifier = Modifier.weight(1f).testTag("studio_tab_rider"),
            contentPadding = PaddingValues(vertical = 8.dp)
          ) { Text("Rider Style", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) }

          RoyalGradientButton(
            onClick = { selectedTab = 1 },
            isPrimary = selectedTab == 1,
            modifier = Modifier.weight(1f).testTag("studio_tab_unicorn"),
            contentPadding = PaddingValues(vertical = 8.dp)
          ) { Text("Unicorn Style", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) }
        }

        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
          Text("Zoom", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepPlum)
          Slider(
            value = uiState.studioZoom,
            onValueChange = onZoomChange,
            valueRange = 0.72f..1.70f,
            colors = SliderDefaults.colors(thumbColor = RoyalPurple, activeTrackColor = PrincessPink),
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
          )
          Text("${(uiState.studioZoom * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RoyalPurple)
        }

        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (selectedTab == 0) {
            OutlinedTextField(
              value = rDraft.customName,
              onValueChange = { txt -> onUpdateRider { it.copy(customName = txt.take(22)) } },
              label = { Text("Rider Display Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("studio_name_input")
            )
            StudioChoiceRow("Hair Style", HairStyle.entries.map { it.label }, HairStyle.entries.indexOf(rDraft.hairStyle)) { idx ->
              onUpdateRider { it.copy(hairStyle = HairStyle.entries[idx]) }
            }
            StudioColorRow("Hair Color", rDraft.hairColor, STUDIO_COLORS) { c ->
              onUpdateRider { it.copy(hairColor = c) }
            }
            StudioColorRow("Skin Tone", rDraft.skinColor, SKIN_COLORS) { c ->
              onUpdateRider { it.copy(skinColor = c) }
            }
            StudioChoiceRow("Outfit", OutfitStyle.entries.map { it.label }, OutfitStyle.entries.indexOf(rDraft.outfitStyle)) { idx ->
              onUpdateRider { it.copy(outfitStyle = OutfitStyle.entries[idx]) }
            }
            StudioColorRow("Outfit Color", rDraft.dressColor, STUDIO_COLORS) { c ->
              onUpdateRider { it.copy(dressColor = c) }
            }
            StudioColorRow("Trim & Crown", rDraft.trimColor, STUDIO_COLORS) { c ->
              onUpdateRider { it.copy(trimColor = c) }
            }
            StudioChoiceRow("Royal Crown", listOf("Show Crown", "Hide Crown"), if (rDraft.showCrown) 0 else 1) { idx ->
              onUpdateRider { it.copy(showCrown = idx == 0) }
            }
          } else {
            StudioColorRow("Coat Color", uDraft.bodyColor, STUDIO_COLORS) { c ->
              onUpdateUnicorn { it.copy(bodyColor = c) }
            }
            StudioColorRow("Mane Color", uDraft.maneColor, STUDIO_COLORS) { c ->
              onUpdateUnicorn { it.copy(maneColor = c) }
            }
            StudioColorRow("Tail Color", uDraft.tailColor, STUDIO_COLORS) { c ->
              onUpdateUnicorn { it.copy(tailColor = c) }
            }
            StudioChoiceRow("Horn Design", HornDesign.entries.map { it.label }, HornDesign.entries.indexOf(uDraft.hornDesign)) { idx ->
              onUpdateUnicorn { it.copy(hornDesign = HornDesign.entries[idx]) }
            }
            StudioColorRow("Horn Color", uDraft.hornColor, STUDIO_COLORS) { c ->
              onUpdateUnicorn { it.copy(hornColor = c) }
            }
            StudioChoiceRow("Wing Style", WingStyle.entries.map { it.label }, WingStyle.entries.indexOf(uDraft.wingStyle)) { idx ->
              onUpdateUnicorn { it.copy(wingStyle = WingStyle.entries[idx]) }
            }
            StudioColorRow("Wing Color", uDraft.wingColor, STUDIO_COLORS) { c ->
              onUpdateUnicorn { it.copy(wingColor = c) }
            }
            StudioColorRow("Saddle Color", uDraft.saddleColor, STUDIO_COLORS) { c ->
              onUpdateUnicorn { it.copy(saddleColor = c) }
            }
            StudioChoiceRow("Breastplate Armor", listOf("Equipped", "Classic"), if (uDraft.hasArmor) 0 else 1) { idx ->
              onUpdateUnicorn { it.copy(hasArmor = idx == 0) }
            }
            StudioChoiceRow("Particle Trail", TrailStyle.entries.map { it.label }, TrailStyle.entries.indexOf(uDraft.trailStyle)) { idx ->
              onUpdateUnicorn { it.copy(trailStyle = TrailStyle.entries[idx]) }
            }
          }
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          RoyalGradientButton(
            onClick = {
              savedBanner = false
              onRestoreDefaults()
            },
            isPrimary = false,
            modifier = Modifier.weight(1f).testTag("studio_reset_button"),
            contentPadding = PaddingValues(vertical = 8.dp)
          ) {
            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Default", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
          RoyalGradientButton(
            onClick = {
              onSave()
              savedBanner = true
            },
            isPrimary = true,
            modifier = Modifier.weight(1.4f).testTag("studio_save_button"),
            contentPadding = PaddingValues(vertical = 8.dp)
          ) {
            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (savedBanner) "Saved!" else "Save Style", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
          }
        }
      }
    }
  }
}

@Composable
private fun StudioChoiceRow(
  label: String,
  options: List<String>,
  selectedIdx: Int,
  onSelect: (Int) -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(label, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = DeepPlum)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(options.indices.toList()) { idx ->
        val active = idx == selectedIdx
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (active) RoyalPurple else PearlWhite,
          border = BorderStroke(1.5.dp, GoldenLight),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSelect(idx) }
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
              text = options[idx],
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = if (active) PearlWhite else DeepPlum
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StudioColorRow(
  label: String,
  selectedColor: Int,
  palette: List<Int>,
  onPick: (Int) -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(label, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = DeepPlum)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(palette) { hex ->
        val active = hex == selectedColor
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable { onPick(hex) }
        ) {
          Box(
            modifier = Modifier
              .size(if (active) 36.dp else 30.dp)
              .clip(CircleShape)
              .background(Color(hex))
              .border(if (active) 3.dp else 1.5.dp, if (active) GoldenLight else DeepPlum.copy(alpha = 0.25f), CircleShape)
          )
        }
      }
    }
  }
}

@Composable
fun TrophyRoomScreen(
  uiState: GameUiState,
  onClaimAchievement: (String) -> Unit = {},
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val s = uiState.save

  Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
    RoyalCard(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(16.dp)) {
        SubScreenHeader("Royal Trophy Room", onBack)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
          item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              MedalBox("Gold Medals", s.goldMedals, Color(0xFFFFD54F), Modifier.weight(1f))
              MedalBox("Silver Medals", s.silverMedals, Color(0xFFCFD8DC), Modifier.weight(1f))
              MedalBox("Bronze Medals", s.bronzeMedals, Color(0xFFD7A98C), Modifier.weight(1f))
            }
          }
          item {
            RoyalCard {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldenLight, modifier = Modifier.size(28.dp))
                  Spacer(Modifier.width(8.dp))
                  Column {
                    Text("Championships Won: ${s.championshipWins}", fontWeight = FontWeight.Black, color = RoyalPurple, fontSize = 15.sp)
                    Text("Tournament Cups: ${s.completedTournaments.size}/${GameCatalog.tournaments.size} • Total Trophies: ${s.trophies}", fontSize = 12.sp, color = DeepPlum.copy(alpha = 0.8f))
                  }
                }
              }
            }
          }
          item {
            Text("Royal Achievements (${s.achievements.size}/${GameCatalog.achievements.size})", fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 14.sp)
          }
          items(GameCatalog.achievements, key = { it.id }) { ach ->
            val unlocked = ach.id in s.achievements
            val claimed = ach.id in s.claimedAchievementRewardIds
            val rewardDef = EconomyConfig.achievementRewards[ach.id]
            val rewardLabel = if (rewardDef != null) {
              val tPart = if (rewardDef.trophies > 0) " +${rewardDef.trophies}T" else ""
              "+${rewardDef.coins}c$tPart"
            } else ""
            RoyalCard(highlighted = unlocked) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(
                  imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                  contentDescription = if (unlocked) "Unlocked" else "Locked",
                  tint = if (unlocked) RoyalPurple else DeepPlum.copy(alpha = 0.4f),
                  modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(ach.title, fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 14.sp)
                  Text(ach.description, fontSize = 12.sp, color = DeepPlum.copy(alpha = 0.8f))
                  if (rewardLabel.isNotBlank()) {
                    Text("Reward: $rewardLabel", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = RoyalPurple.copy(alpha = 0.85f))
                  }
                }
                when {
                  unlocked && !claimed && rewardDef != null -> {
                    RoyalGradientButton(
                      onClick = { onClaimAchievement(ach.id) },
                      isPrimary = true,
                      isGold = true,
                      modifier = Modifier.testTag("claim_ach_${ach.id}"),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                      Text("Claim", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                  }
                  claimed -> {
                    Surface(shape = RoundedCornerShape(8.dp), color = GoldenLight.copy(alpha = 0.55f)) {
                      Text("Claimed", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DeepPlum, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                  }
                  else -> {
                    Surface(shape = RoundedCornerShape(8.dp), color = if (unlocked) GoldenLight.copy(alpha = 0.5f) else SkyBlue.copy(alpha = 0.25f)) {
                      Text(ach.targetLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DeepPlum, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                  }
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
private fun MedalBox(label: String, count: Int, tint: Color, modifier: Modifier = Modifier) {
  RoyalCard(modifier = modifier) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Surface(shape = CircleShape, color = tint, border = BorderStroke(2.dp, PearlWhite), modifier = Modifier.size(34.dp)) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.Filled.Star, contentDescription = label, tint = DeepPlum, modifier = Modifier.size(20.dp))
        }
      }
      Spacer(Modifier.height(4.dp))
      Text(count.toString(), fontSize = 20.sp, fontWeight = FontWeight.Black, color = RoyalPurple)
      Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepPlum, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
fun PlayerProfileScreen(
  uiState: GameUiState,
  onSaveName: (String) -> Unit,
  onClaimMilestone: (Int) -> Unit = {},
  onClaimDailyReward: () -> Unit = {},
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val s = uiState.save
  var draftName by remember(s.riderCustom.customName) { mutableStateOf(s.riderCustom.customName) }
  val playerLevel = s.playerLevel()
  val xpProgress = s.levelXpProgress()

  Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
    RoyalCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(16.dp)) {
        SubScreenHeader("Royal Player Profile", onBack)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
          item {
            RoyalCard(highlighted = true) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Surface(shape = CircleShape, color = PrincessPink, border = BorderStroke(2.5.dp, GoldenLight), modifier = Modifier.size(52.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(Icons.Filled.Person, contentDescription = "Player Avatar", tint = PearlWhite, modifier = Modifier.size(28.dp))
                    }
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(s.riderCustom.customName.ifBlank { "Princess Rider" }, fontWeight = FontWeight.Black, fontSize = 18.sp, color = RoyalPurple)
                    Text("Royal Level $playerLevel • ${s.totalXp} Total XP", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DeepPlum)
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                      progress = { xpProgress },
                      modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                      color = RoyalPurple,
                      trackColor = GoldenLight.copy(alpha = 0.35f)
                    )
                  }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it.take(22) },
                    label = { Text("Update Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                  )
                  RoyalGradientButton(
                    onClick = { onSaveName(draftName) },
                    isPrimary = true,
                    modifier = Modifier.widthIn(min = 84.dp)
                  ) { Text("Save", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                }
              }
            }
          }
          item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              ProfileStatCard("Races", s.racesCompleted.toString(), Modifier.weight(1f))
              ProfileStatCard("Wins", s.racesWon.toString(), Modifier.weight(1f))
              ProfileStatCard("Champs", s.championshipWins.toString(), Modifier.weight(1f))
              ProfileStatCard("Avg Upg", "Lv ${s.averageUpgradeLevel()}", Modifier.weight(1f))
            }
          }
          item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              ProfileStatCard("Unicorns", "${s.unlockedUnicorns.size}/${GameCatalog.unicorns.size}", Modifier.weight(1f))
              ProfileStatCard("Riders", "${s.unlockedRiders.size}/${GameCatalog.riders.size}", Modifier.weight(1f))
              ProfileStatCard("Tracks", "${s.unlockedTracks.size}/${GameCatalog.tracks.size}", Modifier.weight(1f))
            }
          }
          val daily = uiState.dailyRewardStatus
          if (daily != null) {
            item {
              RoyalCard(highlighted = daily.canClaim) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Daily Login Reward", fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 13.sp)
                    val tPart = if (daily.nextReward.trophies > 0) " +${daily.nextReward.trophies}T" else ""
                    Text(
                      text = if (daily.canClaim) {
                        "Day ${daily.nextDayNumber}: +${daily.nextReward.coins}c +${daily.nextReward.xp} XP$tPart"
                      } else {
                        "Streak ${daily.currentStreak}/7 • ${daily.blockedReason ?: "Claimed today"}"
                      },
                      fontSize = 11.sp,
                      color = DeepPlum.copy(alpha = 0.85f)
                    )
                  }
                  RoyalGradientButton(
                    onClick = onClaimDailyReward,
                    enabled = daily.canClaim,
                    isPrimary = daily.canClaim,
                    isGold = daily.canClaim,
                    modifier = Modifier.testTag("profile_daily_claim_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                  ) {
                    Text(if (daily.canClaim) "Claim" else "Done", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                  }
                }
              }
            }
          }
          item {
            Text("Player Level Milestones", fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 14.sp)
          }
          items(EconomyConfig.levelMilestones, key = { it.level }) { m ->
            val reached = playerLevel >= m.level
            val claimed = m.level in s.claimedLevelMilestones
            val tPart = if (m.trophies > 0) " +${m.trophies}T" else ""
            RoyalCard(highlighted = reached && !claimed) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Lv ${m.level}: ${m.title}", fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 13.sp)
                  Text("Reward: +${m.coins}c$tPart", fontSize = 11.sp, color = DeepPlum.copy(alpha = 0.82f))
                }
                when {
                  claimed -> {
                    Surface(shape = RoundedCornerShape(8.dp), color = GoldenLight.copy(alpha = 0.55f)) {
                      Text("Claimed", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DeepPlum, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                  }
                  reached -> {
                    RoyalGradientButton(
                      onClick = { onClaimMilestone(m.level) },
                      isPrimary = true,
                      isGold = true,
                      modifier = Modifier.testTag("claim_milestone_${m.level}"),
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                      Text("Claim", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                  }
                  else -> {
                    Surface(shape = RoundedCornerShape(8.dp), color = SkyBlue.copy(alpha = 0.3f)) {
                      Text("Lv ${m.level}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DeepPlum, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                  }
                }
              }
            }
          }
          item {
            Text("Personal Best Records", fontWeight = FontWeight.ExtraBold, color = RoyalPurple, fontSize = 14.sp)
          }
          items(GameCatalog.tracks, key = { it.id }) { t ->
            val best = s.bestTimes[t.id]
            RoyalCard {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GoldenLight, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("${t.number}. ${t.name}", fontWeight = FontWeight.Bold, color = DeepPlum, fontSize = 13.sp)
                }
                Text(
                  text = best?.let { formatRaceTime(it) } ?: "--:--.-",
                  fontWeight = FontWeight.Black,
                  color = RoyalPurple,
                  fontSize = 13.sp
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ProfileStatCard(label: String, value: String, modifier: Modifier = Modifier) {
  RoyalCard(modifier = modifier) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(value, fontSize = 15.sp, fontWeight = FontWeight.Black, color = RoyalPurple)
      Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DeepPlum.copy(alpha = 0.78f))
    }
  }
}
