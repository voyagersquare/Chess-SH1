package com.voyagersquare.chess.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.voyagersquare.chess.model.Piece
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceStyle
import com.voyagersquare.chess.model.PieceType

/**
 * Renders crisp, DPI-independent chess pieces in 6 distinct selectable design styles:
 * CLASSIC (Staunton), ROYAL_GOLD, MARBLE, NEON (glowing cyber outlines),
 * MINIMAL (custom geometric Scandinavian silhouettes), and MEDALLION (embossed discs).
 */
@Composable
fun ChessPieceIcon(
    piece: Piece,
    style: PieceStyle = PieceStyle.CLASSIC,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val scaleFactor = minOf(size.width, size.height) / 100f
        val offsetX = (size.width - 100f * scaleFactor) / 2f
        val offsetY = (size.height - 100f * scaleFactor) / 2f

        drawContext.canvas.save()
        drawContext.canvas.translate(offsetX, offsetY)
        scale(scaleFactor, scaleFactor, pivot = Offset.Zero) {
            drawChessPieceAt100(piece, style)
        }
        drawContext.canvas.restore()
    }
}

fun DrawScope.drawChessPieceAt100(piece: Piece, style: PieceStyle = PieceStyle.CLASSIC) {
    val isWhite = piece.color == PieceColor.WHITE
    val fill = if (isWhite) style.whiteFill else style.blackFill
    val outline = if (isWhite) style.whiteOutline else style.blackOutline
    val detail = if (isWhite) style.whiteDetail else style.blackDetail
    val shadow = if (isWhite) style.whiteShadow else style.blackShadow
    val sw = style.strokeWidth

    when (style) {
        PieceStyle.MEDALLION -> drawMedallionPiece(piece, fill, outline, detail, shadow)
        PieceStyle.MINIMAL -> drawMinimalPiece(piece.type, fill, outline, detail)
        PieceStyle.NEON -> drawNeonPiece(piece.type, fill, outline, detail, sw)
        else -> drawStauntonPiece(piece.type, fill, outline, detail, shadow, sw)
    }
}

