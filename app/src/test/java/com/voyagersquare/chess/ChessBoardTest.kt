package com.voyagersquare.chess

import com.voyagersquare.chess.engine.ChessBoard
import com.voyagersquare.chess.model.GameStatus
import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessBoardTest {

    @Test
    fun standardStartposPerft() {
        val board = ChessBoard(GameVariant.STANDARD)
        assertEquals(20L, board.perft(1))
        assertEquals(400L, board.perft(2))
        assertEquals(8902L, board.perft(3))
    }

    @Test
    fun kiwipetePerft() {
        val board = ChessBoard(GameVariant.STANDARD)
        assertTrue(board.loadFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"))
        assertEquals(48L, board.perft(1))
        assertEquals(2039L, board.perft(2))
    }

    @Test
    fun enPassantCaptureAndPinRule() {
        val board = ChessBoard(GameVariant.STANDARD)
        assertTrue(board.loadFen("8/8/8/4pP2/8/8/8/4K2k w - e6 0 1"))
        val rec = board.applyUciMove("f5e6")
        assertNotNull(rec)
        assertTrue(rec!!.move.isEnPassant)
        assertEquals("fxe6", rec.san)
        assertEquals("e6", rec.move.to.toAlgebraic())
        assertEquals(null, board.pieceAt(4, 4)) // e5 captured pawn gone!
    }

    @Test
    fun enPassantIllegalWhenExposingOwnKing() {
        // Horizontal rook pin: White king a5, White pawn d5, Black pawn e5 (just double-pushed), Black rook h5
        val board = ChessBoard(GameVariant.STANDARD)
        assertTrue(board.loadFen("8/8/8/K2Pp2r/8/8/8/7k w - e6 0 1"))
        val legal = board.generateLegalMoves()
        assertFalse(legal.any { it.isEnPassant })
    }

    @Test
    fun castlingBlockedThroughCheck() {
        val board = ChessBoard(GameVariant.STANDARD)
        assertTrue(board.loadFen("4k3/8/8/8/8/8/5r2/R3K2R w KQ - 0 1"))
        val legal = board.generateLegalMoves()
        assertFalse("Cannot castle kingside through f1 attacked by rook", legal.any { it.isCastleKingSide })
        assertTrue("Can still castle queenside", legal.any { it.isCastleQueenSide })
    }

    @Test
    fun pawnPromotionToAllFourPieces() {
        val board = ChessBoard(GameVariant.STANDARD)
        assertTrue(board.loadFen("6k1/P7/8/8/8/8/8/6K1 w - - 0 1"))
        val promos = board.generateLegalMoves().filter { it.from.toAlgebraic() == "a7" }
        assertEquals(4, promos.size)
        assertEquals(setOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT), promos.map { it.promotion }.toSet())
    }

    @Test
    fun stalemateDetected() {
        val board = ChessBoard(GameVariant.STANDARD)
        assertTrue(board.loadFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1"))
        assertEquals(GameStatus.Stalemate, board.evaluateStatus())
    }

    @Test
    fun insufficientMaterialCases() {
        val b1 = ChessBoard()
        b1.loadFen("4k3/8/8/8/8/8/8/4K3 w - - 0 1")
        assertTrue(b1.isInsufficientMaterial())

        val b2 = ChessBoard()
        b2.loadFen("4k3/8/8/8/8/8/4B3/4K3 w - - 0 1")
        assertTrue(b2.isInsufficientMaterial())

        val b3 = ChessBoard()
        b3.loadFen("4k3/8/8/8/8/8/4N3/4K3 w - - 0 1")
        assertTrue(b3.isInsufficientMaterial())

        val b4 = ChessBoard()
        b4.loadFen("4k3/8/8/8/8/8/4P3/4K3 w - - 0 1")
        assertFalse(b4.isInsufficientMaterial())
    }

    @Test
    fun threefoldRepetitionDetected() {
        val board = ChessBoard()
        board.applyUciMove("g1f3")
        board.applyUciMove("g8f6")
        board.applyUciMove("f3g1")
        board.applyUciMove("f6g8")
        assertEquals(2, board.repetitionCount())
        board.applyUciMove("g1f3")
        board.applyUciMove("g8f6")
        board.applyUciMove("f3g1")
        board.applyUciMove("f6g8")
        assertEquals(3, board.repetitionCount())
        assertEquals(GameStatus.ThreefoldRepetition, board.evaluateStatus())
    }

    @Test
    fun chess960AllPositionsValid() {
        for (seed in 0 until 960) {
            val rank = ChessBoard.generateChess960BackRank(seed)
            assertEquals(8, rank.size)
            assertEquals(1, rank.count { it == PieceType.KING })
            assertEquals(1, rank.count { it == PieceType.QUEEN })
            assertEquals(2, rank.count { it == PieceType.ROOK })
            assertEquals(2, rank.count { it == PieceType.BISHOP })
            assertEquals(2, rank.count { it == PieceType.KNIGHT })

            val bishopFiles = rank.indices.filter { rank[it] == PieceType.BISHOP }
            assertEquals("Bishops must be on opposite colors for seed $seed", 1, (bishopFiles[0] + bishopFiles[1]) % 2)

            val rookFiles = rank.indices.filter { rank[it] == PieceType.ROOK }
            val kingFile = rank.indexOf(PieceType.KING)
            assertTrue("King must be between rooks for seed $seed", kingFile > rookFiles[0] && kingFile < rookFiles[1])
        }
    }

    @Test
    fun kingOfTheHillVictory() {
        val board = ChessBoard(GameVariant.KING_OF_THE_HILL)
        assertTrue(board.loadFen("6k1/8/8/8/8/4K3/8/8 w - - 0 1"))
        board.applyUciMove("e3e4")
        assertEquals(GameStatus.HillVictory(PieceColor.WHITE), board.evaluateStatus())
    }

    @Test
    fun threeCheckVictory() {
        val board = ChessBoard(GameVariant.THREE_CHECK)
        assertTrue(board.loadFen("4k3/8/8/8/8/8/R7/6K1 w - - 0 1 +2+0"))
        assertNotNull(board.applyUciMove("a2e2"))
        assertEquals(GameStatus.ThreeCheckVictory(PieceColor.WHITE), board.evaluateStatus())
    }

    @Test
    fun chess960UciKingToRookCastling() {
        val board = ChessBoard(GameVariant.CHESS960)
        // Standard-like 960 FEN where castling uses rook file letters (H/A)
        assertTrue(board.loadFen("r3k2r/8/8/8/8/8/8/R3K2R w HAha - 0 1"))
        val rec = board.applyUciMove("e1h1")
        assertNotNull("Stockfish 960 king-to-rook castling e1h1 must apply", rec)
        assertTrue(rec!!.move.isCastleKingSide)
        assertEquals("g1", board.kingSquare(PieceColor.WHITE).toAlgebraic())
    }

    @Test
    fun fenRoundTrip() {
        val fen = "r1bqkb1r/pppp1ppp/2n2n2/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4"
        val board = ChessBoard(GameVariant.STANDARD)
        assertTrue(board.loadFen(fen))
        assertEquals(fen, board.toFen())
    }

    @Test
    fun applySanMoveHandlesCastlingChecksAndDisambiguation() {
        val board = ChessBoard(GameVariant.STANDARD)
        val seq = listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5", "O-O", "Nf6", "d3", "0-0")
        for (san in seq) {
            assertNotNull("Failed to apply SAN move: $san", board.applySanMove(san))
        }
        assertEquals(10, board.moveHistory.size)
        assertEquals("g1", board.kingSquare(PieceColor.WHITE).toAlgebraic())
        assertEquals("g8", board.kingSquare(PieceColor.BLACK).toAlgebraic())
    }

    @Test
    fun loadPgnParsesHeadersCommentsVariationsAndResult() {
        val pgn = """
            [Event "Test Game"]
            [Site "Honor X8"]
            [Result "1-0"]

            1. e4 {Najčešći početni potez} e5 (1... c5 2. Nf3) 2. Qh5 Nc6 3. Bc4 Nf6?? 4. Qxf7# 1-0
        """.trimIndent()
        val board = ChessBoard(GameVariant.STANDARD)
        assertTrue(board.loadPgn(pgn))
        assertEquals(7, board.moveHistory.size)
        assertEquals(GameStatus.Checkmate(PieceColor.WHITE), board.evaluateStatus())
    }

    @Test
    fun loadPgnSupportsCustomFenHeader() {
        val pgn = """
            [FEN "6k1/5ppp/8/8/8/8/5PPP/4R1K1 w - - 0 1"]

            1. Re8# 1-0
        """.trimIndent()
        val board = ChessBoard(GameVariant.STANDARD)
        assertTrue(board.loadPgn(pgn))
        assertEquals(1, board.moveHistory.size)
        assertEquals(GameStatus.Checkmate(PieceColor.WHITE), board.evaluateStatus())
    }

    @Test
    fun resetAfterTerminalPositionReturnsInProgress() {
        val board = ChessBoard(GameVariant.STANDARD)
        assertTrue(board.loadFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1"))
        assertEquals(GameStatus.Stalemate, board.evaluateStatus())

        assertTrue(board.loadFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"))
        assertEquals(GameStatus.InProgress, board.evaluateStatus())
        assertEquals(0, board.moveHistory.size)
    }

    @Test
    fun loadFenAndPgnHandleDirtyClipboardFormats() {
        val dirtyFen = "\uFEFFFEN: \"rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR\u00A0b\u00A0KQkq\u00A0e3\u00A00\u00A01\""
        val b1 = ChessBoard(GameVariant.STANDARD)
        assertTrue("Dirty clipboard FEN must parse", b1.loadFen(dirtyFen))
        assertEquals(PieceColor.BLACK, b1.turn)

        val dirtyPgn = "\uFEFF[Event “Lichess”]\r\n[FEN “rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1”]\r\n\r\n" +
            "1.e4 {[%clk 0:10:00]} 1...e5 2.Nf3 Nc6 3.Bc4 Bc5 4.0–0 Nf6 5.d3 0–0 1/2-1/2"
        val b2 = ChessBoard(GameVariant.STANDARD)
        assertTrue("Dirty clipboard PGN must parse", b2.loadPgn(dirtyPgn))
        assertEquals(10, b2.moveHistory.size)
    }

    @Test
    fun loadPgnSupportsCroatianSanGluedResultsAndHistorySnapshots() {
        val hrPgn = "1. e4 e5 2. Sf3 Sc6 3. Lb5 a6 4. La4 Sf6 5. O-O Le7 6. Te1 b5 7. Lb3 d6 8. c3 O-O1-0"
        val board = ChessBoard(GameVariant.STANDARD)
        assertTrue("Croatian SAN PGN with glued result must parse", board.loadPgn(hrPgn))
        assertEquals(16, board.moveHistory.size)
        // Verify every history entry fenAfter loads cleanly for Back/Forward navigation
        for ((idx, rec) in board.moveHistory.withIndex()) {
            val replay = ChessBoard(GameVariant.STANDARD)
            assertTrue("fenAfter invalid at ply $idx (${rec.san})", replay.loadFen(rec.fenAfter))
        }
    }
}
