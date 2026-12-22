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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyagersquare.chess.model.GameMode
import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.Piece
import com.voyagersquare.chess.model.PieceColor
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
import com.voyagersquare.chess.ui.theme.SurfaceCardAlt
import com.voyagersquare.chess.ui.theme.WinGreen
import com.voyagersquare.chess.viewmodel.ChessUiState

@Composable
fun GameScreen(
    state: ChessUiState,
    onBack: () -> Unit,
    onSquareTapped: (Square) -> Unit,
    onPieceDragged: (Square, Square) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHint: () -> Unit,
    onFlip: () -> Unit,
    onClaimDraw: () -> Unit,
    onDrawOfferClick: () -> Unit,
    onResignClick: () -> Unit,
    onNewGameClick: () -> Unit,
    onViewMoveAt: (Int) -> Unit,
    onOpenFenPgn: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val topColor = if (state.boardSnapshot.isFlipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Natrag", tint = IvoryText)
                }
                Column {
                    Text(
                        text = state.activeVariant.title,
                        color = IvoryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (state.activeMode) {
                            GameMode.VS_AI -> "${state.activeEngineLabel}: ${state.activeDifficulty.title} (${state.activeDifficulty.estimatedElo})"
                            GameMode.LOCAL_2P -> "Lokalno: Dva igrača"
                            GameMode.ANALYSIS -> "Slobodna ploča / Analiza"
                        },
                        color = MutedText,
                        fontSize = 11.sp
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.isAiThinking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = GoldAccent,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                IconButton(onClick = onOpenFenPgn) {
                    Icon(Icons.Outlined.Code, contentDescription = "FEN/PGN", tint = IvoryText)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Postavke", tint = IvoryText)
                }
            }
        }

        // Scrollable Move List Strip (SAN)
        MoveHistoryStrip(
            state = state,
            onViewMoveAt = onViewMoveAt
        )

        Spacer(Modifier.height(6.dp))

        // Status / Claim Draw Banner
        if (state.canClaimDraw && state.claimDrawReason != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(GoldSoft)
                    .border(1.dp, GoldAccent, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Moguć remi: ${state.claimDrawReason}",
                    color = GoldAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onClaimDraw,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text("Zatraži remi", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Top Player Card
        PlayerInfoRow(
            color = topColor,
            label = playerLabel(state, topColor),
            isTurn = state.boardSnapshot.turn == topColor && !state.status.isGameOver,
            captured = if (topColor == PieceColor.WHITE) state.whiteCaptured else state.blackCaptured,
            advantage = if (topColor == PieceColor.WHITE) state.materialBalance else -state.materialBalance,
            timeMs = if (topColor == PieceColor.WHITE) state.whiteTimeMs else state.blackTimeMs,
            hasClock = state.activeTimeControl.hasClock,
            variant = state.activeVariant,
            checksGiven = if (topColor == PieceColor.WHITE) state.whiteChecksGiven else state.blackChecksGiven
        )

        Spacer(Modifier.height(8.dp))

        // Main Board + optional Evaluation Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.settings.showEvalBar) {
                EvalBar(
                    evalCp = state.evaluationCp,
                    isFlipped = state.boardSnapshot.isFlipped,
                    modifier = Modifier
                        .width(12.dp)
                        .height(330.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            ChessBoardView(
                snapshot = state.boardSnapshot,
                theme = state.settings.boardTheme,
                pieceStyle = state.settings.pieceStyle,
                showCoordinates = state.settings.showCoordinates,
                showLegalMoves = state.settings.showLegalMoves,
                onSquareTapped = onSquareTapped,
                onPieceDragged = onPieceDragged,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))

        // Bottom Player Card
        PlayerInfoRow(
            color = bottomColor,
            label = playerLabel(state, bottomColor),
            isTurn = state.boardSnapshot.turn == bottomColor && !state.status.isGameOver,
            captured = if (bottomColor == PieceColor.WHITE) state.whiteCaptured else state.blackCaptured,
            advantage = if (bottomColor == PieceColor.WHITE) state.materialBalance else -state.materialBalance,
            timeMs = if (bottomColor == PieceColor.WHITE) state.whiteTimeMs else state.blackTimeMs,
            hasClock = state.activeTimeControl.hasClock,
            variant = state.activeVariant,
            checksGiven = if (bottomColor == PieceColor.WHITE) state.whiteChecksGiven else state.blackChecksGiven
        )

        Spacer(Modifier.height(8.dp))

        // Game status line
        val statusColor = when {
            state.status.isGameOver -> GoldAccent
            state.boardSnapshot.checkKingSquare.isValid() -> DangerRed
            state.viewingMoveIndex != -1 -> GoldAccent
            else -> MutedText
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceCard)
                .padding(vertical = 7.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = when {
                    state.viewingMoveIndex != -1 -> "Pregled poteza ${state.viewingMoveIndex + 1}/${state.moveHistory.size} (dodirni ploču za povratak)"
                    state.status.isGameOver -> "${state.status.title()} — ${state.status.detail()}"
                    state.isAiThinking -> "Računalo razmišlja..."
                    else -> "${state.boardSnapshot.turn.displayName()} je na potezu${if (state.boardSnapshot.checkKingSquare.isValid()) " — ŠAH!" else ""}"
                },
                color = statusColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.weight(1f))

        // Bottom Controls Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCard)
                .border(1.dp, SurfaceBorder, RoundedCornerShape(14.dp))
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActionBarButton(Icons.AutoMirrored.Outlined.Undo, "Nazad", state.canUndo, onUndo)
            ActionBarButton(Icons.AutoMirrored.Outlined.Redo, "Naprijed", state.canRedo, onRedo)
            ActionBarButton(Icons.Outlined.Lightbulb, "Savjet", !state.status.isGameOver && !state.isAiThinking, onHint)
            ActionBarButton(Icons.Outlined.SwapVert, "Okreni", true, onFlip)
            if (state.activeMode == GameMode.LOCAL_2P && !state.status.isGameOver) {
                ActionBarButton(Icons.Outlined.Handshake, "Remi", true, onDrawOfferClick)
            } else {
                ActionBarButton(Icons.Outlined.Flag, "Predaja", !state.status.isGameOver, onResignClick)
            }
            ActionBarButton(Icons.Outlined.Refresh, "Nova", true, onNewGameClick)
        }
    }
}

private fun playerLabel(state: ChessUiState, color: PieceColor): String = when (state.activeMode) {
    GameMode.VS_AI -> if (color == state.playerColor) "Ti (${color.displayName()})" else "AI ${state.activeDifficulty.title}"
    GameMode.LOCAL_2P -> "${color.displayName()} igrač"
    GameMode.ANALYSIS -> "${color.displayName()} (analiza)"
}

@Composable
private fun PlayerInfoRow(
    color: PieceColor,
    label: String,
    isTurn: Boolean,
    captured: List<Piece>,
    advantage: Int,
    timeMs: Long,
    hasClock: Boolean,
    variant: GameVariant,
    checksGiven: Int
) {
    val lowTime = hasClock && timeMs < 20_000L
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isTurn) SurfaceCardAlt else SurfaceCard)
            .border(
                width = if (isTurn) 1.4.dp else 1.dp,
                color = if (isTurn) GoldAccent else SurfaceBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (color == PieceColor.WHITE) Color(0xFFF0D9B5) else Color(0xFF28231E))
                    .border(1.dp, SurfaceBorder, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (color == PieceColor.WHITE) "♔" else "♚",
                    color = if (color == PieceColor.WHITE) Color(0xFF231C16) else Color(0xFFF0D9B5),
                    fontSize = 18.sp
                )
            }
            Spacer(Modifier.width(9.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    if (variant == GameVariant.THREE_CHECK) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "⚡ $checksGiven/3",
                            color = if (checksGiven >= 2) DangerRed else GoldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val glyphs = captured.take(10).joinToString("") { it.symbol() }
                    if (glyphs.isNotEmpty()) {
                        Text(glyphs, color = MutedText, fontSize = 12.sp, maxLines = 1)
                    }
                    if (advantage > 0) {
                        Spacer(Modifier.width(4.dp))
                        Text("+$advantage", color = WinGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (hasClock) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when {
                            lowTime && isTurn -> DangerRed
                            isTurn -> GoldAccent
                            else -> ObsidianBg
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = formatClock(timeMs),
                    color = if (isTurn) ObsidianBg else IvoryText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun EvalBar(evalCp: Int, isFlipped: Boolean, modifier: Modifier = Modifier) {
    // Clamp centipawns to -1000..+1000 for visual mapping
    val clamped = evalCp.coerceIn(-1000, 1000)
    val whiteFraction = ((clamped + 1000f) / 2000f).coerceIn(0.05f, 0.95f)
    val topFraction = if (isFlipped) whiteFraction else 1f - whiteFraction
    val topColor = if (isFlipped) Color(0xFFEDE3D4) else Color(0xFF2B2622)
    val bottomColor = if (isFlipped) Color(0xFF2B2622) else Color(0xFFEDE3D4)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, SurfaceBorder, RoundedCornerShape(6.dp))
    ) {
        Box(modifier = Modifier.fillMaxWidth().weight(topFraction).background(topColor))
        Box(modifier = Modifier.fillMaxWidth().weight(1f - topFraction).background(bottomColor))
    }
}

@Composable
private fun MoveHistoryStrip(state: ChessUiState, onViewMoveAt: (Int) -> Unit) {
    val scrollState = rememberScrollState()
    LaunchedEffect(state.moveHistory.size) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(SurfaceCard)
            .border(1.dp, SurfaceBorder, RoundedCornerShape(8.dp))
            .horizontalScroll(scrollState)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (state.moveHistory.isEmpty()) {
            Text("Povuci figuru ili je dodirni za prvi potez", color = MutedText, fontSize = 11.sp)
        } else {
            state.moveHistory.forEachIndexed { idx, rec ->
                if (rec.color == PieceColor.WHITE) {
                    Text(
                        "${rec.moveNumber}.",
                        color = MutedText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                val active = (state.viewingMoveIndex == idx) ||
                    (state.viewingMoveIndex == -1 && idx == state.moveHistory.lastIndex)
                Text(
                    text = rec.san,
                    color = if (active) ObsidianBg else IvoryText,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (active) GoldAccent else Color.Transparent)
                        .clickable { onViewMoveAt(idx) }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun ActionBarButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) IvoryText else MutedText.copy(alpha = 0.35f),
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            color = if (enabled) MutedText else MutedText.copy(alpha = 0.35f),
            fontSize = 10.sp
        )
    }
}

private fun formatClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return if (totalSec < 20L) {
        val tenths = (ms % 1000L) / 100L
        String.format("%02d:%02d.%d", mins, secs, tenths)
    } else {
        String.format("%02d:%02d", mins, secs)
    }
}
