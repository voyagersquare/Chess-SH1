package com.voyagersquare.chess.online

import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.PieceColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LichessAccount(
    val id: String,
    val username: String,
    val rapidRating: Int? = null,
    val blitzRating: Int? = null,
    val classicalRating: Int? = null,
    val bulletRating: Int? = null
)

data class LichessPlayerInfo(
    val id: String,
    val name: String,
    val rating: Int?,
    val aiLevel: Int?
)

data class LichessGameState(
    val moves: List<String>,
    val wtimeMs: Long,
    val btimeMs: Long,
    val wincMs: Long,
    val bincMs: Long,
    val status: String,
    val winner: String?, // "white" | "black" | null
    val whiteOfferedDraw: Boolean,
    val blackOfferedDraw: Boolean
)

data class LichessGameFull(
    val id: String,
    val variantKey: String,
    val rated: Boolean,
    val initialFen: String,
    val white: LichessPlayerInfo,
    val black: LichessPlayerInfo,
    val state: LichessGameState
) {
    fun toGameVariant(): GameVariant = when (variantKey) {
        "chess960" -> GameVariant.CHESS960
        "kingOfTheHill" -> GameVariant.KING_OF_THE_HILL
        "threeCheck" -> GameVariant.THREE_CHECK
        else -> GameVariant.STANDARD
    }

    fun myColor(myUserId: String): PieceColor {
        return if (black.id.equals(myUserId, ignoreCase = true)) {
            PieceColor.BLACK
        } else {
            PieceColor.WHITE
        }
    }
}

sealed class LichessEvent {
    data class GameStart(val gameId: String) : LichessEvent()
    data class GameFinish(val gameId: String) : LichessEvent()
    data class Challenge(val challengeId: String, val challengerName: String) : LichessEvent()
}

data class LichessResult<T>(
    val value: T? = null,
    val error: String? = null
) {
    val isSuccess: Boolean get() = error == null
}

/**
 * Lightweight zero-dependency HTTPS + NDJSON client for the official Lichess.org Board API.
 * Uses only Android built-in HttpURLConnection and org.json.
 */
class LichessClient {

    companion object {
        const val BASE_URL = "https://lichess.org"
        const val TOKEN_CREATE_URL =
            "https://lichess.org/account/oauth/token/create?scopes[]=board:play&description=Chess-SH1"

        fun variantToKey(variant: GameVariant): String = when (variant) {
            GameVariant.STANDARD -> "standard"
            GameVariant.CHESS960 -> "chess960"
            GameVariant.KING_OF_THE_HILL -> "kingOfTheHill"
            GameVariant.THREE_CHECK -> "threeCheck"
        }

        fun parseAccountJson(jsonStr: String): LichessAccount {
            val obj = JSONObject(jsonStr)
            val perfs = obj.optJSONObject("perfs")
            return LichessAccount(
                id = obj.optString("id"),
                username = obj.optString("username"),
                rapidRating = perfs?.optJSONObject("rapid")?.optInt("rating")?.takeIf { it > 0 },
                blitzRating = perfs?.optJSONObject("blitz")?.optInt("rating")?.takeIf { it > 0 },
                classicalRating = perfs?.optJSONObject("classical")?.optInt("rating")?.takeIf { it > 0 },
                bulletRating = perfs?.optJSONObject("bullet")?.optInt("rating")?.takeIf { it > 0 }
            )
        }

        fun parseGameState(obj: JSONObject): LichessGameState {
            val movesStr = obj.optString("moves", "").trim()
            val moves = if (movesStr.isEmpty()) emptyList() else movesStr.split(Regex("\\s+"))
            val winnerStr = obj.optString("winner", "").takeIf { it == "white" || it == "black" }
            return LichessGameState(
                moves = moves,
                wtimeMs = obj.optLong("wtime", 600_000L).coerceAtLeast(0L),
                btimeMs = obj.optLong("btime", 600_000L).coerceAtLeast(0L),
                wincMs = obj.optLong("winc", 0L).coerceAtLeast(0L),
                bincMs = obj.optLong("binc", 0L).coerceAtLeast(0L),
                status = obj.optString("status", "started"),
                winner = winnerStr,
                whiteOfferedDraw = obj.optBoolean("wdraw", false),
                blackOfferedDraw = obj.optBoolean("bdraw", false)
            )
        }

        fun parseGameFull(obj: JSONObject): LichessGameFull {
            val variantKey = obj.optJSONObject("variant")?.optString("key", "standard") ?: "standard"
            val whiteObj = obj.optJSONObject("white")
            val blackObj = obj.optJSONObject("black")
            val stateObj = obj.optJSONObject("state") ?: JSONObject()
            val rawInitFen = obj.optString("initialFen", "startpos")
            return LichessGameFull(
                id = obj.optString("id"),
                variantKey = variantKey,
                rated = obj.optBoolean("rated", false),
                initialFen = rawInitFen.ifBlank { "startpos" },
                white = parsePlayer(whiteObj, "Bijeli"),
                black = parsePlayer(blackObj, "Crni"),
                state = parseGameState(stateObj)
            )
        }

        private fun parsePlayer(obj: JSONObject?, fallbackName: String): LichessPlayerInfo {
            if (obj == null) return LichessPlayerInfo("", fallbackName, null, null)
            val aiLevel = if (obj.has("aiLevel")) obj.optInt("aiLevel") else null
            val name = when {
                aiLevel != null -> "Lichess AI (raz. $aiLevel)"
                obj.optString("name").isNotBlank() -> obj.optString("name")
                else -> fallbackName
            }
            val rating = if (obj.has("rating")) obj.optInt("rating").takeIf { it > 0 } else null
            return LichessPlayerInfo(
                id = obj.optString("id", ""),
                name = name,
                rating = rating,
                aiLevel = aiLevel
            )
        }
    }

