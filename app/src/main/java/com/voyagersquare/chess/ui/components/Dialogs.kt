package com.voyagersquare.chess.ui.components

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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyagersquare.chess.model.BoardTheme
import com.voyagersquare.chess.model.GameSettings
import com.voyagersquare.chess.model.GameStatus
import com.voyagersquare.chess.model.Piece
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceStyle
import com.voyagersquare.chess.model.PieceType
import com.voyagersquare.chess.ui.theme.GoldAccent
import com.voyagersquare.chess.ui.theme.IvoryText
import com.voyagersquare.chess.ui.theme.MutedText
import com.voyagersquare.chess.ui.theme.ObsidianBg
import com.voyagersquare.chess.ui.theme.SurfaceBorder
import com.voyagersquare.chess.ui.theme.SurfaceCard
import com.voyagersquare.chess.ui.theme.SurfaceCardAlt
import com.voyagersquare.chess.ui.theme.WinGreen

@Composable
fun PromotionDialog(
    color: PieceColor,
    pieceStyle: PieceStyle = PieceStyle.CLASSIC,
    onSelect: (PieceType) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(
                "Promocija pješaka",
                color = IvoryText,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Odaberi figuru u koju želiš pretvoriti pješaka:",
                    color = MutedText,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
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
                Text("Odustani", color = MutedText)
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
                        Text("Kopiraj PGN zapis", color = GoldAccent)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onNewGame,
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg)
            ) {
                Text("Nova partija", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReviewBoard) {
                    Text("Pregled", color = IvoryText)
                }
                TextButton(onClick = onGoHome) {
                    Text("Izbornik", color = MutedText)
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
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text("Postavke", color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Tema ploče", color = GoldAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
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
                Text("Dizajn figura (6 stilova)", color = GoldAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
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
                                        .background(if (selected) Color(0xFFFAF0DA) else SurfaceCardAlt)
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

                SettingToggleRow("Zvučni efekti", settings.soundEnabled) { v ->
                    onUpdate { it.copy(soundEnabled = v) }
                }
                SettingToggleRow("Vibracija (haptika)", settings.hapticsEnabled) { v ->
                    onUpdate { it.copy(hapticsEnabled = v) }
                }
                SettingToggleRow("Koordinate (a–h, 1–8)", settings.showCoordinates) { v ->
                    onUpdate { it.copy(showCoordinates = v) }
                }
                SettingToggleRow("Prikaži legalne poteze", settings.showLegalMoves) { v ->
                    onUpdate { it.copy(showLegalMoves = v) }
                }
                SettingToggleRow("Traka procjene pozicije", settings.showEvalBar) { v ->
                    onUpdate { it.copy(showEvalBar = v) }
                }
                SettingToggleRow("Automatsko okretanje (2 igrača)", settings.autoFlipIn2P) { v ->
                    onUpdate { it.copy(autoFlipIn2P = v) }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White)
            ) {
                Text("Zatvori", fontWeight = FontWeight.Bold)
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
        Text(label, color = IvoryText, fontSize = 14.sp)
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
    onLoadFen: (String) -> Unit,
    onLoadPgn: (String) -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var fenInput by remember { mutableStateOf(currentFen) }
    var pgnInput by remember { mutableStateOf(currentPgn) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text("FEN / PGN", color = IvoryText, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Pozicija (FEN)", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = fenInput,
                    onValueChange = { fenInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 3
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(currentFen))
                            onToast("FEN kopiran u međuspremnik.")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Kopiraj FEN", fontSize = 12.sp, color = GoldAccent)
                    }
                    Button(
                        onClick = {
                            onLoadFen(fenInput.trim())
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Učitaj FEN", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = SurfaceBorder)
                Spacer(Modifier.height(10.dp))
                Text("Zapis partije (PGN)", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = pgnInput,
                    onValueChange = { pgnInput = it },
                    placeholder = { Text("Zalijepi PGN zapis ovdje...", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 5
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(currentPgn))
                            onToast("PGN kopiran u međuspremnik.")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Kopiraj PGN", fontSize = 12.sp, color = GoldAccent)
                    }
                    Button(
                        onClick = {
                            onLoadPgn(pgnInput.trim())
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Učitaj PGN", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Zatvori", color = IvoryText)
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
    var minutes by remember { mutableStateOf(initialMinutes.coerceIn(minMinutes, 180)) }
    var increment by remember { mutableStateOf(initialIncrement.coerceIn(0, 60)) }
    var minText by remember { mutableStateOf(minutes.toString()) }
    var incText by remember { mutableStateOf(increment.toString()) }

    val previewLabel = if (minutes == 0 && increment == 0) "Bez sata (neograničeno)" else "$minutes min + $increment s"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text("Ručno podešavanje vremena", color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFAF0DA))
                        .border(1.dp, GoldAccent, RoundedCornerShape(10.dp))
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(previewLabel, color = GoldAccent, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }
                Spacer(Modifier.height(14.dp))
                Text("Minute po igraču ($minMinutes–180)", color = IvoryText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                Text("Dodatak po potezu u sekundama (0–60)", color = IvoryText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                    val s = (incText.toIntOrNull() ?: increment).coerceIn(0, 60)
                    onConfirm(m, s)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White)
            ) {
                Text("Primijeni", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Odustani", color = MutedText)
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
                Text("Odustani", color = MutedText)
            }
        }
    )
}
