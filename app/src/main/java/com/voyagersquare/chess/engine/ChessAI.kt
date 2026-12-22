package com.voyagersquare.chess.engine

import com.voyagersquare.chess.model.Difficulty
import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.Move
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceType
import com.voyagersquare.chess.model.Square
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/**
 * Built-in alpha-beta chess engine with 5 difficulty levels, quiescence search,
 * transposition table, killer moves, MVV-LVA ordering, opening book, and variant-aware evaluation.
 */
class ChessAI {

    private companion object {
        const val INF = 100_000
        const val MATE_SCORE = 50_000
        const val MAX_PLY = 32
        const val TT_EXACT = 0
        const val TT_LOWER = 1
        const val TT_UPPER = 2
        const val MAX_TT_SIZE = 80_000

        // Centipawn values
        val PIECE_VALUES = intArrayOf(
            100,   // PAWN
            320,   // KNIGHT
            335,   // BISHOP
            500,   // ROOK
            920,   // QUEEN
            20000  // KING
        )

        // Piece-Square Tables (from White's perspective, index 0 = a8 .. 63 = h1 for easy reading)
        val PAWN_PST = intArrayOf(
             0,  0,  0,  0,  0,  0,  0,  0,
            50, 50, 50, 50, 50, 50, 50, 50,
            12, 14, 22, 32, 32, 22, 14, 12,
             6,  8, 14, 28, 28, 14,  8,  6,
             2,  4, 10, 22, 22, 10,  4,  2,
             4, -2, -8,  2,  2, -8, -2,  4,
             6, 10, 10,-20,-20, 10, 10,  6,
             0,  0,  0,  0,  0,  0,  0,  0
        )

        val KNIGHT_PST = intArrayOf(
            -50,-40,-30,-30,-30,-30,-40,-50,
            -40,-20,  0,  4,  4,  0,-20,-40,
            -30,  4, 14, 18, 18, 14,  4,-30,
            -30,  6, 18, 24, 24, 18,  6,-30,
            -30,  4, 18, 24, 24, 18,  4,-30,
            -30,  8, 14, 18, 18, 14,  8,-30,
            -40,-20,  0,  4,  4,  0,-20,-40,
            -50,-40,-30,-30,-30,-30,-40,-50
        )

        val BISHOP_PST = intArrayOf(
            -20,-10,-10,-10,-10,-10,-10,-20,
            -10,  2,  0,  0,  0,  0,  2,-10,
            -10,  2,  8, 12, 12,  8,  2,-10,
            -10,  6,  8, 14, 14,  8,  6,-10,
            -10,  2, 12, 14, 14, 12,  2,-10,
            -10, 10, 10, 10, 10, 10, 10,-10,
            -10,  8,  0,  0,  0,  0,  8,-10,
            -20,-10,-10,-10,-10,-10,-10,-20
        )

        val ROOK_PST = intArrayOf(
             0,  0,  2,  6,  6,  2,  0,  0,
             6, 12, 12, 12, 12, 12, 12,  6,
            -5,  0,  0,  0,  0,  0,  0, -5,
            -5,  0,  0,  0,  0,  0,  0, -5,
            -5,  0,  0,  0,  0,  0,  0, -5,
            -5,  0,  0,  0,  0,  0,  0, -5,
            -5,  0,  0,  0,  0,  0,  0, -5,
             0,  0,  2,  8,  8,  2,  0,  0
        )

        val QUEEN_PST = intArrayOf(
            -20,-10,-10, -5, -5,-10,-10,-20,
            -10,  0,  0,  0,  0,  0,  0,-10,
            -10,  2,  6,  6,  6,  6,  2,-10,
             -5,  0,  6,  6,  6,  6,  0, -5,
             -2,  0,  6,  6,  6,  6,  0, -2,
            -10,  5,  6,  6,  6,  6,  0,-10,
            -10,  0,  5,  0,  0,  0,  0,-10,
            -20,-10,-10, -5, -5,-10,-10,-20
        )

        val KING_MID_PST = intArrayOf(
            -30,-40,-40,-50,-50,-40,-40,-30,
            -30,-40,-40,-50,-50,-40,-40,-30,
            -30,-40,-40,-50,-50,-40,-40,-30,
            -30,-40,-40,-50,-50,-40,-40,-30,
            -20,-30,-30,-40,-40,-30,-30,-20,
            -10,-20,-20,-20,-20,-20,-20,-10,
             20, 20,  0,  0,  0,  0, 20, 20,
             20, 32, 12,  0,  0, 12, 32, 20
        )

        val KING_END_PST = intArrayOf(
            -50,-40,-30,-20,-20,-30,-40,-50,
            -30,-20,-10,  0,  0,-10,-20,-30,
            -30,-10, 20, 30, 30, 20,-10,-30,
            -30,-10, 30, 42, 42, 30,-10,-30,
            -30,-10, 30, 42, 42, 30,-10,-30,
            -30,-10, 20, 30, 30, 20,-10,-30,
            -30,-30,  0,  0,  0,  0,-30,-30,
            -50,-30,-30,-30,-30,-30,-30,-50
        )

        // Small classic opening book (keyed by space-separated UCI moves prefix)
        val OPENING_BOOK: Map<String, List<String>> = mapOf(
            "" to listOf("e2e4", "d2d4", "c2c4", "g1f3"),
            "e2e4" to listOf("e7e5", "c7c5", "e7e6", "c7c6"),
            "e2e4 e7e5" to listOf("g1f3", "f1c4", "b1c3"),
            "e2e4 e7e5 g1f3" to listOf("b8c6", "g8f6"),
            "e2e4 e7e5 g1f3 b8c6" to listOf("f1b5", "f1c4", "d2d4"),
            "e2e4 e7e5 g1f3 b8c6 f1c4" to listOf("f8c5", "g8f6"),
            "e2e4 e7e5 g1f3 b8c6 f1b5" to listOf("a7a6", "g8f6"),
            "e2e4 c7c5" to listOf("g1f3", "b1c3"),
            "e2e4 c7c5 g1f3" to listOf("d7d6", "b8c6", "e7e6"),
            "e2e4 c7c5 g1f3 d7d6" to listOf("d2d4"),
            "e2e4 e7e6" to listOf("d2d4"),
            "e2e4 e7e6 d2d4" to listOf("d7d5"),
            "e2e4 c7c6" to listOf("d2d4"),
            "e2e4 c7c6 d2d4" to listOf("d7d5"),
            "d2d4" to listOf("d7d5", "g8f6", "e7e6"),
            "d2d4 d7d5" to listOf("c2c4", "g1f3", "c1f4"),
            "d2d4 d7d5 c2c4" to listOf("e7e6", "c7c6", "d5c4"),
            "d2d4 g8f6" to listOf("c2c4", "g1f3", "c1f4"),
            "d2d4 g8f6 c2c4" to listOf("g7g6", "e7e6"),
            "c2c4" to listOf("e7e5", "g8f6", "c7c5"),
            "g1f3" to listOf("d7d5", "g8f6", "c7c5")
        )
    }

