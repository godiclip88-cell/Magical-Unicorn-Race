package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.GoldenLight
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.PrincessPink
import com.example.ui.theme.RoyalPurple

@Composable
fun RoyalCard(
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
  content: @Composable () -> Unit
) {
  val bg = Brush.linearGradient(
    colors = if (highlighted) {
      listOf(PearlWhite.copy(alpha = 0.96f), PrincessPink.copy(alpha = 0.42f))
    } else {
      listOf(PearlWhite.copy(alpha = 0.94f), RoyalPurple.copy(alpha = 0.16f))
    }
  )
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(24.dp),
    border = BorderStroke(if (highlighted) 3.dp else 2.dp, GoldenLight),
    shadowElevation = 10.dp,
    color = Color.Transparent
  ) {
    Box(modifier = Modifier.background(bg)) {
      content()
    }
  }
}

@Composable
fun RoyalGradientButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  isPrimary: Boolean = true,
  isGold: Boolean = false,
  isDanger: Boolean = false,
  contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
  content: @Composable RowScope.() -> Unit
) {
  val gradient = when {
    !enabled -> Brush.horizontalGradient(listOf(Color.LightGray.copy(alpha = 0.7f), Color.Gray.copy(alpha = 0.6f)))
    isDanger -> Brush.horizontalGradient(listOf(PrincessPink, DeepPlum))
    isGold -> Brush.horizontalGradient(listOf(PearlWhite, GoldenLight))
    isPrimary -> Brush.horizontalGradient(listOf(PrincessPink, RoyalPurple))
    else -> Brush.horizontalGradient(listOf(PearlWhite, PrincessPink.copy(alpha = 0.55f)))
  }
  val textColor = when {
    !enabled -> Color.DarkGray
    isPrimary || isDanger -> PearlWhite
    else -> DeepPlum
  }
  Button(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.heightIn(min = 48.dp),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(2.dp, GoldenLight),
    colors = ButtonDefaults.buttonColors(
      containerColor = Color.Transparent,
      disabledContainerColor = Color.Transparent,
      contentColor = textColor,
      disabledContentColor = Color.DarkGray
    ),
    contentPadding = PaddingValues(0.dp)
  ) {
    Row(
      modifier = Modifier
        .background(gradient, RoundedCornerShape(16.dp))
        .padding(contentPadding)
        .fillMaxWidth(),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      content = content
    )
  }
}

@Composable
fun CurrencyTopBar(
  coins: Int,
  trophies: Int,
  isMuted: Boolean,
  onToggleMute: () -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = PearlWhite.copy(alpha = 0.92f),
      border = BorderStroke(2.dp, GoldenLight),
      shadowElevation = 6.dp
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.Filled.Star, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          text = "Unicorn Royal",
          color = RoyalPurple,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 14.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      StatPill(
        icon = { Icon(Icons.Filled.MonetizationOn, contentDescription = "Coins", tint = GoldenLight, modifier = Modifier.size(18.dp)) },
        value = coins.toString(),
        testTag = "top_coins_badge"
      )
      StatPill(
        icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = "Trophies", tint = RoyalPurple, modifier = Modifier.size(18.dp)) },
        value = trophies.toString(),
        testTag = "top_trophies_badge"
      )
      Surface(
        shape = CircleShape,
        color = PearlWhite.copy(alpha = 0.94f),
        border = BorderStroke(2.dp, GoldenLight),
        shadowElevation = 6.dp
      ) {
        IconButton(
          onClick = onToggleMute,
          modifier = Modifier
            .size(48.dp)
            .testTag("quick_mute_button")
        ) {
          Icon(
            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = "Toggle Sound",
            tint = DeepPlum
          )
        }
      }
    }
  }
}

@Composable
fun StatPill(
  icon: @Composable () -> Unit,
  value: String,
  testTag: String
) {
  Surface(
    modifier = Modifier.testTag(testTag),
    shape = RoundedCornerShape(999.dp),
    color = PearlWhite.copy(alpha = 0.94f),
    border = BorderStroke(2.dp, GoldenLight),
    shadowElevation = 6.dp
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      icon()
      Spacer(Modifier.width(5.dp))
      Text(text = value, fontWeight = FontWeight.ExtraBold, color = DeepPlum, fontSize = 14.sp)
    }
  }
}

@Composable
fun SubScreenHeader(
  title: String,
  onBack: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(bottom = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = PearlWhite,
      border = BorderStroke(2.dp, GoldenLight),
      modifier = Modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onBack)
        .testTag("back_button")
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepPlum, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(4.dp))
        Text("Back", fontWeight = FontWeight.Bold, color = DeepPlum, fontSize = 14.sp)
      }
    }

    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.ExtraBold,
      color = RoyalPurple,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    Spacer(Modifier.width(64.dp))
  }
}

fun formatRaceTime(sec: Float): String {
  val m = (sec / 60f).toInt()
  val s = (sec % 60f).toInt()
  val tenths = ((sec * 10f) % 10f).toInt()
  return "%02d:%02d.%d".format(m, s, tenths)
}
