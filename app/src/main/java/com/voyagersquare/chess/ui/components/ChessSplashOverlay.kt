package com.voyagersquare.chess.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
 * Crisp chess-themed animated launch overlay for Chess-SH1.
 * Tap anywhere to skip immediately.
 */
@Composable
fun ChessSplashOverlay(
    pieceStyle: PieceStyle,
    subtitle: String,
    onFinished: () -> Unit
) {
    val boardAlpha = remember { Animatable(0f) }
    val knightScale = remember { Animatable(0.45f) }
    val knightOffsetY = remember { Animatable(28f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(18f) }
    val screenAlpha = remember { Animatable(1f) }
    val ringScale = remember { Animatable(0.75f) }

    LaunchedEffect(Unit) {
        launch { boardAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
        launch {
            delay(120)
            knightScale.animateTo(1.06f, tween(460, easing = FastOutSlowInEasing))
            knightScale.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
        }
        launch {
            delay(120)
            knightOffsetY.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            delay(200)
            ringScale.animateTo(1.22f, tween(700, easing = FastOutSlowInEasing))
        }
        launch {
            delay(360)
            textAlpha.animateTo(1f, tween(420))
        }
        launch {
            delay(360)
            textOffsetY.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
        }
        delay(1380)
        screenAlpha.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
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
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(168.dp)) {
                // Soft golden pulse ring
                Box(
                    modifier = Modifier
                        .size(148.dp)
                        .scale(ringScale.value)
                        .alpha((1.25f - ringScale.value).coerceIn(0f, 0.45f))
                        .border(2.dp, GoldAccent, CircleShape)
                )

                // Animated 4x4 mini chessboard emblem
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .alpha(boardAlpha.value)
                        .clip(RoundedCornerShape(22.dp))
                        .border(2.dp, GoldAccent.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        for (r in 0..3) {
                            Row(modifier = Modifier.weight(1f)) {
                                for (c in 0..3) {
                                    val light = (r + c) % 2 == 0
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .background(if (light) GoldSoft else Color(0xFFDFC79C))
                                    )
                                }
                            }
                        }
                    }
                }

                // Golden knight leaping in
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .offset(y = knightOffsetY.value.dp)
                        .scale(knightScale.value)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color.White, GoldSoft.copy(alpha = 0.92f))
                            )
                        )
                        .border(2.dp, GoldAccent, CircleShape)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ChessPieceIcon(
                        piece = Piece(PieceType.KNIGHT, PieceColor.WHITE),
                        style = pieceStyle
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(textAlpha.value)
                    .offset(y = textOffsetY.value.dp)
            ) {
                Text(
                    text = "Chess-SH1",
                    color = IvoryText,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("♔", color = GoldAccent, fontSize = 15.sp)
                    Text(
                        text = subtitle,
                        color = MutedText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text("♚", color = IvoryText, fontSize = 15.sp)
                }
            }
        }
    }
}
