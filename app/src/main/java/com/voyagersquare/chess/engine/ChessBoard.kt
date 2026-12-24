package com.voyagersquare.chess.engine

import com.voyagersquare.chess.model.GameStatus
import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.Move
import com.voyagersquare.chess.model.MoveRecord
import com.voyagersquare.chess.model.Piece
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceType
import com.voyagersquare.chess.model.Square
import kotlin.random.Random

/**
 * Full FIDE-compliant chess board engine supporting:
 * - Standard chess (all rules: castling, en passant, promotion, stalemate, 50/75-move, repetition, insufficient material)
 * - Chess960 / Fischer Random (randomized home rank + exact 960 castling rules)
 * - King of the Hill (d4/e4/d5/e5 victory)
 * - Three-Check (3-check victory with tracked counters)
 *
 * Designed for both UI gameplay and fast make/unmake AI search.
 */
class ChessBoard(val variant: GameVariant = GameVariant.STANDARD) {

    val squares = Array<Piece?>(64) { null }
    var turn: PieceColor = PieceColor.WHITE

    // Castling rights stored as initial rook files (0..7) or -1 if unavailable.
    // This seamlessly supports both Standard Chess and Chess960!
    var whiteCastleKingRookFile: Int = 7
    var whiteCastleQueenRookFile: Int = 0
    var blackCastleKingRookFile: Int = 7
    var blackCastleQueenRookFile: Int = 0
    var whiteKingStartFile: Int = 4
    var blackKingStartFile: Int = 4

    var enPassantSquare: Square = Square.NONE
    var halfMoveClock: Int = 0
    var fullMoveNumber: Int = 1

    // Variant counters (Three-Check: checks given BY that color)
    var whiteChecksGiven: Int = 0
    var blackChecksGiven: Int = 0

    // King locations cached for fast check detection
    var whiteKingSquare: Square = Square.of(4, 0)
    var blackKingSquare: Square = Square.of(4, 7)

    // Position repetition tracking (canonical position key without clocks/fullMove)
    private val positionCounts = HashMap<String, Int>()
    private val undoStack = ArrayList<UndoState>(128)
    val moveHistory = ArrayList<MoveRecord>(128)

    private data class UndoState(
        val captured: Piece?,
        val capturedSquare: Square,
        val prevCastleWK: Int,
        val prevCastleWQ: Int,
        val prevCastleBK: Int,
        val prevCastleBQ: Int,
        val prevEnPassant: Square,
        val prevHalfMove: Int,
        val prevFullMove: Int,
        val prevWhiteChecks: Int,
        val prevBlackChecks: Int,
        val prevWhiteKing: Square,
        val prevBlackKing: Square,
        val positionKey: String,
        val movedPiece: Piece
    )

    init {
        if (variant == GameVariant.CHESS960) {
            setupChess960()
        } else {
            loadFen(STANDARD_START_FEN)
        }
    }

    fun copy(): ChessBoard {
        val c = ChessBoard(variant)
        for (i in 0..63) c.squares[i] = squares[i]
        c.turn = turn
        c.whiteCastleKingRookFile = whiteCastleKingRookFile
        c.whiteCastleQueenRookFile = whiteCastleQueenRookFile
        c.blackCastleKingRookFile = blackCastleKingRookFile
        c.blackCastleQueenRookFile = blackCastleQueenRookFile
        c.whiteKingStartFile = whiteKingStartFile
        c.blackKingStartFile = blackKingStartFile
        c.enPassantSquare = enPassantSquare
        c.halfMoveClock = halfMoveClock
        c.fullMoveNumber = fullMoveNumber
        c.whiteChecksGiven = whiteChecksGiven
        c.blackChecksGiven = blackChecksGiven
        c.whiteKingSquare = whiteKingSquare
        c.blackKingSquare = blackKingSquare
        c.positionCounts.clear()
        c.positionCounts.putAll(positionCounts)
        c.moveHistory.addAll(moveHistory)
        return c
    }

    fun pieceAt(sq: Square): Piece? = if (sq.isValid()) squares[sq.index] else null
    fun pieceAt(file: Int, rank: Int): Piece? =
        if (file in 0..7 && rank in 0..7) squares[rank * 8 + file] else null

    fun kingSquare(color: PieceColor): Square =
        if (color == PieceColor.WHITE) whiteKingSquare else blackKingSquare

    fun checksGivenBy(color: PieceColor): Int =
        if (color == PieceColor.WHITE) whiteChecksGiven else blackChecksGiven

    fun setupChess960(seed: Int = Random.nextInt(960)) {
        val backRank = generateChess960BackRank(seed)
        clearBoard()
        var rookFiles = mutableListOf<Int>()
        var kingFile = 4
        for (file in 0..7) {
            val type = backRank[file]
            squares[file] = Piece(type, PieceColor.WHITE)
            squares[8 + file] = Piece(PieceType.PAWN, PieceColor.WHITE)
            squares[48 + file] = Piece(PieceType.PAWN, PieceColor.BLACK)
            squares[56 + file] = Piece(type, PieceColor.BLACK)
            if (type == PieceType.ROOK) rookFiles.add(file)
            if (type == PieceType.KING) kingFile = file
        }
        whiteKingStartFile = kingFile
        blackKingStartFile = kingFile
        whiteKingSquare = Square.of(kingFile, 0)
        blackKingSquare = Square.of(kingFile, 7)
        // Leftmost rook is queenside, rightmost rook is kingside
        whiteCastleQueenRookFile = rookFiles.first()
        whiteCastleKingRookFile = rookFiles.last()
        blackCastleQueenRookFile = rookFiles.first()
        blackCastleKingRookFile = rookFiles.last()
        turn = PieceColor.WHITE
        enPassantSquare = Square.NONE
        halfMoveClock = 0
        fullMoveNumber = 1
        whiteChecksGiven = 0
        blackChecksGiven = 0
        positionCounts.clear()
        undoStack.clear()
        moveHistory.clear()
        recordCurrentPosition()
    }

