package com.voyagersquare.chess.engine

import android.content.Context
import com.voyagersquare.chess.model.Difficulty
import com.voyagersquare.chess.model.Move
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceType
import com.voyagersquare.chess.model.Square
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

/**
 * Thread-safe UCI bridge for the bundled native Stockfish 19 ARM64 binary
 * located at `<nativeLibraryDir>/libstockfish.so`.
 *
 * Automatically handles:
 * - Android NUMA workaround (`NumaPolicy = none`)
 * - Chess960 (`UCI_Chess960 = true` + king-captures-own-rook castling UCI)
 * - Adjustable playing strength via `UCI_LimitStrength` + `UCI_Elo` (1320..3190) or unlimited MAX
 * - Graceful fallback (returns null) on unsupported ABIs (e.g. 32-bit/x86 emulators)
 */
class StockfishEngine(private val context: Context) {

    private val mutex = Mutex()
    private var process: Process? = null
    private var reader: BufferedReader? = null
    private var writer: BufferedWriter? = null
    private var lastChess960: Boolean? = null
    private var lastEloKey: String? = null
    private var unavailable: Boolean = false

    val isAvailable: Boolean
        get() = !unavailable && resolveBinary()?.exists() == true

    private fun resolveBinary(): File? {
        val nativeDir = context.applicationInfo?.nativeLibraryDir ?: return null
        val bin = File(nativeDir, "libstockfish.so")
        return if (bin.exists()) bin else null
    }

    private fun ensureStarted(): Boolean {
        if (unavailable) return false
        val p = process
        if (p != null && p.isAlive && reader != null && writer != null) return true

        stopInternal()
        val bin = resolveBinary() ?: run {
            unavailable = true
            return false
        }

        return try {
            val pb = ProcessBuilder(bin.absolutePath)
                .redirectErrorStream(true)
            val started = pb.start()
            val r = BufferedReader(InputStreamReader(started.inputStream))
            val w = BufferedWriter(OutputStreamWriter(started.outputStream))

            process = started
            reader = r
            writer = w
            lastChess960 = null
            lastEloKey = null

            sendLine("uci")
            if (!waitForToken("uciok", maxLines = 200)) {
                stopInternal()
                unavailable = true
                return false
            }

            // Critical Android quirk: prevent empty CPU enumeration on kernels without NUMA sysfs
            sendLine("setoption name NumaPolicy value none")
            sendLine("setoption name Threads value 2")
            sendLine("setoption name Hash value 32")
            sendLine("setoption name Move Overhead value 30")
            sendLine("isready")
            val ready = waitForToken("readyok", maxLines = 100)
            if (!ready) {
                stopInternal()
                return false
            }
            true
        } catch (_: Throwable) {
            stopInternal()
            unavailable = true
            false
        }
    }

    suspend fun findBestMove(
        board: ChessBoard,
        difficulty: Difficulty,
        isChess960: Boolean
    ): Move? = mutex.withLock {
        if (!difficulty.useStockfish || !ensureStarted()) return@withLock null
        try {
            configureVariantAndStrength(
                isChess960 = isChess960,
                limitStrength = difficulty.stockfishElo != null,
                targetElo = difficulty.stockfishElo
            )

            val fen = board.toFen(includeThreeCheck = false)
            sendLine("position fen $fen")
            sendLine("go movetime ${difficulty.stockfishMoveTimeMs}")

            val bestUci = readBestMoveUci() ?: return@withLock null
            resolveUciMove(board, bestUci)
        } catch (_: Throwable) {
            stopInternal()
            null
        }
    }

    suspend fun findHintMove(
        board: ChessBoard,
        isChess960: Boolean
    ): Move? = mutex.withLock {
        if (!ensureStarted()) return@withLock null
        try {
            configureVariantAndStrength(
                isChess960 = isChess960,
                limitStrength = false,
                targetElo = null
            )
            val fen = board.toFen(includeThreeCheck = false)
            sendLine("position fen $fen")
            sendLine("go movetime 900")
            val bestUci = readBestMoveUci() ?: return@withLock null
            resolveUciMove(board, bestUci)
        } catch (_: Throwable) {
            stopInternal()
            null
        }
    }

