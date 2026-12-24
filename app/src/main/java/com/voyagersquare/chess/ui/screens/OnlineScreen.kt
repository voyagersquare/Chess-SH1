package com.voyagersquare.chess.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyagersquare.chess.model.GameSettings
import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.Piece
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.online.LichessClient
import com.voyagersquare.chess.ui.components.ChessBoardView
import com.voyagersquare.chess.ui.components.ConfirmActionDialog
import com.voyagersquare.chess.ui.components.CustomTimeDialog
import com.voyagersquare.chess.ui.components.HoldRepeatActionButton
import com.voyagersquare.chess.ui.components.PromotionDialog
import com.voyagersquare.chess.ui.theme.DangerRed
import com.voyagersquare.chess.ui.theme.ErrorBgLight
import com.voyagersquare.chess.ui.theme.GoldAccent
import com.voyagersquare.chess.ui.theme.GoldSoft
import com.voyagersquare.chess.ui.theme.IvoryText
import com.voyagersquare.chess.ui.theme.MutedText
import com.voyagersquare.chess.ui.theme.ObsidianBg
import com.voyagersquare.chess.ui.theme.SurfaceBorder
import com.voyagersquare.chess.ui.theme.SurfaceCard
import com.voyagersquare.chess.ui.theme.SurfaceCardAlt
import com.voyagersquare.chess.ui.theme.WinGreen
import com.voyagersquare.chess.viewmodel.OnlineTimeOption
import com.voyagersquare.chess.viewmodel.OnlineUiState
import com.voyagersquare.chess.viewmodel.OnlineViewModel

@Composable
fun OnlineScreen(
    state: OnlineUiState,
    settings: GameSettings,
    vm: OnlineViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    var showResignDialog by remember { mutableStateOf(false) }
    var showCustomTime by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = {
                    if (state.activeGameId != null && state.isGameFinished) {
                        vm.leaveOnlineGame()
                    } else if (state.activeGameId != null) {
                        onBack()
                    } else {
                        onBack()
                    }
                }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Natrag", tint = IvoryText)
                }
                Column {
                    Text(
                        text = if (state.activeGameId != null) "Online partija • Lichess" else "Igraj online (Lichess.org)",
                        color = IvoryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (state.activeGameId != null) "Poštena igra: Stockfish isključen" else "Besplatni server • bez reklama • uživo",
                        color = if (state.activeGameId != null) WinGreen else MutedText,
                        fontSize = 11.sp
                    )
                }
            }
            Row {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Postavke", tint = IvoryText)
                }
                if (state.isConnected && state.activeGameId == null) {
                    IconButton(onClick = vm::disconnect) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Odjava", tint = DangerRed)
                    }
                }
            }
        }

        // Messages
        state.errorMessage?.let { err ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ErrorBgLight)
                    .border(1.dp, DangerRed, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(err, color = DangerRed, fontSize = 12.sp)
            }
        }
        state.statusMessage?.let { info ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceCardAlt)
                    .border(1.dp, GoldAccent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(info, color = GoldAccent, fontSize = 12.sp)
            }
        }

        // Incoming challenge banner
        state.incomingChallenge?.let { ch ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(GoldSoft)
                    .border(1.dp, GoldAccent, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Izazov od ${ch.fromName}!", color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = vm::dismissIncomingChallenge) {
                        Text("Ne", fontSize = 12.sp, color = MutedText)
                    }
                    Button(
                        onClick = vm::acceptIncomingChallenge,
                        colors = ButtonDefaults.buttonColors(containerColor = WinGreen, contentColor = Color.White)
                    ) {
                        Text("Prihvati", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        when {
            !state.isConnected -> OnlineConnectView(
                state = state,
                onTokenChanged = vm::onTokenInputChanged,
                onConnect = { vm.connectWithToken() },
                onOpenTokenPage = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LichessClient.TOKEN_CREATE_URL)))
                    }
                }
            )
            state.activeGameId != null -> OnlineGameView(
                state = state,
                settings = settings,
                vm = vm,
                onResignClick = { showResignDialog = true }
            )
            else -> OnlineLobbyView(
                state = state,
                vm = vm,
                onOpenCustomTime = { showCustomTime = true }
            )
        }
    }

    state.pendingPromotion?.let { pending ->
        PromotionDialog(
            color = pending.color,
            pieceStyle = settings.pieceStyle,
            onSelect = vm::completePromotion,
            onDismiss = vm::cancelPromotion
        )
    }

    if (showCustomTime) {
        CustomTimeDialog(
            initialMinutes = state.customTime.safeMinutes.coerceAtLeast(1),
            initialIncrement = state.customTime.safeIncrement,
            minMinutes = 1,
            noteText = "Lichess brza igra (seek) putem Board API-ja zahtijeva ukupno ≥ 8 min (npr. 8+0, 10+0, 15+10). Izazov prijatelja i Lichess AI prihvaćaju bilo koje ručno vrijeme (1–180 min).",
            onConfirm = { m, s -> vm.setCustomTime(m, s) },
            onDismiss = { showCustomTime = false }
        )
    }

    if (showResignDialog) {
        val abortMode = state.moveHistory.size < 2
        ConfirmActionDialog(
            title = if (abortMode) "Prekinuti partiju?" else "Predati online partiju?",
            message = if (abortMode) "Partija će biti prekinuta bez gubitka bodova." else "Predaja odmah završava partiju pobjedom protivnika.",
            confirmText = if (abortMode) "Prekini" else "Predaj",
            confirmColor = DangerRed,
            onConfirm = vm::resignOrAbort,
            onDismiss = { showResignDialog = false }
        )
    }
}

