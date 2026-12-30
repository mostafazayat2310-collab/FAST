package com.editfastpro.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF090A0F)
val SurfaceCard = Color(0xFF131520)
val SurfaceElevated = Color(0xFF1C1F2E)
val ElectricCyan = Color(0xFF00E5FF)
val StudioViolet = Color(0xFF7C4DFF)
val NeonGreen = Color(0xFF00FF9D)
val WarningAmber = Color(0xFFFFD600)
val DangerRed = Color(0xFFFF3D57)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)

private val EditFastColorScheme = darkColorScheme(
    primary = ElectricCyan,
    secondary = StudioViolet,
    tertiary = NeonGreen,
    background = ObsidianBg,
    surface = SurfaceCard,
    surfaceVariant = SurfaceElevated,
    onPrimary = Color(0xFF061018),
    onSecondary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

@Composable
fun EditFastProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EditFastColorScheme,
        content = content
    )
}
