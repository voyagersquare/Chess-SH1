package com.voyagersquare.chess.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyagersquare.chess.engine.ChessPuzzles
import com.voyagersquare.chess.i18n.LocalStrings
import com.voyagersquare.chess.model.AppScreen
import com.voyagersquare.chess.model.Difficulty
import com.voyagersquare.chess.model.GameMode
import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.Piece
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceType
import com.voyagersquare.chess.model.PlayerColorChoice
import com.voyagersquare.chess.model.TimeControl
import com.voyagersquare.chess.ui.components.ChessPieceIcon
import com.voyagersquare.chess.ui.theme.DangerRed
import com.voyagersquare.chess.ui.theme.GoldAccent
import com.voyagersquare.chess.ui.theme.GoldSoft
import com.voyagersquare.chess.ui.theme.IvoryText
import com.voyagersquare.chess.ui.theme.MutedText
import com.voyagersquare.chess.ui.theme.ObsidianBg
import com.voyagersquare.chess.ui.theme.SurfaceBorder
import com.voyagersquare.chess.ui.theme.SurfaceCard
import com.voyagersquare.chess.ui.theme.SurfaceCardAlt
import com.voyagersquare.chess.ui.theme.WinGreen
import com.voyagersquare.chess.viewmodel.ChessUiState

