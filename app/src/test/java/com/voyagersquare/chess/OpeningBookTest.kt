package com.voyagersquare.chess

import com.voyagersquare.chess.engine.ChessBoard
import com.voyagersquare.chess.engine.OpeningBook
import com.voyagersquare.chess.model.GameVariant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpeningBookTest {

    @Test
    fun allMasterGamesParseWithoutAnyIllegalMove() {
        assertTrue("Expected at least 10 curated master games", OpeningBook.MASTER_GAMES.size >= 10)
        val errors = mutableListOf<String>()
        for (game in OpeningBook.MASTER_GAMES) {
            val board = ChessBoard(GameVariant.STANDARD)
            val ok = board.loadPgn(game.pgn)
            if (!ok) {
                // Find exact failing move
                val tokens = game.pgn.split(Regex("\\s+")).filter { it.isNotBlank() && !it.matches(Regex("^\\d+\\.$")) && it != "1-0" && it != "0-1" && it != "1/2-1/2" }
                val step = ChessBoard(GameVariant.STANDARD)
                var bad = "unknown"
                for (t in tokens) {
                    if (step.applySanMove(t) == null) {
                        bad = "$t after ${step.moveHistory.size} plies (last=${step.moveHistory.lastOrNull()?.san})"
                        break
                    }
                }
                errors.add("${game.id}: failed at $bad")
            } else if (board.moveHistory.size < 20) {
                errors.add("${game.id}: too few moves (${board.moveHistory.size})")
            }
        }
        assertTrue("Master game errors:\n${errors.joinToString("\n")}", errors.isEmpty())
    }

    @Test
    fun detectsSicilianNajdorfAndSuggestsBookMoves() {
        val board = ChessBoard(GameVariant.STANDARD)
        val uci = listOf("e2e4", "c7c5", "g1f3", "d7d6", "d2d4", "c5d4", "f3d4", "g8f6", "b1c3", "a7a6")
        for (m in uci) {
            assertNotNull("Illegal book move $m", board.applyUciMove(m))
        }
        val info = OpeningBook.detectOpening(uci)
        assertNotNull("Should detect Najdorf opening", info)
        assertTrue("Expected B90 Najdorf, got ${info!!.eco} ${info.name}", info.eco == "B90")

        val suggestions = OpeningBook.bookMovesFor(uci, board)
        assertTrue("Expected Najdorf continuations (Bg5, Be2, Be3...)", suggestions.isNotEmpty())
        assertTrue(OpeningBook.isMoveInBook(listOf("e2e4"), "c7c5"))
        assertFalse(OpeningBook.isMoveInBook(listOf("e2e4", "c7c5"), "a7a5"))
    }

    @Test
    fun startPositionHasRichBookMoves() {
        val board = ChessBoard(GameVariant.STANDARD)
        val moves = OpeningBook.bookMovesFor(emptyList(), board)
        assertTrue("Start position should have e4, d4, c4, Nf3 book moves", moves.size >= 4)
        assertTrue(moves.any { it.uci == "e2e4" })
        assertTrue(moves.any { it.uci == "d2d4" })
    }
}