    private fun clearBoard() {
        for (i in 0..63) squares[i] = null
        whiteCastleKingRookFile = -1
        whiteCastleQueenRookFile = -1
        blackCastleKingRookFile = -1
        blackCastleQueenRookFile = -1
        enPassantSquare = Square.NONE
        halfMoveClock = 0
        fullMoveNumber = 1
        whiteChecksGiven = 0
        blackChecksGiven = 0
        whiteKingSquare = Square.NONE
        blackKingSquare = Square.NONE
        positionCounts.clear()
        undoStack.clear()
        moveHistory.clear()
    }

    /**
     * Parses a FEN string (supports standard KQkq, Chess960 Shredder-FEN letters A-H/a-h,
     * and optional Three-Check suffix "+w+b").
     */
    fun loadFen(fen: String): Boolean {
        val cleaned = fen
            .replace("\uFEFF", "")
            .replace("\u00A0", " ")
            .replace("\r\n", " ")
            .replace('\n', ' ')
            .trim()
            .removePrefix("FEN:")
            .removePrefix("fen:")
            .trim()
            .trim('"', '\'', '`')
            .trim()
        val parts = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return false

        val rows = parts[0].split('/')
        if (rows.size != 8) return false

        clearBoard()
        for (rankIdx in 0..7) {
            val rank = 7 - rankIdx
            var file = 0
            for (ch in rows[rankIdx]) {
                when {
                    ch in '1'..'8' -> file += ch - '0'
                    else -> {
                        val piece = Piece.fromFenChar(ch) ?: return false
                        if (file > 7) return false
                        squares[rank * 8 + file] = piece
                        if (piece.type == PieceType.KING) {
                            if (piece.color == PieceColor.WHITE) {
                                whiteKingSquare = Square.of(file, rank)
                                whiteKingStartFile = file
                            } else {
                                blackKingSquare = Square.of(file, rank)
                                blackKingStartFile = file
                            }
                        }
                        file++
                    }
                }
            }
            if (file != 8) return false
        }

        if (!whiteKingSquare.isValid() || !blackKingSquare.isValid()) return false

        turn = if (parts.size >= 2 && parts[1] == "b") PieceColor.BLACK else PieceColor.WHITE

        if (parts.size >= 3 && parts[2] != "-") {
            for (ch in parts[2]) {
                when (ch) {
                    'K' -> {
                        whiteCastleKingRookFile = findRookFile(PieceColor.WHITE, kingSide = true)
                    }
                    'Q' -> {
                        whiteCastleQueenRookFile = findRookFile(PieceColor.WHITE, kingSide = false)
                    }
                    'k' -> {
                        blackCastleKingRookFile = findRookFile(PieceColor.BLACK, kingSide = true)
                    }
                    'q' -> {
                        blackCastleQueenRookFile = findRookFile(PieceColor.BLACK, kingSide = false)
                    }
                    in 'A'..'H' -> {
                        val rf = ch - 'A'
                        if (rf > whiteKingStartFile) whiteCastleKingRookFile = rf
                        else whiteCastleQueenRookFile = rf
                    }
                    in 'a'..'h' -> {
                        val rf = ch - 'a'
                        if (rf > blackKingStartFile) blackCastleKingRookFile = rf
                        else blackCastleQueenRookFile = rf
                    }
                }
            }
        }

        enPassantSquare = if (parts.size >= 4 && parts[3] != "-") {
            Square.fromAlgebraic(parts[3]) ?: Square.NONE
        } else {
            Square.NONE
        }

        halfMoveClock = if (parts.size >= 5) parts[4].toIntOrNull()?.coerceAtLeast(0) ?: 0 else 0
        fullMoveNumber = if (parts.size >= 6) parts[5].toIntOrNull()?.coerceAtLeast(1) ?: 1 else 1

        // Optional Three-Check suffix: "+2+1"
        if (parts.size >= 7 && parts[6].startsWith("+")) {
            val checkParts = parts[6].trimStart('+').split('+')
            if (checkParts.size == 2) {
                whiteChecksGiven = checkParts[0].toIntOrNull()?.coerceIn(0, 3) ?: 0
                blackChecksGiven = checkParts[1].toIntOrNull()?.coerceIn(0, 3) ?: 0
            }
        }

        recordCurrentPosition()
        return true
    }

    private fun findRookFile(color: PieceColor, kingSide: Boolean): Int {
        val rank = if (color == PieceColor.WHITE) 0 else 7
        val kingFile = if (color == PieceColor.WHITE) whiteKingStartFile else blackKingStartFile
        val range = if (kingSide) 7 downTo (kingFile + 1) else 0 until kingFile
        for (f in range) {
            val p = squares[rank * 8 + f]
            if (p != null && p.type == PieceType.ROOK && p.color == color) return f
        }
        return -1
    }

