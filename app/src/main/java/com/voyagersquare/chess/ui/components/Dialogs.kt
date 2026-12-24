package com.voyagersquare.chess.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyagersquare.chess.i18n.AppLanguage
import com.voyagersquare.chess.i18n.LocalStrings
import com.voyagersquare.chess.model.BoardTheme
import com.voyagersquare.chess.model.GameSettings
import com.voyagersquare.chess.model.GameStatus
import com.voyagersquare.chess.model.Piece
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceStyle
import com.voyagersquare.chess.model.PieceType
import com.voyagersquare.chess.ui.theme.DangerRed
import com.voyagersquare.chess.ui.theme.ErrorBgLight
import com.voyagersquare.chess.ui.theme.GoldAccent
import com.voyagersquare.chess.ui.theme.GoldSoft
import com.voyagersquare.chess.ui.theme.IvoryText
import com.voyagersquare.chess.ui.theme.MutedText
import com.voyagersquare.chess.ui.theme.SurfaceBorder
import com.voyagersquare.chess.ui.theme.SurfaceCard
import com.voyagersquare.chess.ui.theme.SurfaceCardAlt
import com.voyagersquare.chess.ui.theme.WinGreen

/**
 * Reliable Android clipboard text reader for Honor X8 / MagicOS and Android 7–15.
 */
fun readClipboardText(context: Context): String {
    return try {
        val mgr = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
        val clip = mgr.primaryClip ?: return ""
        if (clip.itemCount <= 0) return ""
        val item = clip.getItemAt(0)
        val raw = item.text?.toString()
            ?: item.coerceToText(context)?.toString()
            ?: ""
        raw.replace("\uFEFF", "").replace("\u00A0", " ").trim()
    } catch (_: Throwable) {
        ""
    }
}

@Composable
fun PromotionDialog(
    color: PieceColor,
    pieceStyle: PieceStyle = PieceStyle.CLASSIC,
    onSelect: (PieceType) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(s.promotionTitle, color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(s.promotionPrompt, color = MutedText, fontSize = 13.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    PieceType.PROMOTION_PIECES.forEach { pt ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceCardAlt)
                                .border(1.dp, SurfaceBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelect(pt) }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Box(modifier = Modifier.size(46.dp)) {
                                ChessPieceIcon(Piece(pt, color), style = pieceStyle)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(pt.croatianName, color = IvoryText, fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = MutedText)
            }
        }
    )
}

@Composable
fun GameOverDialog(
    status: GameStatus,
    pgn: String,
    onNewGame: () -> Unit,
    onReviewBoard: () -> Unit,
    onGoHome: () -> Unit,
    onCopyPgn: () -> Unit
) {
    val s = LocalStrings.current
    val accent = when (status.winner) {
        null -> GoldAccent
        else -> WinGreen
    }
    AlertDialog(
        onDismissRequest = onReviewBoard,
        containerColor = SurfaceCard,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = when (status.winner) {
                        PieceColor.WHITE -> "♔"
                        PieceColor.BLACK -> "♚"
                        null -> "½"
                    },
                    fontSize = 40.sp,
                    color = accent
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = status.title(),
                    color = IvoryText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = status.detail(),
                    color = MutedText,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                if (pgn.isNotBlank()) {
                    OutlinedButton(
                        onClick = onCopyPgn,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.copyPgn, color = GoldAccent)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onNewGame,
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White)
            ) {
                Text(s.newGame, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReviewBoard) {
                    Text(s.reviewBoard, color = IvoryText)
                }
                TextButton(onClick = onGoHome) {
                    Text(s.menu, color = MutedText)
                }
            }
        }
    )
}