    private data class TTEntry(
        val depth: Int,
        val score: Int,
        val flag: Int,
        val bestMoveUci: String?
    )

    private val tt = HashMap<String, TTEntry>(8192)
    private val killerMoves = Array(MAX_PLY) { arrayOfNulls<String>(2) }
    private var deadlineMs: Long = Long.MAX_VALUE
    private var searchAborted: Boolean = false
    private var nodesSearched: Int = 0

    fun findBestMove(board: ChessBoard, difficulty: Difficulty): Move? {
        val work = board.copy()
        val legalMoves = work.generateLegalMoves(work.turn)
        if (legalMoves.isEmpty()) return null
        if (legalMoves.size == 1) return legalMoves[0]

        // Opening book lookup for standard chess
        if (difficulty.useOpeningBook && work.variant == GameVariant.STANDARD && work.moveHistory.size < 8) {
            val lineKey = work.moveHistory.joinToString(" ") { it.move.toUci() }
            val candidates = OPENING_BOOK[lineKey]
            if (!candidates.isNullOrEmpty()) {
                val validBookMoves = candidates.mapNotNull { uci ->
                    legalMoves.firstOrNull { it.toUci() == uci }
                }
                if (validBookMoves.isNotEmpty() && Random.nextDouble() < 0.85) {
                    return validBookMoves.random()
                }
            }
        }

        // Beginner/Easy occasional random move for natural human-like feel
        if (difficulty.randomBlunderChance > 0.0 && Random.nextDouble() < difficulty.randomBlunderChance) {
            // Still avoid ignoring instant mate-in-1 when possible on Easy
            val instantWin = findInstantVariantOrMateWin(work, legalMoves)
            if (instantWin != null && difficulty.level >= 2 && Random.nextDouble() < 0.65) {
                return instantWin
            }
            return legalMoves.random()
        }

        // Instant win check (mate in 1 / KotH / 3rd check)
        val instantWin = findInstantVariantOrMateWin(work, legalMoves)
        if (instantWin != null && difficulty.level >= 2) {
            return instantWin
        }

        // Reset search state
        if (tt.size > MAX_TT_SIZE) tt.clear()
        for (i in 0 until MAX_PLY) {
            killerMoves[i][0] = null
            killerMoves[i][1] = null
        }

        deadlineMs = System.currentTimeMillis() + difficulty.maxTimeMs
        searchAborted = false
        nodesSearched = 0

        var bestMove: Move = legalMoves[0]
        var rootScores: List<Pair<Move, Int>> = emptyList()

        // Iterative deepening
        for (depth in 1..difficulty.searchDepth) {
            val scored = searchRoot(work, legalMoves, depth)
            if (searchAborted && depth > 1) break
            if (scored.isNotEmpty()) {
                rootScores = scored.sortedByDescending { it.second }
                bestMove = rootScores[0].first
                if (rootScores[0].second >= MATE_SCORE - 50) break
            }
        }

        // Pick within topChoiceWindowCp for variety on lower levels
        if (difficulty.topChoiceWindowCp > 0 && rootScores.isNotEmpty()) {
            val bestScore = rootScores[0].second
            val goodEnough = rootScores.filter { bestScore - it.second <= difficulty.topChoiceWindowCp }
            if (goodEnough.size > 1) {
                return goodEnough.random().first
            }
        }

        return bestMove
    }