    /**
     * Quick Stockfish evaluation from WHITE's perspective in centipawns.
     * Mate scores are mapped to +/- 50_000.
     */
    suspend fun evaluatePositionCp(
        board: ChessBoard,
        isChess960: Boolean
    ): Int? = mutex.withLock {
        if (!ensureStarted()) return@withLock null
        try {
            configureVariantAndStrength(
                isChess960 = isChess960,
                limitStrength = false,
                targetElo = null
            )
            val fen = board.toFen(includeThreeCheck = false)
            sendLine("position fen $fen")
            sendLine("go depth 10 movetime 250")

            val r = reader ?: return@withLock null
            var lastScoreSideToMove: Int? = null
            while (true) {
                val line = r.readLine() ?: break
                if (line.startsWith("info ") && line.contains(" score ")) {
                    parseScore(line)?.let { lastScoreSideToMove = it }
                }
                if (line.startsWith("bestmove ")) {
                    break
                }
            }
            val raw = lastScoreSideToMove ?: return@withLock null
            if (board.turn == PieceColor.WHITE) raw else -raw
        } catch (_: Throwable) {
            stopInternal()
            null
        }
    }

    private fun configureVariantAndStrength(
        isChess960: Boolean,
        limitStrength: Boolean,
        targetElo: Int?
    ) {
        var changed = false
        if (lastChess960 != isChess960) {
            sendLine("setoption name UCI_Chess960 value ${if (isChess960) "true" else "false"}")
            lastChess960 = isChess960
            changed = true
        }
        val eloKey = if (limitStrength && targetElo != null) "E:$targetElo" else "MAX"
        if (lastEloKey != eloKey) {
            if (limitStrength && targetElo != null) {
                val clamped = targetElo.coerceIn(1320, 3190)
                sendLine("setoption name UCI_LimitStrength value true")
                sendLine("setoption name UCI_Elo value $clamped")
            } else {
                sendLine("setoption name UCI_LimitStrength value false")
                sendLine("setoption name Skill Level value 20")
            }
            lastEloKey = eloKey
            changed = true
        }
        if (changed) {
            sendLine("isready")
            waitForToken("readyok", maxLines = 60)
        }
    }

    private fun readBestMoveUci(): String? {
        val r = reader ?: return null
        while (true) {
            val line = r.readLine() ?: return null
            if (line.startsWith("bestmove ")) {
                val token = line.split(" ").getOrNull(1) ?: return null
                return if (token == "(none)" || token.length < 4) null else token
            }
        }
    }

    private fun parseScore(infoLine: String): Int? {
        val tokens = infoLine.split(Regex("\\s+"))
        val idx = tokens.indexOf("score")
        if (idx < 0 || idx + 2 >= tokens.size) return null
        val kind = tokens[idx + 1]
        val value = tokens[idx + 2].toIntOrNull() ?: return null
        return when (kind) {
            "cp" -> value
            "mate" -> if (value >= 0) 50_000 - value else -50_000 - value
            else -> null
        }
    }

    /**
     * Converts Stockfish UCI string into a legal Move on ChessBoard.
     * Seamlessly supports Chess960 castling format where UCI encodes king-to-rook (e.g. "e1h1").
     */
    private fun resolveUciMove(board: ChessBoard, uci: String): Move? {
        if (uci.length < 4) return null
        val from = Square.fromAlgebraic(uci.substring(0, 2)) ?: return null
        val to = Square.fromAlgebraic(uci.substring(2, 4)) ?: return null
        val promo = if (uci.length >= 5) PieceType.fromFenChar(uci[4]) else null
        val legal = board.generateLegalMoves(board.turn)

        // Direct match (standard moves, normal castling, promotions)
        legal.firstOrNull {
            it.from == from && it.to == to && it.promotion == promo
        }?.let { return it }

        // Chess960 castling match: Stockfish sends kingFrom -> castleRookFrom
        return legal.firstOrNull {
            it.isCastle && it.from == from && it.castleRookFrom == to
        }
    }

    private fun sendLine(cmd: String) {
        val w = writer ?: return
        w.write(cmd)
        w.newLine()
        w.flush()
    }

    private fun waitForToken(token: String, maxLines: Int): Boolean {
        val r = reader ?: return false
        repeat(maxLines) {
            val line = r.readLine() ?: return false
            if (line.trim() == token) return true
        }
        return false
    }

    fun shutdown() {
        stopInternal()
    }

    private fun stopInternal() {
        try {
            writer?.write("quit\n")
            writer?.flush()
        } catch (_: Throwable) {
        }
        try {
            process?.destroy()
        } catch (_: Throwable) {
        }
        reader = null
        writer = null
        process = null
    }
}
