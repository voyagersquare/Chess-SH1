package com.voyagersquare.chess.data

import android.content.Context
import com.voyagersquare.chess.model.BoardTheme
import com.voyagersquare.chess.model.Difficulty
import com.voyagersquare.chess.model.GameMode
import com.voyagersquare.chess.model.GameSettings
import com.voyagersquare.chess.model.GameStats
import com.voyagersquare.chess.model.GameVariant
import com.voyagersquare.chess.model.PieceColor
import com.voyagersquare.chess.model.PieceStyle
import com.voyagersquare.chess.model.TimeControl

data class SavedGame(
    val startFen: String,
    val movesUci: List<String>,
    val variant: GameVariant,
    val mode: GameMode,
    val difficulty: Difficulty,
    val playerColor: PieceColor,
    val timeControl: TimeControl,
    val whiteTimeMs: Long,
    val blackTimeMs: Long
)

class PreferencesManager(context: Context) {

    private val prefs = context.getSharedPreferences("chess_sh1_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): GameSettings {
        val themeId = prefs.getString("board_theme", BoardTheme.WOOD.id)
        val theme = BoardTheme.entries.firstOrNull { it.id == themeId } ?: BoardTheme.WOOD
        val pieceStyleId = prefs.getString("piece_style", PieceStyle.CLASSIC.id)
        val pieceStyle = PieceStyle.entries.firstOrNull { it.id == pieceStyleId } ?: PieceStyle.CLASSIC
        val langCode = prefs.getString("app_language", "hr")
        val language = com.voyagersquare.chess.i18n.AppLanguage.fromCode(langCode)
        return GameSettings(
            boardTheme = theme,
            pieceStyle = pieceStyle,
            language = language,
            soundEnabled = prefs.getBoolean("sound_enabled", true),
            hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
            showCoordinates = prefs.getBoolean("show_coords", true),
            showLegalMoves = prefs.getBoolean("show_legal_moves", true),
            showEvalBar = prefs.getBoolean("show_eval_bar", true),
            showBookMoves = prefs.getBoolean("show_book_moves", true),
            autoFlipIn2P = prefs.getBoolean("auto_flip_2p", true)
        )
    }

    fun saveSettings(s: GameSettings) {
        prefs.edit()
            .putString("board_theme", s.boardTheme.id)
            .putString("piece_style", s.pieceStyle.id)
            .putString("app_language", s.language.code)
            .putBoolean("sound_enabled", s.soundEnabled)
            .putBoolean("haptics_enabled", s.hapticsEnabled)
            .putBoolean("show_coords", s.showCoordinates)
            .putBoolean("show_legal_moves", s.showLegalMoves)
            .putBoolean("show_eval_bar", s.showEvalBar)
            .putBoolean("show_book_moves", s.showBookMoves)
            .putBoolean("auto_flip_2p", s.autoFlipIn2P)
            .apply()
    }

    fun loadStats(): GameStats = GameStats(
        wins = prefs.getInt("stats_wins", 0),
        losses = prefs.getInt("stats_losses", 0),
        draws = prefs.getInt("stats_draws", 0),
        puzzlesSolved = prefs.getInt("stats_puzzles_solved", 0),
        puzzleStreak = prefs.getInt("stats_puzzle_streak", 0),
        bestPuzzleStreak = prefs.getInt("stats_best_streak", 0)
    )

    fun saveStats(stats: GameStats) {
        prefs.edit()
            .putInt("stats_wins", stats.wins)
            .putInt("stats_losses", stats.losses)
            .putInt("stats_draws", stats.draws)
            .putInt("stats_puzzles_solved", stats.puzzlesSolved)
            .putInt("stats_puzzle_streak", stats.puzzleStreak)
            .putInt("stats_best_streak", stats.bestPuzzleStreak)
            .apply()
    }

    fun loadSolvedPuzzleIds(): Set<String> =
        prefs.getStringSet("solved_puzzles", emptySet())?.toSet() ?: emptySet()

