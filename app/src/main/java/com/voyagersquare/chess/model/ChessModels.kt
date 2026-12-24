package com.voyagersquare.chess.model

import androidx.compose.ui.graphics.Color

enum class PieceColor {
    WHITE, BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
    fun toFenChar(): Char = if (this == WHITE) 'w' else 'b'
    fun displayName(): String = if (this == WHITE) "Bijeli" else "Crni"
}

enum class PieceType(
    val fenChar: Char,
    val sanChar: String,
    val materialValue: Int,
    val croatianName: String,
    val unicodeWhite: String,
    val unicodeBlack: String
) {
    PAWN('p', "", 1, "Pješak", "♙", "♟"),
    KNIGHT('n', "N", 3, "Skakač", "♘", "♞"),
    BISHOP('b', "B", 3, "Lovac", "♗", "♝"),
    ROOK('r', "R", 5, "Top", "♖", "♜"),
    QUEEN('q', "Q", 9, "Kraljica", "♕", "♛"),
    KING('k', "K", 0, "Kralj", "♔", "♚");

    companion object {
        fun fromFenChar(c: Char): PieceType? = when (c.lowercaseChar()) {
            'p' -> PAWN
            'n' -> KNIGHT
            'b' -> BISHOP
            'r' -> ROOK
            'q' -> QUEEN
            'k' -> KING
            else -> null
        }

        val PROMOTION_PIECES = listOf(QUEEN, ROOK, BISHOP, KNIGHT)
    }
}

data class Piece(val type: PieceType, val color: PieceColor) {
    fun toFenChar(): Char = if (color == PieceColor.WHITE) type.fenChar.uppercaseChar() else type.fenChar
    fun symbol(): String = if (color == PieceColor.WHITE) type.unicodeWhite else type.unicodeBlack

    companion object {
        fun fromFenChar(c: Char): Piece? {
            val type = PieceType.fromFenChar(c) ?: return null
            val color = if (c.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
            return Piece(type, color)
        }
    }
}

/**
 * Board coordinate where rank 0 is row 1 (White's back rank) and rank 7 is row 8 (Black's back rank).
 * file 0 is 'a' and file 7 is 'h'.
 */
@JvmInline
value class Square(val index: Int) {
    val file: Int get() = index and 7
    val rank: Int get() = index ushr 3

    fun isValid(): Boolean = index in 0..63
    fun toAlgebraic(): String = "${'a' + file}${rank + 1}"
    fun isLightSquare(): Boolean = (file + rank) % 2 == 1

    companion object {
        val NONE = Square(-1)
        fun of(file: Int, rank: Int): Square = Square(rank * 8 + file)
        fun fromAlgebraic(s: String): Square? {
            if (s.length != 2) return null
            val file = s[0].lowercaseChar() - 'a'
            val rank = s[1] - '1'
            if (file !in 0..7 || rank !in 0..7) return null
            return of(file, rank)
        }
    }
}

data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false,
    val castleRookFrom: Square = Square.NONE,
    val castleRookTo: Square = Square.NONE
) {
    val isCastle: Boolean get() = isCastleKingSide || isCastleQueenSide

    fun toUci(): String {
        val promo = promotion?.fenChar?.toString() ?: ""
        return "${from.toAlgebraic()}${to.toAlgebraic()}$promo"
    }
}

data class MoveRecord(
    val move: Move,
    val san: String,
    val fenAfter: String,
    val color: PieceColor,
    val moveNumber: Int,
    val captured: Piece? = null,
    val isCheck: Boolean = false,
    val isCheckmate: Boolean = false,
    val whiteChecksGiven: Int = 0,
    val blackChecksGiven: Int = 0
)

