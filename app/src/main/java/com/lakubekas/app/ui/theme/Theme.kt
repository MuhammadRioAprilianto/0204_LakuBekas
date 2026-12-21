package com.lakubekas.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LakuBekasColors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = Tile,
    onPrimaryContainer = Ink,
    secondary = Ink,
    onSecondary = Color.White,
    secondaryContainer = Tile,
    onSecondaryContainer = Ink,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Tile,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Paper,
    surfaceContainerLow = Paper,
    surfaceContainer = Paper,
    surfaceContainerHigh = Paper,
    surfaceContainerHighest = Tile,
    outline = OutlineColor,
    outlineVariant = DividerColor,
    error = Danger,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = Danger,
)

val LakuBekasShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(40.dp),
)

/** Tema aplikasi: hanya tema terang (SRS 4.1). */
@Composable
fun LakuBekasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LakuBekasColors,
        typography = LakuBekasTypography,
        shapes = LakuBekasShapes,
        content = content,
    )
}