    fun saveSolvedPuzzleIds(ids: Set<String>) {
        prefs.edit().putStringSet("solved_puzzles", ids).apply()
    }

    fun saveGame(game: SavedGame) {
        prefs.edit()
            .putBoolean("has_saved_game", true)
            .putString("sg_start_fen", game.startFen)
            .putString("sg_moves", game.movesUci.joinToString(","))
            .putString("sg_variant", game.variant.name)
            .putString("sg_mode", game.mode.name)
            .putString("sg_diff", game.difficulty.name)
            .putString("sg_color", game.playerColor.name)
            .putString("sg_tc", game.timeControl.name)
            .putLong("sg_wt", game.whiteTimeMs)
            .putLong("sg_bt", game.blackTimeMs)
            .apply()
    }

    fun clearSavedGame() {
        prefs.edit().putBoolean("has_saved_game", false).apply()
    }

    fun loadSavedGame(): SavedGame? {
        if (!prefs.getBoolean("has_saved_game", false)) return null
        val startFen = prefs.getString("sg_start_fen", null) ?: return null
        val movesRaw = prefs.getString("sg_moves", "") ?: ""
        val moves = if (movesRaw.isBlank()) emptyList() else movesRaw.split(",").filter { it.isNotBlank() }
        val variant = runCatching { GameVariant.valueOf(prefs.getString("sg_variant", "")!!) }
            .getOrDefault(GameVariant.STANDARD)
        val mode = runCatching { GameMode.valueOf(prefs.getString("sg_mode", "")!!) }
            .getOrDefault(GameMode.VS_AI)
        val diff = runCatching { Difficulty.valueOf(prefs.getString("sg_diff", "")!!) }
            .getOrDefault(Difficulty.MEDIUM)
        val color = runCatching { PieceColor.valueOf(prefs.getString("sg_color", "")!!) }
            .getOrDefault(PieceColor.WHITE)
        val tc = runCatching { TimeControl.valueOf(prefs.getString("sg_tc", "")!!) }
            .getOrDefault(TimeControl.BLITZ_5_0)
        return SavedGame(
            startFen = startFen,
            movesUci = moves,
            variant = variant,
            mode = mode,
            difficulty = diff,
            playerColor = color,
            timeControl = tc,
            whiteTimeMs = prefs.getLong("sg_wt", tc.initialSeconds * 1000L),
            blackTimeMs = prefs.getLong("sg_bt", tc.initialSeconds * 1000L)
        )
    }

    fun saveLichessAuth(token: String, username: String) {
        prefs.edit()
            .putString("lichess_token", token.trim())
            .putString("lichess_username", username)
            .apply()
    }

    fun loadLichessToken(): String = prefs.getString("lichess_token", "") ?: ""
    fun loadLichessUsername(): String = prefs.getString("lichess_username", "") ?: ""

    fun clearLichessAuth() {
        prefs.edit()
            .remove("lichess_token")
            .remove("lichess_username")
            .apply()
    }

    fun saveCustomTime(minutes: Int, incrementSec: Int) {
        prefs.edit()
            .putInt("custom_time_min", minutes.coerceIn(0, 180))
            .putInt("custom_time_inc", incrementSec.coerceIn(0, 60))
            .apply()
    }

    fun loadCustomTime(): Pair<Int, Int> =
        prefs.getInt("custom_time_min", 7) to prefs.getInt("custom_time_inc", 3)

    fun saveOnlineCustomTime(minutes: Int, incrementSec: Int) {
        prefs.edit()
            .putInt("online_custom_min", minutes.coerceIn(1, 180))
            .putInt("online_custom_inc", incrementSec.coerceIn(0, 60))
            .apply()
    }

    fun loadOnlineCustomTime(): Pair<Int, Int> =
        prefs.getInt("online_custom_min", 12) to prefs.getInt("online_custom_inc", 5)

    fun resetStats() {
        saveStats(GameStats())
        saveSolvedPuzzleIds(emptySet())
    }
}