enum class GameVariant(
    val id: String,
    val title: String,
    val shortTitle: String,
    val description: String,
    val iconGlyph: String
) {
    STANDARD(
        id = "standard",
        title = "Klasični šah",
        shortTitle = "Klasični",
        description = "Sva službena FIDE pravila: rošada, en passant, promocija i svi uvjeti remija.",
        iconGlyph = "♔"
    ),
    CHESS960(
        id = "chess960",
        title = "Šah960 (Fischer Random)",
        shortTitle = "Šah960",
        description = "Nasumičan početni raspored figura u zadnjem redu — bez učenja otvaranja napamet.",
        iconGlyph = "🎲"
    ),
    KING_OF_THE_HILL(
        id = "koth",
        title = "Kralj brda",
        shortTitle = "Kralj brda",
        description = "Pobijedi šah-matom ili dovedi svog kralja na jedno od 4 središnja polja (d4, e4, d5, e5).",
        iconGlyph = "⛰"
    ),
    THREE_CHECK(
        id = "three_check",
        title = "Tri šaha",
        shortTitle = "Tri šaha",
        description = "Pobjeđuje igrač koji prvi zada 3 šaha protivničkom kralju (ili šah-matom).",
        iconGlyph = "⚡"
    )
}

enum class GameMode(val title: String, val subtitle: String) {
    VS_AI("Protiv računala", "Igraj protiv AI motora s 5 razina težine"),
    LOCAL_2P("Dva igrača", "Igra na jednom uređaju (dodaj i igraj)"),
    ANALYSIS("Slobodna ploča", "Analiza pozicije, uvoz FEN-a i vježbanje")
}

enum class Difficulty(
    val level: Int,
    val title: String,
    val estimatedElo: String,
    val description: String,
    val searchDepth: Int,
    val maxTimeMs: Long,
    val randomBlunderChance: Double,
    val topChoiceWindowCp: Int,
    val useOpeningBook: Boolean,
    val useStockfish: Boolean,
    val stockfishElo: Int?,
    val stockfishMoveTimeMs: Long
) {
    BEGINNER(
        level = 1,
        title = "Početnik",
        estimatedElo = "~600",
        description = "Ugrađeni AI za učenje pravila i prvih partija.",
        searchDepth = 1,
        maxTimeMs = 200L,
        randomBlunderChance = 0.48,
        topChoiceWindowCp = 300,
        useOpeningBook = false,
        useStockfish = false,
        stockfishElo = null,
        stockfishMoveTimeMs = 0L
    ),
    EASY(
        level = 2,
        title = "Lako",
        estimatedElo = "1320",
        description = "Stockfish 19 ograničen na klupski početni nivo (1320 ELO).",
        searchDepth = 1,
        maxTimeMs = 350L,
        randomBlunderChance = 0.20,
        topChoiceWindowCp = 150,
        useOpeningBook = false,
        useStockfish = true,
        stockfishElo = 1320,
        stockfishMoveTimeMs = 300L
    ),
    MEDIUM(
        level = 3,
        title = "Srednje",
        estimatedElo = "1650",
        description = "Stockfish 19 — čvrst i taktički protivnik (1650 ELO).",
        searchDepth = 2,
        maxTimeMs = 700L,
        randomBlunderChance = 0.05,
        topChoiceWindowCp = 60,
        useOpeningBook = true,
        useStockfish = true,
        stockfishElo = 1650,
        stockfishMoveTimeMs = 450L
    ),
    HARD(
        level = 4,
        title = "Teško",
        estimatedElo = "2100",
        description = "Stockfish 19 — razina jakog turnirskog igrača (2100 ELO).",
        searchDepth = 3,
        maxTimeMs = 1500L,
        randomBlunderChance = 0.0,
        topChoiceWindowCp = 18,
        useOpeningBook = true,
        useStockfish = true,
        stockfishElo = 2100,
        stockfishMoveTimeMs = 750L
    ),
    MASTER(
        level = 5,
        title = "Majstor",
        estimatedElo = "2600",
        description = "Stockfish 19 — snaga međunarodnog/velemajstora (2600 ELO).",
        searchDepth = 4,
        maxTimeMs = 2400L,
        randomBlunderChance = 0.0,
        topChoiceWindowCp = 0,
        useOpeningBook = true,
        useStockfish = true,
        stockfishElo = 2600,
        stockfishMoveTimeMs = 1000L
    ),
    GRANDMASTER(
        level = 6,
        title = "Stockfish MAX",
        estimatedElo = "~3600+",
        description = "Najjači motor na svijetu — Stockfish 19 bez ograničenja!",
        searchDepth = 4,
        maxTimeMs = 3000L,
        randomBlunderChance = 0.0,
        topChoiceWindowCp = 0,
        useOpeningBook = true,
        useStockfish = true,
        stockfishElo = null,
        stockfishMoveTimeMs = 1400L
    )
}

