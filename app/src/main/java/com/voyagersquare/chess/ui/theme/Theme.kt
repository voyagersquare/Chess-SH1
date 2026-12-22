package com.voyagersquare.chess.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF141210)
val SurfaceCard = Color(0xFF1F1C18)
val SurfaceCardAlt = Color(0xFF28231E)
val SurfaceBorder = Color(0xFF3A322A)
val GoldAccent = Color(0xFFD4A359)
val GoldSoft = Color(0xFF3D311E)
val IvoryText = Color(0xFFF5EFE6)
val MutedText = Color(0xFFA89D8F)
val WinGreen = Color(0xFF5FB878)
val DangerRed = Color(0xFFE05252)
val InfoBlue = Color(0xFF5B9BD5)

private val ChessDarkColorScheme = darkColorScheme(
    primary = GoldAccent,
    onPrimary = ObsidianBg,
    primaryContainer = GoldSoft,
    onPrimaryContainer = IvoryText,
    secondary = WinGreen,
    onSecondary = ObsidianBg,
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = SurfaceCard,
    onSurface = IvoryText,
    surfaceVariant = SurfaceCardAlt,
    onSurfaceVariant = MutedText,
    outline = SurfaceBorder,
    error = DangerRed
)

@Composable
fun ChessTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ChessDarkColorScheme,
        content = content
    )
}