    fun findHintMove(board: ChessBoard): Move? {
        return findBestMove(board, Difficulty.HARD.copyHint())
    }

    private fun Difficulty.copyHint(): Difficulty = Difficulty.HARD

    /**
     * Returns evaluation score in centipawns from WHITE's perspective (+ = White better, - = Black better).
     */
    fun evaluatePositionCp(board: ChessBoard): Int {
        val work = board.copy()
        if (work.variant == GameVariant.KING_OF_THE_HILL) {
            if (work.isKingOnHill(PieceColor.WHITE)) return MATE_SCORE
            if (work.isKingOnHill(PieceColor.BLACK)) return -MATE_SCORE
        }
        if (work.variant == GameVariant.THREE_CHECK) {
            if (work.whiteChecksGiven >= 3) return MATE_SCORE
            if (work.blackChecksGiven >= 3) return -MATE_SCORE
        }
        val legal = work.generateLegalMoves(work.turn)
        if (legal.isEmpty()) {
            return if (work.isInCheck(work.turn)) {
                if (work.turn == PieceColor.WHITE) -MATE_SCORE else MATE_SCORE
            } else {
                0
            }
        }
        val raw = evaluate(work)
        return if (work.turn == PieceColor.WHITE) raw else -raw
    }

    private fun findInstantVariantOrMateWin(board: ChessBoard, legalMoves: List<Move>): Move? {
        val mover = board.turn
        for (m in legalMoves) {
            board.makeMoveInternal(m)
            val isInstantWin = when {
                board.variant == GameVariant.KING_OF_THE_HILL && board.isKingOnHill(mover) -> true
                board.variant == GameVariant.THREE_CHECK && board.checksGivenBy(mover) >= 3 -> true
                board.isInCheck(board.turn) && board.generateLegalMoves(board.turn).isEmpty() -> true
                else -> false
            }
            board.unmakeMoveInternal(m)
            if (isInstantWin) return m
        }
        return null
    }

    private fun searchRoot(
        board: ChessBoard,
        legalMoves: List<Move>,
        depth: Int
    ): List<Pair<Move, Int>> {
        val ttKey = board.positionKey()
        val ordered = orderMoves(board, legalMoves, tt[ttKey]?.bestMoveUci, 0)
        val results = ArrayList<Pair<Move, Int>>(ordered.size)
        var alpha = -INF
        val beta = INF

        for (move in ordered) {
            if (isTimeUp()) {
                searchAborted = true
                break
            }
            board.makeMoveInternal(move)
            val score = -negamax(board, depth - 1, -beta, -alpha, 1)
            board.unmakeMoveInternal(move)

            if (searchAborted) break
            results.add(move to score)
            if (score > alpha) {
                alpha = score
            }
        }

        if (!searchAborted && results.isNotEmpty()) {
            val best = results.maxBy { it.second }
            tt[ttKey] = TTEntry(depth, best.second, TT_EXACT, best.first.toUci())
        }
        return results
    }