enum class TimeControl(
    val id: String,
    val label: String,
    val category: String,
    val initialSeconds: Int,
    val incrementSeconds: Int
) {
    UNLIMITED("unlimited", "Bez sata", "Neograničeno", 0, 0),
    BULLET_1_0("1+0", "1+0", "Bullet", 60, 0),
    BULLET_2_1("2+1", "2+1", "Bullet", 120, 1),
    BLITZ_3_0("3+0", "3+0", "Blitz", 180, 0),
    BLITZ_3_2("3+2", "3+2", "Blitz", 180, 2),
    BLITZ_5_0("5+0", "5+0", "Blitz", 300, 0),
    RAPID_10_0("10+0", "10+0", "Rapid", 600, 0),
    RAPID_15_10("15+10", "15+10", "Rapid", 900, 10),
    CLASSICAL_30_0("30+0", "30+0", "Klasični", 1800, 0),
    CLASSICAL_60_0("60+0", "60+0", "Klasični", 3600, 0),
    CUSTOM("custom", "Prilagođeno", "Ručno", 0, 0);

    val hasClock: Boolean get() = initialSeconds > 0
}

data class CustomTimeSetting(
    val minutes: Int = 10,
    val incrementSeconds: Int = 5
) {
    val safeMinutes: Int get() = minutes.coerceIn(0, 180)
    val safeIncrement: Int get() = incrementSeconds.coerceIn(0, 60)
    val hasClock: Boolean get() = safeMinutes > 0 || safeIncrement > 0
    val initialSeconds: Int get() = safeMinutes * 60
    fun label(): String = if (!hasClock) "Bez sata" else "$safeMinutes+$safeIncrement"
    fun isSeekCompatible(): Boolean = (safeMinutes + (40.0 * safeIncrement / 60.0)) >= 8.0
}

enum class PlayerColorChoice(val title: String, val glyph: String) {
    WHITE("Bijeli", "♔"),
    RANDOM("Nasumično", "◩"),
    BLACK("Crni", "♚")
}

sealed class GameStatus {
    open val winner: PieceColor? = null

    data object InProgress : GameStatus()
    data class Check(val colorInCheck: PieceColor) : GameStatus()
    data class Checkmate(override val winner: PieceColor) : GameStatus()
    data class HillVictory(override val winner: PieceColor) : GameStatus()
    data class ThreeCheckVictory(override val winner: PieceColor) : GameStatus()
    data class TimeoutWin(override val winner: PieceColor) : GameStatus()
    data class Resignation(override val winner: PieceColor) : GameStatus()
    data object Stalemate : GameStatus()
    data object InsufficientMaterial : GameStatus()
    data object ThreefoldRepetition : GameStatus()
    data object FiftyMoveRule : GameStatus()
    data object SeventyFiveMoveRule : GameStatus()
    data object DrawByAgreement : GameStatus()
    data object TimeoutDraw : GameStatus()

    val isGameOver: Boolean
        get() = this !is InProgress && this !is Check

    fun title(): String = when (this) {
        InProgress -> "Partija u tijeku"
        is Check -> "Šah! (${colorInCheck.displayName()} kralj)"
        is Checkmate -> "Šah-mat!"
        is HillVictory -> "Kralj brda!"
        is ThreeCheckVictory -> "Tri šaha!"
        is TimeoutWin -> "Vrijeme isteklo!"
        is Resignation -> "Predaja"
        Stalemate -> "Remi — Pat"
        InsufficientMaterial -> "Remi — Nedovoljan materijal"
        ThreefoldRepetition -> "Remi — Trostruko ponavljanje"
        FiftyMoveRule -> "Remi — Pravilo 50 poteza"
        SeventyFiveMoveRule -> "Remi — Pravilo 75 poteza"
        DrawByAgreement -> "Remi — Dogovor"
        TimeoutDraw -> "Remi — Nedovoljan materijal"
    }

