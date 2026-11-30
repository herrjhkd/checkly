package com.checkly.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Coral = Color(0xFFFF6B6B)
val CoralDeep = Color(0xFFE25555)
val CoralSoft = Color(0xFFFFE3E0)
val Cream = Color(0xFFFFFAF7)
val Ink = Color(0xFF2E2727)
val Muted = Color(0xFF8C7F7D)
val Line = Color(0xFFF0E4E0)

val Mint = Color(0xFF2EC4B6)
val Sun = Color(0xFFFFC93C)
val Sky = Color(0xFF4D96FF)
val Grape = Color(0xFF9B6BFF)
val Leaf = Color(0xFF44B678)

val PriorityHigh = Color(0xFFE5484D)
val PriorityMid = Color(0xFFF5A524)
val PriorityLow = Color(0xFF4D96FF)

private val LightColors = lightColorScheme(
    primary = Coral,
    onPrimary = Color.White,
    primaryContainer = CoralSoft,
    onPrimaryContainer = Color(0xFF5A1614),
    secondary = CoralDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDFDB),
    onSecondaryContainer = Color(0xFF3B0A08),
    tertiary = Mint,
    onTertiary = Color.White,
    background = Cream,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF7EEEA),
    onSurfaceVariant = Muted,
    outline = Line,
    outlineVariant = Line,
    error = Color(0xFFD93025),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Coral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF5A1614),
    onPrimaryContainer = CoralSoft,
    secondary = Color(0xFFFFB4AB),
    onSecondary = Color(0xFF5A1614),
    secondaryContainer = Color(0xFF7A2420),
    onSecondaryContainer = CoralSoft,
    tertiary = Mint,
    onTertiary = Color(0xFF00201C),
    background = Color(0xFF161110),
    onBackground = Color(0xFFF1E4E0),
    surface = Color(0xFF1F1816),
    onSurface = Color(0xFFF1E4E0),
    surfaceVariant = Color(0xFF2B211E),
    onSurfaceVariant = Color(0xFFC4B3AE),
    outline = Color(0xFF4A3B36),
    outlineVariant = Color(0xFF3A2D29),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF5A1614)
)

@Composable
fun ChecklyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}
