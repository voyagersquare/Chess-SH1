package com.voyagersquare.chess

import com.voyagersquare.chess.engine.ChessBoard
import com.voyagersquare.chess.engine.ChessPuzzles
import com.voyagersquare.chess.model.GameStatus
import com.voyagersquare.chess.model.GameVariant
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessPuzzlesTest {

    @Test
    fun allPuzzlesHaveValidFenAndLegalSolutionMoves() {
        assertTrue(ChessPuzzles.ALL.size >= 15)
        for (puzzle in ChessPuzzles.ALL) {
            val board = ChessBoard(GameVariant.STANDARD)
            assertTrue("FEN invalid for puzzle ${puzzle.id}: ${puzzle.fen}", board.loadFen(puzzle.fen))
            val solverColor = board.turn
            assertTrue("Solution empty for ${puzzle.id}", puzzle.solutionUci.isNotEmpty())
            for ((stepIdx, uci) in puzzle.solutionUci.withIndex()) {
                val rec = board.applyUciMove(uci)
                assertNotNull("Illegal move '$uci' at step $stepIdx in puzzle ${puzzle.id}", rec)
            }
            if (puzzle.category == "Mat u 1" || puzzle.category == "Mat u 2" || puzzle.category == "Promocija") {
                val status = board.evaluateStatus()
                assertTrue(
                    "Puzzle ${puzzle.id} (${puzzle.category}) should end in Checkmate by $solverColor, got $status",
                    status is GameStatus.Checkmate && status.winner == solverColor
                )
            }
        }
    }
}
