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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voyagersquare.chess.model.AppScreen
import com.voyagersquare.chess.ui.components.ConfirmActionDialog
import com.voyagersquare.chess.ui.components.FenPgnDialog
import com.voyagersquare.chess.ui.components.GameOverDialog
import com.voyagersquare.chess.ui.components.PromotionDialog
import com.voyagersquare.chess.ui.components.SettingsDialog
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

    var showSettings by remember { mutableStateOf(false) }
    var showFenPgn by remember { mutableStateOf(false) }
    var showCustomTime by remember { mutableStateOf(false) }
    var showResignConfirm by remember { mutableStateOf(false) }
    var showDrawConfirm by remember { mutableStateOf(false) }
    var showNewGameConfirm by remember { mutableStateOf(false) }
    var showResetStatsConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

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
                        vm.showToast("FEN kopiran u međuspremnik.")
                    },
                    onOpenFenPgn = { showFenPgn = true },
                    onOpenSettings = { showSettings = true }
                )

                AppScreen.PUZZLES -> PuzzleScreen(
                    state = state,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onSquareTapped = vm::onPuzzleSquareTapped,
                    onPieceDragged = vm::onPuzzlePieceDragged,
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
                vm.showToast("PGN zapis kopiran u međuspremnik.")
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

    if (showCustomTime) {
        com.voyagersquare.chess.ui.components.CustomTimeDialog(
            initialMinutes = state.customTime.safeMinutes,
            initialIncrement = state.customTime.safeIncrement,
            minMinutes = 0,
            noteText = "Postavi 0 minuta i 0 sekundi za igru bez sata (neograničeno).",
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
            title = "Predati partiju?",
            message = "Jesi li siguran da želiš predati trenutnu partiju?",
            confirmText = "Predaj",
            confirmColor = DangerRed,
            onConfirm = vm::resignGame,
            onDismiss = { showResignConfirm = false }
        )
    }

    if (showDrawConfirm) {
        ConfirmActionDialog(
            title = "Dogovoreni remi",
            message = "Slažu li se oba igrača završiti partiju neriješeno?",
            confirmText = "Prihvati remi",
            confirmColor = GoldAccent,
            onConfirm = vm::agreeToDraw,
            onDismiss = { showDrawConfirm = false }
        )
    }

    if (showNewGameConfirm) {
        ConfirmActionDialog(
            title = "Započeti novu partiju?",
            message = "Trenutna partija će biti zamijenjena novom.",
            confirmText = "Nova partija",
            confirmColor = GoldAccent,
            onConfirm = {
                vm.startNewGame(
                    variant = state.activeVariant,
                    mode = state.activeMode,
                    difficulty = state.activeDifficulty,
                    timeControl = state.activeTimeControl,
                    colorChoice = state.selectedColorChoice
                )
            },
            onDismiss = { showNewGameConfirm = false }
        )
    }

    if (showResetStatsConfirm) {
        ConfirmActionDialog(
            title = "Poništiti statistiku?",
            message = "Svi rezultati i riješene zagonetke bit će izbrisani.",
            confirmText = "Poništi",
            confirmColor = DangerRed,
            onConfirm = vm::resetAllStats,
            onDismiss = { showResetStatsConfirm = false }
        )
    }
}
