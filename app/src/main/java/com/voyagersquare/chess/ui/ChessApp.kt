package com.voyagersquare.chess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voyagersquare.chess.i18n.LocalStrings
import com.voyagersquare.chess.i18n.stringsFor
import com.voyagersquare.chess.model.AppScreen
import com.voyagersquare.chess.ui.components.ChessSplashOverlay
import com.voyagersquare.chess.ui.components.ConfirmActionDialog
import com.voyagersquare.chess.ui.components.CustomTimeDialog
import com.voyagersquare.chess.ui.components.FenPgnDialog
import com.voyagersquare.chess.ui.components.GameOverDialog
import com.voyagersquare.chess.ui.components.MasterGamesDialog
import com.voyagersquare.chess.ui.components.PromotionDialog
import com.voyagersquare.chess.ui.components.SettingsDialog
import com.voyagersquare.chess.ui.components.readClipboardText
import com.voyagersquare.chess.ui.screens.GameScreen
import com.voyagersquare.chess.ui.screens.GuideScreen
import com.voyagersquare.chess.ui.screens.HomeScreen
import com.voyagersquare.chess.ui.screens.OnlineScreen
import com.voyagersquare.chess.ui.screens.PuzzleScreen
import com.voyagersquare.chess.ui.screens.StatsScreen
import com.voyagersquare.chess.ui.theme.DangerRed
import com.voyagersquare.chess.ui.theme.GoldAccent
import com.voyagersquare.chess.ui.theme.ObsidianBg
import com.voyagersquare.chess.viewmodel.ChessViewModel
import com.voyagersquare.chess.viewmodel.OnlineViewModel

