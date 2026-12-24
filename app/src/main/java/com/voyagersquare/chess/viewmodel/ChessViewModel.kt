package com.voyagersquare.chess.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.voyagersquare.chess.audio.SoundManager
import com.voyagersquare.chess.data.PreferencesManager
import com.voyagersquare.chess.data.SavedGame
import com.voyagersquare.chess.engine.BookMoveSuggestion
import com.voyagersquare.chess.engine.ChessAI
import com.voyagersquare.chess.engine.ChessBoard
import com.voyagersquare.chess.engine.ChessPuzzles
import com.voyagersquare.chess.engine.MasterGame
import com.voyagersquare.chess.engine.OpeningBook
import com.voyagersquare.chess.engine.OpeningInfo
import com.voyagersquare.chess.engine.StockfishEngine
import com.voyagersquare.chess.i18n.stringsFor
import com.voyagersquare.chess.model.AppScreen
import com.voyagersquare.chess.model.ChessPuzzle
import com.voyagersquare.chess.model.CustomTimeSetting
import com.voyagersquare.chess.model.Difficulty
import com.voyagersquare.chess.model.GameMode
import com.voyagersquare.chess.model.GameSettings
import com.voyagersquare.chess.model.GameStats
import com.voyagersquare.chess.model.GameStatus
import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.Move
import com.voyagersquare.chess.model.MoveRecord
import com.voyagersquare.chess.model.Piece
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceType
import com.voyagersquare.chess.model.PlayerColorChoice
import com.voyagersquare.chess.model.Square
import com.voyagersquare.chess.model.TimeControl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class PendingPromotion(val from: Square, val to: Square, val color: PieceColor)

data class BoardSnapshot(
    val pieces: List<Piece?>,
    val turn: PieceColor,
    val selectedSquare: Square,
    val legalTargets: Set<Square>,
    val captureTargets: Set<Square>,
    val lastMoveFrom: Square,
    val lastMoveTo: Square,
    val checkKingSquare: Square,
    val hintFrom: Square,
    val hintTo: Square,
    val isFlipped: Boolean,
    val variant: GameVariant,
    val preMoves: List<Pair<Square, Square>> = emptyList(),
    val bookPopupSquare: Square = Square.NONE
)

data class ChessUiState(
    val screen: AppScreen = AppScreen.HOME,
    // Setup choices on Home
    val selectedVariant: GameVariant = GameVariant.STANDARD,
    val selectedMode: GameMode = GameMode.VS_AI,
    val selectedDifficulty: Difficulty = Difficulty.MEDIUM,
    val selectedTimeControl: TimeControl = TimeControl.RAPID_10_0,
    val customTime: CustomTimeSetting = CustomTimeSetting(minutes = 7, incrementSeconds = 3),
    val selectedColorChoice: PlayerColorChoice = PlayerColorChoice.WHITE,
    val hasSavedGame: Boolean = false,
    val stockfishAvailable: Boolean = false,
    // Active Game State
    val activeVariant: GameVariant = GameVariant.STANDARD,
    val activeMode: GameMode = GameMode.VS_AI,
    val activeDifficulty: Difficulty = Difficulty.MEDIUM,
    val activeTimeControl: TimeControl = TimeControl.RAPID_10_0,
    val activeCustomTime: CustomTimeSetting = CustomTimeSetting(minutes = 7, incrementSeconds = 3),
    val activeEngineLabel: String = "Stockfish 19",
    val playerColor: PieceColor = PieceColor.WHITE,
    val status: GameStatus = GameStatus.InProgress,
    val boardSnapshot: BoardSnapshot = emptyBoardSnapshot(),
    val moveHistory: List<MoveRecord> = emptyList(),
    val viewingMoveIndex: Int = -1, // -1 = live latest position, -2 = initial position before move 1
    val whiteCaptured: List<Piece> = emptyList(),
    val blackCaptured: List<Piece> = emptyList(),
    val materialBalance: Int = 0,
    val evaluationCp: Int = 0,
    val whiteChecksGiven: Int = 0,
    val blackChecksGiven: Int = 0,
    val whiteTimeMs: Long = 600_000L,
    val blackTimeMs: Long = 600_000L,
    val clockRunning: Boolean = false,
    val isAiThinking: Boolean = false,
    val canClaimDraw: Boolean = false,
    val claimDrawReason: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val canHistoryBack: Boolean = false,
    val canHistoryForward: Boolean = false,
    val pendingPromotion: PendingPromotion? = null,
    val showGameOverDialog: Boolean = false,
    val fenString: String = ChessBoard.STANDARD_START_FEN,
    val pgnString: String = "",
    // Opening book & master games & unlimited pre-moves
    val currentOpening: OpeningInfo? = null,
    val bookMoves: List<BookMoveSuggestion> = emptyList(),
    val bookMoveIndices: Set<Int> = emptySet(),
    val playedMovesUci: List<String> = emptyList(),
    val preMoveCount: Int = 0,
    // Puzzle Trainer State
    val puzzleIndex: Int = 0,
    val activePuzzle: ChessPuzzle = ChessPuzzles.ALL.first(),
    val puzzleStep: Int = 0,
    val puzzleFeedback: String = "",
    val puzzleSolvedCurrent: Boolean = false,
    val puzzleShowHint: Boolean = false,
    val puzzleWrongFlash: Boolean = false,
    val solvedPuzzleIds: Set<String> = emptySet(),
    val puzzleBoardSnapshot: BoardSnapshot = emptyBoardSnapshot(),
    // Settings & Stats
    val settings: GameSettings = GameSettings(),
    val stats: GameStats = GameStats(),
    val toastMessage: String? = null
) {
    val activeHasClock: Boolean
        get() = if (activeTimeControl == TimeControl.CUSTOM) activeCustomTime.hasClock else activeTimeControl.hasClock

    val activeIncrementMs: Long
        get() = if (activeTimeControl == TimeControl.CUSTOM) activeCustomTime.safeIncrement * 1000L else activeTimeControl.incrementSeconds * 1000L
}

private fun emptyBoardSnapshot(): BoardSnapshot = BoardSnapshot(
    pieces = List(64) { null },
    turn = PieceColor.WHITE,
    selectedSquare = Square.NONE,
    legalTargets = emptySet(),
    captureTargets = emptySet(),
    lastMoveFrom = Square.NONE,
    lastMoveTo = Square.NONE,
    checkKingSquare = Square.NONE,
    hintFrom = Square.NONE,
    hintTo = Square.NONE,
    isFlipped = false,
    variant = GameVariant.STANDARD
)

class ChessViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesManager(application)
    private val sound = SoundManager(application)
    private val ai = ChessAI()
    private val stockfish = StockfishEngine(application)

    private var board = ChessBoard(GameVariant.STANDARD)
    private var startFen: String = ChessBoard.STANDARD_START_FEN
    private var redoStack = ArrayList<Move>()
    private val preMoveQueue = ArrayList<Pair<Square, Square>>()
    private var selectedSquare: Square = Square.NONE
    private var currentLegalFromSelected: List<Move> = emptyList()
    private var hintFrom: Square = Square.NONE
    private var hintTo: Square = Square.NONE
    private var isFlipped: Boolean = false
    private var viewingMoveIndex: Int = -1
    private var aiJob: Job? = null
    private var clockJob: Job? = null
    private var recordedStatsForGame = false

    // Puzzle state
    private var puzzleBoard = ChessBoard(GameVariant.STANDARD)
    private var puzzleSelectedSquare: Square = Square.NONE
    private var puzzleLegalFromSelected: List<Move> = emptyList()
    private var puzzleHintFrom: Square = Square.NONE
    private var puzzleHintTo: Square = Square.NONE

    private val _uiState = MutableStateFlow(ChessUiState())
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    init {
        val loadedSettings = prefs.loadSettings()
        sound.soundEnabled = loadedSettings.soundEnabled
        sound.hapticsEnabled = loadedSettings.hapticsEnabled
        val loadedStats = prefs.loadStats()
        val solvedIds = prefs.loadSolvedPuzzleIds()
        val saved = prefs.loadSavedGame()
        val (cMin, cInc) = prefs.loadCustomTime()
        val sfReady = stockfish.isAvailable

        _uiState.value = _uiState.value.copy(
            settings = loadedSettings,
            stats = loadedStats,
            solvedPuzzleIds = solvedIds,
            hasSavedGame = saved != null,
            customTime = CustomTimeSetting(cMin, cInc),
            activeCustomTime = CustomTimeSetting(cMin, cInc),
            stockfishAvailable = sfReady,
            boardSnapshot = makeSnapshot(board, selectedSquare, currentLegalFromSelected, hintFrom, hintTo, isFlipped)
        )
        loadPuzzle(0)
    }

    // --- Navigation ---
    fun navigate(screen: AppScreen) {
        if (screen != AppScreen.GAME) {
            stopClock()
        } else if (_uiState.value.activeHasClock && !_uiState.value.status.isGameOver && board.moveHistory.isNotEmpty()) {
            startClock()
        }
        _uiState.value = _uiState.value.copy(screen = screen)
    }

    // --- Home Setup Options ---
    fun selectVariant(variant: GameVariant) {
        _uiState.value = _uiState.value.copy(selectedVariant = variant)
    }

    fun selectMode(mode: GameMode) {
        _uiState.value = _uiState.value.copy(selectedMode = mode)
    }

    fun selectDifficulty(difficulty: Difficulty) {
        _uiState.value = _uiState.value.copy(selectedDifficulty = difficulty)
    }

    fun selectTimeControl(timeControl: TimeControl) {
        _uiState.value = _uiState.value.copy(selectedTimeControl = timeControl)
    }

    fun setCustomTime(minutes: Int, incrementSeconds: Int) {
        val clean = CustomTimeSetting(minutes.coerceIn(0, 180), incrementSeconds.coerceIn(0, 60))
        prefs.saveCustomTime(clean.safeMinutes, clean.safeIncrement)
        _uiState.value = _uiState.value.copy(
            customTime = clean,
            selectedTimeControl = TimeControl.CUSTOM
        )
    }

    fun selectColorChoice(choice: PlayerColorChoice) {
        _uiState.value = _uiState.value.copy(selectedColorChoice = choice)
    }

    fun startNewGame(
        variant: GameVariant = _uiState.value.selectedVariant,
        mode: GameMode = _uiState.value.selectedMode,
        difficulty: Difficulty = _uiState.value.selectedDifficulty,
        timeControl: TimeControl = _uiState.value.selectedTimeControl,
        customTime: CustomTimeSetting = _uiState.value.customTime,
        colorChoice: PlayerColorChoice = _uiState.value.selectedColorChoice,
        customFen: String? = null
    ) {
        aiJob?.cancel()
        stopClock()

        board = ChessBoard(variant)
        if (!customFen.isNullOrBlank()) {
            val ok = board.loadFen(customFen)
            if (!ok) {
                board = ChessBoard(variant)
                showToast("Neispravan FEN zapis — pokrenuta početna pozicija.")
            }
        }
        startFen = board.toFen()
        redoStack.clear()
        preMoveQueue.clear()
        selectedSquare = Square.NONE
        currentLegalFromSelected = emptyList()
        hintFrom = Square.NONE
        hintTo = Square.NONE
        viewingMoveIndex = -1
        recordedStatsForGame = false

        val resolvedPlayerColor = when (colorChoice) {
            PlayerColorChoice.WHITE -> PieceColor.WHITE
            PlayerColorChoice.BLACK -> PieceColor.BLACK
            PlayerColorChoice.RANDOM -> if (Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
        }

        isFlipped = (mode == GameMode.VS_AI && resolvedPlayerColor == PieceColor.BLACK)

        val initMs = if (timeControl == TimeControl.CUSTOM) {
            customTime.initialSeconds * 1000L
        } else {
            timeControl.initialSeconds * 1000L
        }

        _uiState.value = _uiState.value.copy(
            screen = AppScreen.GAME,
            status = GameStatus.InProgress, // CRITICAL FIX: clear previous Resignation/Draw/Timeout state!
            activeVariant = variant,
            activeMode = mode,
            activeDifficulty = difficulty,
            activeTimeControl = timeControl,
            activeCustomTime = customTime,
            playerColor = resolvedPlayerColor,
            whiteTimeMs = initMs,
            blackTimeMs = initMs,
            clockRunning = false,
            isAiThinking = false,
            canClaimDraw = false,
            claimDrawReason = null,
            pendingPromotion = null,
            showGameOverDialog = false,
            hasSavedGame = true,
            preMoveCount = 0
        )

        syncGameState(recomputeEval = true, forceEvaluateStatus = true)
        persistCurrentGame()

        if (mode == GameMode.VS_AI && board.turn != resolvedPlayerColor && !board.evaluateStatus().isGameOver) {
            triggerAiMove()
        }
    }

    fun resumeSavedGame() {
        val saved = prefs.loadSavedGame() ?: run {
            showToast("Nema spremljene partije.")
            return
        }
        aiJob?.cancel()
        stopClock()

        board = ChessBoard(saved.variant)
        board.loadFen(saved.startFen)
        startFen = saved.startFen
        for (uci in saved.movesUci) {
            board.applyUciMove(uci)
        }
        redoStack.clear()
        preMoveQueue.clear()
        selectedSquare = Square.NONE
        currentLegalFromSelected = emptyList()
        hintFrom = Square.NONE
        hintTo = Square.NONE
        viewingMoveIndex = -1
        recordedStatsForGame = false
        isFlipped = (saved.mode == GameMode.VS_AI && saved.playerColor == PieceColor.BLACK)

        _uiState.value = _uiState.value.copy(
            screen = AppScreen.GAME,
            status = GameStatus.InProgress, // CRITICAL FIX: clear previous terminal status!
            activeVariant = saved.variant,
            activeMode = saved.mode,
            activeDifficulty = saved.difficulty,
            activeTimeControl = saved.timeControl,
            activeCustomTime = _uiState.value.customTime,
            playerColor = saved.playerColor,
            whiteTimeMs = saved.whiteTimeMs,
            blackTimeMs = saved.blackTimeMs,
            pendingPromotion = null,
            showGameOverDialog = false,
            preMoveCount = 0
        )

        syncGameState(recomputeEval = true, forceEvaluateStatus = true)
        val st = board.evaluateStatus()
        if (!st.isGameOver && _uiState.value.activeHasClock && board.moveHistory.isNotEmpty()) {
            startClock()
        }
        if (!st.isGameOver && saved.mode == GameMode.VS_AI && board.turn != saved.playerColor) {
            triggerAiMove()
        }
    }

    fun onPiecePickup() = sound.playPickup()
    fun onPieceSlide() = sound.playSlide()

    fun clearPreMoves() {
        if (preMoveQueue.isEmpty()) return
        preMoveQueue.clear()
        selectedSquare = Square.NONE
        currentLegalFromSelected = emptyList()
        syncGameState(recomputeEval = false)
    }

    private fun targetPlyCountForViewing(): Int = when {
        viewingMoveIndex == -2 -> 0
        viewingMoveIndex in board.moveHistory.indices -> viewingMoveIndex + 1
        else -> board.moveHistory.size
    }

    private fun displayBoardForViewing(): ChessBoard = when {
        viewingMoveIndex == -2 -> ChessBoard(board.variant).apply { loadFen(startFen) }
        viewingMoveIndex in board.moveHistory.indices ->
            ChessBoard(board.variant).apply { loadFen(board.moveHistory[viewingMoveIndex].fenAfter) }
        else -> board
    }

    /**
     * Rewinds the live board cleanly to the currently viewed history position
     * so the user can immediately play a different move (e.g. Bishop instead of Knight).
     */
    private fun rewindBoardToViewing(): Boolean {
        if (viewingMoveIndex == -1) return false
        val targetPlies = targetPlyCountForViewing()
        aiJob?.cancel()
        preMoveQueue.clear()
        while (board.moveHistory.size > targetPlies) {
            board.undoLastMove()
        }
        redoStack.clear()
        hintFrom = Square.NONE
        hintTo = Square.NONE
        viewingMoveIndex = -1
        recordedStatsForGame = false
        _uiState.value = _uiState.value.copy(
            status = GameStatus.InProgress,
            isAiThinking = false,
            pendingPromotion = null,
            showGameOverDialog = false,
            preMoveCount = 0
        )
        return true
    }

    fun playBookMove(uci: String) {
        val st = _uiState.value
        if (st.isAiThinking && viewingMoveIndex == -1) return
        val viewed = displayBoardForViewing()
        if (st.activeMode == GameMode.VS_AI && viewed.turn != st.playerColor) return
        if (st.status.isGameOver && viewingMoveIndex == -1) return
        if (viewingMoveIndex != -1) {
            rewindBoardToViewing()
        }
        val move = board.generateLegalMoves(board.turn).firstOrNull { it.toUci() == uci } ?: return
        executeMove(move)
    }

    private fun isPreMoveMode(): Boolean {
        val st = _uiState.value
        return viewingMoveIndex == -1 && !st.status.isGameOver && st.activeMode == GameMode.VS_AI && (board.turn != st.playerColor || st.isAiThinking)
    }

    private fun virtualPieceAtAfterPreMoves(sq: Square): Piece? {
        val pieces = board.squares.copyOf()
        for ((from, to) in preMoveQueue) {
            pieces[to.index] = pieces[from.index]
            pieces[from.index] = null
        }
        return pieces.getOrNull(sq.index)
    }

    // --- Board Interaction (Game) ---
    fun onSquareTapped(sq: Square) {
        val st = _uiState.value
        if (st.pendingPromotion != null) return

        // Allow selecting & playing a DIFFERENT move straight from a stepped-back history position!
        if (viewingMoveIndex != -1) {
            val viewBoard = displayBoardForViewing()
            val canBranchTurn = (st.activeMode != GameMode.VS_AI) || (viewBoard.turn == st.playerColor)
            if (!canBranchTurn) {
                // In AI mode while viewing opponent's reply, jump one step closer to player's turn on tap
                historyStepBack()
                return
            }

            // If a piece on the historical board is already selected and target square is legal -> branch & play!
            if (selectedSquare.isValid()) {
                val matching = currentLegalFromSelected.filter { it.to == sq }
                if (matching.isNotEmpty()) {
                    val fromSq = selectedSquare
                    rewindBoardToViewing()
                    val realMoves = board.legalMovesFrom(fromSq).filter { it.to == sq }
                    if (realMoves.isNotEmpty()) {
                        attemptMove(fromSq, sq, realMoves)
                        return
                    }
                }
            }

            // Otherwise select a piece on the historical board and preview its legal moves!
            val piece = viewBoard.pieceAt(sq)
            if (piece != null && piece.color == viewBoard.turn) {
                selectedSquare = sq
                currentLegalFromSelected = viewBoard.legalMovesFrom(sq)
                sound.playPickup()
            } else {
                selectedSquare = Square.NONE
                currentLegalFromSelected = emptyList()
            }
            syncGameState(recomputeEval = false)
            return
        }

        if (st.status.isGameOver) return

        // Unlimited Pre-Move queueing when waiting for AI!
        if (isPreMoveMode()) {
            if (selectedSquare.isValid() && selectedSquare != sq) {
                val p = virtualPieceAtAfterPreMoves(selectedSquare)
                if (p != null && p.color == st.playerColor) {
                    preMoveQueue.add(selectedSquare to sq)
                    sound.playPremove()
                    selectedSquare = Square.NONE
                    currentLegalFromSelected = emptyList()
                    syncGameState(recomputeEval = false)
                    return
                }
            }
            val tappedPiece = virtualPieceAtAfterPreMoves(sq)
            if (tappedPiece != null && tappedPiece.color == st.playerColor) {
                selectedSquare = sq
                currentLegalFromSelected = emptyList()
                sound.playPickup()
            } else {
                selectedSquare = Square.NONE
                currentLegalFromSelected = emptyList()
            }
            syncGameState(recomputeEval = false)
            return
        }

        // Try completing a move if a legal target was tapped
        if (selectedSquare.isValid()) {
            val matching = currentLegalFromSelected.filter { it.to == sq }
            if (matching.isNotEmpty()) {
                attemptMove(selectedSquare, sq, matching)
                return
            }
        }

        // Select own piece
        val piece = board.pieceAt(sq)
        if (piece != null && piece.color == board.turn) {
            selectedSquare = sq
            currentLegalFromSelected = board.legalMovesFrom(sq)
            sound.playPickup()
        } else {
            selectedSquare = Square.NONE
            currentLegalFromSelected = emptyList()
        }
        syncGameState(recomputeEval = false)
    }

    fun onPieceDragged(from: Square, to: Square) {
        val st = _uiState.value
        if (st.pendingPromotion != null) return
        if (from == to) return

        // Allow dragging an alternative move directly from a stepped-back history position!
        if (viewingMoveIndex != -1) {
            val viewBoard = displayBoardForViewing()
            val canBranchTurn = (st.activeMode != GameMode.VS_AI) || (viewBoard.turn == st.playerColor)
            if (!canBranchTurn) return
            val candidateMoves = viewBoard.legalMovesFrom(from).filter { it.to == to }
            if (candidateMoves.isNotEmpty()) {
                rewindBoardToViewing()
                val realMoves = board.legalMovesFrom(from).filter { it.to == to }
                if (realMoves.isNotEmpty()) {
                    attemptMove(from, to, realMoves)
                }
            }
            return
        }

        if (st.status.isGameOver) return

        // Unlimited Pre-Move queueing via drag when AI is thinking!
        if (isPreMoveMode()) {
            val p = virtualPieceAtAfterPreMoves(from)
            if (p != null && p.color == st.playerColor) {
                preMoveQueue.add(from to to)
                sound.playPremove()
                selectedSquare = Square.NONE
                currentLegalFromSelected = emptyList()
                syncGameState(recomputeEval = false)
            }
            return
        }

        val moves = board.legalMovesFrom(from).filter { it.to == to }
        if (moves.isNotEmpty()) {
            attemptMove(from, to, moves)
        }
    }

    private fun attemptMove(from: Square, to: Square, matchingMoves: List<Move>) {
        if (matchingMoves.any { it.promotion != null }) {
            _uiState.value = _uiState.value.copy(
                pendingPromotion = PendingPromotion(from, to, board.turn)
            )
            return
        }
        executeMove(matchingMoves.first())
    }

    fun completePromotion(pieceType: PieceType) {
        val pending = _uiState.value.pendingPromotion ?: return
        _uiState.value = _uiState.value.copy(pendingPromotion = null)
        val move = board.legalMovesFrom(pending.from).firstOrNull {
            it.to == pending.to && it.promotion == pieceType
        } ?: return
        executeMove(move)
    }

    fun cancelPromotion() {
        _uiState.value = _uiState.value.copy(pendingPromotion = null)
        selectedSquare = Square.NONE
        currentLegalFromSelected = emptyList()
        syncGameState(recomputeEval = false)
    }

    private fun executeMove(move: Move) {
        val movesBeforeUci = board.moveHistory.map { it.move.toUci() }
        val isBook = board.variant == GameVariant.STANDARD &&
            OpeningBook.isMoveInBook(movesBeforeUci, move.toUci())
        val moverColor = board.turn
        val record = board.applyMove(move) ?: return
        redoStack.clear()
        selectedSquare = Square.NONE
        currentLegalFromSelected = emptyList()
        hintFrom = Square.NONE
        hintTo = Square.NONE
        viewingMoveIndex = -1

        // Apply Fischer increment to the player who just moved
        val curState = _uiState.value
        val incMs = curState.activeIncrementMs
        if (curState.activeHasClock && incMs > 0L && board.moveHistory.size >= 1) {
            if (moverColor == PieceColor.WHITE) {
                _uiState.value = _uiState.value.copy(whiteTimeMs = _uiState.value.whiteTimeMs + incMs)
            } else {
                _uiState.value = _uiState.value.copy(blackTimeMs = _uiState.value.blackTimeMs + incMs)
            }
        }

        val status = board.evaluateStatus()
        when {
            status.isGameOver -> {
                stopClock()
                preMoveQueue.clear()
                val win = status.winner == null || status.winner == _uiState.value.playerColor
                sound.playGameOver(win)
                handleGameOverStats(status)
                prefs.clearSavedGame()
                _uiState.value = _uiState.value.copy(showGameOverDialog = true, hasSavedGame = false)
            }
            record.isCheck -> sound.playCheck()
            move.isCastle -> sound.playCastle()
            record.captured != null -> sound.playCapture()
            isBook && curState.settings.showBookMoves -> sound.playBookMove()
            else -> sound.playMove()
        }

        // Auto-flip in 2-player local mode if enabled
        if (!status.isGameOver && _uiState.value.activeMode == GameMode.LOCAL_2P && _uiState.value.settings.autoFlipIn2P) {
            isFlipped = board.turn == PieceColor.BLACK
        }

        if (!status.isGameOver && curState.activeHasClock) {
            startClock()
        }

        syncGameState()
        if (!status.isGameOver) {
            persistCurrentGame()
        }

        if (!status.isGameOver && _uiState.value.activeMode == GameMode.VS_AI) {
            if (board.turn != _uiState.value.playerColor) {
                triggerAiMove()
            } else if (preMoveQueue.isNotEmpty()) {
                // Auto-execute the next queued pre-move!
                val (pFrom, pTo) = preMoveQueue.removeAt(0)
                val matching = board.legalMovesFrom(pFrom).filter { it.to == pTo }
                val autoMove = matching.firstOrNull { it.promotion == PieceType.QUEEN } ?: matching.firstOrNull()
                if (autoMove != null) {
                    viewModelScope.launch {
                        delay(70L)
                        if (!_uiState.value.status.isGameOver && board.turn == _uiState.value.playerColor) {
                            executeMove(autoMove)
                        }
                    }
                } else {
                    // Pre-move became illegal — cancel remaining queue safely
                    preMoveQueue.clear()
                    syncGameState(recomputeEval = false)
                }
            }
        }
    }

    private fun shouldUseStockfish(variant: GameVariant, difficulty: Difficulty): Boolean {
        if (!difficulty.useStockfish || !stockfish.isAvailable) return false
        return variant == GameVariant.STANDARD || variant == GameVariant.CHESS960
    }

    private fun triggerAiMove() {
        aiJob?.cancel()
        val difficulty = _uiState.value.activeDifficulty
        val variant = board.variant
        val snapshotBoard = board.copy()
        val useSf = shouldUseStockfish(variant, difficulty)
        val movesUci = board.moveHistory.map { it.move.toUci() }
        _uiState.value = _uiState.value.copy(
            isAiThinking = true,
            activeEngineLabel = if (useSf) "Stockfish 19" else "Ugrađeni AI"
        )

        aiJob = viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            val bestMove = withContext(Dispatchers.IO) {
                // Use Opening Book for AI on difficulties that enable it!
                val bookMove = if (difficulty.useOpeningBook && variant == GameVariant.STANDARD) {
                    val suggestions = OpeningBook.bookMovesFor(movesUci, snapshotBoard)
                    if (suggestions.isNotEmpty()) {
                        val pick = suggestions.take(3).random()
                        snapshotBoard.generateLegalMoves(snapshotBoard.turn).firstOrNull { it.toUci() == pick.uci }
                    } else null
                } else null

                bookMove ?: if (useSf) {
                    stockfish.findBestMove(
                        board = snapshotBoard,
                        difficulty = difficulty,
                        isChess960 = (variant == GameVariant.CHESS960)
                    ) ?: ai.findBestMove(snapshotBoard, difficulty)
                } else {
                    ai.findBestMove(snapshotBoard, difficulty)
                }
            }
            // Short natural delay so moves feel fluid & give time to queue pre-moves
            val elapsed = System.currentTimeMillis() - startMs
            val minThink = if (difficulty.level <= 2) 320L else 220L
            if (elapsed < minThink) delay(minThink - elapsed)

            _uiState.value = _uiState.value.copy(isAiThinking = false)
            if (bestMove != null && !board.evaluateStatus().isGameOver && board.turn != _uiState.value.playerColor) {
                executeMove(bestMove)
            }
        }
    }

    fun playBoardSetupSound() = sound.playBoardSetup()

    // --- Game Actions ---
    fun undoMove() {
        if (board.moveHistory.isEmpty() && viewingMoveIndex == -1) return
        aiJob?.cancel()
        preMoveQueue.clear()
        val wasGameOver = _uiState.value.status.isGameOver
        val wasViewingHistory = viewingMoveIndex != -1
        val targetPlies = targetPlyCountForViewing()

        _uiState.value = _uiState.value.copy(
            status = GameStatus.InProgress,
            isAiThinking = false,
            pendingPromotion = null,
            showGameOverDialog = false,
            preMoveCount = 0
        )

        if (wasViewingHistory) {
            // Rewind directly to the position the user stepped back to!
            while (board.moveHistory.size > targetPlies) {
                val undone = board.undoLastMove() ?: break
                redoStack.add(undone.move)
            }
            if (_uiState.value.activeMode == GameMode.VS_AI &&
                board.turn != _uiState.value.playerColor &&
                board.moveHistory.isNotEmpty()
            ) {
                val undone = board.undoLastMove()
                if (undone != null) redoStack.add(undone.move)
            }
        } else if (_uiState.value.activeMode == GameMode.VS_AI) {
            // Undo back to player's turn (usually 2 plies: AI reply + player move)
            val undone1 = board.undoLastMove() ?: return
            redoStack.add(undone1.move)
            if (board.turn != _uiState.value.playerColor && board.moveHistory.isNotEmpty()) {
                val undone2 = board.undoLastMove()
                if (undone2 != null) redoStack.add(undone2.move)
            }
        } else {
            val undone = board.undoLastMove() ?: return
            redoStack.add(undone.move)
            if (_uiState.value.settings.autoFlipIn2P && _uiState.value.activeMode == GameMode.LOCAL_2P) {
                isFlipped = board.turn == PieceColor.BLACK
            }
        }
        selectedSquare = Square.NONE
        currentLegalFromSelected = emptyList()
        hintFrom = Square.NONE
        hintTo = Square.NONE
        viewingMoveIndex = -1
        recordedStatsForGame = false
        syncGameState(recomputeEval = true, forceEvaluateStatus = true)
        if (wasGameOver && _uiState.value.activeHasClock && !board.evaluateStatus().isGameOver) {
            startClock()
        }
        persistCurrentGame()
        sound.playMove()
    }

    fun redoMove() {
        if (redoStack.isEmpty() || _uiState.value.isAiThinking) return
        preMoveQueue.clear()
        val next = redoStack.removeAt(redoStack.lastIndex)
        board.applyMove(next)
        if (_uiState.value.activeMode == GameMode.VS_AI && board.turn != _uiState.value.playerColor && redoStack.isNotEmpty()) {
            val reply = redoStack.removeAt(redoStack.lastIndex)
            board.applyMove(reply)
        }
        selectedSquare = Square.NONE
        currentLegalFromSelected = emptyList()
        hintFrom = Square.NONE
        hintTo = Square.NONE
        viewingMoveIndex = -1
        syncGameState()
    }

    fun requestHint() {
        val st = _uiState.value
        if (st.status.isGameOver || st.isAiThinking || viewingMoveIndex != -1) return
        val boardCopy = board.copy()
        val useSf = stockfish.isAvailable &&
            (boardCopy.variant == GameVariant.STANDARD || boardCopy.variant == GameVariant.CHESS960)
        viewModelScope.launch {
            val hint = withContext(Dispatchers.IO) {
                if (useSf) {
                    stockfish.findHintMove(boardCopy, isChess960 = (boardCopy.variant == GameVariant.CHESS960))
                        ?: ai.findHintMove(boardCopy)
                } else {
                    ai.findHintMove(boardCopy)
                }
            }
            if (hint != null) {
                hintFrom = hint.from
                hintTo = hint.to
                syncGameState(recomputeEval = false)
                val source = if (useSf) "Stockfish 19" else "Savjet"
                showToast("$source: ${hint.from.toAlgebraic()} → ${hint.to.toAlgebraic()}")
            }
        }
    }

    fun flipBoard() {
        isFlipped = !isFlipped
        syncGameState(recomputeEval = false)
    }

    fun viewMoveAt(index: Int) {
        viewingMoveIndex = when {
            board.moveHistory.isEmpty() -> -1
            index == -2 -> -2
            index < 0 || index >= board.moveHistory.lastIndex -> -1
            else -> index
        }
        selectedSquare = Square.NONE
        currentLegalFromSelected = emptyList()
        syncGameState(recomputeEval = false)
    }

    /**
     * Steps one ply backward in move history (works during play AND after checkmate/resign/draw!).
     * -1 = live (after last move), -2 = starting position (before move 1).
     */
    fun historyStepBack() {
        val hist = board.moveHistory
        if (hist.isEmpty()) return
        val next = when {
            viewingMoveIndex == -2 -> -2
            viewingMoveIndex == -1 -> if (hist.size == 1) -2 else hist.lastIndex - 1
            viewingMoveIndex == 0 -> -2
            else -> viewingMoveIndex - 1
        }
        if (next != viewingMoveIndex) {
            viewingMoveIndex = next
            selectedSquare = Square.NONE
            currentLegalFromSelected = emptyList()
            syncGameState(recomputeEval = false)
        }
    }

    /**
     * Steps one ply forward in move history (works during play AND after checkmate/resign/draw!).
     */
    fun historyStepForward() {
        val hist = board.moveHistory
        if (hist.isEmpty()) return
        val next = when {
            viewingMoveIndex == -1 -> -1
            viewingMoveIndex == -2 -> if (hist.size == 1) -1 else 0
            viewingMoveIndex >= hist.lastIndex - 1 -> -1
            else -> viewingMoveIndex + 1
        }
        if (next != viewingMoveIndex) {
            viewingMoveIndex = next
            selectedSquare = Square.NONE
            currentLegalFromSelected = emptyList()
            syncGameState(recomputeEval = false)
        }
    }

    fun claimDraw() {
        val status = when {
            board.canClaimThreefoldDraw() -> GameStatus.ThreefoldRepetition
            board.canClaimFiftyMoveDraw() -> GameStatus.FiftyMoveRule
            else -> return
        }
        stopClock()
        aiJob?.cancel()
        sound.playGameOver(true)
        handleGameOverStats(status)
        prefs.clearSavedGame()
        _uiState.value = _uiState.value.copy(
            status = status,
            showGameOverDialog = true,
            isAiThinking = false,
            hasSavedGame = false
        )
        syncGameState(recomputeEval = false)
    }

    fun agreeToDraw() {
        if (_uiState.value.status.isGameOver) return
        stopClock()
        aiJob?.cancel()
        val status = GameStatus.DrawByAgreement
        sound.playGameOver(true)
        handleGameOverStats(status)
        prefs.clearSavedGame()
        _uiState.value = _uiState.value.copy(
            status = status,
            showGameOverDialog = true,
            isAiThinking = false,
            hasSavedGame = false
        )
        syncGameState(recomputeEval = false)
    }

    fun resignGame() {
        if (_uiState.value.status.isGameOver) return
        stopClock()
        aiJob?.cancel()
        preMoveQueue.clear()
        val loser = if (_uiState.value.activeMode == GameMode.VS_AI) {
            _uiState.value.playerColor
        } else {
            board.turn
        }
        val status = GameStatus.Resignation(loser.opposite())
        sound.playGameOver(false)
        handleGameOverStats(status)
        prefs.clearSavedGame()
        _uiState.value = _uiState.value.copy(
            status = status,
            showGameOverDialog = true,
            isAiThinking = false,
            hasSavedGame = false,
            preMoveCount = 0
        )
        syncGameState(recomputeEval = false)
    }

    fun dismissGameOverDialog() {
        _uiState.value = _uiState.value.copy(showGameOverDialog = false)
    }

    fun loadFenPosition(fen: String): Boolean {
        val str = stringsFor(_uiState.value.settings.language)
        val trimmed = fen.trim()
        if (trimmed.isEmpty()) {
            showToast(str.clipboardEmpty)
            return false
        }
        val testBoard = ChessBoard(_uiState.value.activeVariant)
        if (!testBoard.loadFen(trimmed)) {
            // Try loading as PGN if user accidentally pasted PGN into the FEN box
            if (trimmed.contains("1.") && loadPgnGame(trimmed)) {
                return true
            }
            showToast(str.invalidFen)
            return false
        }
        startNewGame(
            variant = _uiState.value.activeVariant,
            mode = GameMode.ANALYSIS,
            difficulty = _uiState.value.activeDifficulty,
            timeControl = TimeControl.UNLIMITED,
            colorChoice = PlayerColorChoice.WHITE,
            customFen = trimmed
        )
        showToast(str.fenLoaded)
        return true
    }

    fun loadPgnGame(pgn: String, startAtBeginning: Boolean = false): Boolean {
        val str = stringsFor(_uiState.value.settings.language)
        val trimmed = pgn.trim()
        if (trimmed.isEmpty()) {
            showToast(str.clipboardEmpty)
            return false
        }
        val parsed = ChessBoard(GameVariant.STANDARD)
        if (!parsed.loadPgn(trimmed)) {
            // Fallback: if clipboard actually held a FEN string, load it as FEN!
            if (trimmed.count { it == '/' } == 7 && loadFenPosition(trimmed)) {
                return true
            }
            showToast(str.invalidPgn)
            return false
        }
        aiJob?.cancel()
        stopClock()
        preMoveQueue.clear()

        // Preserve starting FEN if PGN had [FEN "..."] header
        val fenMatch = Regex("\\[FEN\\s+\"([^\"]+)\"\\]", RegexOption.IGNORE_CASE).find(trimmed)
        startFen = fenMatch?.groupValues?.get(1)?.trim() ?: ChessBoard.STANDARD_START_FEN
        board = parsed
        redoStack.clear()
        selectedSquare = Square.NONE
        currentLegalFromSelected = emptyList()
        hintFrom = Square.NONE
        hintTo = Square.NONE
        viewingMoveIndex = if (startAtBeginning && board.moveHistory.isNotEmpty()) -2 else -1
        recordedStatsForGame = false
        isFlipped = false

        _uiState.value = _uiState.value.copy(
            screen = AppScreen.GAME,
            status = GameStatus.InProgress,
            activeVariant = GameVariant.STANDARD,
            activeMode = GameMode.ANALYSIS,
            activeTimeControl = TimeControl.UNLIMITED,
            whiteTimeMs = 0L,
            blackTimeMs = 0L,
            clockRunning = false,
            isAiThinking = false,
            pendingPromotion = null,
            showGameOverDialog = false,
            preMoveCount = 0
        )
        syncGameState(recomputeEval = true, forceEvaluateStatus = true)
        showToast("${str.pgnLoaded} (${board.moveHistory.size})")
        return true
    }

    fun loadFromClipboardText(rawText: String): Boolean {
        val text = rawText.replace("\uFEFF", "").replace("\u00A0", " ").trim()
        val str = stringsFor(_uiState.value.settings.language)
        if (text.isEmpty()) {
            showToast(str.clipboardEmpty)
            return false
        }
        // Heuristic: 7 slashes with no PGN tags = FEN
        val looksLikeFen = text.lines().size == 1 && text.count { it == '/' } == 7 && !text.contains("[Event")
        return if (looksLikeFen) {
            loadFenPosition(text)
        } else {
            loadPgnGame(text, startAtBeginning = false)
        }
    }

    fun loadMasterGame(game: MasterGame) {
        if (loadPgnGame(game.pgn, startAtBeginning = true)) {
            showToast("${game.white} – ${game.black} (${game.year}) • ${game.eco}")
        }
    }

    // --- Chess Clock ---
    private fun startClock() {
        if (clockJob?.isActive == true) return
        _uiState.value = _uiState.value.copy(clockRunning = true)
        clockJob = viewModelScope.launch {
            var lastTick = System.currentTimeMillis()
            while (true) {
                delay(100L)
                val now = System.currentTimeMillis()
                val delta = now - lastTick
                lastTick = now

                val st = _uiState.value
                if (st.status.isGameOver || st.screen != AppScreen.GAME || !st.activeHasClock) {
                    _uiState.value = st.copy(clockRunning = false)
                    break
                }

                if (board.turn == PieceColor.WHITE) {
                    val remaining = (st.whiteTimeMs - delta).coerceAtLeast(0L)
                    _uiState.value = st.copy(whiteTimeMs = remaining)
                    if (remaining == 0L) {
                        handleTimeout(loser = PieceColor.WHITE)
                        break
                    }
                } else {
                    val remaining = (st.blackTimeMs - delta).coerceAtLeast(0L)
                    _uiState.value = st.copy(blackTimeMs = remaining)
                    if (remaining == 0L) {
                        handleTimeout(loser = PieceColor.BLACK)
                        break
                    }
                }
            }
        }
    }

    private fun stopClock() {
        clockJob?.cancel()
        clockJob = null
        _uiState.value = _uiState.value.copy(clockRunning = false)
    }

    private fun handleTimeout(loser: PieceColor) {
        aiJob?.cancel()
        val winner = loser.opposite()
        val status = if (board.hasSufficientMatingMaterial(winner)) {
            GameStatus.TimeoutWin(winner)
        } else {
            GameStatus.TimeoutDraw
        }
        sound.playGameOver(status.winner == _uiState.value.playerColor)
        handleGameOverStats(status)
        prefs.clearSavedGame()
        _uiState.value = _uiState.value.copy(
            status = status,
            clockRunning = false,
            isAiThinking = false,
            showGameOverDialog = true,
            hasSavedGame = false
        )
    }

    private fun handleGameOverStats(status: GameStatus) {
        if (recordedStatsForGame || _uiState.value.activeMode != GameMode.VS_AI) return
        recordedStatsForGame = true
        val cur = _uiState.value.stats
        val winner = status.winner
        val updated = when {
            winner == null -> cur.copy(draws = cur.draws + 1)
            winner == _uiState.value.playerColor -> cur.copy(wins = cur.wins + 1)
            else -> cur.copy(losses = cur.losses + 1)
        }
        prefs.saveStats(updated)
        _uiState.value = _uiState.value.copy(stats = updated)
    }

    private fun persistCurrentGame() {
        val st = _uiState.value
        if (st.status.isGameOver) {
            prefs.clearSavedGame()
            return
        }
        prefs.saveGame(
            SavedGame(
                startFen = startFen,
                movesUci = board.moveHistory.map { it.move.toUci() },
                variant = st.activeVariant,
                mode = st.activeMode,
                difficulty = st.activeDifficulty,
                playerColor = st.playerColor,
                timeControl = st.activeTimeControl,
                whiteTimeMs = st.whiteTimeMs,
                blackTimeMs = st.blackTimeMs
            )
        )
    }

    private fun syncGameState(recomputeEval: Boolean = true, forceEvaluateStatus: Boolean = false) {
        val (wCap, bCap) = board.capturedPieces()
        val displayBoard = when {
            viewingMoveIndex == -2 -> ChessBoard(board.variant).apply { loadFen(startFen) }
            viewingMoveIndex in board.moveHistory.indices ->
                ChessBoard(board.variant).apply { loadFen(board.moveHistory[viewingMoveIndex].fenAfter) }
            else -> board
        }
        val lastRec = when {
            viewingMoveIndex == -2 -> null
            viewingMoveIndex in board.moveHistory.indices -> board.moveHistory[viewingMoveIndex]
            else -> board.moveHistory.lastOrNull()
        }

        val checkSq = if (displayBoard.isInCheck(displayBoard.turn)) {
            displayBoard.kingSquare(displayBoard.turn)
        } else {
            Square.NONE
        }

        val allUci = board.moveHistory.map { it.move.toUci() }
        val activeMode = _uiState.value.activeMode
        val showBook = _uiState.value.settings.showBookMoves &&
            board.variant == GameVariant.STANDARD &&
            (activeMode == GameMode.VS_AI || activeMode == GameMode.ANALYSIS) &&
            startFen == ChessBoard.STANDARD_START_FEN

        val displayPlyCount = when {
            viewingMoveIndex == -2 -> 0
            viewingMoveIndex in board.moveHistory.indices -> viewingMoveIndex + 1
            else -> board.moveHistory.size
        }
        val displayUci = allUci.take(displayPlyCount)
        val bookIndices = if (showBook && allUci.isNotEmpty()) {
            val set = HashSet<Int>()
            for (i in allUci.indices) {
                if (OpeningBook.isMoveInBook(allUci.subList(0, i), allUci[i])) {
                    set.add(i)
                } else {
                    break
                }
            }
            set
        } else {
            emptySet()
        }
        val activeMoveIdx = when {
            viewingMoveIndex == -2 -> -1
            viewingMoveIndex in board.moveHistory.indices -> viewingMoveIndex
            else -> board.moveHistory.lastIndex
        }
        val bookPopupSq = if (showBook && activeMoveIdx in bookIndices && lastRec != null) {
            lastRec.move.to
        } else {
            Square.NONE
        }
        val currentOpening = if (showBook) OpeningBook.detectOpening(displayUci) else null
        val bookSuggestions = if (showBook) OpeningBook.bookMovesFor(displayUci, displayBoard) else emptyList()

        val snap = BoardSnapshot(
            pieces = displayBoard.squares.toList(),
            turn = displayBoard.turn,
            selectedSquare = selectedSquare,
            legalTargets = currentLegalFromSelected.map { it.to }.toSet(),
            captureTargets = currentLegalFromSelected.filter { it.isEnPassant || displayBoard.pieceAt(it.to) != null }.map { it.to }.toSet(),
            lastMoveFrom = lastRec?.move?.from ?: Square.NONE,
            lastMoveTo = lastRec?.move?.to ?: Square.NONE,
            checkKingSquare = checkSq,
            hintFrom = if (viewingMoveIndex == -1) hintFrom else Square.NONE,
            hintTo = if (viewingMoveIndex == -1) hintTo else Square.NONE,
            isFlipped = isFlipped,
            variant = board.variant,
            preMoves = if (viewingMoveIndex == -1) preMoveQueue.toList() else emptyList(),
            bookPopupSquare = bookPopupSq
        )

        val liveStatus = if (!forceEvaluateStatus && (
                _uiState.value.status is GameStatus.Resignation ||
                    _uiState.value.status is GameStatus.TimeoutWin ||
                    _uiState.value.status is GameStatus.TimeoutDraw ||
                    _uiState.value.status is GameStatus.DrawByAgreement
                )
        ) {
            _uiState.value.status
        } else {
            board.evaluateStatus()
        }

        val claimReason = when {
            board.canClaimThreefoldDraw() -> "Trostruko ponavljanje pozicije"
            board.canClaimFiftyMoveDraw() -> "Pravilo 50 poteza"
            else -> null
        }

        val resultStr = when {
            liveStatus.winner == PieceColor.WHITE -> "1-0"
            liveStatus.winner == PieceColor.BLACK -> "0-1"
            liveStatus.isGameOver -> "1/2-1/2"
            else -> "*"
        }

        val hasHistory = board.moveHistory.isNotEmpty()
        val canBack = hasHistory && viewingMoveIndex != -2
        val canFwd = hasHistory && viewingMoveIndex != -1

        _uiState.value = _uiState.value.copy(
            status = liveStatus,
            boardSnapshot = snap,
            moveHistory = board.moveHistory.toList(),
            viewingMoveIndex = viewingMoveIndex,
            whiteCaptured = wCap,
            blackCaptured = bCap,
            materialBalance = board.materialBalance(),
            whiteChecksGiven = board.whiteChecksGiven,
            blackChecksGiven = board.blackChecksGiven,
            canClaimDraw = claimReason != null && !liveStatus.isGameOver,
            claimDrawReason = claimReason,
            canUndo = hasHistory,
            canRedo = redoStack.isNotEmpty() && !liveStatus.isGameOver,
            canHistoryBack = canBack,
            canHistoryForward = canFwd,
            fenString = displayBoard.toFen(),
            pgnString = board.toPgn(
                whiteName = if (_uiState.value.activeMode == GameMode.VS_AI && _uiState.value.playerColor == PieceColor.BLACK)
                    "AI (${_uiState.value.activeDifficulty.title})" else "Bijeli",
                blackName = if (_uiState.value.activeMode == GameMode.VS_AI && _uiState.value.playerColor == PieceColor.WHITE)
                    "AI (${_uiState.value.activeDifficulty.title})" else "Crni",
                result = resultStr
            ),
            currentOpening = currentOpening,
            bookMoves = bookSuggestions,
            bookMoveIndices = bookIndices,
            playedMovesUci = displayUci,
            preMoveCount = preMoveQueue.size
        )

        if (recomputeEval) {
            val copy = board.copy()
            val useSfEval = _uiState.value.settings.showEvalBar &&
                !_uiState.value.isAiThinking &&
                stockfish.isAvailable &&
                (copy.variant == GameVariant.STANDARD || copy.variant == GameVariant.CHESS960)
            viewModelScope.launch {
                val cp = withContext(Dispatchers.IO) {
                    if (useSfEval) {
                        stockfish.evaluatePositionCp(copy, isChess960 = (copy.variant == GameVariant.CHESS960))
                            ?: ai.evaluatePositionCp(copy)
                    } else {
                        ai.evaluatePositionCp(copy)
                    }
                }
                _uiState.value = _uiState.value.copy(evaluationCp = cp)
            }
        }
    }

    private fun makeSnapshot(
        b: ChessBoard,
        sel: Square,
        legal: List<Move>,
        hFrom: Square,
        hTo: Square,
        flipped: Boolean
    ): BoardSnapshot {
        val last = b.moveHistory.lastOrNull()
        val checkSq = if (b.isInCheck(b.turn)) b.kingSquare(b.turn) else Square.NONE
        return BoardSnapshot(
            pieces = b.squares.toList(),
            turn = b.turn,
            selectedSquare = sel,
            legalTargets = legal.map { it.to }.toSet(),
            captureTargets = legal.filter { it.isEnPassant || b.pieceAt(it.to) != null }.map { it.to }.toSet(),
            lastMoveFrom = last?.move?.from ?: Square.NONE,
            lastMoveTo = last?.move?.to ?: Square.NONE,
            checkKingSquare = checkSq,
            hintFrom = hFrom,
            hintTo = hTo,
            isFlipped = flipped,
            variant = b.variant
        )
    }

    // --- Tactical Puzzles ---
    fun loadPuzzle(index: Int) {
        val safeIdx = ((index % ChessPuzzles.ALL.size) + ChessPuzzles.ALL.size) % ChessPuzzles.ALL.size
        val puzzle = ChessPuzzles.ALL[safeIdx]
        puzzleBoard = ChessBoard(GameVariant.STANDARD)
        puzzleBoard.loadFen(puzzle.fen)
        puzzleSelectedSquare = Square.NONE
        puzzleLegalFromSelected = emptyList()
        puzzleHintFrom = Square.NONE
        puzzleHintTo = Square.NONE

        val sideToMove = puzzleBoard.turn
        _uiState.value = _uiState.value.copy(
            puzzleIndex = safeIdx,
            activePuzzle = puzzle,
            puzzleStep = 0,
            puzzleFeedback = "${sideToMove.displayName()} je na potezu — pronađi najbolji potez!",
            puzzleSolvedCurrent = false,
            puzzleShowHint = false,
            puzzleWrongFlash = false,
            puzzleBoardSnapshot = makeSnapshot(
                puzzleBoard,
                Square.NONE,
                emptyList(),
                Square.NONE,
                Square.NONE,
                flipped = (sideToMove == PieceColor.BLACK)
            )
        )
    }

    fun nextPuzzle() = loadPuzzle(_uiState.value.puzzleIndex + 1)
    fun retryPuzzle() = loadPuzzle(_uiState.value.puzzleIndex)

    fun showPuzzleHint() {
        val st = _uiState.value
        if (st.puzzleSolvedCurrent) return
        val expected = st.activePuzzle.solutionUci.getOrNull(st.puzzleStep) ?: return
        if (expected.length >= 4) {
            puzzleHintFrom = Square.fromAlgebraic(expected.substring(0, 2)) ?: Square.NONE
            puzzleHintTo = Square.fromAlgebraic(expected.substring(2, 4)) ?: Square.NONE
        }
        _uiState.value = st.copy(
            puzzleShowHint = true,
            puzzleBoardSnapshot = makeSnapshot(
                puzzleBoard,
                puzzleSelectedSquare,
                puzzleLegalFromSelected,
                puzzleHintFrom,
                puzzleHintTo,
                flipped = st.puzzleBoardSnapshot.isFlipped
            )
        )
    }

    fun onPuzzleSquareTapped(sq: Square) {
        val st = _uiState.value
        if (st.puzzleSolvedCurrent) return

        if (puzzleSelectedSquare.isValid()) {
            val matching = puzzleLegalFromSelected.filter { it.to == sq }
            if (matching.isNotEmpty()) {
                val chosen = matching.firstOrNull { it.promotion == PieceType.QUEEN } ?: matching.first()
                verifyPuzzleMove(chosen)
                return
            }
        }

        val p = puzzleBoard.pieceAt(sq)
        if (p != null && p.color == puzzleBoard.turn) {
            puzzleSelectedSquare = sq
            puzzleLegalFromSelected = puzzleBoard.legalMovesFrom(sq)
        } else {
            puzzleSelectedSquare = Square.NONE
            puzzleLegalFromSelected = emptyList()
        }
        _uiState.value = st.copy(
            puzzleWrongFlash = false,
            puzzleBoardSnapshot = makeSnapshot(
                puzzleBoard,
                puzzleSelectedSquare,
                puzzleLegalFromSelected,
                puzzleHintFrom,
                puzzleHintTo,
                flipped = st.puzzleBoardSnapshot.isFlipped
            )
        )
    }

    fun onPuzzlePieceDragged(from: Square, to: Square) {
        val st = _uiState.value
        if (st.puzzleSolvedCurrent || from == to) return
        val matching = puzzleBoard.legalMovesFrom(from).filter { it.to == to }
        if (matching.isNotEmpty()) {
            val chosen = matching.firstOrNull { it.promotion == PieceType.QUEEN } ?: matching.first()
            verifyPuzzleMove(chosen)
        }
    }

    private fun verifyPuzzleMove(move: Move) {
        val st = _uiState.value
        val expectedUci = st.activePuzzle.solutionUci.getOrNull(st.puzzleStep) ?: return
        val isCorrectUci = move.toUci() == expectedUci ||
            (expectedUci.length == 5 && move.toUci().startsWith(expectedUci.substring(0, 4)) && move.promotion == PieceType.QUEEN)

        // Also accept any alternative instant checkmate on Mate-in-1 puzzles!
        val checkAltMate = st.activePuzzle.category == "Mat u 1" && run {
            val test = puzzleBoard.copy()
            test.applyMove(move)
            test.evaluateStatus() is GameStatus.Checkmate
        }

        if (isCorrectUci || checkAltMate) {
            puzzleBoard.applyMove(move)
            puzzleSelectedSquare = Square.NONE
            puzzleLegalFromSelected = emptyList()
            puzzleHintFrom = Square.NONE
            puzzleHintTo = Square.NONE

            val nextStep = st.puzzleStep + 1
            if (checkAltMate || nextStep >= st.activePuzzle.solutionUci.size) {
                sound.playPuzzleCorrect()
                val alreadySolved = st.activePuzzle.id in st.solvedPuzzleIds
                val newSolvedIds = st.solvedPuzzleIds + st.activePuzzle.id
                val curStats = st.stats
                val newStreak = curStats.puzzleStreak + 1
                val updatedStats = curStats.copy(
                    puzzlesSolved = if (alreadySolved) curStats.puzzlesSolved else curStats.puzzlesSolved + 1,
                    puzzleStreak = newStreak,
                    bestPuzzleStreak = maxOf(curStats.bestPuzzleStreak, newStreak)
                )
                prefs.saveStats(updatedStats)
                prefs.saveSolvedPuzzleIds(newSolvedIds)
                _uiState.value = st.copy(
                    puzzleStep = nextStep,
                    puzzleSolvedCurrent = true,
                    puzzleWrongFlash = false,
                    puzzleFeedback = "Točno! ${st.activePuzzle.explanation}",
                    solvedPuzzleIds = newSolvedIds,
                    stats = updatedStats,
                    puzzleBoardSnapshot = makeSnapshot(
                        puzzleBoard, Square.NONE, emptyList(), Square.NONE, Square.NONE,
                        flipped = st.puzzleBoardSnapshot.isFlipped
                    )
                )
            } else {
                // Play opponent's forced reply after short pause
                sound.playMove()
                val replyUci = st.activePuzzle.solutionUci[nextStep]
                _uiState.value = st.copy(
                    puzzleStep = nextStep,
                    puzzleFeedback = "Odličan potez! Protivnik odgovara...",
                    puzzleBoardSnapshot = makeSnapshot(
                        puzzleBoard, Square.NONE, emptyList(), Square.NONE, Square.NONE,
                        flipped = st.puzzleBoardSnapshot.isFlipped
                    )
                )
                viewModelScope.launch {
                    delay(480L)
                    puzzleBoard.applyUciMove(replyUci)
                    sound.playMove()
                    _uiState.value = _uiState.value.copy(
                        puzzleStep = nextStep + 1,
                        puzzleFeedback = "Sada završi zadatak — pronađi mat!",
                        puzzleBoardSnapshot = makeSnapshot(
                            puzzleBoard, Square.NONE, emptyList(), Square.NONE, Square.NONE,
                            flipped = _uiState.value.puzzleBoardSnapshot.isFlipped
                        )
                    )
                }
            }
        } else {
            sound.playPuzzleWrong()
            puzzleSelectedSquare = Square.NONE
            puzzleLegalFromSelected = emptyList()
            val curStats = st.stats.copy(puzzleStreak = 0)
            prefs.saveStats(curStats)
            _uiState.value = st.copy(
                puzzleWrongFlash = true,
                puzzleFeedback = "Nije najbolji potez — pokušaj ponovno ili uključi savjet.",
                stats = curStats,
                puzzleBoardSnapshot = makeSnapshot(
                    puzzleBoard, Square.NONE, emptyList(), puzzleHintFrom, puzzleHintTo,
                    flipped = st.puzzleBoardSnapshot.isFlipped
                )
            )
        }
    }

    // --- Settings & Stats ---
    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val updated = transform(_uiState.value.settings)
        sound.soundEnabled = updated.soundEnabled
        sound.hapticsEnabled = updated.hapticsEnabled
        prefs.saveSettings(updated)
        _uiState.value = _uiState.value.copy(settings = updated)
    }

    fun resetAllStats() {
        prefs.resetStats()
        _uiState.value = _uiState.value.copy(
            stats = GameStats(),
            solvedPuzzleIds = emptySet()
        )
        showToast("Statistika je poništena.")
    }

    fun showToast(msg: String) {
        _uiState.value = _uiState.value.copy(toastMessage = msg)
    }

    fun clearToast() {
        _uiState.value = _uiState.value.copy(toastMessage = null)
    }

    override fun onCleared() {
        super.onCleared()
        aiJob?.cancel()
        clockJob?.cancel()
        stockfish.shutdown()
    }
}
