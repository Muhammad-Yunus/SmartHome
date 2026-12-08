package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val ColorSurfaceVariant = Color(0xFFECE9FA)

val AppMeshGradientBrush = Brush.verticalGradient(
    colors = listOf(MeshCreamTop, MeshPeriwinkleMid, MeshLavenderBottom)
)

val AiPrimaryGradientBrush = Brush.linearGradient(
    colors = listOf(AiOrbBlue, AiOrbPurple)
)

private val SmartHomeColorScheme = lightColorScheme(
    primary = AiOrbBlue,
    onPrimary = PureWhite,
    secondary = AiOrbPurple,
    onSecondary = PureWhite,
    tertiary = EmeraldEnergy,
    onTertiary = PureWhite,
    background = MeshPeriwinkleMid,
    onBackground = TextPrimary,
    surface = GlassBubbleWhite,
    onSurface = TextPrimary,
    surfaceVariant = ColorSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderLight
)

val SmartHomeShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun SmartHomeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SmartHomeColorScheme,
        typography = AppTypography,
        shapes = SmartHomeShapes,
        content = content
    )
}