    fun verifyToken(token: String): LichessResult<LichessAccount> {
        val clean = token.trim()
        if (clean.isBlank()) return LichessResult(error = "Unesi Lichess API token.")
        var conn: HttpURLConnection? = null
        return try {
            conn = openConnection("$BASE_URL/api/account", "GET", clean)
            val code = conn.responseCode
            val body = readBody(conn, code in 200..299)
            if (code == 200) {
                LichessResult(value = parseAccountJson(body))
            } else if (code == 401) {
                LichessResult(error = "Token nije valjan ili nema dozvolu 'board:play'.")
            } else {
                LichessResult(error = "Lichess greška ($code): ${extractErrorMessage(body)}")
            }
        } catch (e: Exception) {
            LichessResult(error = "Greška mreže: ${e.message ?: "provjeri internetsku vezu"}")
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Long-lived NDJSON stream listening for incoming gameStart / gameFinish / challenge events.
     */
    suspend fun streamEvents(
        token: String,
        onEvent: (LichessEvent) -> Unit,
        onError: (String) -> Unit
    ) {
        var conn: HttpURLConnection? = null
        try {
            conn = openConnection("$BASE_URL/api/stream/event", "GET", token.trim(), readTimeoutMs = 0)
            val code = conn.responseCode
            if (code !in 200..299) {
                onError("Greška toka događaja ($code)")
                return
            }
            val reader = BufferedReader(InputStreamReader(conn.inputStream))
            while (currentCoroutineContext().isActive) {
                val line = reader.readLine() ?: break
                val trimmed = line.trim()
                if (trimmed.isEmpty()) continue
                val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: continue
                when (obj.optString("type")) {
                    "gameStart" -> {
                        val gameId = obj.optJSONObject("game")?.optString("id").orEmpty()
                        if (gameId.isNotBlank()) onEvent(LichessEvent.GameStart(gameId))
                    }
                    "gameFinish" -> {
                        val gameId = obj.optJSONObject("game")?.optString("id").orEmpty()
                        if (gameId.isNotBlank()) onEvent(LichessEvent.GameFinish(gameId))
                    }
                    "challenge" -> {
                        val ch = obj.optJSONObject("challenge")
                        val id = ch?.optString("id").orEmpty()
                        val from = ch?.optJSONObject("challenger")?.optString("name").orEmpty()
                        if (id.isNotBlank()) onEvent(LichessEvent.Challenge(id, from))
                    }
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            if (currentCoroutineContext().isActive) {
                onError("Veza s Lichessom prekinuta: ${e.message ?: "nepoznata greška"}")
            }
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Opens a seek on Lichess lobby (Board API requires Rapid/Classical speeds, e.g. 10+0, 15+10, 30+0).
     * Blocks until matched or cancelled.
     */
    suspend fun createSeek(
        token: String,
        timeMinutes: Int,
        incrementSeconds: Int,
        variant: GameVariant,
        rated: Boolean,
        color: String
    ): LichessResult<Unit> {
        var conn: HttpURLConnection? = null
        return try {
            val body = formEncode(
                mapOf(
                    "rated" to rated.toString(),
                    "time" to timeMinutes.toString(),
                    "increment" to incrementSeconds.toString(),
                    "variant" to variantToKey(variant),
                    "color" to color
                )
            )
            conn = openFormPost("$BASE_URL/api/board/seek", token.trim(), body, readTimeoutMs = 0)
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = readBody(conn, false)
                return LichessResult(error = "Neuspješno traženje ($code): ${extractErrorMessage(errBody)}")
            }
            // Keep reading empty keep-alive lines until paired (server closes response stream) or coroutine cancelled
            val reader = BufferedReader(InputStreamReader(conn.inputStream))
            while (currentCoroutineContext().isActive) {
                reader.readLine() ?: break
            }
            LichessResult(value = Unit)
        } catch (ce: CancellationException) {
            conn?.disconnect()
            throw ce
        } catch (e: Exception) {
            LichessResult(error = "Greška traženja partije: ${e.message ?: "provjeri vezu"}")
        } finally {
            conn?.disconnect()
        }
    }

    fun challengePlayer(
        token: String,
        username: String,
        timeMinutes: Int,
        incrementSeconds: Int,
        variant: GameVariant,
        rated: Boolean,
        color: String
    ): LichessResult<String> {
        val cleanUser = username.trim()
        if (cleanUser.isBlank()) return LichessResult(error = "Unesi korisničko ime protivnika.")
        var conn: HttpURLConnection? = null
        return try {
            val body = formEncode(
                mapOf(
                    "rated" to rated.toString(),
                    "clock.limit" to (timeMinutes * 60).toString(),
                    "clock.increment" to incrementSeconds.toString(),
                    "variant" to variantToKey(variant),
                    "color" to color
                )
            )
            val encodedUser = URLEncoder.encode(cleanUser, "UTF-8")
            conn = openFormPost("$BASE_URL/api/challenge/$encodedUser", token.trim(), body)
            val code = conn.responseCode
            val resp = readBody(conn, code in 200..299)
            if (code in 200..299) {
                val id = runCatching { JSONObject(resp).optJSONObject("challenge")?.optString("id") ?: "" }.getOrDefault("")
                LichessResult(value = id)
            } else {
                LichessResult(error = "Izazov nije uspio ($code): ${extractErrorMessage(resp)}")
            }
        } catch (e: Exception) {
            LichessResult(error = "Greška izazova: ${e.message ?: "provjeri vezu"}")
        } finally {
            conn?.disconnect()
        }
    }

    fun challengeAi(
        token: String,
        level: Int,
        timeMinutes: Int,
        incrementSeconds: Int,
        variant: GameVariant,
        color: String
    ): LichessResult<String> {
        var conn: HttpURLConnection? = null
        return try {
            val body = formEncode(
                mapOf(
                    "level" to level.coerceIn(1, 8).toString(),
                    "clock.limit" to (timeMinutes * 60).toString(),
                    "clock.increment" to incrementSeconds.toString(),
                    "variant" to variantToKey(variant),
                    "color" to color
                )
            )
            conn = openFormPost("$BASE_URL/api/challenge/ai", token.trim(), body)
            val code = conn.responseCode
            val resp = readBody(conn, code in 200..299)
            if (code in 200..299) {
                val id = runCatching { JSONObject(resp).optString("id", "") }.getOrDefault("")
                LichessResult(value = id)
            } else {
                LichessResult(error = "Lichess AI greška ($code): ${extractErrorMessage(resp)}")
            }
        } catch (e: Exception) {
            LichessResult(error = "Greška mreže: ${e.message ?: "provjeri vezu"}")
        } finally {
            conn?.disconnect()
        }
    }

    fun acceptChallenge(token: String, challengeId: String): LichessResult<Unit> =
        simplePost("$BASE_URL/api/challenge/$challengeId/accept", token)

    suspend fun streamGame(
        token: String,
        gameId: String,
        onFull: (LichessGameFull) -> Unit,
        onState: (LichessGameState) -> Unit,
        onError: (String) -> Unit
    ) {
        var conn: HttpURLConnection? = null
        try {
            conn = openConnection("$BASE_URL/api/board/game/stream/$gameId", "GET", token.trim(), readTimeoutMs = 0)
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = readBody(conn, false)
                onError("Greška učitavanja partije ($code): ${extractErrorMessage(errBody)}")
                return
            }
            val reader = BufferedReader(InputStreamReader(conn.inputStream))
            while (currentCoroutineContext().isActive) {
                val line = reader.readLine() ?: break
                val trimmed = line.trim()
                if (trimmed.isEmpty()) continue
                val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: continue
                when (obj.optString("type")) {
                    "gameFull" -> onFull(parseGameFull(obj))
                    "gameState" -> onState(parseGameState(obj))
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            if (currentCoroutineContext().isActive) {
                onError("Prekinuta veza s partijom: ${e.message ?: "nepoznata greška"}")
            }
        } finally {
            conn?.disconnect()
        }
    }

    fun makeMove(token: String, gameId: String, moveUci: String): LichessResult<Unit> =
        simplePost("$BASE_URL/api/board/game/$gameId/move/$moveUci", token)

    fun resign(token: String, gameId: String): LichessResult<Unit> =
        simplePost("$BASE_URL/api/board/game/$gameId/resign", token)

    fun abort(token: String, gameId: String): LichessResult<Unit> =
        simplePost("$BASE_URL/api/board/game/$gameId/abort", token)

    fun offerOrAcceptDraw(token: String, gameId: String): LichessResult<Unit> =
        simplePost("$BASE_URL/api/board/game/$gameId/draw/yes", token)

    fun declineDraw(token: String, gameId: String): LichessResult<Unit> =
        simplePost("$BASE_URL/api/board/game/$gameId/draw/no", token)

    private fun simplePost(urlStr: String, token: String): LichessResult<Unit> {
        var conn: HttpURLConnection? = null
        return try {
            conn = openConnection(urlStr, "POST", token.trim())
            conn.doOutput = true
            val code = conn.responseCode
            if (code in 200..299) {
                LichessResult(value = Unit)
            } else {
                val errBody = readBody(conn, false)
                LichessResult(error = extractErrorMessage(errBody).ifBlank { "HTTP $code" })
            }
        } catch (e: Exception) {
            LichessResult(error = e.message ?: "Greška mreže")
        } finally {
            conn?.disconnect()
        }
    }

    private fun openConnection(
        urlStr: String,
        method: String,
        token: String,
        readTimeoutMs: Int = 15_000
    ): HttpURLConnection {
        val conn = URL(urlStr).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 15_000
        conn.readTimeout = readTimeoutMs
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("User-Agent", "Chess-SH1 Android/2.1")
        return conn
    }

    private fun openFormPost(
        urlStr: String,
        token: String,
        formBody: String,
        readTimeoutMs: Int = 15_000
    ): HttpURLConnection {
        val conn = openConnection(urlStr, "POST", token, readTimeoutMs)
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(formBody)
            writer.flush()
        }
        return conn
    }

    private fun formEncode(params: Map<String, String>): String =
        params.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }

    private fun readBody(conn: HttpURLConnection, ok: Boolean): String {
        val stream = (if (ok) conn.inputStream else conn.errorStream) ?: return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }

    private fun extractErrorMessage(raw: String): String {
        if (raw.isBlank()) return ""
        return runCatching {
            val obj = JSONObject(raw)
            obj.optString("error").ifBlank { raw.take(120) }
        }.getOrDefault(raw.take(120))
    }
}
