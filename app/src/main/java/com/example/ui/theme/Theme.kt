package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = GlassPrimary,
    secondary = GlassOnPrimary,
    tertiary = AccentPink,
    background = GlassBg,
    surface = GlassSurface,
    onPrimary = GlassOnPrimary,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
  )

private val LightColorScheme =
  darkColorScheme( // Use the same custom theme even on light devices to maintain the requested Frosted Glass aesthetic!
    primary = GlassPrimary,
    secondary = GlassOnPrimary,
    tertiary = AccentPink,
    background = GlassBg,
    surface = GlassSurface,
    onPrimary = GlassOnPrimary,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // default to deep obsidian theme to match design
  dynamicColor: Boolean = false, // disable dynamic wallpaper color so our custom Frosted Glass styling stays preserved
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