@Composable
fun HomeScreen(
    state: ChessUiState,
    onSelectVariant: (GameVariant) -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onSelectTimeControl: (TimeControl) -> Unit,
    onOpenCustomTime: () -> Unit,
    onSelectColor: (PlayerColorChoice) -> Unit,
    onStartGame: () -> Unit,
    onResumeGame: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onOpenSettings: () -> Unit
) {
    val s = LocalStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // Header — renamed to Chess-SH1
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFAF0DA), Color(0xFFEDE2CC))
                            )
                        )
                        .border(1.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(5.dp)
                ) {
                    ChessPieceIcon(Piece(PieceType.KNIGHT, PieceColor.WHITE), style = state.settings.pieceStyle)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        s.appName,
                        color = IvoryText,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp
                    )
                    Text(
                        text = s.tagline,
                        color = MutedText,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row {
                IconButton(onClick = { onNavigate(AppScreen.STATS) }) {
                    Icon(Icons.Outlined.BarChart, contentDescription = s.statsTitle, tint = IvoryText)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = s.settings, tint = IvoryText)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Resume saved game banner
        if (state.hasSavedGame) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(GoldSoft)
                    .border(1.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onResumeGame)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.resumeSavedTitle, color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(s.resumeSavedSubtitle, color = IvoryText.copy(alpha = 0.8f), fontSize = 12.sp)
                }
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(16.dp))
        }

        // Mode selector
        SectionTitle(s.sectionMode)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameMode.entries.forEach { mode ->
                val selected = state.selectedMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) GoldSoft else SurfaceCard)
                        .border(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) GoldAccent else SurfaceBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectMode(mode) }
                        .padding(vertical = 11.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (mode) {
                            GameMode.VS_AI -> s.modeVsAi
                            GameMode.LOCAL_2P -> s.modeLocal2p
                            GameMode.ANALYSIS -> s.modeAnalysis
                        },
                        color = if (selected) GoldAccent else IvoryText,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Variant selector
        SectionTitle(s.sectionVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameVariant.entries.forEach { variant ->
                val selected = state.selectedVariant == variant
                Column(
                    modifier = Modifier
                        .width(142.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) GoldSoft else SurfaceCard)
                        .border(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) GoldAccent else SurfaceBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectVariant(variant) }
                        .padding(12.dp)
                ) {
                    Text(variant.iconGlyph, fontSize = 22.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        variant.shortTitle,
                        color = if (selected) GoldAccent else IvoryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        variant.description,
                        color = MutedText,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Difficulty selector (only relevant in VS_AI)
        if (state.selectedMode == GameMode.VS_AI) {
            Spacer(Modifier.height(16.dp))
            SectionTitle(s.sectionDifficulty)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Difficulty.entries.forEach { diff ->
                    val selected = state.selectedDifficulty == diff
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) GoldSoft else SurfaceCard)
                            .border(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = if (selected) GoldAccent else SurfaceBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectDifficulty(diff) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            diff.title,
                            color = if (selected) GoldAccent else IvoryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            diff.estimatedElo,
                            color = MutedText,
                            fontSize = 11.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                state.selectedDifficulty.description,
                color = MutedText,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            Spacer(Modifier.height(14.dp))
            SectionTitle(s.sectionColor)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerColorChoice.entries.forEach { choice ->
                    val selected = state.selectedColorChoice == choice
                    val colorLabel = when (choice) {
                        PlayerColorChoice.WHITE -> s.colorWhite
                        PlayerColorChoice.RANDOM -> s.colorRandom
                        PlayerColorChoice.BLACK -> s.colorBlack
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) GoldSoft else SurfaceCard)
                            .border(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = if (selected) GoldAccent else SurfaceBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectColor(choice) }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(choice.glyph, fontSize = 18.sp, color = if (selected) GoldAccent else IvoryText)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            colorLabel,
                            color = if (selected) GoldAccent else IvoryText,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Time control selector (available in ALL modes, including Analysis)
        Spacer(Modifier.height(16.dp))
        SectionTitle(s.sectionTimeControl)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimeControl.entries.forEach { tc ->
                val selected = state.selectedTimeControl == tc
                val isCustom = tc == TimeControl.CUSTOM
                val titleText = if (isCustom) state.customTime.label() else tc.label
                val subText = if (isCustom) s.manualLabel else tc.category
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) GoldSoft else SurfaceCard)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) GoldAccent else SurfaceBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            if (isCustom) onOpenCustomTime() else onSelectTimeControl(tc)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        titleText,
                        color = if (selected) GoldAccent else IvoryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        subText,
                        color = MutedText,
                        fontSize = 10.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Main Play CTA
        Button(
            onClick = onStartGame,
            colors = ButtonDefaults.buttonColors(
                containerColor = GoldAccent,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                s.startGame,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(Modifier.height(12.dp))

        // Online play CTA (Lichess.org)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCard)
                .border(1.2.dp, WinGreen.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                .clickable { onNavigate(AppScreen.ONLINE) }
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    s.playOnlineTitle,
                    color = WinGreen,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
                Text(
                    s.playOnlineSubtitle,
                    color = MutedText,
                    fontSize = 12.sp
                )
            }
            Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = WinGreen, modifier = Modifier.size(26.dp))
        }

        Spacer(Modifier.height(12.dp))

        // Extra modes: Puzzles & Guide
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                icon = { Icon(Icons.Outlined.Extension, contentDescription = null, tint = WinGreen, modifier = Modifier.size(26.dp)) },
                title = s.puzzlesTitle,
                subtitle = "${state.solvedPuzzleIds.size}/${ChessPuzzles.ALL.size} ${s.solvedSuffix}",
                onClick = { onNavigate(AppScreen.PUZZLES) },
                modifier = Modifier.weight(1f)
            )
            QuickTile(
                icon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(26.dp)) },
                title = s.guideTitle,
                subtitle = s.guideSubtitle,
                onClick = { onNavigate(AppScreen.GUIDE) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))

        // Mini stats bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceCardAlt)
                .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
                .clickable { onNavigate(AppScreen.STATS) }
                .padding(vertical = 12.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            MiniStat(s.statWins, state.stats.wins.toString(), WinGreen)
            MiniStat(s.statDraws, state.stats.draws.toString(), GoldAccent)
            MiniStat(s.statLosses, state.stats.losses.toString(), DangerRed)
            MiniStat(s.statStreak, state.stats.puzzleStreak.toString(), IvoryText)
        }

        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = MutedText,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(bottom = 8.dp, start = 2.dp)
    )
}

@Composable
private fun QuickTile(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceCard)
            .border(1.dp, SurfaceBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        icon()
        Spacer(Modifier.height(8.dp))
        Text(title, color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = MutedText, fontSize = 12.sp)
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        Text(label, color = MutedText, fontSize = 11.sp)
    }
}
