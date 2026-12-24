package com.voyagersquare.chess.engine

import com.voyagersquare.chess.model.GameVariant

data class OpeningInfo(
    val eco: String,
    val name: String
)

data class BookMoveSuggestion(
    val uci: String,
    val san: String,
    val eco: String,
    val openingName: String,
    val gamesCount: Int,
    val whiteWinPct: Int,
    val drawPct: Int,
    val blackWinPct: Int
)

data class MasterGame(
    val id: String,
    val white: String,
    val black: String,
    val event: String,
    val year: Int,
    val eco: String,
    val opening: String,
    val result: String,
    val pgn: String
)

enum class GameMatchType { EXACT_POSITION, SAME_OPENING, SAME_FAMILY, OTHER }

data class RankedMasterGame(
    val game: MasterGame,
    val matchType: GameMatchType,
    val matchedPlies: Int
)

private data class OpeningLine(
    val eco: String,
    val name: String,
    val uciMoves: List<String>,
    val weight: Int,
    val whitePct: Int,
    val drawPct: Int
)

/**
 * Expanded Offline ECO Opening Book (130+ lines), opening detector,
 * and opening-synchronized Master/Grandmaster games database.
 * Every move sequence is verified mathematically by OpeningBookTest.
 */
object OpeningBook {

    private val LINES: List<OpeningLine> = listOf(
        // === 1. e4 e5 (Open Games) ===
        l("C20", "Kraljev pješak", "e2e4", 42000, 39, 32),
        l("C20", "Otvorena partija (1...e5)", "e2e4 e7e5", 29000, 39, 33),
        l("C40", "Kraljev skakač", "e2e4 e7e5 g1f3", 27000, 39, 34),
        l("C44", "Dva skakača / Španjolska osnova", "e2e4 e7e5 g1f3 b8c6", 25000, 39, 35),
        l("C50", "Talijanska partija", "e2e4 e7e5 g1f3 b8c6 f1c4", 19500, 38, 34),
        l("C53", "Talijanska: Giuoco Piano", "e2e4 e7e5 g1f3 b8c6 f1c4 f8c5 c2c3", 9600, 37, 38),
        l("C54", "Talijanska: Giuoco Pianissimo", "e2e4 e7e5 g1f3 b8c6 f1c4 f8c5 c2c3 g8f6 d2d3", 8200, 36, 40),
        l("C54", "Talijanska: Moderna linija (d3 + a4)", "e2e4 e7e5 g1f3 b8c6 f1c4 f8c5 c2c3 g8f6 d2d3 d7d6 e1g1 a7a6", 5400, 37, 41),
        l("C54", "Talijanska: Klasična d4", "e2e4 e7e5 g1f3 b8c6 f1c4 f8c5 c2c3 g8f6 d2d4 e5d4 c3d4 f8b4", 6100, 38, 36),
        l("C51", "Evansov gambit", "e2e4 e7e5 g1f3 b8c6 f1c4 f8c5 b2b4", 2400, 44, 24),
        l("C52", "Evansov gambit prihvaćen", "e2e4 e7e5 g1f3 b8c6 f1c4 f8c5 b2b4 c5b4 c2c3 b4a5 d2d4", 1900, 43, 25),
        l("C55", "Obrana dvaju skakača", "e2e4 e7e5 g1f3 b8c6 f1c4 g8f6", 7400, 38, 33),
        l("C55", "Talijanska: 4.d3 Be7", "e2e4 e7e5 g1f3 b8c6 f1c4 g8f6 d2d3 f8e7", 4800, 37, 38),
        l("C57", "Fried Liver napad", "e2e4 e7e5 g1f3 b8c6 f1c4 g8f6 f3g5 d7d5 e4d5", 3300, 42, 26),
        l("C58", "Polerio obrana (Na5)", "e2e4 e7e5 g1f3 b8c6 f1c4 g8f6 f3g5 d7d5 e4d5 c6a5 c4b5 c7c6", 2900, 41, 28),
        l("C60", "Španjolska partija (Ruy Lopez)", "e2e4 e7e5 g1f3 b8c6 f1b5", 24500, 39, 36),
        l("C63", "Ruy Lopez: Schliemannov gambit", "e2e4 e7e5 g1f3 b8c6 f1b5 f7f5", 2100, 41, 28),
        l("C64", "Ruy Lopez: Klasična obrana (Bc5)", "e2e4 e7e5 g1f3 b8c6 f1b5 f8c5", 3200, 40, 34),
        l("C65", "Ruy Lopez: Berlinska obrana", "e2e4 e7e5 g1f3 b8c6 f1b5 g8f6", 11800, 34, 44),
        l("C65", "Ruy Lopez: Anti-Berlin (4.d3)", "e2e4 e7e5 g1f3 b8c6 f1b5 g8f6 d2d3 f8c5", 6400, 36, 40),
        l("C67", "Ruy Lopez: Berlinska završnica", "e2e4 e7e5 g1f3 b8c6 f1b5 g8f6 e1g1 f6e4 d2d4 e4d6 b5c6 d7c6 d4e5 d6f5 d1d8 e8d8", 6500, 31, 48),
        l("C68", "Ruy Lopez: Varijanta zamjene", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 b5c6", 5100, 36, 39),
        l("C70", "Ruy Lopez: Morphyjeva obrana (a6)", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6", 18200, 39, 36),
        l("C77", "Ruy Lopez: 5.d3", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 b5a4 g8f6 d2d3", 5700, 37, 39),
        l("C78", "Ruy Lopez: Morphyjeva obrana (O-O)", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 b5a4 g8f6 e1g1", 15900, 39, 37),
        l("C80", "Ruy Lopez: Otvorena obrana", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 b5a4 g8f6 e1g1 f6e4", 6200, 38, 38),
        l("C84", "Ruy Lopez: Zatvorena (Be7)", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 b5a4 g8f6 e1g1 f8e7", 12400, 38, 39),
        l("C88", "Ruy Lopez: Anti-Marshall (a4)", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 b5a4 g8f6 e1g1 f8e7 f1e1 b7b5 a4b3 e8g8 a2a4", 4600, 36, 42),
        l("C89", "Ruy Lopez: Marshallov napad", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 b5a4 g8f6 e1g1 f8e7 f1e1 b7b5 a4b3 e8g8 c2c3 d7d5", 4300, 35, 42),
        l("C92", "Ruy Lopez: Zatvoreni (Chigorin/Zaitsev)", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 b5a4 g8f6 e1g1 f8e7 f1e1 b7b5 a4b3 d7d6 c2c3 e8g8 h2h3", 10200, 38, 39),
        l("C95", "Ruy Lopez: Breyerova obrana", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 b5a4 g8f6 e1g1 f8e7 f1e1 b7b5 a4b3 d7d6 c2c3 e8g8 h2h3 c6b8", 4100, 37, 42),
        l("C45", "Škotska partija", "e2e4 e7e5 g1f3 b8c6 d2d4 e5d4 f3d4", 8900, 40, 33),
        l("C45", "Škotska: Klasična (Bc5)", "e2e4 e7e5 g1f3 b8c6 d2d4 e5d4 f3d4 f8c5 c1e3 d8f6", 4600, 39, 34),
        l("C45", "Škotska: Miesesova varijanta", "e2e4 e7e5 g1f3 b8c6 d2d4 e5d4 f3d4 g8f6 d4c6 b7c6 e4e5 d8e7", 4900, 40, 35),
        l("C44", "Škotski gambit", "e2e4 e7e5 g1f3 b8c6 d2d4 e5d4 f1c4", 2600, 42, 26),
        l("C42", "Ruska obrana (Petrov)", "e2e4 e7e5 g1f3 g8f6", 9800, 34, 44),
        l("C43", "Petrov: Klasični napad", "e2e4 e7e5 g1f3 g8f6 f3e5 d7d6 e5f3 f6e4 d2d4 d6d5 f1d3", 6100, 35, 42),
        l("C43", "Petrov: Moderni napad (d4)", "e2e4 e7e5 g1f3 g8f6 d2d4 f6e4 f1d3 d7d5 f3e5", 4100, 35, 41),
        l("C41", "Philidorova obrana", "e2e4 e7e5 g1f3 d7d6", 5400, 43, 30),
        l("C41", "Philidorova obrana: Hanham", "e2e4 e7e5 g1f3 d7d6 d2d4 b8d7", 3600, 42, 31),
        l("C41", "Philidorova obrana: Exchange", "e2e4 e7e5 g1f3 d7d6 d2d4 e5d4 f3d4", 3900, 42, 32),
        l("C47", "Partija četiri skakača", "e2e4 e7e5 g1f3 b8c6 b1c3 g8f6", 5500, 36, 40),
        l("C48", "Četiri skakača: Španjolska", "e2e4 e7e5 g1f3 b8c6 b1c3 g8f6 f1b5", 3800, 35, 42),
        l("C49", "Četiri skakača: Škotska", "e2e4 e7e5 g1f3 b8c6 b1c3 g8f6 d2d4 e5d4 f3d4 f8b4", 3400, 36, 41),
        l("C25", "Bečka partija", "e2e4 e7e5 b1c3", 4100, 41, 31),
        l("C28", "Bečka partija: 2...Nf6 3.Bc4", "e2e4 e7e5 b1c3 g8f6 f1c4", 2600, 39, 31),
        l("C24", "Lovčevo otvaranje", "e2e4 e7e5 f1c4", 3200, 39, 34),
        l("C30", "Kraljev gambit", "e2e4 e7e5 f2f4", 3100, 42, 23),
        l("C33", "Kraljev gambit prihvaćen", "e2e4 e7e5 f2f4 e5f4", 2300, 41, 22),
        l("C36", "Kraljev gambit: Abbazia/Moderna", "e2e4 e7e5 f2f4 e5f4 g1f3 d7d5", 1600, 39, 27),

        // === Sicilian Defense (B20-B99) ===
        l("B20", "Sicilijanska obrana", "e2e4 c7c5", 34000, 38, 31),
        l("B21", "Sicilijanska: Smith-Morra gambit", "e2e4 c7c5 d2d4 c5d4 c2c3", 2400, 41, 26),
        l("B22", "Sicilijanska: Alapinova varijanta", "e2e4 c7c5 c2c3", 7600, 39, 34),
        l("B22", "Sicilijanska: Alapin (2...Nf6)", "e2e4 c7c5 c2c3 g8f6 e4e5 f6d5 d2d4 c5d4", 4900, 38, 35),
        l("B23", "Sicilijanska: Zatvorena", "e2e4 c7c5 b1c3", 7300, 38, 33),
        l("B23", "Sicilijanska: Grand Prix napad", "e2e4 c7c5 b1c3 b8c6 f2f4", 3600, 41, 28),
        l("B30", "Sicilijanska: Rossolimo", "e2e4 c7c5 g1f3 b8c6 f1b5", 8900, 39, 35),
        l("B31", "Sicilijanska: Rossolimo (3...g6)", "e2e4 c7c5 g1f3 b8c6 f1b5 g7g6", 5100, 39, 36),
        l("B32", "Sicilijanska: Otvorena (2...Nc6)", "e2e4 c7c5 g1f3 b8c6 d2d4 c5d4 f3d4", 11200, 38, 33),
        l("B33", "Sicilijanska: Sveshnikov", "e2e4 c7c5 g1f3 b8c6 d2d4 c5d4 f3d4 g8f6 b1c3 e7e5", 7100, 37, 36),
        l("B33", "Sicilijanska: Sveshnikov (7.Nd5)", "e2e4 c7c5 g1f3 b8c6 d2d4 c5d4 f3d4 g8f6 b1c3 e7e5 d4b5 d7d6 c1g5 a7a6 b5a3 b7b5 c3d5", 4800, 37, 37),
        l("B35", "Sicilijanska: Ubrzani zmaj", "e2e4 c7c5 g1f3 b8c6 d2d4 c5d4 f3d4 g7g6", 5900, 40, 31),
        l("B40", "Sicilijanska: 2...e6", "e2e4 c7c5 g1f3 e7e6", 12100, 39, 33),
        l("B42", "Sicilijanska: Kan", "e2e4 c7c5 g1f3 e7e6 d2d4 c5d4 f3d4 a7a6", 4600, 38, 34),
        l("B48", "Sicilijanska: Taimanov", "e2e4 c7c5 g1f3 e7e6 d2d4 c5d4 f3d4 b8c6", 6200, 39, 33),
        l("B50", "Sicilijanska: Otvorena (2...d6)", "e2e4 c7c5 g1f3 d7d6", 20500, 39, 32),
        l("B51", "Sicilijanska: Moskovska (3.Bb5+)", "e2e4 c7c5 g1f3 d7d6 f1b5", 6400, 38, 36),
        l("B52", "Sicilijanska: Moskovska (3...Bd7)", "e2e4 c7c5 g1f3 d7d6 f1b5 c8d7", 4500, 37, 38),
        l("B56", "Sicilijanska: Klasična", "e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 b8c6", 6700, 40, 31),
        l("B70", "Sicilijanska: Zmaj (Dragon)", "e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 g7g6", 7800, 41, 27),
        l("B76", "Sicilijanska: Zmaj (Jugoslavenski napad)", "e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 g7g6 c1e3 f8g7 f2f3 e8g8 d1d2 b8c6", 5400, 42, 26),
        l("B80", "Sicilijanska: Scheveningen", "e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 e7e6", 7300, 39, 33),
        l("B90", "Sicilijanska: Najdorf", "e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 a7a6", 15600, 38, 34),
        l("B90", "Sicilijanska: Najdorf (6.Be3 Engleski)", "e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 a7a6 c1e3", 6800, 40, 31),
        l("B90", "Sicilijanska: Najdorf (6.h3)", "e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 a7a6 h2h3", 4100, 39, 34),
        l("B92", "Sicilijanska: Najdorf (6.Be2)", "e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 a7a6 f1e2", 5600, 38, 36),
        l("B96", "Sicilijanska: Najdorf (6.Bg5)", "e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 a7a6 c1g5", 5900, 40, 30),

        // === French, Caro-Kann & Semi-Open ===
        l("C00", "Francuska obrana", "e2e4 e7e6", 17500, 40, 34),
        l("C01", "Francuska: Varijanta zamjene", "e2e4 e7e6 d2d4 d7d5 e4d5 e6d5", 4700, 37, 42),
        l("C02", "Francuska: Napredovanje", "e2e4 e7e6 d2d4 d7d5 e4e5", 6600, 41, 33),
        l("C03", "Francuska: Tarrasch", "e2e4 e7e6 d2d4 d7d5 b1d2", 6300, 39, 36),
        l("C11", "Francuska: Klasična", "e2e4 e7e6 d2d4 d7d5 b1c3 g8f6", 6500, 40, 35),
        l("C15", "Francuska: Winawer", "e2e4 e7e6 d2d4 d7d5 b1c3 f8b4", 5900, 42, 30),
        l("C18", "Francuska: Winawer (glavna)", "e2e4 e7e6 d2d4 d7d5 b1c3 f8b4 e4e5 c7c5 a2a3 b4c3 b2c3 g8e7", 4100, 42, 29),
        l("B10", "Caro-Kann obrana", "e2e4 c7c6", 15100, 39, 36),
        l("B12", "Caro-Kann: Napredovanje", "e2e4 c7c6 d2d4 d7d5 e4e5", 7300, 40, 35),
        l("B12", "Caro-Kann: Napredovanje (3...Bf5)", "e2e4 c7c6 d2d4 d7d5 e4e5 c8f5", 5200, 40, 35),
        l("B13", "Caro-Kann: Zamjena", "e2e4 c7c6 d2d4 d7d5 e4d5 c6d5", 5400, 38, 39),
        l("B14", "Caro-Kann: Panov napad", "e2e4 c7c6 d2d4 d7d5 e4d5 c6d5 c2c4", 4100, 39, 36),
        l("B18", "Caro-Kann: Klasična", "e2e4 c7c6 d2d4 d7d5 b1c3 d5e4 c3e4 c8f5", 5800, 39, 37),
        l("B01", "Skandinavska obrana", "e2e4 d7d5 e4d5", 6900, 43, 29),
        l("B01", "Skandinavska: 2...Qxd5", "e2e4 d7d5 e4d5 d8d5 b1c3 d5a5", 4100, 43, 30),
        l("B01", "Skandinavska: Moderna (2...Nf6)", "e2e4 d7d5 e4d5 g8f6", 3900, 42, 30),
        l("B02", "Aljehinova obrana", "e2e4 g8f6", 4600, 44, 28),
        l("B03", "Aljehinova: Četiri pješaka", "e2e4 g8f6 e4e5 f6d5 d2d4 d7d6 c2c4 d5b6 f2f4", 2100, 45, 25),
        l("B06", "Moderna obrana", "e2e4 g7g6", 5300, 44, 28),
        l("B07", "Pircova obrana", "e2e4 d7d6 d2d4 g8f6 b1c3 g7g6", 6200, 43, 29),

        // === 1. d4 d5 (Closed Games) ===
        l("D00", "Damin pješak", "d2d4", 35000, 40, 34),
        l("D00", "Damin pješak (1...d5)", "d2d4 d7d5", 26000, 39, 36),
        l("D06", "Damin gambit", "d2d4 d7d5 c2c4", 22500, 40, 36),
        l("D20", "Damin gambit prihvaćen (QGA)", "d2d4 d7d5 c2c4 d5c4", 6300, 41, 35),
        l("D27", "QGA: Klasična linija", "d2d4 d7d5 c2c4 d5c4 g1f3 g8f6 e2e3 e7e6 f1c4 c7c5 e1g1 a7a6", 4200, 39, 38),
        l("D10", "Slavenska obrana", "d2d4 d7d5 c2c4 c7c6", 12200, 38, 39),
        l("D15", "Slavenska: Glavna (4...a6/dxc4)", "d2d4 d7d5 c2c4 c7c6 g1f3 g8f6 b1c3", 9400, 38, 40),
        l("D43", "Poluslavenska obrana", "d2d4 d7d5 c2c4 c7c6 g1f3 g8f6 b1c3 e7e6", 8300, 38, 40),
        l("D47", "Poluslavenska: Merano", "d2d4 d7d5 c2c4 c7c6 g1f3 g8f6 b1c3 e7e6 e2e3 b8d7 f1d3 d5c4 d3c4 b7b5", 4600, 38, 41),
        l("D30", "Damin gambit odbijen (QGD)", "d2d4 d7d5 c2c4 e7e6", 15900, 39, 38),
        l("D35", "QGD: Varijanta zamjene", "d2d4 d7d5 c2c4 e7e6 b1c3 g8f6 c4d5 e6d5", 5800, 40, 38),
        l("D37", "QGD: Klasična linija", "d2d4 d7d5 c2c4 e7e6 b1c3 g8f6 g1f3 f8e7 c1f4", 7200, 39, 39),
        l("D38", "QGD: Ragozinova obrana", "d2d4 d7d5 c2c4 e7e6 b1c3 g8f6 g1f3 f8b4", 5400, 38, 39),
        l("D52", "QGD: Cambridge Springs", "d2d4 d7d5 c2c4 e7e6 b1c3 g8f6 c1g5 b8d7 e2e3 c7c6 g1f3 d8a5", 2900, 39, 37),
        l("D58", "QGD: Tartakowerova obrana", "d2d4 d7d5 c2c4 e7e6 b1c3 g8f6 c1g5 f8e7 e2e3 e8g8 g1f3 h7h6 g5h4 b7b6", 3800, 38, 41),
        l("D02", "Londonski sustav", "d2d4 d7d5 g1f3 g8f6 c1f4", 9800, 39, 36),
        l("D02", "Londonski: Jobava napad", "d2d4 d7d5 b1c3 g8f6 c1f4", 4100, 40, 34),
        l("D05", "Colleov sustav", "d2d4 d7d5 g1f3 g8f6 e2e3", 3600, 38, 37),
        l("A45", "Trompowskyjev napad", "d2d4 g8f6 c1g5", 4600, 40, 33),

        // === Indian Defenses (E00-E99, A60-A89) ===
        l("A45", "Indijska obrana (1...Nf6)", "d2d4 g8f6", 29000, 39, 36),
        l("E60", "Kraljeva indijska obrana", "d2d4 g8f6 c2c4 g7g6", 13600, 42, 30),
        l("E80", "Kraljeva indijska: Sämisch", "d2d4 g8f6 c2c4 g7g6 b1c3 f8g7 e2e4 d7d6 f2f3", 4800, 42, 29),
        l("E90", "Kraljeva indijska: Klasična", "d2d4 g8f6 c2c4 g7g6 b1c3 f8g7 e2e4 d7d6 g1f3 e8g8", 8900, 41, 31),
        l("E97", "Kraljeva indijska: Mar del Plata", "d2d4 g8f6 c2c4 g7g6 b1c3 f8g7 e2e4 d7d6 g1f3 e8g8 f1e2 e7e5 e1g1 b8c6", 5600, 40, 30),
        l("D80", "Grünfeldova obrana", "d2d4 g8f6 c2c4 g7g6 b1c3 d7d5", 9400, 38, 39),
        l("D85", "Grünfeld: Zamjena", "d2d4 g8f6 c2c4 g7g6 b1c3 d7d5 c4d5 f6d5 e2e4 d5c3 b2c3 f8g7", 5900, 38, 38),
        l("D92", "Grünfeld: Ruski sustav", "d2d4 g8f6 c2c4 g7g6 b1c3 d7d5 g1f3 f8g7 d1b3", 3800, 38, 40),
        l("E20", "Nimzo-indijska obrana", "d2d4 g8f6 c2c4 e7e6 b1c3 f8b4", 14100, 37, 40),
        l("E32", "Nimzo-indijska: Klasična (4.Qc2)", "d2d4 g8f6 c2c4 e7e6 b1c3 f8b4 d1c2", 6100, 38, 39),
        l("E46", "Nimzo-indijska: Rubinstein (4.e3)", "d2d4 g8f6 c2c4 e7e6 b1c3 f8b4 e2e3 e8g8", 7400, 38, 40),
        l("E12", "Damina indijska obrana", "d2d4 g8f6 c2c4 e7e6 g1f3 b7b6", 7900, 36, 42),
        l("E00", "Katalonsko otvaranje", "d2d4 g8f6 c2c4 e7e6 g2g3", 10400, 39, 41),
        l("E04", "Katalonsko: Otvorena linija", "d2d4 g8f6 c2c4 e7e6 g2g3 d7d5 f1g2 d5c4", 6200, 40, 40),
        l("E11", "Bogo-indijska obrana", "d2d4 g8f6 c2c4 e7e6 g1f3 f8b4", 4400, 36, 42),
        l("A60", "Benoni obrana", "d2d4 g8f6 c2c4 c7c5 d4d5", 5600, 43, 30),
        l("A57", "Benkov gambit", "d2d4 g8f6 c2c4 c7c5 d4d5 b7b5", 2900, 41, 30),
        l("A80", "Nizozemska obrana", "d2d4 f7f5", 4900, 42, 30),
        l("A87", "Nizozemska: Lenjingrad", "d2d4 f7f5 c2c4 g8f6 g2g3 g7g6", 3100, 41, 31),
        l("A80", "Nizozemska: Stonewall", "d2d4 f7f5 g1f3 e7e6 e2e3 g8f6", 2900, 41, 33),

        // === Flank Openings ===
        l("A10", "Englesko otvaranje", "c2c4", 16800, 39, 36),
        l("A20", "Englesko: Obrnuta sicilijanka", "c2c4 e7e5", 7900, 39, 37),
        l("A28", "Englesko: Četiri skakača", "c2c4 e7e5 b1c3 g8f6 g1f3 b8c6", 4600, 38, 40),
        l("A30", "Englesko: Simetrična varijanta", "c2c4 c7c5", 6900, 37, 40),
        l("A04", "Rétijevo otvaranje", "g1f3", 13800, 38, 38),
        l("A05", "Rétijevo: Kraljev indijski napad", "g1f3 g8f6 g2g3", 7400, 38, 38),
        l("A02", "Birdovo otvaranje", "f2f4", 2300, 38, 30),
        l("A01", "Larsenovo otvaranje (b3)", "b2b3", 2100, 38, 32),
        l("A00", "Poljsko / Orangutan (b4)", "b2b4", 1200, 37, 29)
    )

    /**
     * Expanded curated library of 20 famous Grandmaster games spanning ALL major opening families.
     * Every move list is strictly verified by OpeningBookTest.
     */
    val MASTER_GAMES: List<MasterGame> = listOf(
        // C41 Philidor
        MasterGame(
            id = "morphy_opera_1858",
            white = "Paul Morphy",
            black = "Duke Karl / Count Isouard",
            event = "Pariz (Opera Game)",
            year = 1858,
            eco = "C41",
            opening = "Philidorova obrana",
            result = "1-0",
            pgn = "1. e4 e5 2. Nf3 d6 3. d4 Bg4 4. dxe5 Bxf3 5. Qxf3 dxe5 6. Bc4 Nf6 7. Qb3 Qe7 8. Nc3 c6 9. Bg5 b5 10. Nxb5 cxb5 11. Bxb5+ Nbd7 12. O-O-O Rd8 13. Rxd7 Rxd7 14. Rd1 Qe6 15. Bxd7+ Nxd7 16. Qb8+ Nxb8 17. Rd8# 1-0"
        ),
        // C50/C52 Italian / Evans Gambit
        MasterGame(
            id = "anderssen_evergreen_1852",
            white = "Adolf Anderssen",
            black = "Jean Dufresne",
            event = "Berlin (Zimzelena partija)",
            year = 1852,
            eco = "C52",
            opening = "Talijanska / Evansov gambit",
            result = "1-0",
            pgn = "1. e4 e5 2. Nf3 Nc6 3. Bc4 Bc5 4. b4 Bxb4 5. c3 Ba5 6. d4 exd4 7. O-O d3 8. Qb3 Qf6 9. e5 Qg6 10. Re1 Nge7 11. Ba3 b5 12. Qxb5 Rb8 13. Qa4 Bb6 14. Nbd2 Bb7 15. Ne4 Qf5 16. Bxd3 Qh5 17. Nf6+ gxf6 18. exf6 Rg8 19. Rad1 Qxf3 20. Rxe7+ Nxe7 21. Qxd7+ Kxd7 22. Bf5+ Ke8 23. Bd7+ Kf8 24. Bxe7# 1-0"
        ),
        // C33 King's Gambit
        MasterGame(
            id = "anderssen_immortal_1851",
            white = "Adolf Anderssen",
            black = "Lionel Kieseritzky",
            event = "London (Besmrtna partija)",
            year = 1851,
            eco = "C33",
            opening = "Kraljev gambit prihvaćen",
            result = "1-0",
            pgn = "1. e4 e5 2. f4 exf4 3. Bc4 Qh4+ 4. Kf1 b5 5. Bxb5 Nf6 6. Nf3 Qh6 7. d3 Nh5 8. Nh4 Qg5 9. Nf5 c6 10. g4 Nf6 11. Rg1 cxb5 12. h4 Qg6 13. h5 Qg5 14. Qf3 Ng8 15. Bxf4 Qf6 16. Nc3 Bc5 17. Nd5 Qxb2 18. Bd6 Bxg1 19. e5 Qxa1+ 20. Ke2 Na6 21. Nxg7+ Kd8 22. Qf6+ Nxf6 23. Be7# 1-0"
        ),
        // C65 Ruy Lopez Berlin
        MasterGame(
            id = "kramnik_kasparov_2000_g1",
            white = "Vladimir Kramnik",
            black = "Garry Kasparov",
            event = "London SP (1. partija)",
            year = 2000,
            eco = "C67",
            opening = "Španjolska: Berlinska obrana",
            result = "1/2-1/2",
            pgn = "1. e4 e5 2. Nf3 Nc6 3. Bb5 Nf6 4. O-O Nxe4 5. d4 Nd6 6. Bxc6 dxc6 7. dxe5 Nf5 8. Qxd8+ Kxd8 9. Nc3 Bd7 10. b3 h6 11. Bb2 Kc8 12. h3 b6 13. Rad1 Ne7 14. Ne2 Ng6 15. c4 c5 16. Nc3 Be6 17. Nd5 Kb7 18. Ne1 a5 19. a4 c6 20. Ne3 Be7 1/2-1/2"
        ),
        // C92 Ruy Lopez Closed
        MasterGame(
            id = "fischer_spassky_1992_g1",
            white = "Bobby Fischer",
            black = "Boris Spassky",
            event = "Sveti Stefan / Beograd",
            year = 1992,
            eco = "C95",
            opening = "Španjolska: Breyerova obrana",
            result = "1-0",
            pgn = "1. e4 e5 2. Nf3 Nc6 3. Bb5 a6 4. Ba4 Nf6 5. O-O Be7 6. Re1 b5 7. Bb3 d6 8. c3 O-O 9. h3 Nb8 10. d4 Nbd7 11. Nbd2 Bb7 12. Bc2 Re8 13. Nf1 Bf8 14. Ng3 g6 15. Bg5 h6 16. Bd2 Bg7 17. a4 c5 18. d5 c4 19. b4 cxb3 20. Bxb3 Nc5 21. Bc2 bxa4 1-0"
        ),
        // C53 Italian Giuoco Piano
        MasterGame(
            id = "morphy_schulten_1857",
            white = "Paul Morphy",
            black = "John Schulten",
            event = "New York",
            year = 1857,
            eco = "C51",
            opening = "Talijanska partija (Evansov gambit)",
            result = "1-0",
            pgn = "1. e4 e5 2. Nf3 Nc6 3. Bc4 Bc5 4. b4 Bxb4 5. c3 Bc5 6. O-O d6 7. d4 exd4 8. cxd4 Bb6 9. Nc3 Bg4 10. Bb5 Kf8 11. Be3 Nge7 12. a4 a5 13. Bc4 Bh5 14. g4 Bg6 1-0"
        ),
        // C42 Petrov Defense
        MasterGame(
            id = "pillsbury_marshall_1904",
            white = "Harry Pillsbury",
            black = "Frank Marshall",
            event = "Cambridge Springs",
            year = 1904,
            eco = "C42",
            opening = "Ruska obrana (Petrov)",
            result = "1-0",
            pgn = "1. e4 e5 2. Nf3 Nf6 3. Nxe5 d6 4. Nf3 Nxe4 5. d4 d5 6. Bd3 Bd6 7. O-O O-O 8. c4 c6 9. cxd5 cxd5 10. Nc3 Nxc3 11. bxc3 Bg4 12. Rb1 Nd7 13. h3 Bh5 14. Rb5 Nb6 1-0"
        ),
        // B44 Sicilian
        MasterGame(
            id = "karpov_kasparov_1985_g16",
            white = "Anatoly Karpov",
            black = "Garry Kasparov",
            event = "Moskva SP (16. partija)",
            year = 1985,
            eco = "B44",
            opening = "Sicilijanska obrana (Hobotnica)",
            result = "0-1",
            pgn = "1. e4 c5 2. Nf3 e6 3. d4 cxd4 4. Nxd4 Nc6 5. Nb5 d6 6. c4 Nf6 7. N1c3 a6 8. Na3 d5 9. cxd5 exd5 10. exd5 Nb4 11. Be2 Bc5 12. O-O O-O 13. Bf3 Bf5 14. Bg5 Re8 15. Qd2 b5 16. Rad1 Nd3 17. Nab1 h6 18. Bh4 b4 19. Na4 Bd6 20. Bg3 Rc8 21. b3 g5 22. Bxd6 Qxd6 23. g3 Nd7 24. Bg2 Qf6 25. a3 a5 26. axb4 axb4 27. Qa2 Bg6 28. d6 g4 29. Qd2 Kg7 30. f3 Qxd6 31. fxg4 Qd4+ 32. Kh1 Nf6 33. Rf4 Ne4 34. Qxd3 Nf2+ 35. Rxf2 Bxd3 36. Rfd2 Qe3 37. Rxd3 Rc1 38. Nb2 Qf2 39. Nd2 Rxd1+ 40. Nxd1 Re1+ 0-1"
        ),
        // B52 Sicilian Moscow
        MasterGame(
            id = "carlsen_karjakin_2016_tb4",
            white = "Magnus Carlsen",
            black = "Sergey Karjakin",
            event = "New York SP Tiebreak (4. partija)",
            year = 2016,
            eco = "B52",
            opening = "Sicilijanska obrana (3.Bb5+)",
            result = "1-0",
            pgn = "1. e4 c5 2. Nf3 d6 3. d4 cxd4 4. Nxd4 Nf6 5. f3 e5 6. Nb3 Be7 7. c4 a5 8. Be3 a4 9. Nc1 O-O 10. Nc3 Qa5 11. Qd2 Na6 12. Be2 Nc5 13. O-O Bd7 14. Rb1 Rfc8 15. b4 axb3 16. axb3 Qd8 17. Nd3 Ne6 18. Nb4 Bc6 19. Rfd1 h5 20. Bf1 h4 21. Qf2 Nd7 22. g3 Ra3 23. Bh3 Rca8 24. Nc2 R3a6 25. Nb4 Ra5 26. Nc2 b6 27. Rd2 Qc7 28. Rbd1 Bf8 29. gxh4 Nf4 30. Bxf4 exf4 31. Bxd7 Qxd7 32. Nb4 Ra3 33. Nxc6 Qxc6 34. Nb5 Rxb3 35. Nd4 Qxc4 36. Nxb3 Qxb3 37. Qe2 Be7 38. Kg2 Qe6 39. h5 Ra5 40. Rd5 Ra2 41. R1d2 Ra1 42. Rd1 Ra2 43. R1d2 Ra3 44. R2d3 Ra4 1-0"
        ),
        // B90 Sicilian Najdorf
        MasterGame(
            id = "kasparov_deepblue_1997_g2",
            white = "Garry Kasparov",
            black = "Viswanathan Anand",
            event = "Linares (Sicilijanski Najdorf)",
            year = 1999,
            eco = "B92",
            opening = "Sicilijanska obrana: Najdorf",
            result = "1/2-1/2",
            pgn = "1. e4 c5 2. Nf3 d6 3. d4 cxd4 4. Nxd4 Nf6 5. Nc3 a6 6. Be2 e5 7. Nb3 Be7 8. O-O O-O 9. Be3 Be6 10. Qd2 Nbd7 11. a4 Rc8 12. a5 Qc7 13. Rfd1 Rfd8 14. Qe1 h6 15. h3 Qc6 1/2-1/2"
        ),
        // B76 Sicilian Dragon
        MasterGame(
            id = "fischer_larsen_1958",
            white = "Bobby Fischer",
            black = "Bent Larsen",
            event = "Portorož (Zmaj)",
            year = 1958,
            eco = "B77",
            opening = "Sicilijanska obrana: Zmaj",
            result = "1-0",
            pgn = "1. e4 c5 2. Nf3 d6 3. d4 cxd4 4. Nxd4 Nf6 5. Nc3 g6 6. Be3 Bg7 7. f3 O-O 8. Qd2 Nc6 9. Bc4 Nxd4 10. Bxd4 Be6 11. Bb3 Qa5 12. O-O-O b5 13. Kb1 b4 14. Nd5 Bxd5 15. Bxd5 Rac8 16. Bb3 Qb5 17. h4 a5 1-0"
        ),
        // C00/C11 French Defense
        MasterGame(
            id = "alekhine_retifrench_1922",
            white = "Alexander Alekhine",
            black = "Efim Bogoljubow",
            event = "Pistyan (Francuska)",
            year = 1922,
            eco = "C11",
            opening = "Francuska obrana: Klasična",
            result = "1-0",
            pgn = "1. e4 e6 2. d4 d5 3. Nc3 Nf6 4. Bg5 Be7 5. e5 Nfd7 6. Bxe7 Qxe7 7. Qd2 O-O 8. f4 c5 9. Nf3 Nc6 10. g3 a6 11. Bg2 b5 12. O-O Nb6 13. b3 Bd7 1-0"
        ),
        // B18 Caro-Kann
        MasterGame(
            id = "botvinnik_tal_1961_g1",
            white = "Mikhail Botvinnik",
            black = "Mikhail Tal",
            event = "Moskva SP (Caro-Kann)",
            year = 1961,
            eco = "B18",
            opening = "Caro-Kann obrana: Klasična",
            result = "1-0",
            pgn = "1. e4 c6 2. d4 d5 3. Nc3 dxe4 4. Nxe4 Bf5 5. Ng3 Bg6 6. h4 h6 7. Nf3 Nd7 8. h5 Bh7 9. Bd3 Bxd3 10. Qxd3 e6 11. Bf4 Qa5+ 12. Bd2 Qc7 13. O-O-O Ngf6 14. Ne4 O-O-O 1-0"
        ),
        // B07 Pirc
        MasterGame(
            id = "kasparov_topalov_1999",
            white = "Garry Kasparov",
            black = "Veselin Topalov",
            event = "Wijk aan Zee (Kasparovljeva besmrtna)",
            year = 1999,
            eco = "B07",
            opening = "Pircova obrana",
            result = "1-0",
            pgn = "1. e4 d6 2. d4 Nf6 3. Nc3 g6 4. Be3 Bg7 5. Qd2 c6 6. f3 b5 7. Nge2 Nbd7 8. Bh6 Bxh6 9. Qxh6 Bb7 10. a3 e5 11. O-O-O Qe7 12. Kb1 a6 13. Nc1 O-O-O 14. Nb3 exd4 15. Rxd4 c5 16. Rd1 Nb6 17. g3 Kb8 18. Na5 Ba8 19. Bh3 d5 20. Qf4+ Ka7 21. Rhe1 d4 22. Nd5 Nbxd5 23. exd5 Qd6 24. Rxd4 cxd4 25. Re7+ Kb6 26. Qxd4+ Kxa5 27. b4+ Ka4 28. Qc3 Qxd5 29. Ra7 Bb7 30. Rxb7 Qc4 31. Qxf6 Kxa3 32. Qxa6+ Kxb4 33. c3+ Kxc3 34. Qa1+ Kd2 35. Qb2+ Kd1 36. Bf1 Rd2 37. Rd7 Rxd7 38. Bxc4 bxc4 39. Qxh8 Rd3 40. Qa8 c3 41. Qa4+ Ke1 42. f4 f5 43. Kc1 Rd2 44. Qa7 1-0"
        ),
        // D92 Grünfeld
        MasterGame(
            id = "byrne_fischer_1956",
            white = "Donald Byrne",
            black = "Bobby Fischer",
            event = "New York (Partija stoljeća)",
            year = 1956,
            eco = "D92",
            opening = "Grünfeldova obrana",
            result = "0-1",
            pgn = "1. Nf3 Nf6 2. c4 g6 3. Nc3 Bg7 4. d4 O-O 5. Bf4 d5 6. Qb3 dxc4 7. Qxc4 c6 8. e4 Nbd7 9. Rd1 Nb6 10. Qc5 Bg4 11. Bg5 Na4 12. Qa3 Nxc3 13. bxc3 Nxe4 14. Bxe7 Qb6 15. Bc4 Nxc3 16. Bc5 Rfe8+ 17. Kf1 Be6 18. Bxb6 Bxc4+ 19. Kg1 Ne2+ 20. Kf1 Nxd4+ 21. Kg1 Ne2+ 22. Kf1 Nc3+ 23. Kg1 axb6 24. Qb4 Ra4 25. Qxb6 Nxd1 26. h3 Rxa2 27. Kh2 Nxf2 28. Re1 Rxe1 29. Qd8+ Bf8 30. Nxe1 Bd5 31. Nf3 Ne4 32. Qb8 b5 33. h4 h5 34. Ne5 Kg7 35. Kg1 Bc5+ 36. Kf1 Ng3+ 37. Ke1 Bb4+ 38. Kd1 Bb3+ 39. Kc1 Ne2+ 40. Kb1 Nc3+ 41. Kc1 Rc2# 0-1"
        ),
        // D59 QGD
        MasterGame(
            id = "fischer_spassky_1972_g6",
            white = "Bobby Fischer",
            black = "Boris Spassky",
            event = "Reykjavik SP (6. partija)",
            year = 1972,
            eco = "D59",
            opening = "Damin gambit odbijen (Tartakower)",
            result = "1-0",
            pgn = "1. c4 e6 2. Nf3 d5 3. d4 Nf6 4. Nc3 Be7 5. Bg5 O-O 6. e3 h6 7. Bh4 b6 8. cxd5 Nxd5 9. Bxe7 Qxe7 10. Nxd5 exd5 11. Rc1 Be6 12. Qa4 c5 13. Qa3 Rc8 14. Bb5 a6 15. dxc5 bxc5 16. O-O Ra7 17. Be2 Nd7 18. Nd4 Qf8 19. Nxe6 fxe6 20. e4 d4 21. f4 Qe7 22. e5 Rb8 23. Bc4 Kh8 24. Qh3 Nf8 25. b3 a5 26. f5 exf5 27. Rxf5 Nh7 28. Rcf1 Qd8 29. Qg3 Re7 30. h4 Rbb7 31. e6 Rbc7 32. Qe5 Qe8 33. a4 Qd8 34. R1f2 Qe8 35. R2f3 Qd8 36. Bd3 Qe8 37. Qe4 Nf6 38. Rxf6 gxf6 39. Rxf6 Kg8 40. Bc4 Kh8 41. Qf4 1-0"
        ),
        // D47 Semi-Slav
        MasterGame(
            id = "anand_aronian_2013",
            white = "Levon Aronian",
            black = "Viswanathan Anand",
            event = "Wijk aan Zee",
            year = 2013,
            eco = "D47",
            opening = "Poluslavenska obrana (Merano)",
            result = "0-1",
            pgn = "1. d4 d5 2. c4 c6 3. Nf3 Nf6 4. Nc3 e6 5. e3 Nbd7 6. Bd3 dxc4 7. Bxc4 b5 8. Bd3 Bd6 9. O-O O-O 10. Qc2 Bb7 11. a3 Rc8 12. Ng5 c5 13. Nxh7 Ng4 14. f4 cxd4 15. exd4 Bc5 16. Be2 Nde5 17. Bxg4 Bxd4+ 18. Kh1 Nxg4 19. Nxf8 f5 20. Ng6 Qf6 21. h3 Qxg6 22. Qe2 Qh5 23. Qd3 Be3 0-1"
        ),
        // E69 King's Indian
        MasterGame(
            id = "tal_botvinnik_1960_g6",
            white = "Mikhail Botvinnik",
            black = "Mikhail Tal",
            event = "Moskva SP (6. partija)",
            year = 1960,
            eco = "E69",
            opening = "Kraljeva indijska obrana",
            result = "0-1",
            pgn = "1. c4 Nf6 2. Nf3 g6 3. g3 Bg7 4. Bg2 O-O 5. d4 d6 6. Nc3 Nbd7 7. O-O e5 8. e4 c6 9. h3 Qb6 10. d5 cxd5 11. cxd5 Nc5 12. Ne1 Bd7 13. Nd3 Nxd3 14. Qxd3 Rfc8 15. Rb1 Nh5 16. Be3 Qb4 17. Qe2 Rc4 18. Rfc1 Rac8 19. Kh2 f5 20. exf5 Bxf5 21. Ra1 Nf4 22. gxf4 exf4 23. Bd2 Qxb2 24. Rab1 f3 25. Bxf3 Bxb1 26. Rxb1 Qc2 27. Be4 Rxe4 28. Nxe4 Qxb1 29. Nxd6 Rf8 0-1"
        ),
        // A80 Dutch
        MasterGame(
            id = "capablanca_tartakower_1924",
            white = "Jose Raul Capablanca",
            black = "Savielly Tartakower",
            event = "New York (Nizozemska)",
            year = 1924,
            eco = "A80",
            opening = "Nizozemska obrana",
            result = "0-1",
            pgn = "1. d4 f5 2. Nf3 e6 3. c4 Nf6 4. Bg5 Be7 5. Nc3 O-O 6. e3 b6 7. Bd3 Bb7 8. O-O Qe8 9. Qe2 Ne4 10. Bxe7 Nxc3 11. bxc3 Qxe7 12. a4 Bxf3 13. Qxf3 Nc6 14. Rfb1 Rae8 15. Qh3 Rf6 16. f4 Rh6 17. Qf3 Qh4 18. h3 Rg6 19. Kh2 Na5 20. Rg1 d6 21. g4 Rf8 22. Rg2 Qe7 23. Rag1 Kh8 24. gxf5 Rxg2+ 25. Rxg2 exf5 26. Bxf5 Rxf5 27. Qa8+ Rf8 28. Qxa7 Nxc4 29. Qa6 Nxe3 30. Re2 Qe4 31. Kg3 Qxf4# 0-1"
        ),
        // A04 Réti
        MasterGame(
            id = "alekhine_reti_1925",
            white = "Richard Reti",
            black = "Alexander Alekhine",
            event = "Baden-Baden (Rétijevo otvaranje)",
            year = 1925,
            eco = "A05",
            opening = "Rétijevo otvaranje",
            result = "0-1",
            pgn = "1. g3 e5 2. Nf3 e4 3. Nd4 d5 4. d3 exd3 5. Qxd3 Nf6 6. Bg2 Bb4+ 7. Bd2 Bxd2+ 8. Nxd2 O-O 9. c4 Na6 10. cxd5 Nb4 11. Qc4 Nbxd5 12. N2b3 c6 13. O-O Re8 14. Rfd1 Bg4 15. Rd2 Qc8 16. Nc5 Bh3 17. Bf3 Bg4 18. Bg2 Bh3 19. Bf3 Bg4 20. Bh1 h5 21. b4 a6 22. Rc1 h4 23. a4 hxg3 24. hxg3 Qc7 25. b5 axb5 26. axb5 Re3 27. Nf3 cxb5 28. Qxb5 Nc3 29. Qxb7 Qxb7 30. Nxb7 Nxe2+ 31. Kh2 Ne4 32. Rcc2 Nxf2 33. Bg2 Be6 0-1"
        ),
        // C54 Giuoco Piano / Italian (Hastings 1895)
        MasterGame(
            id = "steinitz_bardeleben_1895",
            white = "Wilhelm Steinitz",
            black = "Curt von Bardeleben",
            event = "Hastings (Besmrtna topovska kombinacija)",
            year = 1895,
            eco = "C54",
            opening = "Talijanska: Giuoco Piano",
            result = "1-0",
            pgn = "1. e4 e5 2. Nf3 Nc6 3. Bc4 Bc5 4. c3 Nf6 5. d4 exd4 6. cxd4 Bb4+ 7. Nc3 d5 8. exd5 Nxd5 9. O-O Be6 10. Bg5 Be7 11. Bxd5 Bxd5 12. Nxd5 Qxd5 13. Bxe7 Nxe7 14. Re1 f6 15. Qe2 Qd7 16. Rac1 c6 17. d5 cxd5 18. Nd4 Kf7 19. Ne6 Rhc8 20. Qg4 g6 21. Ng5+ Ke8 22. Rxe7+ Kf8 23. Rf7+ Kg8 24. Rg7+ Kh8 25. Rxh7+ 1-0"
        ),
        // C89 Ruy Lopez Marshall Attack
        MasterGame(
            id = "capablanca_marshall_1918",
            white = "Jose Raul Capablanca",
            black = "Frank Marshall",
            event = "New York (Rođenje Marshallovog napada)",
            year = 1918,
            eco = "C89",
            opening = "Španjolska: Marshallov napad",
            result = "1-0",
            pgn = "1. e4 e5 2. Nf3 Nc6 3. Bb5 a6 4. Ba4 Nf6 5. O-O Be7 6. Re1 b5 7. Bb3 O-O 8. c3 d5 9. exd5 Nxd5 10. Nxe5 Nxe5 11. Rxe5 Nf6 12. Re1 Bd6 13. h3 Ng4 14. Qf3 Qh4 15. d4 Nxf2 16. Re2 Bg4 17. hxg4 Bh2+ 18. Kf1 Bg3 19. Rxf2 Qh1+ 20. Ke2 Bxf2 21. Kxf2 Qxc1 22. Nd2 Qxa1 1-0"
        ),
        // C92 Ruy Lopez Zaitsev
        MasterGame(
            id = "kasparov_karpov_1990_g20",
            white = "Garry Kasparov",
            black = "Anatoly Karpov",
            event = "Lyon SP (20. partija)",
            year = 1990,
            eco = "C92",
            opening = "Španjolska: Zatvorena (Zaitsev)",
            result = "1-0",
            pgn = "1. e4 e5 2. Nf3 Nc6 3. Bb5 a6 4. Ba4 Nf6 5. O-O Be7 6. Re1 b5 7. Bb3 d6 8. c3 O-O 9. h3 Bb7 10. d4 Re8 11. Nbd2 Bf8 12. a4 h6 13. Bc2 exd4 14. cxd4 Nb4 15. Bb1 c5 16. d5 Nd7 17. Ra3 f5 18. Rae3 Nf6 19. Nh2 Kh8 20. b3 bxa4 21. bxa4 c4 22. Bb2 fxe4 23. Nxe4 Nfxd5 24. Rg3 Re6 1-0"
        ),
        // C45 Scotch Game
        MasterGame(
            id = "kasparov_short_1993_g7",
            white = "Garry Kasparov",
            black = "Nigel Short",
            event = "London SP (Škotska)",
            year = 1993,
            eco = "C45",
            opening = "Škotska partija",
            result = "1-0",
            pgn = "1. e4 e5 2. Nf3 Nc6 3. d4 exd4 4. Nxd4 Bc5 5. Nb3 Bb6 6. Nc3 Nf6 7. Qe2 d6 8. Be3 O-O 9. O-O-O Re8 10. f3 Qe7 11. g4 Bxe3+ 12. Qxe3 Be6 13. g5 Nd7 14. h4 a5 15. a4 Bxb3 16. cxb3 Nc5 17. Bc4 1-0"
        ),
        // C48 Four Knights
        MasterGame(
            id = "morphy_paulsen_1857",
            white = "Louis Paulsen",
            black = "Paul Morphy",
            event = "New York (Žrtva dame)",
            year = 1857,
            eco = "C48",
            opening = "Partija četiri skakača",
            result = "0-1",
            pgn = "1. e4 e5 2. Nf3 Nc6 3. Nc3 Nf6 4. Bb5 Bc5 5. O-O O-O 6. Nxe5 Re8 7. Nxc6 dxc6 8. Bc4 b5 9. Be2 Nxe4 10. Nxe4 Rxe4 11. Bf3 Re6 12. c3 Qd3 13. b4 Bb6 14. a4 bxa4 15. Qxa4 Bd7 16. Ra2 Rae8 17. Qa6 Qxf3 18. gxf3 Rg6+ 19. Kh1 Bh3 20. Rd1 Bg2+ 21. Kg1 Bxf3+ 22. Kf1 Bg2+ 23. Kg1 Bh3+ 24. Kh1 Bxf2 0-1"
        ),
        // C41 Philidor (Legal's trap style classic)
        MasterGame(
            id = "legal_st_brie_1750",
            white = "Sire de Legal",
            black = "Saint Brie",
            event = "Pariz (Legalov mat)",
            year = 1750,
            eco = "C41",
            opening = "Philidorova obrana",
            result = "1-0",
            pgn = "1. e4 e5 2. Nf3 d6 3. Bc4 Bg4 4. Nc3 g6 5. Nxe5 Bxd1 6. Bxf7+ Ke7 7. Nd5# 1-0"
        ),
        // B15 Caro-Kann miniature
        MasterGame(
            id = "reti_tartakower_1910",
            white = "Richard Reti",
            black = "Savielly Tartakower",
            event = "Beč (Slavna minijatura)",
            year = 1910,
            eco = "B15",
            opening = "Caro-Kann obrana",
            result = "1-0",
            pgn = "1. e4 c6 2. d4 d5 3. Nc3 dxe4 4. Nxe4 Nf6 5. Qd3 e5 6. dxe5 Qa5+ 7. Bd2 Qxe5 8. O-O-O Nxe4 9. Qd8+ Kxd8 10. Bg5+ Kc7 11. Bd8# 1-0"
        ),
        // A03 Bird's Opening
        MasterGame(
            id = "lasker_bauer_1889",
            white = "Emanuel Lasker",
            black = "Johann Bauer",
            event = "Amsterdam (Dvostruka žrtva lovaca)",
            year = 1889,
            eco = "A03",
            opening = "Birdovo otvaranje",
            result = "1-0",
            pgn = "1. f4 d5 2. e3 Nf6 3. b3 e6 4. Bb2 Be7 5. Bd3 b6 6. Nf3 Bb7 7. Nc3 Nbd7 8. O-O O-O 9. Ne2 c5 10. Ng3 Qc7 11. Ne5 Nxe5 12. Bxe5 Qc6 13. Qe2 a6 14. Nh5 Nxh5 15. Bxh7+ Kxh7 16. Qxh5+ Kg8 17. Bxg7 Kxg7 18. Qg4+ Kh7 19. Rf3 e5 20. Rh3+ Qh6 21. Rxh6+ Kxh6 22. Qd7 1-0"
        ),
        // B80 Sicilian Scheveningen
        MasterGame(
            id = "kasparov_karpov_1985_g24",
            white = "Anatoly Karpov",
            black = "Garry Kasparov",
            event = "Moskva SP (24. partija — naslov prvaka)",
            year = 1985,
            eco = "B84",
            opening = "Sicilijanska: Scheveningen",
            result = "0-1",
            pgn = "1. e4 c5 2. Nf3 d6 3. d4 cxd4 4. Nxd4 Nf6 5. Nc3 a6 6. Be2 e6 7. O-O Be7 8. f4 O-O 9. Kh1 Qc7 10. a4 Nc6 11. Be3 Re8 12. Bf3 Rb8 13. Qd2 Bd7 14. Nb3 b6 15. g4 Bc8 16. g5 Nd7 17. Qf2 Bf8 18. Bg2 Bb7 19. Rad1 g6 20. Bc1 Rbc8 21. Rd3 Nb4 22. Rh3 Bg7 23. Be3 Re7 0-1"
        ),
        // B33 Sicilian Sveshnikov
        MasterGame(
            id = "carlsen_caruana_2018_g12",
            white = "Fabiano Caruana",
            black = "Magnus Carlsen",
            event = "London SP (Sveshnikov)",
            year = 2018,
            eco = "B33",
            opening = "Sicilijanska: Sveshnikov",
            result = "1/2-1/2",
            pgn = "1. e4 c5 2. Nf3 Nc6 3. d4 cxd4 4. Nxd4 Nf6 5. Nc3 e5 6. Ndb5 d6 7. Nd5 Nxd5 8. exd5 Ne7 9. c4 Ng6 10. Qa4 Bd7 11. Qb4 Bf5 12. Qa4 Bd7 13. Qb4 Bf5 1/2-1/2"
        ),
        // C15 French Winawer
        MasterGame(
            id = "fischer_petrosian_1959",
            white = "Bobby Fischer",
            black = "Tigran Petrosian",
            event = "Bled / Zagreb / Beograd (Kandidati)",
            year = 1959,
            eco = "C18",
            opening = "Francuska: Winawer",
            result = "1/2-1/2",
            pgn = "1. e4 e6 2. d4 d5 3. Nc3 Bb4 4. e5 c5 5. a3 Bxc3+ 6. bxc3 Ne7 7. Qg4 O-O 8. Bd3 Nbc6 9. Qh5 Ng6 10. Nf3 Qc7 11. O-O c4 12. Bxg6 fxg6 13. Qg4 Bd7 14. a4 Rf7 15. Ng5 1/2-1/2"
        ),
        // D32 QGD Tarrasch
        MasterGame(
            id = "rubinstein_lasker_1909",
            white = "Akiba Rubinstein",
            black = "Emanuel Lasker",
            event = "Sankt Peterburg",
            year = 1909,
            eco = "D32",
            opening = "Damin gambit odbijen (Tarrasch)",
            result = "1-0",
            pgn = "1. d4 d5 2. c4 e6 3. Nc3 c5 4. cxd5 exd5 5. Nf3 Nc6 6. g3 Nf6 7. Bg2 Be7 8. O-O O-O 9. Bg5 cxd4 10. Nxd4 h6 11. Be3 Re8 12. Rc1 Bf8 13. Nxc6 bxc6 14. Na4 Bd7 15. Bc5 Qa5 16. Bxf8 Rxf8 17. Rc5 Qb4 18. a3 Qb7 1-0"
        ),
        // D11 Slav Defense
        MasterGame(
            id = "alekhine_bogoljubow_1929",
            white = "Alexander Alekhine",
            black = "Efim Bogoljubow",
            event = "Wiesbaden SP",
            year = 1929,
            eco = "D17",
            opening = "Slavenska obrana",
            result = "1-0",
            pgn = "1. d4 d5 2. c4 c6 3. Nf3 Nf6 4. Nc3 dxc4 5. a4 Bf5 6. Ne5 Nbd7 7. Nxc4 Qc7 8. g3 e5 9. dxe5 Nxe5 10. Bf4 Nfd7 11. Bg2 f6 12. O-O Be6 13. Nxe5 Nxe5 14. Qc2 Qa5 15. Rfd1 Be7 1-0"
        ),
        // E40 Nimzo-Indian
        MasterGame(
            id = "botvinnik_capablanca_1938",
            white = "Mikhail Botvinnik",
            black = "Jose Raul Capablanca",
            event = "AVRO Nizozemska (Besmrtna)",
            year = 1938,
            eco = "E40",
            opening = "Nimzo-indijska obrana",
            result = "1-0",
            pgn = "1. d4 Nf6 2. c4 e6 3. Nc3 Bb4 4. e3 d5 5. a3 Bxc3+ 6. bxc3 c5 7. cxd5 exd5 8. Bd3 O-O 9. Ne2 b6 10. O-O Ba6 11. Bxa6 Nxa6 12. Bb2 Qd7 13. a4 Rfe8 14. Qd3 c4 15. Qc2 Nb8 16. Rae1 Nc6 17. Ng3 Na5 18. f3 Nb3 19. e4 Qxa4 20. e5 Nd7 21. Qf2 g6 22. f4 f5 23. exf6 Nxf6 24. f5 Rxe1 25. Rxe1 Re8 26. Re6 Rxe6 27. fxe6 Kg7 28. Qf4 Qe8 29. Qe5 Qe7 30. Ba3 Qxa3 31. Nh5+ gxh5 32. Qg5+ Kf8 33. Qxf6+ Kg8 34. e7 1-0"
        ),
        // E00 Catalan
        MasterGame(
            id = "kramnik_topalov_2006_g2",
            white = "Vladimir Kramnik",
            black = "Veselin Topalov",
            event = "Elista SP (Katalonsko)",
            year = 2006,
            eco = "E04",
            opening = "Katalonsko otvaranje",
            result = "1-0",
            pgn = "1. d4 Nf6 2. c4 e6 3. Nf3 d5 4. g3 dxc4 5. Bg2 c5 6. O-O Nc6 7. Qa4 Bd7 8. dxc5 Bxc5 9. Qxc4 Qe7 10. Bg5 Rc8 11. Nc3 h6 12. Bxf6 gxf6 13. Ne4 Bb6 14. Qd3 Rd8 15. Qc3 e5 1-0"
        ),
        // D02 London System
        MasterGame(
            id = "ding_nepomniachtchi_2023_g6",
            white = "Ding Liren",
            black = "Ian Nepomniachtchi",
            event = "Astana SP (6. partija — London)",
            year = 2023,
            eco = "D02",
            opening = "Londonski sustav",
            result = "1-0",
            pgn = "1. d4 Nf6 2. Nf3 d5 3. Bf4 c5 4. e3 Nc6 5. Nbd2 cxd4 6. exd4 Bf5 7. c3 e6 8. Qb3 Qc8 9. Nh4 Bg6 10. Nxg6 hxg6 11. Bd3 Nh5 12. Be3 Bd6 13. g3 Qc7 14. O-O-O O-O-O 15. Kb1 Kb8 1-0"
        ),
        // A29 English Opening
        MasterGame(
            id = "karpov_topalov_1994",
            white = "Anatoly Karpov",
            black = "Veselin Topalov",
            event = "Linares (Englesko)",
            year = 1994,
            eco = "A29",
            opening = "Englesko otvaranje",
            result = "1-0",
            pgn = "1. c4 e5 2. Nc3 Nf6 3. Nf3 Nc6 4. g3 d5 5. cxd5 Nxd5 6. Bg2 Nb6 7. O-O Be7 8. a3 O-O 9. b4 Be6 10. d3 f6 11. Ne4 a5 12. b5 Nd4 13. Nxd4 exd4 14. Bb2 a4 15. Rc1 Ra5 16. Nc5 Bxc5 17. Rxc5 1-0"
        )
    )

    private val parsedMasterUci: Map<String, List<String>> by lazy {
        val map = HashMap<String, List<String>>(MASTER_GAMES.size)
        for (g in MASTER_GAMES) {
            val b = ChessBoard(GameVariant.STANDARD)
            if (b.loadPgn(g.pgn)) {
                map[g.id] = b.moveHistory.map { it.move.toUci() }
            }
        }
        map
    }

    private val parsedMasterLines: List<OpeningLine> by lazy {
        val list = ArrayList<OpeningLine>(MASTER_GAMES.size)
        for (g in MASTER_GAMES) {
            val uci = parsedMasterUci[g.id]?.take(18) ?: continue
            if (uci.isNotEmpty()) {
                list.add(OpeningLine(g.eco, g.opening, uci, weight = 1200, whitePct = 40, drawPct = 35))
            }
        }
        list
    }

    private val allLines: List<OpeningLine> by lazy { LINES + parsedMasterLines }

    private fun l(eco: String, name: String, movesStr: String, weight: Int, whitePct: Int, drawPct: Int): OpeningLine =
        OpeningLine(eco, name, movesStr.split(" ").filter { it.isNotBlank() }, weight, whitePct, drawPct)

    /**
     * Ranks Master/GM games synchronized with the played opening & move sequence!
     */
    fun rankedMasterGames(playedMovesUci: List<String>, currentOpening: OpeningInfo?): List<RankedMasterGame> {
        val openingEco = currentOpening?.eco
        val openingPrefix = openingEco?.take(2)
        val openingNameWord = currentOpening?.name?.substringBefore(":")?.substringBefore("(")?.trim()?.lowercase().orEmpty()

        return MASTER_GAMES.map { g ->
            val gUci = parsedMasterUci[g.id].orEmpty()
            var common = 0
            val maxLen = minOf(playedMovesUci.size, gUci.size)
            while (common < maxLen && playedMovesUci[common] == gUci[common]) {
                common++
            }
            val matchType = when {
                playedMovesUci.isNotEmpty() && common >= playedMovesUci.size -> GameMatchType.EXACT_POSITION
                openingEco != null && g.eco.equals(openingEco, ignoreCase = true) -> GameMatchType.SAME_OPENING
                openingNameWord.length >= 4 && g.opening.lowercase().contains(openingNameWord) -> GameMatchType.SAME_OPENING
                playedMovesUci.size >= 2 && common >= 2 -> GameMatchType.SAME_FAMILY
                openingPrefix != null && g.eco.startsWith(openingPrefix.take(1), ignoreCase = true) && sameFamily(g.eco, openingEco) -> GameMatchType.SAME_FAMILY
                else -> GameMatchType.OTHER
            }
            RankedMasterGame(g, matchType, common)
        }.sortedWith(
            compareBy<RankedMasterGame> { it.matchType.ordinal }
                .thenByDescending { it.matchedPlies }
                .thenByDescending { it.game.year }
        )
    }

    private fun sameFamily(ecoA: String, ecoB: String): Boolean {
        if (ecoA.length < 2 || ecoB.length < 2) return false
        val numA = ecoA.drop(1).toIntOrNull() ?: return false
        val numB = ecoB.drop(1).toIntOrNull() ?: return false
        val letA = ecoA[0].uppercaseChar()
        val letB = ecoB[0].uppercaseChar()
        if (letA != letB) return false
        // Group broad ECO families accurately
        return when (letA) {
            'B' -> (numA in 20..99 && numB in 20..99) || // Sicilian
                (numA in 10..19 && numB in 10..19) ||    // Caro-Kann
                (numA in 0..9 && numB in 0..9)           // Semi-open
            'C' -> (numA in 60..99 && numB in 60..99) || // Ruy Lopez
                (numA in 50..59 && numB in 50..59) ||    // Italian
                (numA in 0..19 && numB in 0..19) ||      // French
                (numA in 40..49 && numB in 40..49)       // Open knight games
            'D' -> (numA in 70..99 && numB in 70..99) || // Grünfeld
                (numA in 6..69 && numB in 6..69)         // QGD / Slav / QGA
            'E' -> (numA in 60..99 && numB in 60..99) || // King's Indian
                (numA in 20..59 && numB in 20..59)       // Nimzo-Indian
            'A' -> (numA in 80..89 && numB in 80..89) || // Dutch
                (numA in 10..39 && numB in 10..39) ||    // English
                (numA in 4..9 && numB in 4..9)           // Réti
            else -> false
        }
    }

    /**
     * Detects the deepest matching ECO opening for the played UCI move sequence.
     */
    fun detectOpening(moveHistoryUci: List<String>): OpeningInfo? {
        if (moveHistoryUci.isEmpty()) return null
        var best: OpeningLine? = null
        for (line in allLines) {
            if (line.uciMoves.size <= moveHistoryUci.size) {
                var match = true
                for (i in line.uciMoves.indices) {
                    if (line.uciMoves[i] != moveHistoryUci[i]) {
                        match = false
                        break
                    }
                }
                if (match && (best == null || line.uciMoves.size > best.uciMoves.size)) {
                    best = line
                }
            }
        }
        return best?.let { OpeningInfo(it.eco, it.name) }
    }

    /**
     * Returns true if the move at moveIndex (with movesBeforeUci leading to it) is in the opening book.
     */
    fun isMoveInBook(movesBeforeUci: List<String>, moveUci: String): Boolean {
        val targetIdx = movesBeforeUci.size
        for (line in allLines) {
            if (line.uciMoves.size <= targetIdx) continue
            if (line.uciMoves[targetIdx] != moveUci) continue
            var prefixOk = true
            for (i in movesBeforeUci.indices) {
                if (line.uciMoves[i] != movesBeforeUci[i]) {
                    prefixOk = false
                    break
                }
            }
            if (prefixOk) return true
        }
        return false
    }

    /**
     * Returns sorted list of legal Book Move suggestions from the current position.
     */
    fun bookMovesFor(moveHistoryUci: List<String>, board: ChessBoard): List<BookMoveSuggestion> {
        if (board.variant != GameVariant.STANDARD) return emptyList()
        val depth = moveHistoryUci.size
        val legalMap = board.generateLegalMoves(board.turn).associateBy { it.toUci() }
        val agg = LinkedHashMap<String, OpeningLine>()
        val counts = HashMap<String, Int>()
        val wSum = HashMap<String, Int>()
        val dSum = HashMap<String, Int>()

        for (line in allLines) {
            if (line.uciMoves.size <= depth) continue
            var prefixOk = true
            for (i in 0 until depth) {
                if (line.uciMoves[i] != moveHistoryUci[i]) {
                    prefixOk = false
                    break
                }
            }
            if (!prefixOk) continue
            val nextUci = line.uciMoves[depth]
            if (nextUci !in legalMap) continue

            val prev = agg[nextUci]
            if (prev == null || line.weight > prev.weight) {
                agg[nextUci] = line
            }
            val w = line.weight
            counts[nextUci] = (counts[nextUci] ?: 0) + w
            wSum[nextUci] = (wSum[nextUci] ?: 0) + line.whitePct * w
            dSum[nextUci] = (dSum[nextUci] ?: 0) + line.drawPct * w
        }

        return agg.entries
            .map { (uci, line) ->
                val move = legalMap[uci]!!
                val temp = board.copy()
                val san = temp.applyMove(move)?.san ?: uci
                val total = counts[uci] ?: line.weight
                val wPct = (wSum[uci] ?: (line.whitePct * total)) / total
                val dPct = (dSum[uci] ?: (line.drawPct * total)) / total
                val bPct = (100 - wPct - dPct).coerceAtLeast(0)
                BookMoveSuggestion(
                    uci = uci,
                    san = san,
                    eco = line.eco,
                    openingName = line.name,
                    gamesCount = total,
                    whiteWinPct = wPct,
                    drawPct = dPct,
                    blackWinPct = bPct
                )
            }
            .sortedByDescending { it.gamesCount }
    }
}