@Composable
fun ChessApp(
    vm: ChessViewModel = viewModel(),
    onlineVm: OnlineViewModel = viewModel()
) {
    val state by vm.uiState.collectAsState()
    val onlineState by onlineVm.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val strings = remember(state.settings.language) { stringsFor(state.settings.language) }

    var showSplash by remember { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }
    var showFenPgn by remember { mutableStateOf(false) }
    var showMasterGames by remember { mutableStateOf(false) }
    var showCustomTime by remember { mutableStateOf(false) }
    var showResignConfirm by remember { mutableStateOf(false) }
    var showDrawConfirm by remember { mutableStateOf(false) }
    var showNewGameConfirm by remember { mutableStateOf(false) }
    var showResetStatsConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.settings.soundEnabled, state.settings.hapticsEnabled) {
        onlineVm.syncSoundSettings(state.settings.soundEnabled, state.settings.hapticsEnabled)
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    CompositionLocalProvider(LocalStrings provides strings) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg)
                    .safeDrawingPadding(),
                containerColor = ObsidianBg,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (state.screen) {
                        AppScreen.HOME -> HomeScreen(
                            state = state,
                            onSelectVariant = vm::selectVariant,
                            onSelectMode = vm::selectMode,
                            onSelectDifficulty = vm::selectDifficulty,
                            onSelectTimeControl = vm::selectTimeControl,
                            onOpenCustomTime = { showCustomTime = true },
                            onSelectColor = vm::selectColorChoice,
                            onStartGame = { vm.startNewGame() },
                            onResumeGame = vm::resumeSavedGame,
                            onNavigate = vm::navigate,
                            onOpenSettings = { showSettings = true }
                        )

                        AppScreen.ONLINE -> OnlineScreen(
                            state = onlineState,
                            settings = state.settings,
                            vm = onlineVm,
                            onBack = { vm.navigate(AppScreen.HOME) },
                            onOpenSettings = { showSettings = true }
                        )

                        AppScreen.GAME -> GameScreen(
                            state = state,
                            onBack = { vm.navigate(AppScreen.HOME) },
                            onSquareTapped = vm::onSquareTapped,
                            onPieceDragged = vm::onPieceDragged,
                            onPiecePickup = vm::onPiecePickup,
                            onPieceSlide = vm::onPieceSlide,
                            onPlayBookMove = vm::playBookMove,
                            onClearPreMoves = vm::clearPreMoves,
                            onOpenMasterGames = { showMasterGames = true },
                            onHistoryBack = vm::historyStepBack,
                            onHistoryForward = vm::historyStepForward,
                            onUndo = vm::undoMove,
                            onHint = vm::requestHint,
                            onFlip = vm::flipBoard,
                            onClaimDraw = vm::claimDraw,
                            onDrawOfferClick = { showDrawConfirm = true },
                            onResignClick = { showResignConfirm = true },
                            onNewGameClick = {
                                if (state.moveHistory.isNotEmpty() && !state.status.isGameOver) {
                                    showNewGameConfirm = true
                                } else {
                                    vm.startNewGame(
                                        variant = state.activeVariant,
                                        mode = state.activeMode,
                                        difficulty = state.activeDifficulty,
                                        timeControl = state.activeTimeControl,
                                        customTime = state.activeCustomTime,
                                        colorChoice = state.selectedColorChoice
                                    )
                                }
                            },
                            onViewMoveAt = vm::viewMoveAt,
                            onCopyFen = {
                                clipboard.setText(AnnotatedString(state.fenString))
                                vm.showToast(strings.fenCopied)
                            },
                            onPasteFromClipboard = {
                                val text = readClipboardText(context)
                                vm.loadFromClipboardText(text)
                            },
                            onOpenFenPgn = { showFenPgn = true },
                            onOpenSettings = { showSettings = true }
                        )

                        AppScreen.PUZZLES -> PuzzleScreen(
                            state = state,
                            onBack = { vm.navigate(AppScreen.HOME) },
                            onSquareTapped = vm::onPuzzleSquareTapped,
                            onPieceDragged = vm::onPuzzlePieceDragged,
                            onSelectPuzzleIndex = vm::loadPuzzle,
                            onShowHint = vm::showPuzzleHint,
                            onRetry = vm::retryPuzzle,
                            onNext = vm::nextPuzzle
                        )

                        AppScreen.GUIDE -> GuideScreen(
                            onBack = { vm.navigate(AppScreen.HOME) }
                        )

                        AppScreen.STATS -> StatsScreen(
                            stats = state.stats,
                            solvedCount = state.solvedPuzzleIds.size,
                            onReset = { showResetStatsConfirm = true },
                            onBack = { vm.navigate(AppScreen.HOME) }
                        )
                    }
                }
            }

            // Dialogs
            state.pendingPromotion?.let { pending ->
                PromotionDialog(
                    color = pending.color,
                    pieceStyle = state.settings.pieceStyle,
                    onSelect = vm::completePromotion,
                    onDismiss = vm::cancelPromotion
                )
            }

            if (state.showGameOverDialog && state.status.isGameOver) {
                GameOverDialog(
                    status = state.status,
                    pgn = state.pgnString,
                    onNewGame = {
                        vm.startNewGame(
                            variant = state.activeVariant,
                            mode = state.activeMode,
                            difficulty = state.activeDifficulty,
                            timeControl = state.activeTimeControl,
                            customTime = state.activeCustomTime,
                            colorChoice = state.selectedColorChoice
                        )
                    },
                    onReviewBoard = vm::dismissGameOverDialog,
                    onGoHome = {
                        vm.dismissGameOverDialog()
                        vm.navigate(AppScreen.HOME)
                    },
                    onCopyPgn = {
                        clipboard.setText(AnnotatedString(state.pgnString))
                        vm.showToast(strings.pgnCopied)
                    }
                )
            }

            if (showSettings) {
                SettingsDialog(
                    settings = state.settings,
                    onUpdate = vm::updateSettings,
                    onDismiss = { showSettings = false }
                )
            }

            if (showMasterGames) {
                MasterGamesDialog(
                    currentOpening = state.currentOpening,
                    playedMovesUci = state.playedMovesUci,
                    onSelectGame = vm::loadMasterGame,
                    onDismiss = { showMasterGames = false }
                )
            }

            if (showCustomTime) {
                CustomTimeDialog(
                    initialMinutes = state.customTime.safeMinutes,
                    initialIncrement = state.customTime.safeIncrement,
                    minMinutes = 0,
                    noteText = strings.unlimitedClock,
                    onConfirm = { m, s -> vm.setCustomTime(m, s) },
                    onDismiss = { showCustomTime = false }
                )
            }

            if (showFenPgn) {
                FenPgnDialog(
                    currentFen = state.fenString,
                    currentPgn = state.pgnString,
                    onLoadFen = vm::loadFenPosition,
                    onLoadPgn = vm::loadPgnGame,
                    onToast = vm::showToast,
                    onDismiss = { showFenPgn = false }
                )
            }

            if (showResignConfirm) {
                ConfirmActionDialog(
                    title = strings.resignTitle,
                    message = strings.resignMessage,
                    confirmText = strings.resign,
                    confirmColor = DangerRed,
                    onConfirm = vm::resignGame,
                    onDismiss = { showResignConfirm = false }
                )
            }

            if (showDrawConfirm) {
                ConfirmActionDialog(
                    title = strings.drawTitle,
                    message = strings.drawMessage,
                    confirmText = strings.acceptDraw,
                    confirmColor = GoldAccent,
                    onConfirm = vm::agreeToDraw,
                    onDismiss = { showDrawConfirm = false }
                )
            }

            if (showNewGameConfirm) {
                ConfirmActionDialog(
                    title = strings.newGameTitle,
                    message = strings.newGameMessage,
                    confirmText = strings.newGame,
                    confirmColor = GoldAccent,
                    onConfirm = {
                        vm.startNewGame(
                            variant = state.activeVariant,
                            mode = state.activeMode,
                            difficulty = state.activeDifficulty,
                            timeControl = state.activeTimeControl,
                            customTime = state.activeCustomTime,
                            colorChoice = state.selectedColorChoice
                        )
                    },
                    onDismiss = { showNewGameConfirm = false }
                )
            }

            if (showResetStatsConfirm) {
                ConfirmActionDialog(
                    title = strings.resetStats,
                    message = strings.newGameMessage,
                    confirmText = strings.resetStats,
                    confirmColor = DangerRed,
                    onConfirm = vm::resetAllStats,
                    onDismiss = { showResetStatsConfirm = false }
                )
            }

            // Chess-themed launch animation overlay with wooden piece-setup sound
            if (showSplash) {
                ChessSplashOverlay(
                    pieceStyle = state.settings.pieceStyle,
                    subtitle = strings.tagline,
                    onPlaySetupSound = vm::playBoardSetupSound,
                    onFinished = { showSplash = false }
                )
            }
        }
    }
}
