package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CandyLightColorScheme = lightColorScheme(
    primary = CandyPinkPrimary,
    onPrimary = Color.White,
    primaryContainer = CandyPinkLightContainer,
    onPrimaryContainer = CandyTextDark,
    secondary = CandyPlum,
    onSecondary = Color.White,
    secondaryContainer = CandyCreamWarm,
    onSecondaryContainer = CandyTextDark,
    tertiary = CandyGold,
    onTertiary = CandyTextDark,
    background = CandyCream,
    onBackground = CandyTextDark,
    surface = CandyCream,
    onSurface = CandyTextDark,
    surfaceVariant = CandyCreamWarm,
    onSurfaceVariant = CandyTextMuted,
    outline = CandyPinkBright
)

val CandyShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun FluffyCatsCandyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CandyLightColorScheme,
        typography = Typography,
        shapes = CandyShapes,
        content = content
    )
}