    private fun negamax(
        board: ChessBoard,
        depth: Int,
        alphaInit: Int,
        beta: Int,
        ply: Int
    ): Int {
        nodesSearched++
        if ((nodesSearched and 1023) == 0 && isTimeUp()) {
            searchAborted = true
            return 0
        }

        // Instant variant wins
        val moverPrev = board.turn.opposite()
        if (board.variant == GameVariant.KING_OF_THE_HILL && board.isKingOnHill(moverPrev)) {
            return -(MATE_SCORE - ply)
        }
        if (board.variant == GameVariant.THREE_CHECK && board.checksGivenBy(moverPrev) >= 3) {
            return -(MATE_SCORE - ply)
        }

        // Draw checks
        if (ply > 0 && (board.repetitionCount() >= 3 || board.halfMoveClock >= 100 || board.isInsufficientMaterial())) {
            return 0
        }

        val ttKey = board.positionKey()
        val entry = tt[ttKey]
        if (entry != null && entry.depth >= depth) {
            when (entry.flag) {
                TT_EXACT -> return entry.score
                TT_LOWER -> if (entry.score >= beta) return entry.score
                TT_UPPER -> if (entry.score <= alphaInit) return entry.score
            }
        }

        val inCheck = board.isInCheck(board.turn)
        if (depth <= 0 || ply >= MAX_PLY - 1) {
            return quiescence(board, alphaInit, beta, ply, 0)
        }

        val legalMoves = board.generateLegalMoves(board.turn)
        if (legalMoves.isEmpty()) {
            return if (inCheck) -(MATE_SCORE - ply) else 0
        }

        val ordered = orderMoves(board, legalMoves, entry?.bestMoveUci, ply)
        var alpha = alphaInit
        var bestScore = -INF
        var bestMoveUci: String? = null

        for (move in ordered) {
            board.makeMoveInternal(move)
            val score = -negamax(board, depth - 1, -beta, -alpha, ply + 1)
            board.unmakeMoveInternal(move)

            if (searchAborted) return 0

            if (score > bestScore) {
                bestScore = score
                bestMoveUci = move.toUci()
            }
            if (score > alpha) {
                alpha = score
            }
            if (alpha >= beta) {
                // Save killer move if quiet
                if (board.squares[move.to.index] == null && !move.isEnPassant && move.promotion == null) {
                    val uci = move.toUci()
                    if (killerMoves[ply][0] != uci) {
                        killerMoves[ply][1] = killerMoves[ply][0]
                        killerMoves[ply][0] = uci
                    }
                }
                break
            }
        }

        val flag = when {
            bestScore <= alphaInit -> TT_UPPER
            bestScore >= beta -> TT_LOWER
            else -> TT_EXACT
        }
        tt[ttKey] = TTEntry(depth, bestScore, flag, bestMoveUci)
        return bestScore
    }