@Composable
fun SettingsDialog(
    settings: GameSettings,
    onUpdate: ((GameSettings) -> GameSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(s.settings, color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // Language selector (8 languages)
                Text(s.languageTitle, color = GoldAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                val langChunks = AppLanguage.entries.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    langChunks.forEach { rowLangs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowLangs.forEach { lang ->
                                val selected = settings.language == lang
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) GoldSoft else SurfaceCardAlt)
                                        .border(
                                            width = if (selected) 1.8.dp else 1.dp,
                                            color = if (selected) GoldAccent else SurfaceBorder,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onUpdate { it.copy(language = lang) } }
                                        .padding(vertical = 7.dp, horizontal = 6.dp)
                                ) {
                                    Text(lang.flag, fontSize = 13.sp)
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        lang.nativeName,
                                        color = if (selected) GoldAccent else IvoryText,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = SurfaceBorder)
                Spacer(Modifier.height(12.dp))

                Text(s.boardTheme, color = GoldAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoardTheme.entries.forEach { theme ->
                        val selected = settings.boardTheme == theme
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) GoldAccent else SurfaceBorder,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onUpdate { it.copy(boardTheme = theme) } }
                                .padding(6.dp)
                        ) {
                            Row {
                                Box(Modifier.size(16.dp).background(theme.lightSquare))
                                Box(Modifier.size(16.dp).background(theme.darkSquare))
                            }
                            Row {
                                Box(Modifier.size(16.dp).background(theme.darkSquare))
                                Box(Modifier.size(16.dp).background(theme.lightSquare))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                theme.title.substringBefore(" "),
                                color = if (selected) IvoryText else MutedText,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(s.pieceDesign, color = GoldAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                val pieceChunks = PieceStyle.entries.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pieceChunks.forEach { rowStyles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowStyles.forEach { style ->
                                val selected = settings.pieceStyle == style
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) GoldSoft else SurfaceCardAlt)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) GoldAccent else SurfaceBorder,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onUpdate { it.copy(pieceStyle = style) } }
                                        .padding(vertical = 6.dp, horizontal = 4.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(settings.boardTheme.darkSquare)
                                                .padding(2.dp)
                                        ) {
                                            ChessPieceIcon(Piece(PieceType.KNIGHT, PieceColor.WHITE), style = style)
                                        }
                                        Spacer(Modifier.width(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(settings.boardTheme.lightSquare)
                                                .padding(2.dp)
                                        ) {
                                            ChessPieceIcon(Piece(PieceType.QUEEN, PieceColor.BLACK), style = style)
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        style.shortTitle,
                                        color = if (selected) GoldAccent else MutedText,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = SurfaceBorder)
                Spacer(Modifier.height(8.dp))

                SettingToggleRow(s.soundEffects, settings.soundEnabled) { v ->
                    onUpdate { it.copy(soundEnabled = v) }
                }
                SettingToggleRow(s.haptics, settings.hapticsEnabled) { v ->
                    onUpdate { it.copy(hapticsEnabled = v) }
                }
                SettingToggleRow(s.coordinates, settings.showCoordinates) { v ->
                    onUpdate { it.copy(showCoordinates = v) }
                }
                SettingToggleRow(s.showLegalMoves, settings.showLegalMoves) { v ->
                    onUpdate { it.copy(showLegalMoves = v) }
                }
                SettingToggleRow(s.showEvalBar, settings.showEvalBar) { v ->
                    onUpdate { it.copy(showEvalBar = v) }
                }
                SettingToggleRow(s.showBookMoves, settings.showBookMoves) { v ->
                    onUpdate { it.copy(showBookMoves = v) }
                }
                SettingToggleRow(s.autoFlip2p, settings.autoFlipIn2P) { v ->
                    onUpdate { it.copy(autoFlipIn2P = v) }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White)
            ) {
                Text(s.close, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = IvoryText, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = GoldAccent
            )
        )
    }
}

@Composable
fun FenPgnDialog(
    currentFen: String,
    currentPgn: String,
    onLoadFen: (String) -> Boolean,
    onLoadPgn: (String) -> Boolean,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var fenInput by remember(currentFen) { mutableStateOf(currentFen) }
    var pgnInput by remember(currentPgn) {
        mutableStateOf(if (currentPgn.trim().endsWith("*")) "" else currentPgn)
    }
    var inlineError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(s.loadFenPgn, color = IvoryText, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                inlineError?.let { err ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ErrorBgLight)
                            .border(1.dp, DangerRed, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(err, color = DangerRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }

                // --- FEN ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("FEN", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        s.clear,
                        color = MutedText,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable { fenInput = ""; inlineError = null }
                    )
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = fenInput,
                    onValueChange = { fenInput = it; inlineError = null },
                    placeholder = { Text("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 3
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(currentFen))
                            onToast(s.fenCopied)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.copyFen, fontSize = 11.sp, color = GoldAccent, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            if (onLoadFen(fenInput.trim())) {
                                onDismiss()
                            } else {
                                inlineError = s.invalidFen
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.loadFen, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val text = readClipboardText(context)
                        if (text.isEmpty()) {
                            inlineError = s.clipboardEmpty
                            return@OutlinedButton
                        }
                        fenInput = text
                        if (onLoadFen(text)) {
                            onDismiss()
                        } else {
                            inlineError = s.invalidFen
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📋 ${s.pasteAndLoadFen} (FEN)", fontSize = 12.sp, color = WinGreen, fontWeight = FontWeight.SemiBold)
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = SurfaceBorder)
                Spacer(Modifier.height(10.dp))

                // --- PGN ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("PGN", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        s.clear,
                        color = MutedText,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable { pgnInput = ""; inlineError = null }
                    )
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = pgnInput,
                    onValueChange = { pgnInput = it; inlineError = null },
                    placeholder = { Text("1. e4 e5 2. Nf3 Nc6 3. Bb5 a6 ...", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 5
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(currentPgn))
                            onToast(s.pgnCopied)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.copyPgn, fontSize = 11.sp, color = GoldAccent, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            if (onLoadPgn(pgnInput.trim())) {
                                onDismiss()
                            } else {
                                inlineError = s.invalidPgn
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.loadPgn, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val text = readClipboardText(context)
                        if (text.isEmpty()) {
                            inlineError = s.clipboardEmpty
                            return@OutlinedButton
                        }
                        pgnInput = text
                        if (onLoadPgn(text)) {
                            onDismiss()
                        } else {
                            inlineError = s.invalidPgn
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📋 ${s.pasteAndLoadPgn} (PGN)", fontSize = 12.sp, color = WinGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close, color = IvoryText)
            }
        }
    )
}

@Composable
fun CustomTimeDialog(
    initialMinutes: Int,
    initialIncrement: Int,
    minMinutes: Int = 0,
    noteText: String? = null,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    var minutes by remember { mutableStateOf(initialMinutes.coerceIn(minMinutes, 180)) }
    var increment by remember { mutableStateOf(initialIncrement.coerceIn(0, 60)) }
    var minText by remember { mutableStateOf(minutes.toString()) }
    var incText by remember { mutableStateOf(increment.toString()) }

    val previewLabel = if (minutes == 0 && increment == 0) s.unlimitedClock else "$minutes min + $increment s"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(s.customTimeTitle, color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(GoldSoft)
                        .border(1.dp, GoldAccent, RoundedCornerShape(10.dp))
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(previewLabel, color = GoldAccent, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }
                Spacer(Modifier.height(14.dp))
                Text("${s.minutesRange} ($minMinutes–180)", color = IvoryText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = {
                        val v = (minutes - 1).coerceAtLeast(minMinutes)
                        minutes = v; minText = v.toString()
                    }) { Text("−", color = IvoryText, fontWeight = FontWeight.Bold) }
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            minText = digits
                            digits.toIntOrNull()?.let { minutes = it.coerceIn(minMinutes, 180) }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        val v = (minutes + 1).coerceAtMost(180)
                        minutes = v; minText = v.toString()
                    }) { Text("+", color = IvoryText, fontWeight = FontWeight.Bold) }
                }
                Spacer(Modifier.height(12.dp))
                Text("${s.incrementRange} (0–60)", color = IvoryText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = {
                        val v = (increment - 1).coerceAtLeast(0)
                        increment = v; incText = v.toString()
                    }) { Text("−", color = IvoryText, fontWeight = FontWeight.Bold) }
                    OutlinedTextField(
                        value = incText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(2)
                            incText = digits
                            digits.toIntOrNull()?.let { increment = it.coerceIn(0, 60) }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        val v = (increment + 1).coerceAtMost(60)
                        increment = v; incText = v.toString()
                    }) { Text("+", color = IvoryText, fontWeight = FontWeight.Bold) }
                }
                if (!noteText.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(noteText, color = MutedText, fontSize = 11.5.sp, lineHeight = 16.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val m = (minText.toIntOrNull() ?: minutes).coerceIn(minMinutes, 180)
                    val sVal = (incText.toIntOrNull() ?: increment).coerceIn(0, 60)
                    onConfirm(m, sVal)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White)
            ) {
                Text(s.apply, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = MutedText)
            }
        }
    )
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmText: String,
    confirmColor: Color = GoldAccent,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = { Text(title, color = IvoryText, fontWeight = FontWeight.Bold) },
        text = { Text(message, color = MutedText, fontSize = 14.sp) },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = confirmColor, contentColor = Color.White)
            ) {
                Text(confirmText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = MutedText)
            }
        }
    )
}