    fun detail(): String = when (this) {
        InProgress -> ""
        is Check -> "Kralj je napadnut."
        is Checkmate -> "${winner.displayName()} je pobijedio šah-matom."
        is HillVictory -> "${winner.displayName()} je doveo kralja na vrh brda."
        is ThreeCheckVictory -> "${winner.displayName()} je prvi zadao 3 šaha."
        is TimeoutWin -> "${winner.displayName()} pobjeđuje jer je protivniku isteklo vrijeme."
        is Resignation -> "${winner.displayName()} pobjeđuje nakon predaje protivnika."
        Stalemate -> "Igrač na potezu nema legalnih poteza, a nije u šahu."
        InsufficientMaterial -> "Nijedan igrač nema dovoljno figura za šah-mat."
        ThreefoldRepetition -> "Ista pozicija se ponovila tri puta."
        FiftyMoveRule -> "50 poteza bez pomicanja pješaka i bez uzimanja."
        SeventyFiveMoveRule -> "Automatski remi nakon 75 poteza bez pomicanja pješaka i uzimanja."
        DrawByAgreement -> "Oba igrača su pristala na remi."
        TimeoutDraw -> "Vrijeme je isteklo, ali protivnik nema materijala za mat."
    }
}

enum class BoardTheme(
    val id: String,
    val title: String,
    val lightSquare: Color,
    val darkSquare: Color,
    val lastMoveLight: Color,
    val lastMoveDark: Color,
    val selectedSquare: Color,
    val coordOnLight: Color,
    val coordOnDark: Color
) {
    WOOD(
        id = "wood",
        title = "Klasično drvo",
        lightSquare = Color(0xFFF0D9B5),
        darkSquare = Color(0xFFB58863),
        lastMoveLight = Color(0xFFCED26B),
        lastMoveDark = Color(0xFFAAA23A),
        selectedSquare = Color(0x996B8E23),
        coordOnLight = Color(0xFF9E704D),
        coordOnDark = Color(0xFFF0D9B5)
    ),
    TOURNAMENT(
        id = "tournament",
        title = "Turnirsko zelena",
        lightSquare = Color(0xFFEEEED2),
        darkSquare = Color(0xFF769656),
        lastMoveLight = Color(0xFFF6F669),
        lastMoveDark = Color(0xFFBACA44),
        selectedSquare = Color(0x99E5C100),
        coordOnLight = Color(0xFF5D7A41),
        coordOnDark = Color(0xFFEEEED2)
    ),
    ROYAL_BLUE(
        id = "blue",
        title = "Kraljevsko plava",
        lightSquare = Color(0xFFDEE3E6),
        darkSquare = Color(0xFF6B8BAE),
        lastMoveLight = Color(0xFFA7D8F5),
        lastMoveDark = Color(0xFF5D9FC9),
        selectedSquare = Color(0x99F5A623),
        coordOnLight = Color(0xFF4F6F91),
        coordOnDark = Color(0xFFDEE3E6)
    ),
    SLATE(
        id = "slate",
        title = "Tamni škriljevac",
        lightSquare = Color(0xFF9BA3AE),
        darkSquare = Color(0xFF4E5663),
        lastMoveLight = Color(0xFFD4BA6A),
        lastMoveDark = Color(0xFF9E8846),
        selectedSquare = Color(0x994CAF50),
        coordOnLight = Color(0xFF39404A),
        coordOnDark = Color(0xFFC2C8D0)
    )
}

enum class AppScreen {
    HOME, GAME, ONLINE, PUZZLES, GUIDE, STATS
}

data class ChessPuzzle(
    val id: String,
    val title: String,
    val category: String,
    val difficultyLabel: String,
    val fen: String,
    val solutionUci: List<String>,
    val hint: String,
    val explanation: String
)

data class GameStats(
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0,
    val puzzlesSolved: Int = 0,
    val puzzleStreak: Int = 0,
    val bestPuzzleStreak: Int = 0
) {
    val totalGames: Int get() = wins + losses + draws
}

