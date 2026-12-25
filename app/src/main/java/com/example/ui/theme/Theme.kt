package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme =
  darkColorScheme(
    primary = Color(0xFF4D94FF),
    onPrimary = Color(0xFF081220),
    primaryContainer = ColdBlueSoftDark,
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = WarmVermilion,
    onSecondary = Color.White,
    secondaryContainer = WarmVermilionSoftDark,
    onSecondaryContainer = Color(0xFFFFDBD2),
    tertiary = BreezeTeal,
    background = CarbonBg,
    onBackground = CarbonInk,
    surface = CarbonCard,
    onSurface = CarbonInk,
    surfaceVariant = CarbonSubtle,
    onSurfaceVariant = CarbonMutedInk,
    outline = CarbonOutline,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = ColdBlue,
    onPrimary = Color.White,
    primaryContainer = ColdBlueSoftLight,
    onPrimaryContainer = Color(0xFF002B6B),
    secondary = WarmVermilion,
    onSecondary = Color.White,
    secondaryContainer = WarmVermilionSoftLight,
    onSecondaryContainer = Color(0xFF5E1608),
    tertiary = BreezeTeal,
    background = EditorialPaper,
    onBackground = EditorialInk,
    surface = EditorialCard,
    onSurface = EditorialInk,
    surfaceVariant = EditorialSubtle,
    onSurfaceVariant = EditorialMutedInk,
    outline = EditorialOutline,
  )

val AppShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun WenchaWeatherTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
