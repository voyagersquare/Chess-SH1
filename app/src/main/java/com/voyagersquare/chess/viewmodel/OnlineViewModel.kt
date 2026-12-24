package com.voyagersquare.chess.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.voyagersquare.chess.audio.SoundManager
import com.voyagersquare.chess.data.PreferencesManager
import com.voyagersquare.chess.engine.ChessBoard
import com.voyagersquare.chess.model.CustomTimeSetting
import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.Move
import com.voyagersquare.chess.model.MoveRecord
import com.voyagersquare.chess.model.Piece
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceType
import com.voyagersquare.chess.model.Square
import com.voyagersquare.chess.online.LichessAccount
import com.voyagersquare.chess.online.LichessClient
import com.voyagersquare.chess.online.LichessEvent
import com.voyagersquare.chess.online.LichessGameFull
import com.voyagersquare.chess.online.LichessGameState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class OnlineTimeOption(
    val label: String,
    val minutes: Int,
    val incrementSec: Int,
    val seekSupported: Boolean
) {
    BLITZ_3_2("3+2", 3, 2, false),
    BLITZ_5_0("5+0", 5, 0, false),
    RAPID_10_0("10+0", 10, 0, true),
    RAPID_15_10("15+10", 15, 10, true),
    RAPID_15_15("15+15", 15, 15, true),
    CLASSICAL_30_0("30+0", 30, 0, true),
    CUSTOM("Prilagođeno", 12, 5, true)
}

data class IncomingChallenge(val id: String, val fromName: String)

data class OnlineUiState(
    val isConnecting: Boolean = false,
    val isConnected: Boolean = false,
    val tokenInput: String = "",
    val account: LichessAccount? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    // Lobby options
    val selectedVariant: GameVariant = GameVariant.STANDARD,
    val selectedTime: OnlineTimeOption = OnlineTimeOption.RAPID_10_0,
    val customTime: CustomTimeSetting = CustomTimeSetting(minutes = 12, incrementSeconds = 5),
    val selectedRated: Boolean = false,
    val selectedColor: String = "random",
    val friendUsername: String = "",
    val isSeeking: Boolean = false,
    val incomingChallenge: IncomingChallenge? = null,
    // Active game state
    val activeGameId: String? = null,
    val activeGameVariant: GameVariant = GameVariant.STANDARD,
    val isRatedGame: Boolean = false,
    val myColor: PieceColor = PieceColor.WHITE,
    val whiteName: String = "Bijeli",
    val whiteRating: Int? = null,
    val blackName: String = "Crni",
    val blackRating: Int? = null,
    val whiteTimeMs: Long = 600_000L,
    val blackTimeMs: Long = 600_000L,
    val gameStatus: String = "started",
    val gameWinner: String? = null,
    val opponentOfferedDraw: Boolean = false,
    val iOfferedDraw: Boolean = false,
    val moveHistory: List<MoveRecord> = emptyList(),
    val viewingMoveIndex: Int = -1, // -1 live, -2 startpos
    val canHistoryBack: Boolean = false,
    val canHistoryForward: Boolean = false,
    val whiteCaptured: List<Piece> = emptyList(),
    val blackCaptured: List<Piece> = emptyList(),
    val materialBalance: Int = 0,
    val boardSnapshot: BoardSnapshot = BoardSnapshot(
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
    ),
    val pendingPromotion: PendingPromotion? = null,
    val isSendingMove: Boolean = false,
    val preMoveCount: Int = 0
) {
    val isGameFinished: Boolean
        get() = gameStatus != "created" && gameStatus != "started"

    val effectiveMinutes: Int
        get() = if (selectedTime == OnlineTimeOption.CUSTOM) customTime.safeMinutes.coerceAtLeast(1) else selectedTime.minutes

    val effectiveIncrementSec: Int
        get() = if (selectedTime == OnlineTimeOption.CUSTOM) customTime.safeIncrement else selectedTime.incrementSec

    val effectiveTimeLabel: String
        get() = if (selectedTime == OnlineTimeOption.CUSTOM) "$effectiveMinutes+$effectiveIncrementSec" else selectedTime.label

    val effectiveSeekSupported: Boolean
        get() = if (selectedTime == OnlineTimeOption.CUSTOM) CustomTimeSetting(effectiveMinutes, effectiveIncrementSec).isSeekCompatible() else selectedTime.seekSupported

    fun resultBanner(): String = when {
        !isGameFinished -> ""
        gameStatus == "aborted" -> "Partija prekinuta"
        gameStatus == "draw" || gameStatus == "stalemate" -> "Remi!"
        gameWinner == "white" -> if (myColor == PieceColor.WHITE) "Pobjeda! (Bijeli)" else "Poraz (Bijeli pobijedio)"
        gameWinner == "black" -> if (myColor == PieceColor.BLACK) "Pobjeda! (Crni)" else "Poraz (Crni pobijedio)"
        else -> "Partija završena ($gameStatus)"
    }
}

class OnlineViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesManager(application)
    private val sound = SoundManager(application)
    private val client = LichessClient()

    private var savedToken: String = ""
    private var eventStreamJob: Job? = null
    private var seekJob: Job? = null
    private var gameStreamJob: Job? = null
    private var clockJob: Job? = null

    private var board = ChessBoard(GameVariant.STANDARD)
    private var initialFen = "startpos"
    private var myColor = PieceColor.WHITE
    private var isFlipped = false
    private var selectedSquare = Square.NONE
    private var legalFromSelected: List<Move> = emptyList()
    private var viewingMoveIndex = -1
    private var lastSyncedMoveCount = 0
    private val preMoveQueue = ArrayList<Pair<Square, Square>>()

    private val _uiState = MutableStateFlow(OnlineUiState())
    val uiState: StateFlow<OnlineUiState> = _uiState.asStateFlow()

    fun syncSoundSettings(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        sound.soundEnabled = soundEnabled
        sound.hapticsEnabled = hapticsEnabled
    }

    fun onPiecePickup() = sound.playPickup()
    fun onPieceSlide() = sound.playSlide()

    fun clearPreMoves() {
        if (preMoveQueue.isEmpty()) return
        preMoveQueue.clear()
        selectedSquare = Square.NONE
        legalFromSelected = emptyList()
        _uiState.value = _uiState.value.copy(preMoveCount = 0, boardSnapshot = makeSnapshot())
    }

    init {
        val settings = prefs.loadSettings()
        sound.soundEnabled = settings.soundEnabled
        sound.hapticsEnabled = settings.hapticsEnabled
        val (oMin, oInc) = prefs.loadOnlineCustomTime()
        _uiState.value = _uiState.value.copy(customTime = CustomTimeSetting(oMin, oInc))

        val stored = prefs.loadLichessToken()
        if (stored.isNotBlank()) {
            _uiState.value = _uiState.value.copy(tokenInput = stored)
            connectWithToken(stored, silent = true)
        }
    }

    fun onTokenInputChanged(value: String) {
        _uiState.value = _uiState.value.copy(tokenInput = value, errorMessage = null)
    }

    fun selectVariant(variant: GameVariant) {
        _uiState.value = _uiState.value.copy(selectedVariant = variant)
    }

    fun selectTimeOption(option: OnlineTimeOption) {
        _uiState.value = _uiState.value.copy(selectedTime = option)
    }

    fun setCustomTime(minutes: Int, incrementSec: Int) {
        val clean = CustomTimeSetting(minutes.coerceIn(1, 180), incrementSec.coerceIn(0, 60))
        prefs.saveOnlineCustomTime(clean.safeMinutes, clean.safeIncrement)
        _uiState.value = _uiState.value.copy(
            customTime = clean,
            selectedTime = OnlineTimeOption.CUSTOM
        )
    }

    fun toggleRated(rated: Boolean) {
        _uiState.value = _uiState.value.copy(selectedRated = rated)
    }

    fun selectColor(color: String) {
        _uiState.value = _uiState.value.copy(selectedColor = color)
    }

    fun onFriendUsernameChanged(name: String) {
        _uiState.value = _uiState.value.copy(friendUsername = name, errorMessage = null)
    }

    fun connectWithToken(token: String = _uiState.value.tokenInput, silent: Boolean = false) {
        val clean = token.trim()
        if (clean.isBlank()) {
            if (!silent) _uiState.value = _uiState.value.copy(errorMessage = "Zalijepi svoj Lichess token.")
            return
        }
        _uiState.value = _uiState.value.copy(isConnecting = true, errorMessage = null, statusMessage = null)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { client.verifyToken(clean) }
            if (result.isSuccess && result.value != null) {
                savedToken = clean
                val acc = result.value
                prefs.saveLichessAuth(clean, acc.username)
                _uiState.value = _uiState.value.copy(
                    isConnecting = false,
                    isConnected = true,
                    account = acc,
                    tokenInput = clean,
                    statusMessage = "Povezan kao ${acc.username}"
                )
                startEventStream()
            } else {
                _uiState.value = _uiState.value.copy(
                    isConnecting = false,
                    isConnected = false,
                    errorMessage = if (silent) null else (result.error ?: "Prijava nije uspjela.")
                )
            }
        }
    }

    fun disconnect() {
        cancelSeek()
        eventStreamJob?.cancel()
        gameStreamJob?.cancel()
        clockJob?.cancel()
        savedToken = ""
        prefs.clearLichessAuth()
        _uiState.value = OnlineUiState()
    }

    private fun startEventStream() {
        eventStreamJob?.cancel()
        val token = savedToken
        if (token.isBlank()) return
        eventStreamJob = viewModelScope.launch(Dispatchers.IO) {
            client.streamEvents(
                token = token,
                onEvent = { ev ->
                    viewModelScope.launch(Dispatchers.Main) {
                        when (ev) {
                            is LichessEvent.GameStart -> {
                                cancelSeek()
                                openOnlineGame(ev.gameId)
                            }
                            is LichessEvent.GameFinish -> {
                                _uiState.value = _uiState.value.copy(statusMessage = "Partija završena.")
                            }
                            is LichessEvent.Challenge -> {
                                _uiState.value = _uiState.value.copy(
                                    incomingChallenge = IncomingChallenge(ev.challengeId, ev.challengerName)
                                )
                            }
                        }
                    }
                },
                onError = { err ->
                    viewModelScope.launch(Dispatchers.Main) {
                        _uiState.value = _uiState.value.copy(errorMessage = err)
                    }
                }
            )
        }
    }

    fun acceptIncomingChallenge() {
        val ch = _uiState.value.incomingChallenge ?: return
        _uiState.value = _uiState.value.copy(incomingChallenge = null)
        viewModelScope.launch(Dispatchers.IO) {
            val res = client.acceptChallenge(savedToken, ch.id)
            if (!res.isSuccess) {
                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(errorMessage = res.error ?: "Nije moguće prihvatiti izazov.")
                }
            }
        }
    }

    fun dismissIncomingChallenge() {
        _uiState.value = _uiState.value.copy(incomingChallenge = null)
    }

    fun startSeek() {
        if (savedToken.isBlank() || _uiState.value.isSeeking) return
        val st = _uiState.value
        val useMin = if (st.effectiveSeekSupported) st.effectiveMinutes else 10
        val useInc = if (st.effectiveSeekSupported) st.effectiveIncrementSec else 0
        if (!st.effectiveSeekSupported) {
            _uiState.value = st.copy(
                selectedTime = OnlineTimeOption.RAPID_10_0,
                statusMessage = "Lichess Board API za traženje u predvorju zahtijeva Rapid/Klasični tempo (≥ 8 min) — postavljeno 10+0."
            )
        } else {
            _uiState.value = st.copy(errorMessage = null, statusMessage = "Tražim protivnika ($useMin+$useInc)...")
        }

        _uiState.value = _uiState.value.copy(isSeeking = true)
        seekJob = viewModelScope.launch(Dispatchers.IO) {
            val res = client.createSeek(
                token = savedToken,
                timeMinutes = useMin,
                incrementSeconds = useInc,
                variant = st.selectedVariant,
                rated = st.selectedRated,
                color = st.selectedColor
            )
            withContext(Dispatchers.Main) {
                _uiState.value = _uiState.value.copy(
                    isSeeking = false,
                    errorMessage = if (!res.isSuccess) res.error else _uiState.value.errorMessage
                )
            }
        }
    }

    fun cancelSeek() {
        seekJob?.cancel()
        seekJob = null
        if (_uiState.value.isSeeking) {
            _uiState.value = _uiState.value.copy(isSeeking = false, statusMessage = "Traženje otkazano.")
        }
    }

    fun challengeFriend() {
        val st = _uiState.value
        if (savedToken.isBlank()) return
        val target = st.friendUsername.trim()
        if (target.isBlank()) {
            _uiState.value = st.copy(errorMessage = "Upiši Lichess korisničko ime prijatelja.")
            return
        }
        val min = st.effectiveMinutes
        val inc = st.effectiveIncrementSec
        _uiState.value = st.copy(errorMessage = null, statusMessage = "Šaljem izazov igraču $target ($min+$inc)...")
        viewModelScope.launch(Dispatchers.IO) {
            val res = client.challengePlayer(
                token = savedToken,
                username = target,
                timeMinutes = min,
                incrementSeconds = inc,
                variant = st.selectedVariant,
                rated = st.selectedRated,
                color = st.selectedColor
            )
            withContext(Dispatchers.Main) {
                if (res.isSuccess) {
                    _uiState.value = _uiState.value.copy(
                        statusMessage = "Izazov poslan! Čekam da $target prihvati..."
                    )
                } else {
                    _uiState.value = _uiState.value.copy(errorMessage = res.error)
                }
            }
        }
    }

    fun challengeLichessAi(level: Int = 3) {
        val st = _uiState.value
        if (savedToken.isBlank()) return
        val min = st.effectiveMinutes
        val inc = st.effectiveIncrementSec
        _uiState.value = st.copy(errorMessage = null, statusMessage = "Pokrećem partiju protiv Lichess AI ($min+$inc)...")
        viewModelScope.launch(Dispatchers.IO) {
            val res = client.challengeAi(
                token = savedToken,
                level = level,
                timeMinutes = min,
                incrementSeconds = inc,
                variant = st.selectedVariant,
                color = st.selectedColor
            )
            withContext(Dispatchers.Main) {
                if (!res.isSuccess) {
                    _uiState.value = _uiState.value.copy(errorMessage = res.error)
                } else if (!res.value.isNullOrBlank()) {
                    openOnlineGame(res.value)
                }
            }
        }
    }

    private fun openOnlineGame(gameId: String) {
        if (_uiState.value.activeGameId == gameId && gameStreamJob?.isActive == true) return
        gameStreamJob?.cancel()
        clockJob?.cancel()
        selectedSquare = Square.NONE
        legalFromSelected = emptyList()
        viewingMoveIndex = -1
        lastSyncedMoveCount = 0
        preMoveQueue.clear()

        _uiState.value = _uiState.value.copy(
            activeGameId = gameId,
            errorMessage = null,
            statusMessage = "Učitavam partiju...",
            gameStatus = "started",
            gameWinner = null,
            opponentOfferedDraw = false,
            iOfferedDraw = false,
            viewingMoveIndex = -1,
            canHistoryBack = false,
            canHistoryForward = false,
            pendingPromotion = null,
            isSendingMove = false,
            preMoveCount = 0
        )

        gameStreamJob = viewModelScope.launch(Dispatchers.IO) {
            client.streamGame(
                token = savedToken,
                gameId = gameId,
                onFull = { full ->
                    viewModelScope.launch(Dispatchers.Main) { applyGameFull(full) }
                },
                onState = { state ->
                    viewModelScope.launch(Dispatchers.Main) { applyGameState(state) }
                },
                onError = { err ->
                    viewModelScope.launch(Dispatchers.Main) {
                        _uiState.value = _uiState.value.copy(errorMessage = err)
                    }
                }
            )
        }
    }

    private fun applyGameFull(full: LichessGameFull) {
        val myId = _uiState.value.account?.id.orEmpty()
        myColor = full.myColor(myId)
        isFlipped = (myColor == PieceColor.BLACK)
        initialFen = full.initialFen
        val variant = full.toGameVariant()

        board = ChessBoard(variant)
        if (initialFen != "startpos") {
            board.loadFen(initialFen)
        }

        _uiState.value = _uiState.value.copy(
            activeGameId = full.id,
            activeGameVariant = variant,
            isRatedGame = full.rated,
            myColor = myColor,
            whiteName = full.white.name,
            whiteRating = full.white.rating,
            blackName = full.black.name,
            blackRating = full.black.rating,
            statusMessage = null
        )

        applyGameState(full.state, initialSync = true)
    }

    private fun applyGameState(state: LichessGameState, initialSync: Boolean = false) {
        val variant = _uiState.value.activeGameVariant
        val prevCount = lastSyncedMoveCount

        // Replay cleanly from initial position when move list differs
        if (initialSync || state.moves.size != board.moveHistory.size) {
            board = ChessBoard(variant)
            if (initialFen != "startpos") {
                board.loadFen(initialFen)
            }
            for (uci in state.moves) {
                board.applyUciMove(uci)
            }
        }

        val movedNow = !initialSync && state.moves.size > prevCount
        lastSyncedMoveCount = state.moves.size

        if (movedNow) {
            val last = board.moveHistory.lastOrNull()
            when {
                last?.isCheck == true -> sound.playCheck()
                last?.move?.isCastle == true -> sound.playCastle()
                last?.captured != null -> sound.playCapture()
                else -> sound.playMove()
            }
        }

        val opponentDraw = if (myColor == PieceColor.WHITE) state.blackOfferedDraw else state.whiteOfferedDraw
        val myDraw = if (myColor == PieceColor.WHITE) state.whiteOfferedDraw else state.blackOfferedDraw

        val finishedNow = state.status != "created" && state.status != "started"
        if (finishedNow && !_uiState.value.isGameFinished) {
            clockJob?.cancel()
            preMoveQueue.clear()
            val won = (state.winner == "white" && myColor == PieceColor.WHITE) ||
                (state.winner == "black" && myColor == PieceColor.BLACK)
            sound.playGameOver(won || state.winner == null)
        }

        if (movedNow) {
            viewingMoveIndex = -1
        }
        selectedSquare = Square.NONE
        legalFromSelected = emptyList()

        val (wCap, bCap) = board.capturedPieces()
        val hasHist = board.moveHistory.isNotEmpty()
        _uiState.value = _uiState.value.copy(
            whiteTimeMs = state.wtimeMs,
            blackTimeMs = state.btimeMs,
            gameStatus = state.status,
            gameWinner = state.winner,
            opponentOfferedDraw = opponentDraw,
            iOfferedDraw = myDraw,
            moveHistory = board.moveHistory.toList(),
            viewingMoveIndex = viewingMoveIndex,
            canHistoryBack = hasHist && viewingMoveIndex != -2,
            canHistoryForward = hasHist && viewingMoveIndex != -1,
            whiteCaptured = wCap,
            blackCaptured = bCap,
            materialBalance = board.materialBalance(),
            boardSnapshot = makeSnapshot(),
            isSendingMove = false,
            preMoveCount = preMoveQueue.size
        )

        if (!finishedNow && board.moveHistory.size >= 2) {
            startClockTick()
        } else {
            clockJob?.cancel()
        }

        // Auto-submit next queued pre-move online!
        if (!finishedNow && movedNow && board.turn == myColor && preMoveQueue.isNotEmpty()) {
            val (pFrom, pTo) = preMoveQueue.removeAt(0)
            val matching = board.legalMovesFrom(pFrom).filter { it.to == pTo }
            val move = matching.firstOrNull { it.promotion == PieceType.QUEEN } ?: matching.firstOrNull()
            if (move != null) {
                _uiState.value = _uiState.value.copy(preMoveCount = preMoveQueue.size, boardSnapshot = makeSnapshot())
                submitMove(move)
            } else {
                preMoveQueue.clear()
                _uiState.value = _uiState.value.copy(preMoveCount = 0, boardSnapshot = makeSnapshot())
            }
        }
    }

    private fun startClockTick() {
        if (clockJob?.isActive == true) return
        clockJob = viewModelScope.launch {
            var lastTick = System.currentTimeMillis()
            while (true) {
                delay(150L)
                val now = System.currentTimeMillis()
                val delta = now - lastTick
                lastTick = now

                val st = _uiState.value
                if (st.activeGameId == null || st.isGameFinished) break

                if (board.turn == PieceColor.WHITE) {
                    _uiState.value = st.copy(whiteTimeMs = (st.whiteTimeMs - delta).coerceAtLeast(0L))
                } else {
                    _uiState.value = st.copy(blackTimeMs = (st.blackTimeMs - delta).coerceAtLeast(0L))
                }
            }
        }
    }

    private fun virtualPieceAtAfterPreMoves(sq: Square): Piece? {
        val arr = board.squares.copyOf()
        for ((f, t) in preMoveQueue) {
            arr[t.index] = arr[f.index]
            arr[f.index] = null
        }
        return arr.getOrNull(sq.index)
    }

    fun onSquareTapped(sq: Square) {
        val st = _uiState.value
        if (st.activeGameId == null || st.isGameFinished || st.pendingPromotion != null) return
        if (viewingMoveIndex != -1) {
            viewMoveAt(-1)
            return
        }

        // Unlimited online pre-moves when waiting for opponent or sending move
        if (board.turn != myColor || st.isSendingMove) {
            if (selectedSquare.isValid() && selectedSquare != sq) {
                val p = virtualPieceAtAfterPreMoves(selectedSquare)
                if (p != null && p.color == myColor) {
                    preMoveQueue.add(selectedSquare to sq)
                    sound.playPremove()
                    selectedSquare = Square.NONE
                    legalFromSelected = emptyList()
                    _uiState.value = st.copy(preMoveCount = preMoveQueue.size, boardSnapshot = makeSnapshot())
                    return
                }
            }
            val p = virtualPieceAtAfterPreMoves(sq)
            if (p != null && p.color == myColor) {
                selectedSquare = sq
                legalFromSelected = emptyList()
                sound.playPickup()
            } else {
                selectedSquare = Square.NONE
                legalFromSelected = emptyList()
            }
            _uiState.value = st.copy(boardSnapshot = makeSnapshot())
            return
        }

        if (selectedSquare.isValid()) {
            val matching = legalFromSelected.filter { it.to == sq }
            if (matching.isNotEmpty()) {
                attemptMove(selectedSquare, sq, matching)
                return
            }
        }

        val p = board.pieceAt(sq)
        if (p != null && p.color == myColor) {
            selectedSquare = sq
            legalFromSelected = board.legalMovesFrom(sq)
            sound.playPickup()
        } else {
            selectedSquare = Square.NONE
            legalFromSelected = emptyList()
        }
        _uiState.value = st.copy(boardSnapshot = makeSnapshot())
    }

    fun onPieceDragged(from: Square, to: Square) {
        val st = _uiState.value
        if (st.activeGameId == null || st.isGameFinished || st.pendingPromotion != null || viewingMoveIndex != -1) return
        if (from == to) return
        if (board.turn != myColor || st.isSendingMove) {
            val p = virtualPieceAtAfterPreMoves(from)
            if (p != null && p.color == myColor) {
                preMoveQueue.add(from to to)
                sound.playPremove()
                selectedSquare = Square.NONE
                legalFromSelected = emptyList()
                _uiState.value = st.copy(preMoveCount = preMoveQueue.size, boardSnapshot = makeSnapshot())
            }
            return
        }
        val matching = board.legalMovesFrom(from).filter { it.to == to }
        if (matching.isNotEmpty()) {
            attemptMove(from, to, matching)
        }
    }

    private fun attemptMove(from: Square, to: Square, matching: List<Move>) {
        if (matching.any { it.promotion != null }) {
            _uiState.value = _uiState.value.copy(
                pendingPromotion = PendingPromotion(from, to, myColor)
            )
            return
        }
        submitMove(matching.first())
    }

    fun completePromotion(type: PieceType) {
        val pending = _uiState.value.pendingPromotion ?: return
        _uiState.value = _uiState.value.copy(pendingPromotion = null)
        val move = board.legalMovesFrom(pending.from).firstOrNull {
            it.to == pending.to && it.promotion == type
        } ?: return
        submitMove(move)
    }

    fun cancelPromotion() {
        _uiState.value = _uiState.value.copy(pendingPromotion = null)
        selectedSquare = Square.NONE
        legalFromSelected = emptyList()
        _uiState.value = _uiState.value.copy(boardSnapshot = makeSnapshot())
    }

    private fun submitMove(move: Move) {
        val gameId = _uiState.value.activeGameId ?: return
        // In Chess960, Lichess Board API accepts king-to-rook castling notation
        val uci = if (board.variant == GameVariant.CHESS960 && move.isCastle) {
            "${move.from.toAlgebraic()}${move.castleRookFrom.toAlgebraic()}"
        } else {
            move.toUci()
        }
        selectedSquare = Square.NONE
        legalFromSelected = emptyList()
        _uiState.value = _uiState.value.copy(isSendingMove = true, errorMessage = null, boardSnapshot = makeSnapshot())

        viewModelScope.launch(Dispatchers.IO) {
            val res = client.makeMove(savedToken, gameId, uci)
            if (!res.isSuccess) {
                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(
                        isSendingMove = false,
                        errorMessage = "Potez odbijen: ${res.error}"
                    )
                }
            }
        }
    }

    fun flipBoard() {
        isFlipped = !isFlipped
        _uiState.value = _uiState.value.copy(boardSnapshot = makeSnapshot())
    }

    fun viewMoveAt(index: Int) {
        val hist = board.moveHistory
        viewingMoveIndex = when {
            hist.isEmpty() -> -1
            index == -2 -> -2
            index < 0 || index >= hist.lastIndex -> -1
            else -> index
        }
        selectedSquare = Square.NONE
        legalFromSelected = emptyList()
        _uiState.value = _uiState.value.copy(
            viewingMoveIndex = viewingMoveIndex,
            canHistoryBack = hist.isNotEmpty() && viewingMoveIndex != -2,
            canHistoryForward = hist.isNotEmpty() && viewingMoveIndex != -1,
            boardSnapshot = makeSnapshot()
        )
    }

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
            viewMoveAt(next)
        }
    }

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
            viewMoveAt(next)
        }
    }

    fun offerOrAcceptDraw() {
        val gameId = _uiState.value.activeGameId ?: return
        viewModelScope.launch(Dispatchers.IO) {
            client.offerOrAcceptDraw(savedToken, gameId)
        }
    }

    fun declineDraw() {
        val gameId = _uiState.value.activeGameId ?: return
        viewModelScope.launch(Dispatchers.IO) {
            client.declineDraw(savedToken, gameId)
        }
    }

    fun resignOrAbort() {
        val gameId = _uiState.value.activeGameId ?: return
        val shouldAbort = board.moveHistory.size < 2
        viewModelScope.launch(Dispatchers.IO) {
            if (shouldAbort) client.abort(savedToken, gameId)
            else client.resign(savedToken, gameId)
        }
    }

    fun leaveOnlineGame() {
        gameStreamJob?.cancel()
        clockJob?.cancel()
        selectedSquare = Square.NONE
        legalFromSelected = emptyList()
        viewingMoveIndex = -1
        preMoveQueue.clear()
        _uiState.value = _uiState.value.copy(
            activeGameId = null,
            gameStatus = "started",
            gameWinner = null,
            opponentOfferedDraw = false,
            iOfferedDraw = false,
            viewingMoveIndex = -1,
            canHistoryBack = false,
            canHistoryForward = false,
            errorMessage = null,
            statusMessage = null,
            pendingPromotion = null,
            isSendingMove = false,
            preMoveCount = 0
        )
    }

    private fun makeSnapshot(): BoardSnapshot {
        val displayBoard = when {
            viewingMoveIndex == -2 -> {
                ChessBoard(board.variant).apply {
                    if (initialFen != "startpos") loadFen(initialFen)
                }
            }
            viewingMoveIndex in board.moveHistory.indices ->
                ChessBoard(board.variant).apply { loadFen(board.moveHistory[viewingMoveIndex].fenAfter) }
            else -> board
        }
        val last = when {
            viewingMoveIndex == -2 -> null
            viewingMoveIndex in board.moveHistory.indices -> board.moveHistory[viewingMoveIndex]
            else -> board.moveHistory.lastOrNull()
        }
        val checkSq = if (displayBoard.isInCheck(displayBoard.turn)) displayBoard.kingSquare(displayBoard.turn) else Square.NONE
        return BoardSnapshot(
            pieces = displayBoard.squares.toList(),
            turn = displayBoard.turn,
            selectedSquare = if (viewingMoveIndex == -1) selectedSquare else Square.NONE,
            legalTargets = if (viewingMoveIndex == -1) legalFromSelected.map { it.to }.toSet() else emptySet(),
            captureTargets = if (viewingMoveIndex == -1) {
                legalFromSelected.filter { it.isEnPassant || board.pieceAt(it.to) != null }.map { it.to }.toSet()
            } else emptySet(),
            lastMoveFrom = last?.move?.from ?: Square.NONE,
            lastMoveTo = last?.move?.to ?: Square.NONE,
            checkKingSquare = checkSq,
            hintFrom = Square.NONE, // Fair-play: never show hints online
            hintTo = Square.NONE,
            isFlipped = isFlipped,
            variant = board.variant,
            preMoves = if (viewingMoveIndex == -1) preMoveQueue.toList() else emptyList()
        )
    }

    override fun onCleared() {
        super.onCleared()
        seekJob?.cancel()
        gameStreamJob?.cancel()
        eventStreamJob?.cancel()
        clockJob?.cancel()
    }
}