    private fun quiescence(
        board: ChessBoard,
        alphaInit: Int,
        beta: Int,
        ply: Int,
        qDepth: Int
    ): Int {
        nodesSearched++
        if ((nodesSearched and 1023) == 0 && isTimeUp()) {
            searchAborted = true
            return 0
        }

        val moverPrev = board.turn.opposite()
        if (board.variant == GameVariant.KING_OF_THE_HILL && board.isKingOnHill(moverPrev)) {
            return -(MATE_SCORE - ply)
        }
        if (board.variant == GameVariant.THREE_CHECK && board.checksGivenBy(moverPrev) >= 3) {
            return -(MATE_SCORE - ply)
        }

        var alpha = alphaInit
        val standPat = evaluate(board)
        if (standPat >= beta) return beta
        if (standPat > alpha) alpha = standPat

        if (qDepth >= 4 || ply >= MAX_PLY - 1) return standPat

        val captures = board.generateLegalCapturesAndPromotions(board.turn)
        if (captures.isEmpty()) return standPat

        val ordered = orderMoves(board, captures, null, ply)
        for (move in ordered) {
            board.makeMoveInternal(move)
            val score = -quiescence(board, -beta, -alpha, ply + 1, qDepth + 1)
            board.unmakeMoveInternal(move)

            if (searchAborted) return 0
            if (score >= beta) return beta
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun orderMoves(
        board: ChessBoard,
        moves: List<Move>,
        ttBestUci: String?,
        ply: Int
    ): List<Move> {
        val k1 = if (ply < MAX_PLY) killerMoves[ply][0] else null
        val k2 = if (ply < MAX_PLY) killerMoves[ply][1] else null

        return moves.sortedByDescending { m ->
            val uci = m.toUci()
            when {
                uci == ttBestUci -> 100_000
                m.promotion != null -> 50_000 + PIECE_VALUES[m.promotion.ordinal]
                m.isEnPassant -> 20_100
                board.squares[m.to.index] != null -> {
                    val victim = board.squares[m.to.index]!!.type
                    val attacker = board.squares[m.from.index]?.type ?: PieceType.PAWN
                    20_000 + PIECE_VALUES[victim.ordinal] * 10 - PIECE_VALUES[attacker.ordinal]
                }
                uci == k1 -> 10_000
                uci == k2 -> 9_000
                m.isCastle -> 500
                else -> {
                    var s = 0
                    if (board.variant == GameVariant.KING_OF_THE_HILL &&
                        board.squares[m.from.index]?.type == PieceType.KING &&
                        m.to.index in ChessBoard.HILL_SQUARES
                    ) {
                        s += 95_000
                    }
                    // Gentle center preference
                    val df = min(abs(m.to.file - 3), abs(m.to.file - 4))
                    val dr = min(abs(m.to.rank - 3), abs(m.to.rank - 4))
                    s += (6 - (df + dr)) * 3
                    s
                }
            }
        }
    }

    /**
     * Evaluates position from the side-to-move's perspective in centipawns.
     */
    private fun evaluate(board: ChessBoard): Int {
        var whiteScore = 0
        var blackScore = 0
        var nonPawnMaterial = 0
        var whiteBishops = 0
        var blackBishops = 0

        for (i in 0..63) {
            val p = board.squares[i] ?: continue
            val valCp = PIECE_VALUES[p.type.ordinal]
            if (p.type != PieceType.PAWN && p.type != PieceType.KING) {
                nonPawnMaterial += valCp
            }
            if (p.type == PieceType.BISHOP) {
                if (p.color == PieceColor.WHITE) whiteBishops++ else blackBishops++
            }
        }

        val isEndgame = nonPawnMaterial <= 2600

        for (idx in 0..63) {
            val p = board.squares[idx] ?: continue
            val sq = Square(idx)
            // Convert board (rank 0 = rank 1) to PST index (0 = a8 .. 63 = h1)
            val pstIdx = if (p.color == PieceColor.WHITE) {
                (7 - sq.rank) * 8 + sq.file
            } else {
                sq.rank * 8 + sq.file
            }

            val base = PIECE_VALUES[p.type.ordinal]
            val posBonus = when (p.type) {
                PieceType.PAWN -> PAWN_PST[pstIdx]
                PieceType.KNIGHT -> KNIGHT_PST[pstIdx]
                PieceType.BISHOP -> BISHOP_PST[pstIdx]
                PieceType.ROOK -> ROOK_PST[pstIdx]
                PieceType.QUEEN -> QUEEN_PST[pstIdx]
                PieceType.KING -> if (isEndgame) KING_END_PST[pstIdx] else KING_MID_PST[pstIdx]
            }

            if (p.color == PieceColor.WHITE) {
                whiteScore += base + posBonus
            } else {
                blackScore += base + posBonus
            }
        }

        // Bishop pair bonus
        if (whiteBishops >= 2) whiteScore += 35
        if (blackBishops >= 2) blackScore += 35

        // Variant-specific heuristics
        when (board.variant) {
            GameVariant.KING_OF_THE_HILL -> {
                whiteScore += hillDistanceBonus(board.whiteKingSquare)
                blackScore += hillDistanceBonus(board.blackKingSquare)
            }
            GameVariant.THREE_CHECK -> {
                whiteScore += checkCountBonus(board.whiteChecksGiven)
                blackScore += checkCountBonus(board.blackChecksGiven)
            }
            else -> Unit
        }

        val net = whiteScore - blackScore
        return if (board.turn == PieceColor.WHITE) net else -net
    }

    private fun hillDistanceBonus(kingSq: Square): Int {
        if (!kingSq.isValid()) return 0
        if (kingSq.index in ChessBoard.HILL_SQUARES) return 20_000
        var minDist = 10
        for (hIdx in ChessBoard.HILL_SQUARES) {
            val h = Square(hIdx)
            val d = maxOf(abs(kingSq.file - h.file), abs(kingSq.rank - h.rank))
            if (d < minDist) minDist = d
        }
        return when (minDist) {
            1 -> 260
            2 -> 120
            3 -> 40
            else -> 0
        }
    }

    private fun checkCountBonus(checks: Int): Int = when (checks) {
        0 -> 0
        1 -> 180
        2 -> 520
        else -> 20_000
    }

    private fun isTimeUp(): Boolean = System.currentTimeMillis() >= deadlineMs
}