private fun DrawScope.drawMedallionPiece(
    piece: Piece,
    fill: Color,
    outline: Color,
    detail: Color,
    shadow: Color
) {
    // Outer drop shadow
    drawCircle(color = Color(0x55000000), radius = 43f, center = Offset(50f, 52.5f))
    // Main disc
    drawCircle(color = fill, radius = 42f, center = Offset(50f, 50f))
    // Subtle lower shading crescent
    drawCircle(color = shadow, radius = 37f, center = Offset(50f, 51f))
    drawCircle(color = fill, radius = 36f, center = Offset(50f, 49f))
    // Double rim
    drawCircle(color = outline, radius = 42f, center = Offset(50f, 50f), style = Stroke(width = 4.2f))
    drawCircle(color = outline.copy(alpha = 0.55f), radius = 35f, center = Offset(50f, 50f), style = Stroke(width = 1.8f))

    // Classic serif glyph inside medallion
    val glyph = piece.type.unicodeBlack
    val paint = Paint().apply {
        color = detail.toArgb()
        textSize = 54f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.SERIF
        isAntiAlias = true
    }
    val textY = 50f - (paint.descent() + paint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText(glyph, 50f, textY, paint)
}

private fun DrawScope.drawNeonPiece(
    type: PieceType,
    fill: Color,
    outline: Color,
    detail: Color,
    sw: Float
) {
    // Soft outer glow layer first
    drawStauntonPiece(
        type = type,
        fill = Color.Transparent,
        outline = outline.copy(alpha = 0.30f),
        detail = Color.Transparent,
        shadow = Color.Transparent,
        sw = sw + 5.5f
    )
    // Crisp bright neon body + detail
    drawStauntonPiece(
        type = type,
        fill = fill,
        outline = outline,
        detail = detail,
        shadow = fill,
        sw = sw
    )
}

private fun DrawScope.drawMinimalPiece(
    type: PieceType,
    fill: Color,
    outline: Color,
    accent: Color
) {
    val stroke = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Clean geometric pedestal used across all pieces
    fun drawBase() {
        drawRoundRect(
            color = fill,
            topLeft = Offset(22f, 76f),
            size = Size(56f, 11f),
            cornerRadius = CornerRadius(5f, 5f)
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(22f, 76f),
            size = Size(56f, 11f),
            cornerRadius = CornerRadius(5f, 5f),
            style = stroke
        )
    }

    when (type) {
        PieceType.PAWN -> {
            val body = Path().apply {
                moveTo(32f, 76f); lineTo(44f, 44f); lineTo(56f, 44f); lineTo(68f, 76f); close()
            }
            drawPath(body, fill)
            drawPath(body, outline, style = stroke)
            drawCircle(fill, 15f, Offset(50f, 30f))
            drawCircle(outline, 15f, Offset(50f, 30f), style = stroke)
            drawBase()
        }
        PieceType.ROOK -> {
            val tower = Path().apply {
                moveTo(28f, 76f); lineTo(32f, 34f); lineTo(24f, 34f); lineTo(24f, 18f)
                lineTo(36f, 18f); lineTo(36f, 26f); lineTo(44f, 26f); lineTo(44f, 18f)
                lineTo(56f, 18f); lineTo(56f, 26f); lineTo(64f, 26f); lineTo(64f, 18f)
                lineTo(76f, 18f); lineTo(76f, 34f); lineTo(68f, 34f); lineTo(72f, 76f); close()
            }
            drawPath(tower, fill)
            drawPath(tower, outline, style = stroke)
            drawLine(accent.copy(alpha = 0.5f), Offset(32f, 42f), Offset(68f, 42f), 2.4f, StrokeCap.Round)
            drawBase()
        }
        PieceType.KNIGHT -> {
            val head = Path().apply {
                moveTo(28f, 76f); lineTo(32f, 48f); lineTo(20f, 46f); lineTo(32f, 22f)
                lineTo(48f, 14f); lineTo(58f, 14f); lineTo(70f, 28f); lineTo(68f, 76f); close()
            }
            drawPath(head, fill)
            drawPath(head, outline, style = stroke)
            drawCircle(accent, 3.2f, Offset(40f, 29f))
            drawBase()
        }
        PieceType.BISHOP -> {
            val stem = Path().apply {
                moveTo(30f, 76f); lineTo(42f, 52f); lineTo(58f, 52f); lineTo(70f, 76f); close()
            }
            drawPath(stem, fill)
            drawPath(stem, outline, style = stroke)
            val diamond = Path().apply {
                moveTo(50f, 14f); lineTo(69f, 36f); lineTo(50f, 56f); lineTo(31f, 36f); close()
            }
            drawPath(diamond, fill)
            drawPath(diamond, outline, style = stroke)
            drawLine(accent, Offset(50f, 28f), Offset(50f, 42f), 3f, StrokeCap.Round)
            drawLine(accent, Offset(43f, 35f), Offset(57f, 35f), 3f, StrokeCap.Round)
            drawBase()
        }
        PieceType.QUEEN -> {
            val crown = Path().apply {
                moveTo(28f, 76f); lineTo(18f, 28f); lineTo(36f, 46f); lineTo(50f, 18f)
                lineTo(64f, 46f); lineTo(82f, 28f); lineTo(72f, 76f); close()
            }
            drawPath(crown, fill)
            drawPath(crown, outline, style = stroke)
            listOf(Offset(18f, 25f), Offset(50f, 14f), Offset(82f, 25f)).forEach {
                drawCircle(fill, 4.5f, it)
                drawCircle(outline, 4.5f, it, style = stroke)
            }
            drawBase()
        }
        PieceType.KING -> {
            val body = Path().apply {
                moveTo(26f, 76f); lineTo(20f, 36f); lineTo(50f, 26f); lineTo(80f, 36f); lineTo(74f, 76f); close()
            }
            drawPath(body, fill)
            drawPath(body, outline, style = stroke)
            drawLine(outline, Offset(50f, 8f), Offset(50f, 28f), 5.5f, StrokeCap.Round)
            drawLine(outline, Offset(40f, 16f), Offset(60f, 16f), 5.5f, StrokeCap.Round)
            drawLine(accent.copy(alpha = 0.7f), Offset(50f, 36f), Offset(50f, 68f), 2.5f, StrokeCap.Round)
            drawBase()
        }
    }
}

private fun DrawScope.drawStauntonPiece(
    type: PieceType,
    fill: Color,
    outline: Color,
    detail: Color,
    shadow: Color,
    sw: Float
) {
    when (type) {
        PieceType.PAWN -> drawPawn(fill, outline, shadow, sw)
        PieceType.ROOK -> drawRook(fill, outline, detail, shadow, sw)
        PieceType.KNIGHT -> drawKnight(fill, outline, detail, shadow, sw)
        PieceType.BISHOP -> drawBishop(fill, outline, detail, shadow, sw)
        PieceType.QUEEN -> drawQueen(fill, outline, detail, shadow, sw)
        PieceType.KING -> drawKing(fill, outline, detail, shadow, sw)
    }
}

private fun DrawScope.drawPawn(fill: Color, outline: Color, shadow: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val body = Path().apply {
        moveTo(26f, 87f)
        lineTo(74f, 87f)
        cubicTo(74f, 75f, 65f, 69f, 59f, 64f)
        lineTo(56f, 47f)
        lineTo(62f, 44f)
        lineTo(58f, 40f)
        lineTo(42f, 40f)
        lineTo(38f, 44f)
        lineTo(44f, 47f)
        lineTo(41f, 64f)
        cubicTo(35f, 69f, 26f, 75f, 26f, 87f)
        close()
    }
    drawPath(body, color = fill)
    if (shadow.alpha > 0f) {
        drawRoundRect(
            color = shadow,
            topLeft = Offset(28f, 80f),
            size = Size(44f, 6f),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }
    drawPath(body, color = outline, style = stroke)
    drawCircle(color = fill, radius = 14.5f, center = Offset(50f, 27f))
    drawCircle(color = outline, radius = 14.5f, center = Offset(50f, 27f), style = stroke)
}

private fun DrawScope.drawRook(fill: Color, outline: Color, detail: Color, shadow: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path = Path().apply {
        moveTo(21f, 87f); lineTo(79f, 87f); lineTo(79f, 77f); lineTo(70f, 70f)
        lineTo(66f, 37f); lineTo(76f, 30f); lineTo(76f, 16f); lineTo(65f, 16f)
        lineTo(65f, 23f); lineTo(56f, 23f); lineTo(56f, 16f); lineTo(44f, 16f)
        lineTo(44f, 23f); lineTo(35f, 23f); lineTo(35f, 16f); lineTo(24f, 16f)
        lineTo(24f, 30f); lineTo(34f, 37f); lineTo(30f, 70f); lineTo(21f, 77f)
        close()
    }
    drawPath(path, color = fill)
    if (shadow.alpha > 0f) drawRect(color = shadow, topLeft = Offset(23f, 79f), size = Size(54f, 7f))
    drawPath(path, color = outline, style = stroke)
    if (detail.alpha > 0f) {
        drawLine(detail, Offset(34f, 37f), Offset(66f, 37f), strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawLine(detail, Offset(30f, 70f), Offset(70f, 70f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawKnight(fill: Color, outline: Color, detail: Color, shadow: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path = Path().apply {
        moveTo(22f, 87f); lineTo(78f, 87f); lineTo(78f, 77f)
        cubicTo(78f, 71f, 71f, 67f, 68f, 62f)
        cubicTo(68f, 47f, 74f, 33f, 66f, 21f)
        cubicTo(62f, 16f, 54f, 14f, 48f, 15f)
        lineTo(43f, 10f); lineTo(39f, 18f)
        cubicTo(33f, 20f, 26f, 26f, 23f, 33f)
        lineTo(17f, 44f)
        cubicTo(16f, 48f, 19f, 53f, 24f, 53f)
        lineTo(33f, 50f)
        cubicTo(37f, 49f, 41f, 47f, 44f, 48f)
        cubicTo(40f, 55f, 31f, 61f, 27f, 70f)
        lineTo(22f, 77f); close()
    }
    drawPath(path, color = fill)
    if (shadow.alpha > 0f) drawRect(color = shadow, topLeft = Offset(24f, 79f), size = Size(52f, 7f))
    drawPath(path, color = outline, style = stroke)
    if (detail.alpha > 0f) {
        drawCircle(color = detail, radius = 3f, center = Offset(34f, 31f))
        drawCircle(color = detail, radius = 1.9f, center = Offset(23.5f, 45.5f))
        val mane = Path().apply {
            moveTo(54f, 19f)
            cubicTo(65f, 28f, 63f, 48f, 60f, 62f)
        }
        drawPath(mane, color = detail, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
        drawLine(detail, Offset(25f, 76f), Offset(75f, 76f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawBishop(fill: Color, outline: Color, detail: Color, shadow: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val base = Path().apply {
        moveTo(22f, 87f); lineTo(78f, 87f); lineTo(75f, 76f)
        lineTo(62f, 69f); lineTo(59f, 59f); lineTo(41f, 59f)
        lineTo(38f, 69f); lineTo(25f, 76f); close()
    }
    drawPath(base, color = fill)
    if (shadow.alpha > 0f) drawRect(color = shadow, topLeft = Offset(24f, 80f), size = Size(52f, 6f))
    drawPath(base, color = outline, style = stroke)

    val mitre = Path().apply {
        moveTo(50f, 18f)
        cubicTo(68f, 30f, 72f, 49f, 59f, 59f)
        lineTo(41f, 59f)
        cubicTo(28f, 49f, 32f, 30f, 50f, 18f); close()
    }
    drawPath(mitre, color = fill)
    drawPath(mitre, color = outline, style = stroke)
    drawCircle(color = fill, radius = 5.5f, center = Offset(50f, 13.5f))
    drawCircle(color = outline, radius = 5.5f, center = Offset(50f, 13.5f), style = stroke)
    if (detail.alpha > 0f) {
        drawLine(detail, Offset(54f, 30f), Offset(44f, 44f), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(detail, Offset(44f, 49f), Offset(56f, 49f), strokeWidth = 2.6f, cap = StrokeCap.Round)
        drawLine(detail, Offset(38f, 69f), Offset(62f, 69f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawQueen(fill: Color, outline: Color, detail: Color, shadow: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val crown = Path().apply {
        moveTo(24f, 87f); lineTo(76f, 87f); lineTo(74f, 73f)
        lineTo(85f, 31f); lineTo(66f, 50f); lineTo(67f, 22f)
        lineTo(54f, 46f); lineTo(50f, 17f); lineTo(46f, 46f)
        lineTo(33f, 22f); lineTo(34f, 50f); lineTo(15f, 31f)
        lineTo(26f, 73f); close()
    }
    drawPath(crown, color = fill)
    if (shadow.alpha > 0f) drawRect(color = shadow, topLeft = Offset(25f, 80f), size = Size(50f, 6f))
    drawPath(crown, color = outline, style = stroke)
    listOf(
        Offset(14f, 27f), Offset(32f, 18f), Offset(50f, 13f),
        Offset(68f, 18f), Offset(86f, 27f)
    ).forEach { pt ->
        drawCircle(color = fill, radius = 5f, center = pt)
        drawCircle(color = outline, radius = 5f, center = pt, style = Stroke(width = 2.6f))
    }
    if (detail.alpha > 0f) {
        drawLine(detail, Offset(26f, 73f), Offset(74f, 73f), strokeWidth = 2.8f, cap = StrokeCap.Round)
        drawLine(detail, Offset(29f, 66f), Offset(71f, 66f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawKing(fill: Color, outline: Color, detail: Color, shadow: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(outline, Offset(50f, 7f), Offset(50f, 24f), strokeWidth = 5.5f, cap = StrokeCap.Round)
    drawLine(outline, Offset(41f, 14f), Offset(59f, 14f), strokeWidth = 5.5f, cap = StrokeCap.Round)
    if (fill.alpha > 0f) {
        drawLine(fill, Offset(50f, 8.5f), Offset(50f, 22f), strokeWidth = 2.2f, cap = StrokeCap.Round)
        drawLine(fill, Offset(42.5f, 14f), Offset(57.5f, 14f), strokeWidth = 2.2f, cap = StrokeCap.Round)
    }
    val lobes = Path().apply {
        moveTo(28f, 70f)
        cubicTo(12f, 52f, 14f, 30f, 34f, 32f)
        cubicTo(42f, 33f, 47f, 40f, 50f, 44f)
        cubicTo(53f, 40f, 58f, 33f, 66f, 32f)
        cubicTo(86f, 30f, 88f, 52f, 72f, 70f); close()
    }
    drawPath(lobes, color = fill)
    drawPath(lobes, color = outline, style = stroke)

    val base = Path().apply {
        moveTo(24f, 87f); lineTo(76f, 87f); lineTo(75f, 74f)
        lineTo(72f, 68f); lineTo(28f, 68f); lineTo(25f, 74f); close()
    }
    drawPath(base, color = fill)
    if (shadow.alpha > 0f) drawRect(color = shadow, topLeft = Offset(26f, 80f), size = Size(48f, 6f))
    drawPath(base, color = outline, style = stroke)
    if (detail.alpha > 0f) {
        drawLine(detail, Offset(50f, 24f), Offset(50f, 68f), strokeWidth = 2.5f, cap = StrokeCap.Round)
        drawLine(detail, Offset(28f, 74f), Offset(72f, 74f), strokeWidth = 2.5f, cap = StrokeCap.Round)
        drawOval(color = fill, topLeft = Offset(42f, 25f), size = Size(16f, 14f))
        drawOval(color = outline, topLeft = Offset(42f, 25f), size = Size(16f, 14f), style = Stroke(width = 2.6f))
    }
}
