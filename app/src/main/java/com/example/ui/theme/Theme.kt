package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme =
  darkColorScheme(
    primary = PrincessPink,
    secondary = RoyalPurple,
    tertiary = GoldenLight,
    background = PrincessPink,
    surface = DeepPlum,
    onPrimary = DeepPlum,
    onBackground = PearlWhite
  )

private val LightColorScheme =
  lightColorScheme(
    primary = PrincessPink,
    secondary = RoyalPurple,
    tertiary = GoldenLight,
    background = PrincessPink,
    surface = PearlWhite,
    onPrimary = DeepPlum,
    onBackground = DeepPlum
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
