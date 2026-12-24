package com.voyagersquare.chess.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyagersquare.chess.model.Piece
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceStyle
import com.voyagersquare.chess.model.PieceType
import com.voyagersquare.chess.ui.theme.GoldAccent
import com.voyagersquare.chess.ui.theme.GoldSoft
import com.voyagersquare.chess.ui.theme.IvoryText
import com.voyagersquare.chess.ui.theme.MutedText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Extended chess-themed animated launch overlay for Chess-SH1 (~2.9s, tap to skip).
 * Miniature chess pieces land onto the wooden emblem one by one synced to a realistic
 * hardwood piece-setup sound cascade.
 */
@Composable
fun ChessSplashOverlay(
    pieceStyle: PieceStyle,
    subtitle: String,
    onPlaySetupSound: () -> Unit,
    onFinished: () -> Unit
) {
    val boardAlpha = remember { Animatable(0f) }
    val knightScale = remember { Animatable(0f) }
    val knightOffsetY = remember { Animatable(30f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(18f) }
    val screenAlpha = remember { Animatable(1f) }
    val ringScale = remember { Animatable(0.75f) }
    val piecesPlaced = remember { mutableIntStateOf(0) }

    val cornerPieces = remember {
        listOf(
            Piece(PieceType.ROOK, PieceColor.BLACK),
            Piece(PieceType.QUEEN, PieceColor.BLACK),
            Piece(PieceType.KING, PieceColor.BLACK),
            Piece(PieceType.ROOK, PieceColor.WHITE),
            Piece(PieceType.BISHOP, PieceColor.WHITE)
        )
    }

    LaunchedEffect(Unit) {
        // Trigger realistic wooden piece setup sound cascade!
        onPlaySetupSound()

        launch { boardAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }

        // Place miniature pieces sequentially in rhythm with the wooden setup taps
        launch {
            delay(160)
            for (i in 1..5) {
                piecesPlaced.intValue = i
                delay(140)
            }
        }

        // Hero Knight leaps onto center synced with final firm wood thud
        launch {
            delay(900)
            knightOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
            delay(900)
            knightScale.animateTo(1.08f, tween(340, easing = FastOutSlowInEasing))
            knightScale.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        }
        launch {
            delay(960)
            ringScale.animateTo(1.30f, tween(850, easing = FastOutSlowInEasing))
        }
        launch {
            delay(1180)
            textAlpha.animateTo(1f, tween(480))
        }
        launch {
            delay(1180)
            textOffsetY.animateTo(0f, tween(480, easing = FastOutSlowInEasing))
        }

        // Extended comfortable hold so user sees Chess-SH1 clearly
        delay(2550)
        screenAlpha.animateTo(0f, tween(380, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(screenAlpha.value)
            .background(Color.White)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(192.dp)) {
                // Soft golden pulse ring
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .scale(ringScale.value)
                        .alpha((1.32f - ringScale.value).coerceIn(0f, 0.45f))
                        .border(2.2.dp, GoldAccent, CircleShape)
                )

                // Animated 4x4 mini chessboard with pieces landing sequentially
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .alpha(boardAlpha.value)
                        .clip(RoundedCornerShape(22.dp))
                        .border(2.5.dp, Color(0xFF7B5C3E), RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        for (r in 0..3) {
                            Row(modifier = Modifier.weight(1f)) {
                                for (c in 0..3) {
                                    val light = (r + c) % 2 == 0
                                    val pieceSlot = when {
                                        r == 0 && c == 0 -> 1 to cornerPieces[0]
                                        r == 0 && c == 1 -> 2 to cornerPieces[1]
                                        r == 0 && c == 3 -> 3 to cornerPieces[2]
                                        r == 3 && c == 0 -> 4 to cornerPieces[3]
                                        r == 3 && c == 3 -> 5 to cornerPieces[4]
                                        else -> null
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .background(if (light) Color(0xFFF0D9B5) else Color(0xFFB58863)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (pieceSlot != null && piecesPlaced.intValue >= pieceSlot.first) {
                                            Box(modifier = Modifier.size(28.dp)) {
                                                ChessPieceIcon(pieceSlot.second, style = pieceStyle)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Hero Knight leaping onto center on the final firm wooden thud
                if (knightScale.value > 0.01f) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .offset(y = knightOffsetY.value.dp)
                            .scale(knightScale.value)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color.White, GoldSoft.copy(alpha = 0.94f))
                                )
                            )
                            .border(2.2.dp, GoldAccent, CircleShape)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ChessPieceIcon(
                            piece = Piece(PieceType.KNIGHT, PieceColor.WHITE),
                            style = pieceStyle
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(textAlpha.value)
                    .offset(y = textOffsetY.value.dp)
            ) {
                Text(
                    text = "Chess-SH1",
                    color = IvoryText,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("♔", color = GoldAccent, fontSize = 16.sp)
                    Text(
                        text = subtitle,
                        color = MutedText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text("♚", color = IvoryText, fontSize = 16.sp)
                }
            }
        }
    }
}