    fun toFen(includeThreeCheck: Boolean = (variant == GameVariant.THREE_CHECK)): String {
        val sb = StringBuilder(80)
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = squares[rank * 8 + file]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.toFenChar())
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }

        sb.append(' ').append(turn.toFenChar()).append(' ')

        val castling = StringBuilder()
        if (variant == GameVariant.CHESS960) {
            if (whiteCastleKingRookFile >= 0) castling.append('A' + whiteCastleKingRookFile)
            if (whiteCastleQueenRookFile >= 0) castling.append('A' + whiteCastleQueenRookFile)
            if (blackCastleKingRookFile >= 0) castling.append('a' + blackCastleKingRookFile)
            if (blackCastleQueenRookFile >= 0) castling.append('a' + blackCastleQueenRookFile)
        } else {
            if (whiteCastleKingRookFile >= 0) castling.append('K')
            if (whiteCastleQueenRookFile >= 0) castling.append('Q')
            if (blackCastleKingRookFile >= 0) castling.append('k')
            if (blackCastleQueenRookFile >= 0) castling.append('q')
        }
        sb.append(if (castling.isEmpty()) "-" else castling.toString())

        sb.append(' ')
        sb.append(if (enPassantSquare.isValid()) enPassantSquare.toAlgebraic() else "-")
        sb.append(' ').append(halfMoveClock)
        sb.append(' ').append(fullMoveNumber)
        if (includeThreeCheck) {
            sb.append(" +").append(whiteChecksGiven).append('+').append(blackChecksGiven)
        }
        return sb.toString()
    }

    /**
     * Canonical position key for threefold repetition (piece placement + turn + castling + valid ep).
     */
    fun positionKey(): String {
        val sb = StringBuilder(72)
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = squares[rank * 8 + file]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.toFenChar())
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        sb.append(' ').append(turn.toFenChar()).append(' ')
        sb.append(whiteCastleKingRookFile).append(',')
            .append(whiteCastleQueenRookFile).append(',')
            .append(blackCastleKingRookFile).append(',')
            .append(blackCastleQueenRookFile).append(' ')
        sb.append(if (enPassantSquare.isValid()) enPassantSquare.toAlgebraic() else "-")
        if (variant == GameVariant.THREE_CHECK) {
            sb.append(' ').append(whiteChecksGiven).append(':').append(blackChecksGiven)
        }
        return sb.toString()
    }

    private fun recordCurrentPosition() {
        val key = positionKey()
        positionCounts[key] = (positionCounts[key] ?: 0) + 1
    }

    fun repetitionCount(): Int = positionCounts[positionKey()] ?: 0

    fun isSquareAttackedBy(sq: Square, attacker: PieceColor): Boolean {
        val f = sq.file
        val r = sq.rank

        // Pawn attacks
        val pawnSourceRank = if (attacker == PieceColor.WHITE) r - 1 else r + 1
        if (pawnSourceRank in 0..7) {
            if (f > 0) {
                val p = squares[pawnSourceRank * 8 + (f - 1)]
                if (p != null && p.color == attacker && p.type == PieceType.PAWN) return true
            }
            if (f < 7) {
                val p = squares[pawnSourceRank * 8 + (f + 1)]
                if (p != null && p.color == attacker && p.type == PieceType.PAWN) return true
            }
        }

        // Knight attacks
        for (i in 0..7) {
            val nf = f + KNIGHT_DF[i]
            val nr = r + KNIGHT_DR[i]
            if (nf in 0..7 && nr in 0..7) {
                val p = squares[nr * 8 + nf]
                if (p != null && p.color == attacker && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val kf = f + df
                val kr = r + dr
                if (kf in 0..7 && kr in 0..7) {
                    val p = squares[kr * 8 + kf]
                    if (p != null && p.color == attacker && p.type == PieceType.KING) return true
                }
            }
        }

        // Orthogonal rays (Rook / Queen)
        for (i in 0..3) {
            val df = ORTHO_DF[i]
            val dr = ORTHO_DR[i]
            var cf = f + df
            var cr = r + dr
            while (cf in 0..7 && cr in 0..7) {
                val p = squares[cr * 8 + cf]
                if (p != null) {
                    if (p.color == attacker && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                cf += df
                cr += dr
            }
        }

        // Diagonal rays (Bishop / Queen)
        for (i in 0..3) {
            val df = DIAG_DF[i]
            val dr = DIAG_DR[i]
            var cf = f + df
            var cr = r + dr
            while (cf in 0..7 && cr in 0..7) {
                val p = squares[cr * 8 + cf]
                if (p != null) {
                    if (p.color == attacker && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                cf += df
                cr += dr
            }
        }

        return false
    }

    fun isInCheck(color: PieceColor): Boolean {
        val kSq = kingSquare(color)
        if (!kSq.isValid()) return false
        return isSquareAttackedBy(kSq, color.opposite())
    }

    fun isKingOnHill(color: PieceColor): Boolean {
        val kSq = kingSquare(color)
        return kSq.index in HILL_SQUARES
    }

    fun generateLegalMoves(color: PieceColor = turn): List<Move> {
        val pseudo = generatePseudoLegalMoves(color)
        val legal = ArrayList<Move>(pseudo.size)
        for (move in pseudo) {
            makeMoveInternal(move)
            val illegal = isInCheck(color)
            unmakeMoveInternal(move)
            if (!illegal) {
                legal.add(move)
            }
        }
        return legal
    }

    fun generateLegalCapturesAndPromotions(color: PieceColor = turn): List<Move> {
        val legal = generateLegalMoves(color)
        return legal.filter { move ->
            move.isEnPassant || move.promotion != null || squares[move.to.index] != null
        }
    }

    fun legalMovesFrom(from: Square): List<Move> {
        val p = pieceAt(from) ?: return emptyList()
        if (p.color != turn) return emptyList()
        return generateLegalMoves(turn).filter { it.from == from }
    }

    private fun generatePseudoLegalMoves(color: PieceColor): List<Move> {
        val moves = ArrayList<Move>(48)
        val opp = color.opposite()

        for (idx in 0..63) {
            val p = squares[idx] ?: continue
            if (p.color != color) continue
            val from = Square(idx)
            val f = from.file
            val r = from.rank

            when (p.type) {
                PieceType.PAWN -> generatePawnMoves(color, from, f, r, opp, moves)
                PieceType.KNIGHT -> {
                    for (i in 0..7) {
                        val nf = f + KNIGHT_DF[i]
                        val nr = r + KNIGHT_DR[i]
                        if (nf in 0..7 && nr in 0..7) {
                            val target = squares[nr * 8 + nf]
                            if (target == null || target.color == opp) {
                                moves.add(Move(from, Square.of(nf, nr)))
                            }
                        }
                    }
                }
                PieceType.BISHOP -> generateSlidingMoves(from, f, r, opp, DIAG_DF, DIAG_DR, moves)
                PieceType.ROOK -> generateSlidingMoves(from, f, r, opp, ORTHO_DF, ORTHO_DR, moves)
                PieceType.QUEEN -> {
                    generateSlidingMoves(from, f, r, opp, DIAG_DF, DIAG_DR, moves)
                    generateSlidingMoves(from, f, r, opp, ORTHO_DF, ORTHO_DR, moves)
                }
                PieceType.KING -> {
                    for (df in -1..1) {
                        for (dr in -1..1) {
                            if (df == 0 && dr == 0) continue
                            val nf = f + df
                            val nr = r + dr
                            if (nf in 0..7 && nr in 0..7) {
                                val target = squares[nr * 8 + nf]
                                if (target == null || target.color == opp) {
                                    moves.add(Move(from, Square.of(nf, nr)))
                                }
                            }
                        }
                    }
                    generateCastlingMoves(color, from, moves)
                }
            }
        }
        return moves
    }

    private fun generatePawnMoves(
        color: PieceColor,
        from: Square,
        f: Int,
        r: Int,
        opp: PieceColor,
        moves: MutableList<Move>
    ) {
        val dir = if (color == PieceColor.WHITE) 1 else -1
        val startRank = if (color == PieceColor.WHITE) 1 else 6
        val promoRank = if (color == PieceColor.WHITE) 7 else 0
        val nextRank = r + dir

        if (nextRank !in 0..7) return

        // Single forward push
        val oneForward = Square.of(f, nextRank)
        if (squares[oneForward.index] == null) {
            if (nextRank == promoRank) {
                for (pt in PieceType.PROMOTION_PIECES) {
                    moves.add(Move(from, oneForward, promotion = pt))
                }
            } else {
                moves.add(Move(from, oneForward))
                // Double push from starting rank
                if (r == startRank) {
                    val twoForward = Square.of(f, r + 2 * dir)
                    if (squares[twoForward.index] == null) {
                        moves.add(Move(from, twoForward))
                    }
                }
            }
        }

        // Captures (including en passant)
        for (df in intArrayOf(-1, 1)) {
            val nf = f + df
            if (nf !in 0..7) continue
            val to = Square.of(nf, nextRank)
            val target = squares[to.index]
            if (target != null && target.color == opp) {
                if (nextRank == promoRank) {
                    for (pt in PieceType.PROMOTION_PIECES) {
                        moves.add(Move(from, to, promotion = pt))
                    }
                } else {
                    moves.add(Move(from, to))
                }
            } else if (to == enPassantSquare) {
                moves.add(Move(from, to, isEnPassant = true))
            }
        }
    }

    private fun generateSlidingMoves(
        from: Square,
        f: Int,
        r: Int,
        opp: PieceColor,
        dfs: IntArray,
        drs: IntArray,
        moves: MutableList<Move>
    ) {
        for (i in dfs.indices) {
            val df = dfs[i]
            val dr = drs[i]
            var cf = f + df
            var cr = r + dr
            while (cf in 0..7 && cr in 0..7) {
                val targetIdx = cr * 8 + cf
                val target = squares[targetIdx]
                if (target == null) {
                    moves.add(Move(from, Square(targetIdx)))
                } else {
                    if (target.color == opp) {
                        moves.add(Move(from, Square(targetIdx)))
                    }
                    break
                }
                cf += df
                cr += dr
            }
        }
    }

    private fun generateCastlingMoves(
        color: PieceColor,
        kingFrom: Square,
        moves: MutableList<Move>
    ) {
        val rank = if (color == PieceColor.WHITE) 0 else 7
        if (kingFrom.rank != rank) return
        val opp = color.opposite()

        // Cannot castle while in check
        if (isSquareAttackedBy(kingFrom, opp)) return

        val kingRookFile = if (color == PieceColor.WHITE) whiteCastleKingRookFile else blackCastleKingRookFile
        if (kingRookFile >= 0) {
            tryAddCastleMove(
                color = color,
                rank = rank,
                kingFrom = kingFrom,
                rookFromFile = kingRookFile,
                kingToFile = 6,
                rookToFile = 5,
                kingSide = true,
                opp = opp,
                moves = moves
            )
        }

        val queenRookFile = if (color == PieceColor.WHITE) whiteCastleQueenRookFile else blackCastleQueenRookFile
        if (queenRookFile >= 0) {
            tryAddCastleMove(
                color = color,
                rank = rank,
                kingFrom = kingFrom,
                rookFromFile = queenRookFile,
                kingToFile = 2,
                rookToFile = 3,
                kingSide = false,
                opp = opp,
                moves = moves
            )
        }
    }

    private fun tryAddCastleMove(
        color: PieceColor,
        rank: Int,
        kingFrom: Square,
        rookFromFile: Int,
        kingToFile: Int,
        rookToFile: Int,
        kingSide: Boolean,
        opp: PieceColor,
        moves: MutableList<Move>
    ) {
        val rookFrom = Square.of(rookFromFile, rank)
        val rookPiece = squares[rookFrom.index]
        if (rookPiece == null || rookPiece.type != PieceType.ROOK || rookPiece.color != color) return

        val kingFromFile = kingFrom.file
        val kingTo = Square.of(kingToFile, rank)
        val rookTo = Square.of(rookToFile, rank)

        // All squares between kingFrom..kingTo and rookFrom..rookTo must be empty (except the king/rook themselves)
        val kMin = minOf(kingFromFile, kingToFile)
        val kMax = maxOf(kingFromFile, kingToFile)
        for (f in kMin..kMax) {
            if (f == kingFromFile || f == rookFromFile) continue
            if (squares[rank * 8 + f] != null) return
        }
        val rMin = minOf(rookFromFile, rookToFile)
        val rMax = maxOf(rookFromFile, rookToFile)
        for (f in rMin..rMax) {
            if (f == kingFromFile || f == rookFromFile) continue
            if (squares[rank * 8 + f] != null) return
        }

        // King cannot pass through or land on any attacked square
        for (f in kMin..kMax) {
            if (isSquareAttackedBy(Square.of(f, rank), opp)) return
        }

        moves.add(
            Move(
                from = kingFrom,
                to = kingTo,
                isCastleKingSide = kingSide,
                isCastleQueenSide = !kingSide,
                castleRookFrom = rookFrom,
                castleRookTo = rookTo
            )
        )
    }

    /**
     * Internal make move for fast search (does not compute SAN or append to moveHistory).
     */
    fun makeMoveInternal(move: Move) {
        val moving = squares[move.from.index] ?: return
        val capturedSquare: Square
        val captured: Piece?

        if (move.isEnPassant) {
            capturedSquare = Square.of(move.to.file, move.from.rank)
            captured = squares[capturedSquare.index]
        } else if (move.isCastle) {
            capturedSquare = Square.NONE
            captured = null
        } else {
            capturedSquare = move.to
            captured = squares[move.to.index]
        }

        undoStack.add(
            UndoState(
                captured = captured,
                capturedSquare = capturedSquare,
                prevCastleWK = whiteCastleKingRookFile,
                prevCastleWQ = whiteCastleQueenRookFile,
                prevCastleBK = blackCastleKingRookFile,
                prevCastleBQ = blackCastleQueenRookFile,
                prevEnPassant = enPassantSquare,
                prevHalfMove = halfMoveClock,
                prevFullMove = fullMoveNumber,
                prevWhiteChecks = whiteChecksGiven,
                prevBlackChecks = blackChecksGiven,
                prevWhiteKing = whiteKingSquare,
                prevBlackKing = blackKingSquare,
                positionKey = positionKey(),
                movedPiece = moving
            )
        )

        // Update board array
        if (move.isCastle) {
            val rook = squares[move.castleRookFrom.index]
            squares[move.from.index] = null
            squares[move.castleRookFrom.index] = null
            squares[move.to.index] = moving
            squares[move.castleRookTo.index] = rook
        } else {
            squares[move.from.index] = null
            if (move.isEnPassant) {
                squares[capturedSquare.index] = null
            }
            squares[move.to.index] = if (move.promotion != null) Piece(move.promotion, moving.color) else moving
        }

        // Update king location cache
        if (moving.type == PieceType.KING) {
            if (moving.color == PieceColor.WHITE) whiteKingSquare = move.to
            else blackKingSquare = move.to
        }

        // Update castling rights
        if (moving.type == PieceType.KING) {
            if (moving.color == PieceColor.WHITE) {
                whiteCastleKingRookFile = -1
                whiteCastleQueenRookFile = -1
            } else {
                blackCastleKingRookFile = -1
                blackCastleQueenRookFile = -1
            }
        }
        if (move.from.rank == 0) {
            if (move.from.file == whiteCastleKingRookFile) whiteCastleKingRookFile = -1
            if (move.from.file == whiteCastleQueenRookFile) whiteCastleQueenRookFile = -1
        } else if (move.from.rank == 7) {
            if (move.from.file == blackCastleKingRookFile) blackCastleKingRookFile = -1
            if (move.from.file == blackCastleQueenRookFile) blackCastleQueenRookFile = -1
        }
        if (move.to.rank == 0) {
            if (move.to.file == whiteCastleKingRookFile) whiteCastleKingRookFile = -1
            if (move.to.file == whiteCastleQueenRookFile) whiteCastleQueenRookFile = -1
        } else if (move.to.rank == 7) {
            if (move.to.file == blackCastleKingRookFile) blackCastleKingRookFile = -1
            if (move.to.file == blackCastleQueenRookFile) blackCastleQueenRookFile = -1
        }

        // Update en passant square
        enPassantSquare = if (moving.type == PieceType.PAWN && kotlin.math.abs(move.to.rank - move.from.rank) == 2) {
            val midRank = (move.from.rank + move.to.rank) / 2
            Square.of(move.from.file, midRank)
        } else {
            Square.NONE
        }

        // Update clocks
        if (moving.type == PieceType.PAWN || captured != null) {
            halfMoveClock = 0
        } else {
            halfMoveClock++
        }
        if (turn == PieceColor.BLACK) {
            fullMoveNumber++
        }

        val movingColor = turn
        turn = turn.opposite()

        // Update Three-Check counter
        if (variant == GameVariant.THREE_CHECK && isInCheck(turn)) {
            if (movingColor == PieceColor.WHITE) whiteChecksGiven++ else blackChecksGiven++
        }

        recordCurrentPosition()
    }

    fun unmakeMoveInternal(move: Move) {
        if (undoStack.isEmpty()) return

        // Decrement count of current position BEFORE restoring
        val curKey = positionKey()
        val curCount = positionCounts[curKey] ?: 0
        if (curCount <= 1) positionCounts.remove(curKey) else positionCounts[curKey] = curCount - 1

        val state = undoStack.removeAt(undoStack.lastIndex)

        if (move.isCastle) {
            val rook = squares[move.castleRookTo.index]
            squares[move.to.index] = null
            squares[move.castleRookTo.index] = null
            squares[move.from.index] = state.movedPiece
            squares[move.castleRookFrom.index] = rook
        } else {
            squares[move.from.index] = state.movedPiece
            squares[move.to.index] = if (move.isEnPassant) null else state.captured
            if (move.isEnPassant && state.capturedSquare.isValid()) {
                squares[state.capturedSquare.index] = state.captured
            }
        }

        whiteCastleKingRookFile = state.prevCastleWK
        whiteCastleQueenRookFile = state.prevCastleWQ
        blackCastleKingRookFile = state.prevCastleBK
        blackCastleQueenRookFile = state.prevCastleBQ
        enPassantSquare = state.prevEnPassant
        halfMoveClock = state.prevHalfMove
        fullMoveNumber = state.prevFullMove
        whiteChecksGiven = state.prevWhiteChecks
        blackChecksGiven = state.prevBlackChecks
        whiteKingSquare = state.prevWhiteKing
        blackKingSquare = state.prevBlackKing
        turn = state.movedPiece.color
    }

    /**
     * Public move application that validates legality, computes SAN notation, records history.
     */
    fun applyMove(move: Move): MoveRecord? {
        val legalMoves = generateLegalMoves(turn)
        val matched = legalMoves.firstOrNull {
            it.from == move.from && it.to == move.to && it.promotion == move.promotion
        } ?: return null

        val moverColor = turn
        val moveNum = fullMoveNumber
        val capturedPiece = if (matched.isEnPassant) {
            pieceAt(Square.of(matched.to.file, matched.from.rank))
        } else if (matched.isCastle) {
            null
        } else {
            pieceAt(matched.to)
        }

        val sanBase = buildSanBase(matched, legalMoves, capturedPiece != null)
        makeMoveInternal(matched)

        val inCheck = isInCheck(turn)
        val opponentLegalCount = generateLegalMoves(turn).size
        val isMate = inCheck && opponentLegalCount == 0
        val suffix = when {
            isMate -> "#"
            inCheck -> "+"
            else -> ""
        }
        val san = "$sanBase$suffix"
        val record = MoveRecord(
            move = matched,
            san = san,
            fenAfter = toFen(),
            color = moverColor,
            moveNumber = moveNum,
            captured = capturedPiece,
            isCheck = inCheck,
            isCheckmate = isMate,
            whiteChecksGiven = whiteChecksGiven,
            blackChecksGiven = blackChecksGiven
        )
        moveHistory.add(record)
        return record
    }

    fun applyUciMove(uci: String): MoveRecord? {
        if (uci.length < 4) return null
        val from = Square.fromAlgebraic(uci.substring(0, 2)) ?: return null
        val to = Square.fromAlgebraic(uci.substring(2, 4)) ?: return null
        val promo = if (uci.length >= 5) PieceType.fromFenChar(uci[4]) else null
        val direct = applyMove(Move(from, to, promotion = promo))
        if (direct != null) return direct
        // Support Chess960 UCI castling (kingFrom -> rookFrom)
        val castle = generateLegalMoves(turn).firstOrNull {
            it.isCastle && it.from == from && it.castleRookFrom == to
        } ?: return null
        return applyMove(castle)
    }

    fun undoLastMove(): MoveRecord? {
        if (moveHistory.isEmpty() || undoStack.isEmpty()) return null
        val last = moveHistory.removeAt(moveHistory.lastIndex)
        unmakeMoveInternal(last.move)
        return last
    }

    private fun buildSanBase(move: Move, allLegalMoves: List<Move>, isCapture: Boolean): String {
        if (move.isCastleKingSide) return "O-O"
        if (move.isCastleQueenSide) return "O-O-O"

        val moving = pieceAt(move.from) ?: return move.toUci()
        val sb = StringBuilder()

        if (moving.type == PieceType.PAWN) {
            if (isCapture) {
                sb.append('a' + move.from.file).append('x')
            }
            sb.append(move.to.toAlgebraic())
            if (move.promotion != null) {
                sb.append('=').append(move.promotion.sanChar)
            }
        } else {
            sb.append(moving.type.sanChar)
            // Disambiguation
            val ambiguous = allLegalMoves.filter {
                it.from != move.from &&
                    it.to == move.to &&
                    pieceAt(it.from)?.type == moving.type
            }
            if (ambiguous.isNotEmpty()) {
                val sameFile = ambiguous.any { it.from.file == move.from.file }
                val sameRank = ambiguous.any { it.from.rank == move.from.rank }
                if (!sameFile) {
                    sb.append('a' + move.from.file)
                } else if (!sameRank) {
                    sb.append('1' + move.from.rank)
                } else {
                    sb.append(move.from.toAlgebraic())
                }
            }
            if (isCapture) sb.append('x')
            sb.append(move.to.toAlgebraic())
        }
        return sb.toString()
    }

    fun evaluateStatus(): GameStatus {
        // Variant-specific instant victories
        if (variant == GameVariant.KING_OF_THE_HILL) {
            if (isKingOnHill(PieceColor.WHITE)) return GameStatus.HillVictory(PieceColor.WHITE)
            if (isKingOnHill(PieceColor.BLACK)) return GameStatus.HillVictory(PieceColor.BLACK)
        }
        if (variant == GameVariant.THREE_CHECK) {
            if (whiteChecksGiven >= 3) return GameStatus.ThreeCheckVictory(PieceColor.WHITE)
            if (blackChecksGiven >= 3) return GameStatus.ThreeCheckVictory(PieceColor.BLACK)
        }

        val inCheck = isInCheck(turn)
        val legal = generateLegalMoves(turn)
        if (legal.isEmpty()) {
            return if (inCheck) {
                GameStatus.Checkmate(turn.opposite())
            } else {
                GameStatus.Stalemate
            }
        }

        // Automatic draws
        if (isInsufficientMaterial()) return GameStatus.InsufficientMaterial
        if (halfMoveClock >= 150) return GameStatus.SeventyFiveMoveRule
        if (repetitionCount() >= 3) return GameStatus.ThreefoldRepetition

        return if (inCheck) GameStatus.Check(turn) else GameStatus.InProgress
    }

    fun canClaimFiftyMoveDraw(): Boolean = halfMoveClock >= 100
    fun canClaimThreefoldDraw(): Boolean = repetitionCount() >= 3

    /**
     * Checks FIDE dead position / insufficient material (K vs K, K+B vs K, K+N vs K, K+B vs K+B same color).
     */
    fun isInsufficientMaterial(): Boolean {
        var whiteMinorCount = 0
        var blackMinorCount = 0
        var whiteBishopColor = -1
        var blackBishopColor = -1

        for (i in 0..63) {
            val p = squares[i] ?: continue
            when (p.type) {
                PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return false
                PieceType.KNIGHT -> {
                    if (p.color == PieceColor.WHITE) whiteMinorCount++ else blackMinorCount++
                }
                PieceType.BISHOP -> {
                    val sqColor = (Square(i).file + Square(i).rank) % 2
                    if (p.color == PieceColor.WHITE) {
                        whiteMinorCount++
                        whiteBishopColor = sqColor
                    } else {
                        blackMinorCount++
                        blackBishopColor = sqColor
                    }
                }
                PieceType.KING -> Unit
            }
        }

        if (whiteMinorCount == 0 && blackMinorCount == 0) return true
        if (whiteMinorCount == 1 && blackMinorCount == 0) return true
        if (whiteMinorCount == 0 && blackMinorCount == 1) return true
        if (whiteMinorCount == 1 && blackMinorCount == 1 &&
            whiteBishopColor >= 0 && blackBishopColor >= 0 &&
            whiteBishopColor == blackBishopColor
        ) {
            return true
        }
        return false
    }

    fun hasSufficientMatingMaterial(color: PieceColor): Boolean {
        var minors = 0
        for (i in 0..63) {
            val p = squares[i] ?: continue
            if (p.color != color) continue
            when (p.type) {
                PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return true
                PieceType.KNIGHT, PieceType.BISHOP -> minors++
                PieceType.KING -> Unit
            }
        }
        return minors >= 2
    }

    fun capturedPieces(): Pair<List<Piece>, List<Piece>> {
        val whiteCaptured = ArrayList<Piece>()
        val blackCaptured = ArrayList<Piece>()
        for (rec in moveHistory) {
            val cap = rec.captured ?: continue
            if (rec.color == PieceColor.WHITE) whiteCaptured.add(cap)
            else blackCaptured.add(cap)
        }
        val order = { p: Piece ->
            when (p.type) {
                PieceType.QUEEN -> 0
                PieceType.ROOK -> 1
                PieceType.BISHOP -> 2
                PieceType.KNIGHT -> 3
                PieceType.PAWN -> 4
                PieceType.KING -> 5
            }
        }
        return whiteCaptured.sortedBy(order) to blackCaptured.sortedBy(order)
    }

    fun materialBalance(): Int {
        var white = 0
        var black = 0
        for (i in 0..63) {
            val p = squares[i] ?: continue
            if (p.color == PieceColor.WHITE) white += p.type.materialValue
            else black += p.type.materialValue
        }
        return white - black
    }

    fun toPgn(whiteName: String = "Bijeli", blackName: String = "Crni", result: String = "*"): String {
        val sb = StringBuilder()
        sb.appendLine("[Event \"Chess-SH1 (${variant.title})\"]")
        sb.appendLine("[White \"$whiteName\"]")
        sb.appendLine("[Black \"$blackName\"]")
        sb.appendLine("[Variant \"${variant.id}\"]")
        sb.appendLine("[Result \"$result\"]")
        sb.appendLine()
        for (i in moveHistory.indices) {
            val rec = moveHistory[i]
            if (rec.color == PieceColor.WHITE) {
                sb.append("${rec.moveNumber}. ")
            } else if (i == 0) {
                sb.append("${rec.moveNumber}... ")
            }
            sb.append(rec.san).append(' ')
        }
        sb.append(result)
        return sb.toString().trim()
    }

    /**
     * Applies a single move written in SAN (English or localized Croatian/German/French/Italian fallback).
     */
    fun applySanMove(rawSan: String): MoveRecord? {
        val normalized = rawSan
            .replace("\uFEFF", "")
            .replace("\u00A0", " ")
            .replace('–', '-') // en-dash
            .replace('—', '-') // em-dash
            .replace("e.p.", "", ignoreCase = true)
            .replace(Regex("(1-0|0-1|1/2-1/2|½-½|\\*)$"), "")
            .trim()
            .trimEnd(',', ';', '.')
            .let {
                when {
                    it.equals("o-o-o", ignoreCase = true) || it.startsWith("0-0-0") || it.startsWith("O-O-O") ->
                        "O-O-O" + it.drop(5)
                    it.equals("o-o", ignoreCase = true) || it.startsWith("0-0") || it.startsWith("O-O") ->
                        "O-O" + it.drop(3)
                    else -> it
                }
            }
            .replace(Regex("^(O-O-O|O-O|[A-Za-z]?[a-h]?[1-8]?x?[a-h][1-8](=[A-Za-z])?)[+#!?†‡*±=∞−-]*$"), "$1")
            .trimEnd('+', '#', '!', '?', '†', '‡', '±', '=', '∞', '−')
            .let { s ->
                if (s.contains('=')) {
                    val idx = s.indexOf('=')
                    s.substring(0, idx + 1) + s.substring(idx + 1).uppercase()
                } else s
            }
        if (normalized.isEmpty()) return null

        val legalMoves = generateLegalMoves(turn)

        fun tryMatch(sanToken: String): MoveRecord? {
            for (candidate in legalMoves) {
                val captured = if (candidate.isEnPassant) {
                    pieceAt(Square.of(candidate.to.file, candidate.from.rank))
                } else if (candidate.isCastle) {
                    null
                } else {
                    pieceAt(candidate.to)
                }
                val sanBase = buildSanBase(candidate, legalMoves, captured != null)
                if (sanBase == sanToken) return applyMove(candidate)
                if (candidate.promotion != null && sanBase.replace("=", "") == sanToken) return applyMove(candidate)
            }
            return null
        }

        // 1. Standard English SAN
        tryMatch(normalized)?.let { return it }

        // 2. Fallback: Croatian/German/French/Italian piece letters (S->N, L->B, T->R, D->Q)
        if (normalized.isNotEmpty() && normalized[0] in setOf('S', 'L', 'T', 'D', 'C', 'F', 'A')) {
            val mappedFirst = when (normalized[0]) {
                'S', 'C' -> 'N'
                'L', 'F', 'A' -> 'B'
                'T' -> 'R'
                'D' -> 'Q'
                else -> normalized[0]
            }
            val translated = (mappedFirst + normalized.drop(1))
                .replace("=D", "=Q")
                .replace("=T", "=R")
                .replace("=L", "=B")
                .replace("=S", "=N")
            tryMatch(translated)?.let { return it }
        }

        // 3. Fallback: UCI move tokens (e.g. "e2e4", "e7e8q")
        if (normalized.length in 4..5 && normalized[0] in 'a'..'h' && normalized[1] in '1'..'8') {
            return applyUciMove(normalized.lowercase())
        }
        return null
    }

    /**
     * Parses and loads a full PGN string (including optional [FEN "..."] header, comments {},
     * semicolon line comments, nested variations (), move numbers, NAGs, BOM/NBSP, smart quotes,
     * en-dash castling, glued results, localized piece letters, and game result).
     */
    fun loadPgn(pgn: String): Boolean {
        val text = pgn
            .replace("\uFEFF", "")
            .replace("\u00A0", " ")
            .replace('“', '"')
            .replace('”', '"')
            .replace('–', '-')
            .replace('—', '-')
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()
        if (text.isEmpty()) return false

        // Extract optional [FEN "..."] tag (case-insensitive)
        val fenMatch = Regex("\\[FEN\\s+\"([^\"]+)\"\\]", RegexOption.IGNORE_CASE).find(text)
        val hasCustomFen = fenMatch != null
        val startFen = fenMatch?.groupValues?.get(1)?.trim() ?: STANDARD_START_FEN

        // Strip tag headers
        var movetext = text.replace(Regex("\\[[^\\]]*\\]"), " ")
        // Strip semicolon line comments
        movetext = movetext.replace(Regex(";[^\\n]*"), " ")
        // Strip brace comments {...} (including Lichess [%eval ...] / [%clk ...])
        movetext = movetext.replace(Regex("\\{[^}]*\\}"), " ")
        // Strip nested parenthesized variations (...)
        var depth = 0
        val mainLine = StringBuilder(movetext.length)
        for (ch in movetext) {
            when (ch) {
                '(' -> depth++
                ')' -> if (depth > 0) depth--
                else -> if (depth == 0) mainLine.append(ch)
            }
        }

        val tokens = mainLine.toString()
            .replace(Regex("(1-0|0-1|1/2-1/2|½-½)"), " $1 ")
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filterNot { tok ->
                tok.startsWith("$") ||
                    tok == "1-0" || tok == "0-1" || tok == "1/2-1/2" || tok == "½-½" || tok == "*" ||
                    tok == "±" || tok == "=" || tok == "∞" || tok == "+-" || tok == "-+" ||
                    tok.equals("e.p.", ignoreCase = true) ||
                    tok.matches(Regex("^\\d+\\.*$")) ||
                    tok == "..." || tok == ".."
            }
            .map { tok ->
                // Strip attached move number prefix like "1.e4" or "12...Nf6"
                tok.replace(Regex("^\\d+\\.+"), "").trimEnd(',', ';')
            }
            .filter { it.isNotEmpty() }
            .filterNot { tok ->
                tok == "1-0" || tok == "0-1" || tok == "1/2-1/2" || tok == "½-½" || tok == "*"
            }

        val temp = ChessBoard(variant)
        if (!temp.loadFen(startFen)) return false

        if (tokens.isEmpty() && !hasCustomFen) return false

        for (tok in tokens) {
            temp.applySanMove(tok) ?: return false
        }

        // Copy parsed state onto this board
        loadFen(startFen)
        for (rec in temp.moveHistory) {
            applyMove(rec.move)
        }
        return true
    }

    fun perft(depth: Int): Long {
        if (depth == 0) return 1L
        val moves = generateLegalMoves(turn)
        if (depth == 1) return moves.size.toLong()
        var nodes = 0L
        for (m in moves) {
            makeMoveInternal(m)
            nodes += perft(depth - 1)
            unmakeMoveInternal(m)
        }
        return nodes
    }

    companion object {
        const val STANDARD_START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        // d4, e4, d5, e5 indices
        val HILL_SQUARES = intArrayOf(
            Square.of(3, 3).index,
            Square.of(4, 3).index,
            Square.of(3, 4).index,
            Square.of(4, 4).index
        )

        private val KNIGHT_DF = intArrayOf(-2, -2, -1, -1, 1, 1, 2, 2)
        private val KNIGHT_DR = intArrayOf(-1, 1, -2, 2, -2, 2, -1, 1)
        private val ORTHO_DF = intArrayOf(-1, 1, 0, 0)
        private val ORTHO_DR = intArrayOf(0, 0, -1, 1)
        private val DIAG_DF = intArrayOf(-1, -1, 1, 1)
        private val DIAG_DR = intArrayOf(-1, 1, -1, 1)

        /**
         * Official Scharnagl numbering (0..959) generating all 960 valid Fischer Random back ranks.
         */
        fun generateChess960BackRank(seed: Int): Array<PieceType> {
            val n = ((seed % 960) + 960) % 960
            val rank = Array<PieceType?>(8) { null }

            // 1. Light-squared bishop (odd files: 1,3,5,7)
            val b1 = n % 4
            val q1 = n / 4
            rank[b1 * 2 + 1] = PieceType.BISHOP

            // 2. Dark-squared bishop (even files: 0,2,4,6)
            val b2 = q1 % 4
            val q2 = q1 / 4
            rank[b2 * 2] = PieceType.BISHOP

            // 3. Queen on one of the 6 remaining empty squares
            val qPos = q2 % 6
            val q3 = q2 / 6
            placeOnEmpty(rank, qPos, PieceType.QUEEN)

            // 4. Two knights on remaining 5 empty squares (10 combinations)
            val (n1, n2) = KNIGHT_TABLE[q3]
            placeOnEmpty(rank, n2, PieceType.KNIGHT)
            placeOnEmpty(rank, n1, PieceType.KNIGHT)

            // 5. Remaining 3 squares: Rook, King, Rook (guarantees king is between the rooks)
            placeOnEmpty(rank, 0, PieceType.ROOK)
            placeOnEmpty(rank, 0, PieceType.KING)
            placeOnEmpty(rank, 0, PieceType.ROOK)

            return Array(8) { rank[it]!! }
        }

        private fun placeOnEmpty(rank: Array<PieceType?>, emptyIndex: Int, type: PieceType) {
            var count = 0
            for (i in 0..7) {
                if (rank[i] == null) {
                    if (count == emptyIndex) {
                        rank[i] = type
                        return
                    }
                    count++
                }
            }
        }

        private val KNIGHT_TABLE = arrayOf(
            0 to 1, 0 to 2, 0 to 3, 0 to 4,
            1 to 2, 1 to 3, 1 to 4,
            2 to 3, 2 to 4,
            3 to 4
        )
    }
}
