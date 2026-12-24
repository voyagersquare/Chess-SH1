package com.voyagersquare.chess.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Clean crisp light/white palette (variable names preserved across screens for clean diffs)
val ObsidianBg = Color(0xFFFFFFFF)        // Pure white app background
val SurfaceCard = Color(0xFFF5F4F0)       // Soft warm light card
val SurfaceCardAlt = Color(0xFFEBE8E1)    // Slightly deeper light card / active row
val SurfaceBorder = Color(0xFFD6D0C4)     // Subtle crisp border
val GoldAccent = Color(0xFFB37D20)        // High-contrast rich gold on white
val GoldSoft = Color(0xFFFAF0DA)          // Soft warm gold highlight background
val IvoryText = Color(0xFF1C1917)         // Deep readable charcoal text on white
val MutedText = Color(0xFF635B51)         // Balanced muted secondary text
val WinGreen = Color(0xFF1F7A46)          // Crisp accessible green on white
val DangerRed = Color(0xFFC62828)         // Crisp accessible red on white
val InfoBlue = Color(0xFF1E6BB8)

// Extra semantic tints for light mode feedback banners
val ErrorBgLight = Color(0xFFFDECEC)
val SuccessBgLight = Color(0xFFE8F5ED)
val OnAccentText = Color(0xFFFFFFFF)

private val ChessLightColorScheme = lightColorScheme(
    primary = GoldAccent,
    onPrimary = OnAccentText,
    primaryContainer = GoldSoft,
    onPrimaryContainer = IvoryText,
    secondary = WinGreen,
    onSecondary = OnAccentText,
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
        colorScheme = ChessLightColorScheme,
        content = content
    )
}