@Composable
private fun OnlineConnectView(
    state: OnlineUiState,
    onTokenChanged: (String) -> Unit,
    onConnect: () -> Unit,
    onOpenTokenPage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCard)
                .border(1.dp, SurfaceBorder, RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Public, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(10.dp))
                Text("Besplatno igranje na Lichess.org", color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Lichess.org je najveći besplatni šahovski server na svijetu — bez reklama i pretplata, sa službenim Board API-jem i milijunima igrača 24/7.",
                color = MutedText,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "1. Otvori Lichess stranicu i napravi besplatni token (dozvola 'board:play' je već odabrana).\n" +
                    "2. Kopiraj token i zalijepi ga ispod.\n" +
                    "3. Token se sprema samo na tvom mobitelu.",
                color = IvoryText.copy(alpha = 0.9f),
                fontSize = 12.5.sp,
                lineHeight = 19.sp
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onOpenTokenPage,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("1. Dohvati besplatni Lichess token", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state.tokenInput,
                onValueChange = onTokenChanged,
                label = { Text("Lichess API token (lip_...)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onConnect,
                enabled = !state.isConnecting,
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                if (state.isConnecting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("2. Poveži se s Lichessom", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceCardAlt)
                .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Text("Alternativni besplatni server: FICS", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Postoji i Free Internet Chess Server (freechess.org) koji radi od 1995. i dopušta igru kao gost bez računa, ali koristi stariji telnet protokol. Lichess.org je puno moderniji, sigurniji (HTTPS) i podržava sve naše varijante.",
                color = MutedText,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun OnlineLobbyView(
    state: OnlineUiState,
    vm: OnlineViewModel,
    onOpenCustomTime: () -> Unit
) {
    val acc = state.account
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile card
        if (acc != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceCard)
                    .border(1.dp, SurfaceBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text("✓ ${acc.username}", color = WinGreen, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    RatingPill("Rapid", acc.rapidRating)
                    RatingPill("Blitz", acc.blitzRating)
                    RatingPill("Klasični", acc.classicalRating)
                }
            }
        }

        // Options card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCard)
                .border(1.dp, SurfaceBorder, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Text("Varijanta", color = MutedText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameVariant.entries.forEach { v ->
                    val sel = state.selectedVariant == v
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) GoldSoft else SurfaceCardAlt)
                            .border(if (sel) 1.5.dp else 1.dp, if (sel) GoldAccent else SurfaceBorder, RoundedCornerShape(10.dp))
                            .clickable { vm.selectVariant(v) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(v.shortTitle, color = if (sel) GoldAccent else IvoryText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Tempo (seek: 8+0 i sporije • prijatelj/AI: ručno 1–180 min)", color = MutedText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OnlineTimeOption.entries.forEach { t ->
                    val sel = state.selectedTime == t
                    val isCustom = t == OnlineTimeOption.CUSTOM
                    val chipText = if (isCustom) {
                        val m = state.customTime.safeMinutes.coerceAtLeast(1)
                        val s = state.customTime.safeIncrement
                        "Ručno: $m+$s"
                    } else {
                        t.label
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) GoldSoft else SurfaceCardAlt)
                            .border(if (sel) 1.5.dp else 1.dp, if (sel) GoldAccent else SurfaceBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                if (isCustom) onOpenCustomTime() else vm.selectTimeOption(t)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(chipText, color = if (sel) GoldAccent else IvoryText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (state.selectedTime == OnlineTimeOption.CUSTOM && !state.effectiveSeekSupported) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Napomena: vrijeme ${state.effectiveTimeLabel} radi za izazov prijatelja i Lichess AI (brza igra / seek zahtijeva ≥ 8 min).",
                    color = MutedText,
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bodovana partija (Rated)", color = IvoryText, fontSize = 14.sp)
                Switch(
                    checked = state.selectedRated,
                    onCheckedChange = vm::toggleRated,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GoldAccent)
                )
            }
        }

        // Quick match button
        if (state.isSeeking) {
            Button(
                onClick = vm::cancelSeek,
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Otkaži traženje protivnika", fontWeight = FontWeight.Bold)
            }
        } else {
            Button(
                onClick = vm::startSeek,
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Traži protivnika (brza igra)", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }

        // Friend challenge card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCard)
                .border(1.dp, SurfaceBorder, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Text("Izazovi prijatelja (podržava i Blitz)", color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.friendUsername,
                onValueChange = vm::onFriendUsernameChanged,
                label = { Text("Lichess korisničko ime") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = vm::challengeFriend, modifier = Modifier.fillMaxWidth()) {
                Text("Pošalji izazov", color = GoldAccent, fontWeight = FontWeight.Bold)
            }
        }

        // Quick test vs Lichess cloud AI
        OutlinedButton(
            onClick = { vm.challengeLichessAi(level = 3) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Test: Igraj protiv Lichess AI (raz. 3)", color = WinGreen, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun OnlineGameView(
    state: OnlineUiState,
    settings: GameSettings,
    vm: OnlineViewModel,
    onResignClick: () -> Unit
) {
    val topColor = if (state.boardSnapshot.isFlipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite()

    Column(modifier = Modifier.fillMaxSize()) {
        // Opponent draw offer banner
        if (state.opponentOfferedDraw && !state.isGameFinished) {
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
                Text("Protivnik nudi remi!", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = vm::declineDraw) {
                        Text("Odbij", fontSize = 11.sp, color = MutedText)
                    }
                    Button(
                        onClick = vm::offerOrAcceptDraw,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White)
                    ) {
                        Text("Prihvati", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Top player
        OnlinePlayerBar(
            name = if (topColor == PieceColor.WHITE) state.whiteName else state.blackName,
            rating = if (topColor == PieceColor.WHITE) state.whiteRating else state.blackRating,
            color = topColor,
            isTurn = state.boardSnapshot.turn == topColor && !state.isGameFinished,
            captured = if (topColor == PieceColor.WHITE) state.whiteCaptured else state.blackCaptured,
            advantage = if (topColor == PieceColor.WHITE) state.materialBalance else -state.materialBalance,
            timeMs = if (topColor == PieceColor.WHITE) state.whiteTimeMs else state.blackTimeMs
        )

        Spacer(Modifier.height(6.dp))

        ChessBoardView(
            snapshot = state.boardSnapshot,
            theme = settings.boardTheme,
            pieceStyle = settings.pieceStyle,
            showCoordinates = settings.showCoordinates,
            showLegalMoves = settings.showLegalMoves,
            allowDragColor = state.myColor,
            onSquareTapped = vm::onSquareTapped,
            onPieceDragged = vm::onPieceDragged,
            onPiecePickup = vm::onPiecePickup,
            onPieceSlide = vm::onPieceSlide,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.preMoveCount > 0) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFE6F4FE))
                    .border(1.dp, Color(0xFF1E6BB8).copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .clickable(onClick = vm::clearPreMoves)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${com.voyagersquare.chess.i18n.LocalStrings.current.premoveQueuedPrefix}: ${state.preMoveCount}",
                    color = Color(0xFF1E6BB8),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    com.voyagersquare.chess.i18n.LocalStrings.current.clearPremoves,
                    color = Color(0xFF1E6BB8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Bottom player
        OnlinePlayerBar(
            name = if (bottomColor == PieceColor.WHITE) state.whiteName else state.blackName,
            rating = if (bottomColor == PieceColor.WHITE) state.whiteRating else state.blackRating,
            color = bottomColor,
            isTurn = state.boardSnapshot.turn == bottomColor && !state.isGameFinished,
            captured = if (bottomColor == PieceColor.WHITE) state.whiteCaptured else state.blackCaptured,
            advantage = if (bottomColor == PieceColor.WHITE) state.materialBalance else -state.materialBalance,
            timeMs = if (bottomColor == PieceColor.WHITE) state.whiteTimeMs else state.blackTimeMs
        )

        Spacer(Modifier.height(6.dp))

        // Move strip (clickable to jump to any move)
        val scrollState = rememberScrollState()
        val activeMoveIdx = if (state.viewingMoveIndex == -1) state.moveHistory.lastIndex else state.viewingMoveIndex
        LaunchedEffect(state.moveHistory.size, state.viewingMoveIndex) {
            if (state.viewingMoveIndex == -1) {
                scrollState.animateScrollTo(scrollState.maxValue)
            }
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
                Text(com.voyagersquare.chess.i18n.LocalStrings.current.firstMovePrompt, color = MutedText, fontSize = 11.sp)
            } else {
                state.moveHistory.forEachIndexed { idx, rec ->
                    if (rec.color == PieceColor.WHITE) {
                        Text("${rec.moveNumber}.", color = MutedText, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                    val isActive = idx == activeMoveIdx
                    Text(
                        rec.san,
                        color = if (isActive) Color.White else IvoryText,
                        fontSize = 12.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isActive) GoldAccent else Color.Transparent)
                            .clickable { vm.viewMoveAt(idx) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        val loc = com.voyagersquare.chess.i18n.LocalStrings.current
        if (state.viewingMoveIndex != -1) {
            val reviewLabel = if (state.viewingMoveIndex == -2) {
                loc.startPosReview
            } else {
                "${loc.moveReviewPrefix} ${state.viewingMoveIndex + 1}/${state.moveHistory.size}"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(GoldSoft)
                    .border(1.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(reviewLabel, color = GoldAccent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        if (state.isGameFinished) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GoldSoft)
                    .border(1.dp, GoldAccent, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(state.resultBanner(), color = GoldAccent, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = vm::leaveOnlineGame,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.White)
                ) {
                    Text(loc.backToLobby, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            val turnText = if (state.boardSnapshot.turn == state.myColor) loc.yourTurn else loc.waitingOpponent
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceCard)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (state.isSendingMove) "..." else turnText,
                    color = if (state.boardSnapshot.turn == state.myColor) WinGreen else MutedText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCard)
                .border(1.dp, SurfaceBorder, RoundedCornerShape(14.dp))
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HoldRepeatActionButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                label = loc.back,
                enabled = state.canHistoryBack,
                onStep = vm::historyStepBack
            )
            HoldRepeatActionButton(
                icon = Icons.AutoMirrored.Outlined.ArrowForward,
                label = loc.forward,
                enabled = state.canHistoryForward,
                onStep = vm::historyStepForward
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable(onClick = vm::flipBoard).padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Outlined.SwapVert, contentDescription = "Okreni", tint = IvoryText, modifier = Modifier.size(22.dp))
                Text("Okreni", color = MutedText, fontSize = 10.sp)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable(enabled = !state.isGameFinished, onClick = vm::offerOrAcceptDraw).padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    Icons.Outlined.Handshake,
                    contentDescription = "Remi",
                    tint = if (state.isGameFinished) MutedText.copy(alpha = 0.35f) else if (state.iOfferedDraw) GoldAccent else IvoryText,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    if (state.iOfferedDraw) "Ponuđeno" else "Remi",
                    color = if (state.isGameFinished) MutedText.copy(alpha = 0.35f) else MutedText,
                    fontSize = 10.sp
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable(enabled = !state.isGameFinished, onClick = onResignClick).padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    Icons.Outlined.Flag,
                    contentDescription = "Predaja",
                    tint = if (state.isGameFinished) MutedText.copy(alpha = 0.35f) else DangerRed,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    if (state.moveHistory.size < 2) "Prekini" else "Predaj",
                    color = if (state.isGameFinished) MutedText.copy(alpha = 0.35f) else MutedText,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun OnlinePlayerBar(
    name: String,
    rating: Int?,
    color: PieceColor,
    isTurn: Boolean,
    captured: List<Piece>,
    advantage: Int,
    timeMs: Long
) {
    val lowTime = timeMs < 20_000L
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isTurn) SurfaceCardAlt else SurfaceCard)
            .border(if (isTurn) 1.4.dp else 1.dp, if (isTurn) GoldAccent else SurfaceBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (color == PieceColor.WHITE) "♔" else "♚", color = GoldAccent, fontSize = 15.sp)
                Spacer(Modifier.width(6.dp))
                Text(name, color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (rating != null) {
                    Spacer(Modifier.width(5.dp))
                    Text("($rating)", color = MutedText, fontSize = 12.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val glyphs = captured.take(10).joinToString("") { it.symbol() }
                if (glyphs.isNotEmpty()) Text(glyphs, color = MutedText, fontSize = 12.sp)
                if (advantage > 0) {
                    Spacer(Modifier.width(4.dp))
                    Text("+$advantage", color = WinGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (lowTime && isTurn) DangerRed else if (isTurn) GoldAccent else SurfaceCardAlt)
                .border(1.dp, if (isTurn) Color.Transparent else SurfaceBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            val totalSec = (timeMs / 1000L).coerceAtLeast(0L)
            val txt = String.format("%02d:%02d", totalSec / 60L, totalSec % 60L)
            Text(txt, color = if (isTurn) Color.White else IvoryText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun RatingPill(label: String, rating: Int?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(rating?.toString() ?: "—", color = GoldAccent, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Text(label, color = MutedText, fontSize = 11.sp)
    }
}
