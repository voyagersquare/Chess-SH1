package com.voyagersquare.chess.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.voyagersquare.chess.engine.ChessBoard
import com.voyagersquare.chess.model.BoardTheme
import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.Piece
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceStyle
import com.voyagersquare.chess.model.Square
import com.voyagersquare.chess.ui.theme.GoldAccent
import com.voyagersquare.chess.viewmodel.BoardSnapshot
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ChessBoardView(
    snapshot: BoardSnapshot,
    theme: BoardTheme,
    pieceStyle: PieceStyle = PieceStyle.CLASSIC,
    showCoordinates: Boolean,
    showLegalMoves: Boolean,
    onSquareTapped: (Square) -> Unit,
    onPieceDragged: (Square, Square) -> Unit,
    modifier: Modifier = Modifier,
    allowDragColor: PieceColor? = snapshot.turn,
    onPiecePickup: (() -> Unit)? = null,
    onPieceSlide: (() -> Unit)? = null
) {
    var draggingFrom by remember { mutableStateOf(Square.NONE) }
    var draggingPiece by remember { mutableStateOf<Piece?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    var lastHoverSq by remember { mutableStateOf(Square.NONE) }
    var boardSizePx by remember { mutableFloatStateOf(0f) }

    // Always clear any stale drag state whenever the board contents/turn change unexpectedly
    LaunchedEffect(snapshot.pieces, snapshot.turn, snapshot.lastMoveFrom, snapshot.lastMoveTo, snapshot.isFlipped) {
        if (draggingFrom.isValid() && draggingPiece != null) {
            val currentAtFrom = snapshot.pieces.getOrNull(draggingFrom.index)
            if (currentAtFrom != draggingPiece) {
                draggingFrom = Square.NONE
                draggingPiece = null
                lastHoverSq = Square.NONE
            }
        }
    }

    // Subtle pop-in animation for the small Book Move badge above played book moves
    val bookPopScale = remember { Animatable(0f) }
    LaunchedEffect(snapshot.bookPopupSquare, snapshot.lastMoveTo) {
        if (snapshot.bookPopupSquare.isValid()) {
            bookPopScale.snapTo(0.2f)
            bookPopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        } else {
            bookPopScale.snapTo(0f)
        }
    }

    // Compute virtual piece positions after queued pre-moves so chained pre-moves drag naturally
    val virtualPieces = remember(snapshot.pieces, snapshot.preMoves) {
        if (snapshot.preMoves.isEmpty()) snapshot.pieces
        else {
            val arr = snapshot.pieces.toMutableList()
            for ((f, t) in snapshot.preMoves) {
                arr[t.index] = arr[f.index]
                arr[f.index] = null
            }
            arr
        }
    }

    val preMoveFromSquares = remember(snapshot.preMoves) { snapshot.preMoves.map { it.first }.toSet() }
    val preMoveToSquares = remember(snapshot.preMoves) { snapshot.preMoves.map { it.second }.toSet() }

    // Use rememberUpdatedState so pointerInput(Unit) NEVER restarts mid-drag!
    // (Restarting pointerInput mid-drag when turn/pieces updated was the root cause of floating stuck pieces.)
    val curSnapshot by rememberUpdatedState(snapshot)
    val curVirtualPieces by rememberUpdatedState(virtualPieces)
    val curAllowDragColor by rememberUpdatedState(allowDragColor)
    val curOnSquareTapped by rememberUpdatedState(onSquareTapped)
    val curOnPieceDragged by rememberUpdatedState(onPieceDragged)
    val curOnPiecePickup by rememberUpdatedState(onPiecePickup)
    val curOnPieceSlide by rememberUpdatedState(onPieceSlide)
    val touchSlop = LocalViewConfiguration.current.touchSlop

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(6.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF5D4632))
            .border(1.5.dp, Color(0xFF8C7258), RoundedCornerShape(10.dp))
            .padding(3.dp)
    ) {
        val calcBoardPx = (constraints.maxWidth.toFloat() - 6f).coerceAtLeast(1f)
        boardSizePx = calcBoardPx
        val sqPx = calcBoardPx / 8f
        val sqDp = (maxWidth - 6.dp) / 8f

        fun offsetToSquare(offset: Offset): Square? {
            val currentBoardPx = boardSizePx
            val cell = currentBoardPx / 8f
            if (cell <= 0f) return null
            val col = (offset.x / cell).toInt()
            val row = (offset.y / cell).toInt()
            if (col !in 0..7 || row !in 0..7) return null
            val flipped = curSnapshot.isFlipped
            val file = if (flipped) 7 - col else col
            val rank = if (flipped) row else 7 - row
            return Square.of(file, rank)
        }

        fun squareCenter(sq: Square, cell: Float): Offset {
            val col = if (snapshot.isFlipped) 7 - sq.file else sq.file
            val row = if (snapshot.isFlipped) sq.rank else 7 - sq.rank
            return Offset((col + 0.5f) * cell, (row + 0.5f) * cell)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(7.dp))
                // Unified single-gesture handler: never restarts mid-drag and always resets drag state in finally{}
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startPos = down.position
                        val startSq = offsetToSquare(startPos)
                        var currentPos = startPos
                        var isDragging = false

                        try {
                            if (startSq != null) {
                                val p = curVirtualPieces.getOrNull(startSq.index) ?: curSnapshot.pieces.getOrNull(startSq.index)
                                val allow = curAllowDragColor
                                val canDrag = p != null && (allow == null || p.color == allow || p.color == curSnapshot.turn)

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!pointer.pressed) {
                                        break
                                    }
                                    currentPos = pointer.position
                                    val dist = hypot(currentPos.x - startPos.x, currentPos.y - startPos.y)
                                    if (!isDragging && canDrag && dist > touchSlop) {
                                        isDragging = true
                                        draggingFrom = startSq
                                        draggingPiece = p
                                        dragPos = currentPos
                                        lastHoverSq = startSq
                                        curOnPiecePickup?.invoke()
                                        curOnSquareTapped(startSq)
                                    }
                                    if (isDragging) {
                                        dragPos = currentPos
                                        if (pointer.positionChange() != Offset.Zero) {
                                            pointer.consume()
                                        }
                                        val hover = offsetToSquare(currentPos)
                                        if (hover != null && hover != lastHoverSq) {
                                            lastHoverSq = hover
                                            curOnPieceSlide?.invoke()
                                        }
                                    }
                                }

                                if (isDragging) {
                                    val target = offsetToSquare(currentPos)
                                    if (target != null && target != startSq) {
                                        curOnPieceDragged(startSq, target)
                                    }
                                } else {
                                    curOnSquareTapped(startSq)
                                }
                            }
                        } finally {
                            // GUARANTEED cleanup — a piece can NEVER remain frozen/floating halfway across squares!
                            draggingFrom = Square.NONE
                            draggingPiece = null
                            lastHoverSq = Square.NONE
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cell = size.width / 8f

                for (row in 0..7) {
                    for (col in 0..7) {
                        val file = if (snapshot.isFlipped) 7 - col else col
                        val rank = if (snapshot.isFlipped) row else 7 - row
                        val sq = Square.of(file, rank)
                        val isLight = sq.isLightSquare()
                        val topLeft = Offset(col * cell, row * cell)

                        val isLastMove = sq == snapshot.lastMoveFrom || sq == snapshot.lastMoveTo
                        val baseColor = when {
                            isLastMove -> if (isLight) theme.lastMoveLight else theme.lastMoveDark
                            isLight -> theme.lightSquare
                            else -> theme.darkSquare
                        }
                        drawRect(color = baseColor, topLeft = topLeft, size = Size(cell, cell))

                        // Pre-move square highlight (distinct sky tint)
                        if (sq in preMoveFromSquares || sq in preMoveToSquares) {
                            drawRect(
                                color = if (sq in preMoveToSquares) Color(0x8838BDF8) else Color(0x5538BDF8),
                                topLeft = topLeft,
                                size = Size(cell, cell)
                            )
                        }

                        // King of the Hill center square border accent
                        if (snapshot.variant == GameVariant.KING_OF_THE_HILL && sq.index in ChessBoard.HILL_SQUARES) {
                            drawRect(
                                color = Color(0x55FFD54F),
                                topLeft = topLeft,
                                size = Size(cell, cell)
                            )
                            drawRect(
                                color = Color(0xAAD4A359),
                                topLeft = Offset(topLeft.x + 2f, topLeft.y + 2f),
                                size = Size(cell - 4f, cell - 4f),
                                style = Stroke(width = cell * 0.045f)
                            )
                        }

                        // Selected square highlight
                        if (sq == snapshot.selectedSquare) {
                            drawRect(color = theme.selectedSquare, topLeft = topLeft, size = Size(cell, cell))
                        }

                        // Check radial danger glow
                        if (sq == snapshot.checkKingSquare) {
                            val center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xEEFF2D2D), Color(0x88CC0000), Color.Transparent),
                                    center = center,
                                    radius = cell * 0.62f
                                ),
                                radius = cell * 0.62f,
                                center = center
                            )
                        }

                        // Legal move indicators
                        if (showLegalMoves && sq in snapshot.legalTargets) {
                            val center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f)
                            if (sq in snapshot.captureTargets) {
                                drawCircle(
                                    color = Color(0x55000000),
                                    radius = cell * 0.43f,
                                    center = center,
                                    style = Stroke(width = cell * 0.095f)
                                )
                            } else {
                                drawCircle(
                                    color = Color(0x4A181410),
                                    radius = cell * 0.165f,
                                    center = center
                                )
                            }
                        }

                        // Coordinates (rank on left edge, file on bottom edge)
                        if (showCoordinates) {
                            val coordColor = (if (isLight) theme.coordOnLight else theme.coordOnDark).toArgb()
                            val paint = android.graphics.Paint().apply {
                                color = coordColor
                                textSize = cell * 0.21f
                                isFakeBoldText = true
                                isAntiAlias = true
                            }
                            if (col == 0) {
                                drawContext.canvas.nativeCanvas.drawText(
                                    "${rank + 1}",
                                    topLeft.x + cell * 0.07f,
                                    topLeft.y + cell * 0.24f,
                                    paint
                                )
                            }
                            if (row == 7) {
                                val fileText = "${'a' + file}"
                                val w = paint.measureText(fileText)
                                drawContext.canvas.nativeCanvas.drawText(
                                    fileText,
                                    topLeft.x + cell - w - cell * 0.07f,
                                    topLeft.y + cell - cell * 0.08f,
                                    paint
                                )
                            }
                        }
                    }
                }

                // Draw pieces on board
                for (idx in 0..63) {
                    val piece = snapshot.pieces[idx] ?: continue
                    val sq = Square(idx)
                    if (sq == draggingFrom) continue
                    val col = if (snapshot.isFlipped) 7 - sq.file else sq.file
                    val row = if (snapshot.isFlipped) sq.rank else 7 - sq.rank
                    val pieceSize = cell * 0.90f
                    val pad = (cell - pieceSize) / 2f

                    drawContext.canvas.save()
                    drawContext.canvas.translate(col * cell + pad, row * cell + pad)
                    val s = pieceSize / 100f
                    drawContext.canvas.scale(s, s)
                    drawPieceNormalized(piece, pieceStyle)
                    drawContext.canvas.restore()
                }

                // Unlimited Pre-Move queue arrows + numbered order badges
                if (snapshot.preMoves.isNotEmpty()) {
                    val badgePaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.WHITE
                        textSize = cell * 0.24f
                        isFakeBoldText = true
                        isAntiAlias = true
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                    snapshot.preMoves.forEachIndexed { idx, (from, to) ->
                        val fromCenter = squareCenter(from, cell)
                        val toCenter = squareCenter(to, cell)
                        drawArrow(fromCenter, toCenter, cell, Color(0xCC0284C7))
                        val badgeCenter = Offset(toCenter.x + cell * 0.28f, toCenter.y - cell * 0.28f)
                        drawCircle(color = Color(0xFF0369A1), radius = cell * 0.16f, center = badgeCenter)
                        drawContext.canvas.nativeCanvas.drawText(
                            "${idx + 1}",
                            badgeCenter.x,
                            badgeCenter.y + cell * 0.085f,
                            badgePaint
                        )
                    }
                }

                // Hint arrow overlay
                if (snapshot.hintFrom.isValid() && snapshot.hintTo.isValid()) {
                    val fromCenter = squareCenter(snapshot.hintFrom, cell)
                    val toCenter = squareCenter(snapshot.hintTo, cell)
                    drawArrow(fromCenter, toCenter, cell, Color(0xCC36B37E))
                }
            }

            // Small floating Book Move popup badge above the destination square of a played book move!
            if (snapshot.bookPopupSquare.isValid() && bookPopScale.value > 0.05f) {
                val sq = snapshot.bookPopupSquare
                val col = if (snapshot.isFlipped) 7 - sq.file else sq.file
                val row = if (snapshot.isFlipped) sq.rank else 7 - sq.rank
                val badgeSizeDp = (sqDp * 0.50f).coerceIn(18.dp, 26.dp)
                val xPx = (col * sqPx + sqPx * 0.60f).coerceIn(4f, boardSizePx - sqPx * 0.42f)
                val yPx = (row * sqPx - sqPx * 0.18f).coerceAtLeast(2f)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                        .scale(bookPopScale.value)
                        .size(badgeSizeDp)
                        .shadow(3.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFFFFF8EB))
                        .border(1.4.dp, GoldAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = "Book Move",
                        tint = GoldAccent,
                        modifier = Modifier.size(badgeSizeDp * 0.62f)
                    )
                }
            }

            // Floating dragged piece slightly enlarged under finger (guaranteed cleared on pointer up/cancel)
            val dpPiece = draggingPiece
            if (draggingFrom.isValid() && dpPiece != null) {
                val floatSizeDp = sqDp * 1.18f
                ChessPieceIcon(
                    piece = dpPiece,
                    style = pieceStyle,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (dragPos.x - (sqPx * 0.59f)).roundToInt(),
                                y = (dragPos.y - (sqPx * 0.85f)).roundToInt()
                            )
                        }
                        .size(floatSizeDp)
                )
            }
        }
    }
}

private fun DrawScope.drawPieceNormalized(piece: Piece, style: PieceStyle) {
    drawChessPieceAt100(piece, style)
}

private fun DrawScope.drawArrow(from: Offset, to: Offset, cell: Float, arrowColor: Color) {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val angle = atan2(dy, dx)
    val headLen = cell * 0.34f
    val shaftEnd = Offset(
        to.x - cos(angle) * (headLen * 0.65f),
        to.y - sin(angle) * (headLen * 0.65f)
    )
    drawLine(
        color = arrowColor,
        start = from,
        end = shaftEnd,
        strokeWidth = cell * 0.14f,
        cap = StrokeCap.Round
    )
    val arrowHead = Path().apply {
        moveTo(to.x, to.y)
        lineTo(
            to.x - cos(angle - 0.55f) * headLen,
            to.y - sin(angle - 0.55f) * headLen
        )
        lineTo(
            to.x - cos(angle + 0.55f) * headLen,
            to.y - sin(angle + 0.55f) * headLen
        )
        close()
    }
    drawPath(arrowHead, color = arrowColor)
}