enum class PieceStyle(
    val id: String,
    val title: String,
    val shortTitle: String,
    val description: String,
    val whiteFill: Color,
    val whiteOutline: Color,
    val whiteDetail: Color,
    val whiteShadow: Color,
    val blackFill: Color,
    val blackOutline: Color,
    val blackDetail: Color,
    val blackShadow: Color,
    val strokeWidth: Float = 3.2f
) {
    CLASSIC(
        id = "classic",
        title = "Klasični Staunton",
        shortTitle = "Klasični",
        description = "Tradicionalne bjelokosne i crne turnirske figure.",
        whiteFill = Color(0xFFFFF8EC),
        whiteOutline = Color(0xFF2B2118),
        whiteDetail = Color(0xFF3A2E23),
        whiteShadow = Color(0xFFE2D3BA),
        blackFill = Color(0xFF23201E),
        blackOutline = Color(0xFFE0D5C5),
        blackDetail = Color(0xFFEDE3D4),
        blackShadow = Color(0xFF141210),
        strokeWidth = 3.2f
    ),
    ROYAL_GOLD(
        id = "royal_gold",
        title = "Drvo i zlato",
        shortTitle = "Zlato",
        description = "Topli javor i orah s luksuznim zlatnim obrubom.",
        whiteFill = Color(0xFFF7E2B8),
        whiteOutline = Color(0xFF6B4817),
        whiteDetail = Color(0xFF9C6D24),
        whiteShadow = Color(0xFFDAB97A),
        blackFill = Color(0xFF3B2414),
        blackOutline = Color(0xFFE2B45A),
        blackDetail = Color(0xFFF0C975),
        blackShadow = Color(0xFF22130A),
        strokeWidth = 3.4f
    ),
    MARBLE(
        id = "marble",
        title = "Mramor i bronca",
        shortTitle = "Mramor",
        description = "Hladni bijeli mramor protiv patinirane bronce.",
        whiteFill = Color(0xFFEDF2F4),
        whiteOutline = Color(0xFF39424E),
        whiteDetail = Color(0xFF5D6A7A),
        whiteShadow = Color(0xFFCFD8DF),
        blackFill = Color(0xFF5A3B2E),
        blackOutline = Color(0xFFF2D0B8),
        blackDetail = Color(0xFFE5B391),
        blackShadow = Color(0xFF382118),
        strokeWidth = 3.0f
    ),
    NEON(
        id = "neon",
        title = "Neon Cyber",
        shortTitle = "Neon",
        description = "Svjetleći cijan protiv magenta figura za tamne ploče.",
        whiteFill = Color(0xFF10242E),
        whiteOutline = Color(0xFF4DF0FF),
        whiteDetail = Color(0xFF9CF8FF),
        whiteShadow = Color(0xFF0A1820),
        blackFill = Color(0xFF2A1024),
        blackOutline = Color(0xFFFF4FA3),
        blackDetail = Color(0xFFFF9ECE),
        blackShadow = Color(0xFF1A0916),
        strokeWidth = 4.2f
    ),
    MINIMAL(
        id = "minimal",
        title = "Moderni minimal",
        shortTitle = "Minimal",
        description = "Čiste geometrijske siluete u skandinavskom stilu.",
        whiteFill = Color(0xFFFFFFFF),
        whiteOutline = Color(0xFF1C1C1C),
        whiteDetail = Color(0xFF1C1C1C),
        whiteShadow = Color(0xFFE5E5E5),
        blackFill = Color(0xFF1A1D21),
        blackOutline = Color(0xFF1A1D21),
        blackDetail = Color(0xFF7D8590),
        blackShadow = Color(0xFF0F1114),
        strokeWidth = 2.0f
    ),
    MEDALLION(
        id = "medallion",
        title = "Turnirski medaljoni",
        shortTitle = "Medaljoni",
        description = "Klasični gravirani simboli u utisnutim kružnicama.",
        whiteFill = Color(0xFFFFF4DC),
        whiteOutline = Color(0xFF4A3622),
        whiteDetail = Color(0xFF2C1E12),
        whiteShadow = Color(0xFFE6D2AA),
        blackFill = Color(0xFF23201E),
        blackOutline = Color(0xFFD4A359),
        blackDetail = Color(0xFFF5E6C8),
        blackShadow = Color(0xFF141210),
        strokeWidth = 3.2f
    )
}

data class GameSettings(
    val boardTheme: BoardTheme = BoardTheme.WOOD,
    val pieceStyle: PieceStyle = PieceStyle.CLASSIC,
    val language: com.voyagersquare.chess.i18n.AppLanguage = com.voyagersquare.chess.i18n.AppLanguage.HR,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showCoordinates: Boolean = true,
    val showLegalMoves: Boolean = true,
    val showEvalBar: Boolean = true,
    val showBookMoves: Boolean = true,
    val autoFlipIn2P: Boolean = true
)
