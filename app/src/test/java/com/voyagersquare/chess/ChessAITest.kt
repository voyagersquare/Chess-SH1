package com.voyagersquare.chess

import com.voyagersquare.chess.engine.ChessAI
import com.voyagersquare.chess.engine.ChessBoard
import com.voyagersquare.chess.model.Difficulty
import com.voyagersquare.chess.model.GameStatus
import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.PieceColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessAITest {

    private val ai = ChessAI()

    @Test
    fun allDifficultiesReturnLegalMove() {
        for (diff in Difficulty.entries) {
            val board = ChessBoard(GameVariant.STANDARD)
            val move = ai.findBestMove(board, diff)
            assertNotNull("AI ${diff.title} must return a move", move)
            val legal = board.generateLegalMoves()
            assertTrue("Move must be legal for ${diff.title}", legal.any { it.toUci() == move!!.toUci() })
        }
    }

    @Test
    fun aiFindsMateInOne() {
        val board = ChessBoard(GameVariant.STANDARD)
        assertTrue(board.loadFen("6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1"))
        val move = ai.findBestMove(board, Difficulty.MEDIUM)
        assertNotNull(move)
        board.applyMove(move!!)
        assertEquals(GameStatus.Checkmate(PieceColor.WHITE), board.evaluateStatus())
    }

    @Test
    fun aiTakesInstantHillVictory() {
        val board = ChessBoard(GameVariant.KING_OF_THE_HILL)
        assertTrue(board.loadFen("6k1/8/8/8/8/3K4/8/8 w - - 0 1"))
        val move = ai.findBestMove(board, Difficulty.MEDIUM)
        assertNotNull(move)
        board.applyMove(move!!)
        assertEquals(GameStatus.HillVictory(PieceColor.WHITE), board.evaluateStatus())
    }

    @Test
    fun aiTakesThirdCheckVictory() {
        val board = ChessBoard(GameVariant.THREE_CHECK)
        assertTrue(board.loadFen("4k3/8/8/8/8/8/R7/6K1 w - - 0 1 +2+0"))
        val move = ai.findBestMove(board, Difficulty.MEDIUM)
        assertNotNull(move)
        board.applyMove(move!!)
        assertEquals(GameStatus.ThreeCheckVictory(PieceColor.WHITE), board.evaluateStatus())
    }
}
