package com.checkly.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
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

@Composable
fun ChecklyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = Typography(),
        content = content
    )
}
