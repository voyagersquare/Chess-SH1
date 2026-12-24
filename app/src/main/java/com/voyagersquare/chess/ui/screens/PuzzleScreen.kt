package com.voyagersquare.chess.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyagersquare.chess.engine.ChessPuzzles
import com.voyagersquare.chess.model.Square
import com.voyagersquare.chess.ui.components.ChessBoardView
import com.voyagersquare.chess.ui.theme.DangerRed
import com.voyagersquare.chess.ui.theme.GoldAccent
import com.voyagersquare.chess.ui.theme.GoldSoft
import com.voyagersquare.chess.ui.theme.IvoryText
import com.voyagersquare.chess.ui.theme.MutedText
import com.voyagersquare.chess.ui.theme.ObsidianBg
import com.voyagersquare.chess.ui.theme.SurfaceBorder
import com.voyagersquare.chess.ui.theme.SurfaceCard
import com.voyagersquare.chess.ui.theme.WinGreen
import com.voyagersquare.chess.viewmodel.ChessUiState

@Composable
fun PuzzleScreen(
    state: ChessUiState,
    onBack: () -> Unit,
    onSquareTapped: (Square) -> Unit,
    onPieceDragged: (Square, Square) -> Unit,
    onShowHint: () -> Unit,
    onRetry: () -> Unit,
    onNext: () -> Unit
) {
    val puzzle = state.activePuzzle

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Natrag", tint = IvoryText)
                }
                Column {
                    Text(
                        "Taktičke zagonetke",
                        color = IvoryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        "${state.puzzleIndex + 1} / ${ChessPuzzles.ALL.size}  •  Niz: ${state.stats.puzzleStreak}  •  Rekord: ${state.stats.bestPuzzleStreak}",
                        color = MutedText,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Puzzle title & tags
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceCard)
                .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TagBadge(puzzle.category, GoldAccent, GoldSoft)
                TagBadge(puzzle.difficultyLabel, IvoryText, Color(0xFFEBE8E1))
                if (puzzle.id in state.solvedPuzzleIds) {
                    TagBadge("✓ Riješeno", WinGreen, Color(0xFFE8F5ED))
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(puzzle.title, color = IvoryText, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        }

        Spacer(Modifier.height(12.dp))

        ChessBoardView(
            snapshot = state.puzzleBoardSnapshot,
            theme = state.settings.boardTheme,
            pieceStyle = state.settings.pieceStyle,
            showCoordinates = state.settings.showCoordinates,
            showLegalMoves = state.settings.showLegalMoves,
            onSquareTapped = onSquareTapped,
            onPieceDragged = onPieceDragged,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        // Feedback Box
        val feedbackBorder = when {
            state.puzzleSolvedCurrent -> WinGreen
            state.puzzleWrongFlash -> DangerRed
            else -> SurfaceBorder
        }
        val feedbackBg = when {
            state.puzzleSolvedCurrent -> Color(0xFFE8F5ED)
            state.puzzleWrongFlash -> Color(0xFFFDECEC)
            else -> SurfaceCard
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(feedbackBg)
                .border(1.2.dp, feedbackBorder, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Text(
                state.puzzleFeedback,
                color = when {
                    state.puzzleSolvedCurrent -> WinGreen
                    state.puzzleWrongFlash -> DangerRed
                    else -> IvoryText
                },
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            if (state.puzzleShowHint && !state.puzzleSolvedCurrent) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Savjet: ${puzzle.hint}",
                    color = GoldAccent,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(Modifier.weight(1f))

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onShowHint,
                enabled = !state.puzzleSolvedCurrent,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = GoldAccent)
                Spacer(Modifier.width(4.dp))
                Text("Savjet", color = GoldAccent)
            }
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, tint = IvoryText)
                Spacer(Modifier.width(4.dp))
                Text("Ponovo", color = IvoryText)
            }
            Button(
                onClick = onNext,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.puzzleSolvedCurrent) WinGreen else GoldAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier.weight(1.2f)
            ) {
                Text("Sljedeća", fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun TagBadge(text: String, textColor: Color, bgColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, color = textColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
