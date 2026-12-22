package com.voyagersquare.chess

import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.online.LichessClient
import com.voyagersquare.chess.online.LichessGameFull
import com.voyagersquare.chess.online.LichessGameState
import com.voyagersquare.chess.online.LichessPlayerInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class LichessClientTest {

    @Test
    fun variantMappingRoundTrip() {
        val variants = GameVariant.entries
        for (v in variants) {
            val key = LichessClient.variantToKey(v)
            val full = LichessGameFull(
                id = "test1234",
                variantKey = key,
                rated = false,
                initialFen = "startpos",
                white = LichessPlayerInfo("alice", "Alice", 1500, null),
                black = LichessPlayerInfo("bob", "Bob", 1480, null),
                state = LichessGameState(emptyList(), 600_000, 600_000, 0, 0, "started", null, false, false)
            )
            assertEquals(v, full.toGameVariant())
        }
    }

    @Test
    fun myColorResolutionWorksForWhiteAndBlack() {
        val full = LichessGameFull(
            id = "g1",
            variantKey = "standard",
            rated = true,
            initialFen = "startpos",
            white = LichessPlayerInfo("usera", "UserA", 1600, null),
            black = LichessPlayerInfo("userb", "UserB", 1620, null),
            state = LichessGameState(listOf("e2e4", "e7e5"), 590_000, 595_000, 0, 0, "started", null, false, false)
        )
        assertEquals(PieceColor.WHITE, full.myColor("usera"))
        assertEquals(PieceColor.BLACK, full.myColor("UserB"))
    }
}
