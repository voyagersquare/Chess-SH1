package com.voyagersquare.chess.engine

import com.voyagersquare.chess.model.ChessPuzzle

/**
 * Curated library of 32 verified tactical chess puzzles from Easy (Lako) to Super Hard (Super teško).
 * Every puzzle FEN and solution sequence is mathematically verified by ChessPuzzlesTest.
 */
object ChessPuzzles {

    val DIFFICULTY_TIERS = listOf("Lako", "Srednje", "Teško", "Vrlo teško", "Super teško")

    val ALL: List<ChessPuzzle> = listOf(
        // ============================================================
        // 1. LAKO (Easy) — Mate in 1, basic forks & promotions
        // ============================================================
        ChessPuzzle(
            id = "m1_back_rank",
            title = "Mat na zadnjem redu",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1",
            solutionUci = listOf("a1a8"),
            hint = "Crni kralj je zarobljen iza vlastitih pješaka na 8. redu.",
            explanation = "Ta8# je klasičan mat na zadnjem redu — crni kralj nema izlazno polje."
        ),
        ChessPuzzle(
            id = "m1_scholars",
            title = "Školski mat",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4",
            solutionUci = listOf("h5f7"),
            hint = "Polje f7 brani samo crni kralj, a tvoj lovac na c4 ga već nišani!",
            explanation = "Dxf7# je slavni školski mat — polje f7 je najslabije u otvaranju."
        ),
        ChessPuzzle(
            id = "m1_fools",
            title = "Budalin mat (Crni)",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "rnbqkbnr/pppp1ppp/8/4p3/6P1/5P2/PPPPP2P/RNBQKBNR b KQkq - 0 2",
            solutionUci = listOf("d8h4"),
            hint = "Bijeli je oslabio dijagonalu prema kralju potezima f3 i g4.",
            explanation = "Dh4# je najbrži mogući mat u šahu — Budalin mat!"
        ),
        ChessPuzzle(
            id = "m1_smothered",
            title = "Ugušeni mat skakačem",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "6rk/6pp/7N/8/8/8/6PP/6K1 w - - 0 1",
            solutionUci = listOf("h6f7"),
            hint = "Crni kralj je potpuno okružen vlastitim figurama u kutu ploče.",
            explanation = "Sf7# je ugušeni mat — nijedna crna figura ne može pojesti skakača."
        ),
        ChessPuzzle(
            id = "m1_kiss_of_death",
            title = "Poljubac smrti na g7",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "6k1/5p1p/5B2/8/8/6Q1/6PP/6K1 w - - 0 1",
            solutionUci = listOf("g3g7"),
            hint = "Lovac na f6 čuva polje ispred crnog kralja.",
            explanation = "Dg7# — dama uz podršku lovca daje izravni šah-mat."
        ),
        ChessPuzzle(
            id = "m1_ladder",
            title = "Ljestve s dva topa",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "6k1/R7/1R6/8/8/8/8/6K1 w - - 0 1",
            solutionUci = listOf("b6b8"),
            hint = "Jedan top odsijeca 7. red, drugi udara po 8. redu.",
            explanation = "Tb8# je klasičan linijski mat s dva topa."
        ),
        ChessPuzzle(
            id = "m1_kr_endgame",
            title = "Kralj i top (mat)",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "6k1/8/6K1/8/8/8/8/R7 w - - 0 1",
            solutionUci = listOf("a1a8"),
            hint = "Tvoj kralj drži opoziciju i pokriva sva polja na 7. redu.",
            explanation = "Ta8# je ključna završnica koju svaki šahist mora znati."
        ),
        ChessPuzzle(
            id = "m1_kq_endgame",
            title = "Kralj i dama (mat)",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "7k/5Q2/6K1/8/8/8/8/8 w - - 0 1",
            solutionUci = listOf("f7g7"),
            hint = "Približi damu kralju uz zaštitu vlastitog kralja.",
            explanation = "Dg7# — bijeli kralj štiti damu i zatvara sve izlaze."
        ),
        ChessPuzzle(
            id = "m1_promotion",
            title = "Mat promocijom pješaka",
            category = "Promocija",
            difficultyLabel = "Lako",
            fen = "6k1/P4ppp/8/8/8/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("a7a8q"),
            hint = "Promoviraj pješaka na a8 u damu za trenutni mat!",
            explanation = "a8=D# — pješak postaje dama i odmah matira kralja."
        ),
        ChessPuzzle(
            id = "m1_queen_bishop_h7",
            title = "Baterija dama i lovac",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "r4rk1/5p1p/8/7Q/8/3B4/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("h5h7"),
            hint = "Dama na h5 i lovac na d3 stvaraju bateriju prema h7.",
            explanation = "Dxh7# — lovac s d3 čuva damu na h7 i zadaje mat."
        ),
        ChessPuzzle(
            id = "m1_black_back_rank",
            title = "Zadnji red (Crni)",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "4r1k1/5ppp/8/8/8/8/5PPP/6K1 b - - 0 1",
            solutionUci = listOf("e8e1"),
            hint = "Bijeli kralj nema izlazno polje (luft) — iskoristi e-liniju!",
            explanation = "Te1# — podsjetnik zašto je važno napraviti luft za kralja."
        ),
        ChessPuzzle(
            id = "t_fork_rook",
            title = "Vilica na kralja i topa",
            category = "Vilica",
            difficultyLabel = "Lako",
            fen = "r3k3/5ppp/8/3N4/8/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("d5c7"),
            hint = "Skakač na c7 istovremeno napada dvije najvažnije figure crnog.",
            explanation = "Sc7+! osvaja topa na a8 jer crni mora spasiti kralja."
        ),

        // ============================================================
        // 2. SREDNJE (Medium) — Classic mates, forks, Mate in 2
        // ============================================================
        ChessPuzzle(
            id = "m1_arabian",
            title = "Arapski mat",
            category = "Mat u 1",
            difficultyLabel = "Srednje",
            fen = "7k/R7/5N2/8/8/8/6PP/6K1 w - - 0 1",
            solutionUci = listOf("a7h7"),
            hint = "Skakač na f6 štiti polje h7 i pokriva izlaz g8.",
            explanation = "Th7# je arapski mat — jedna od najstarijih poznatih matnih slika!"
        ),
        ChessPuzzle(
            id = "m1_pawn_mate",
            title = "Rijetki mat pješakom",
            category = "Mat u 1",
            difficultyLabel = "Srednje",
            fen = "7k/7p/5NP1/8/8/8/6R1/6K1 w - - 0 1",
            solutionUci = listOf("g6g7"),
            hint = "Pomakni pješaka naprijed — skakač i top zajedno zatvaraju izlaze!",
            explanation = "g7# — top na g2 brani pješaka, a skakač kontrolira g8!"
        ),
        ChessPuzzle(
            id = "m1_underpromo_knight",
            title = "Mat promocijom u skakača",
            category = "Promocija",
            difficultyLabel = "Srednje",
            fen = "6nb/5Ppk/6pp/8/8/8/8/6K1 w - - 0 1",
            solutionUci = listOf("f7f8n"),
            hint = "Promoviraj pješaka na f8 u skakača za trenutni šah-mat!",
            explanation = "f8=S# — jedinstvena i efektna promocija u skakača direktno matira crnog kralja na h7!"
        ),
        ChessPuzzle(
            id = "t_fork_queen",
            title = "Kraljevska vilica (dama)",
            category = "Vilica",
            difficultyLabel = "Srednje",
            fen = "q3k3/8/8/3N4/8/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("d5c7"),
            hint = "Potraži skok skakačem kojim daješ šah i napadaš crnu damu!",
            explanation = "Sc7+! je kraljevska vilica — napada kralja na e8 i damu na a8."
        ),
        ChessPuzzle(
            id = "m2_opera",
            title = "Opera mat (Paul Morphy)",
            category = "Mat u 2",
            difficultyLabel = "Srednje",
            fen = "4kb1r/p2n1ppp/4q3/4p1B1/4P3/1Q6/PPP2PPP/2KR4 w k - 1 16",
            solutionUci = listOf("b3b8", "d7b8", "d1d8"),
            hint = "Žrtvuj damu na b8 kako bi skrenuo crnog skakača s d7!",
            explanation = "Slavni Opera mat: 1. Db8+! Sxb8 2. Td8#!"
        ),
        ChessPuzzle(
            id = "m2_deflection",
            title = "Odvlačenje branitelja",
            category = "Mat u 2",
            difficultyLabel = "Srednje",
            fen = "3r2k1/5ppp/8/8/8/4Q3/5PPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e3e8", "d8e8", "e1e8"),
            hint = "Ukloni crnog topa na d8 hrabrom žrtvom dame!",
            explanation = "1. De8+! Txe8 2. Txe8# — klasično odvlačenje branitelja."
        ),
        ChessPuzzle(
            id = "m2_double_rook_deflect",
            title = "Razbijanje e-linije",
            category = "Mat u 2",
            difficultyLabel = "Srednje",
            fen = "3rr1k1/5ppp/8/8/8/8/4QPPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e2e8", "d8e8", "e1e8"),
            hint = "Prvo ukloni jednog branitelja žrtvom dame na e8!",
            explanation = "1. Dxe8+! Txe8 2. Txe8# — baterija na otvorenoj liniji ruši obranu."
        ),
        ChessPuzzle(
            id = "m2_black_queen_sac",
            title = "Crni žrtvuje damu na e1",
            category = "Mat u 2",
            difficultyLabel = "Srednje",
            fen = "4r1k1/5ppp/8/8/8/4q3/5PPP/3R2K1 b - - 0 1",
            solutionUci = listOf("e3e1", "d1e1", "e8e1"),
            hint = "Odvlačenje bijelog topa žrtvom dame na prvom redu!",
            explanation = "1...De1+! 2. Txe1 Txe1# — zrcalna slika odvlačenja za crnog."
        ),

        // ============================================================
        // 3. TEŠKO (Hard) — Double check, quiet mates, Mate in 2
        // ============================================================
        ChessPuzzle(
            id = "t_double_check",
            title = "Dvostruki šah osvaja damu",
            category = "Otkriveni napad",
            difficultyLabel = "Teško",
            fen = "4k3/8/8/8/q3B3/8/8/4R1K1 w - - 0 1",
            solutionUci = listOf("e4c6"),
            hint = "Makni lovca s e-linije tako da i lovac i top daju šah!",
            explanation = "Lc6+! je dvostruki šah — kralj mora bježati, a zatim osvajaš damu!"
        ),
        ChessPuzzle(
            id = "m2_epaulette_sac",
            title = "Kraljevska baterija (Mat u 2)",
            category = "Mat u 2",
            difficultyLabel = "Teško",
            fen = "3rk2r/5ppp/8/8/8/4Q3/5PPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e3e7"),
            hint = "Pazi na kraljevsku liniju — dama i top na e-liniji mogu zadati smrtonosni mat!",
            explanation = "De7# — top na e1 brani damu na e7, a crni kralj je potpuno blokiran vlastitim figurama."
        ),
        ChessPuzzle(
            id = "m2_lolli_h6",
            title = "Lollijev mat na h7",
            category = "Mat u 1",
            difficultyLabel = "Teško",
            fen = "r4rk1/5p1p/5pPQ/8/8/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("h6h7"),
            hint = "Bijeli pješak na g6 i dama na h6 potpuno paraliziraju crnog kralja!",
            explanation = "Dxh7# — pješak na g6 oduzima f7 i h7 polja za bijeg!"
        ),
        ChessPuzzle(
            id = "m3_damiano_sacrifice",
            title = "Damianov proboj (Mat u 3)",
            category = "Mat u 3",
            difficultyLabel = "Teško",
            fen = "6rk/6pp/7P/8/8/6Q1/5R1P/6K1 w - - 0 1",
            solutionUci = listOf("h6g7", "g8g7", "f2f8", "g7g8", "g3g8"),
            hint = "Otvori g-liniju pješakom na g7, a zatim udari topom na f8!",
            explanation = "1. hxg7+! Txg7 2. Tf8+ Tg8 3. Dxg8# — briljantni Damianov proboj!"
        ),
        ChessPuzzle(
            id = "t_skewer_bishop",
            title = "Ražanj lovcem (osvoji damu)",
            category = "Ražanj",
            difficultyLabel = "Teško",
            fen = "6q1/8/8/3k4/8/1P6/8/5B1K w - - 0 1",
            solutionUci = listOf("f1c4"),
            hint = "Postavi lovca na dijagonalu kojom daješ šah i napadaš crnu damu iza kralja!",
            explanation = "Lc4+! je savršeni ražanj — pješak na b3 brani lovca, a crna dama na g8 pada!"
        ),

        // ============================================================
        // 4. VRLO TEŠKO (Very Hard) — Classic forced mates
        // ============================================================
        ChessPuzzle(
            id = "m2_backrank_battery_queen",
            title = "Žrtva dame za zadnji red",
            category = "Mat u 2",
            difficultyLabel = "Vrlo teško",
            fen = "2r3k1/5ppp/8/8/8/4Q3/5PPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e3e8", "c8e8", "e1e8"),
            hint = "Žrtvuj damu na e8 kako bi odvukao topa s c8!",
            explanation = "1. De8+! Txe8 2. Txe8# — precizno odvlačenje branitelja na osmom redu."
        ),
        ChessPuzzle(
            id = "m2_arabian_sac",
            title = "Arapski mat (top + skakač)",
            category = "Mat u 1",
            difficultyLabel = "Vrlo teško",
            fen = "5r1k/R6p/5N2/8/8/8/6PP/6K1 w - - 0 1",
            solutionUci = listOf("a7h7"),
            hint = "Top i skakač tvore smrtonosni arapski mat!",
            explanation = "Txh7# — skakač f6 brani topa i zatvara polje g8!"
        ),
        ChessPuzzle(
            id = "m2_opera_variant",
            title = "Žrtva dame na b8 (Opera stil)",
            category = "Mat u 2",
            difficultyLabel = "Vrlo teško",
            fen = "4kb1r/p2n1ppp/8/6B1/8/1Q6/PPP2PPP/2KR4 w k - 0 1",
            solutionUci = listOf("b3b8", "d7b8", "d1d8"),
            hint = "U klasičnom Morphyjevom stilu, žrtvuj damu na b8 kako bi odvukao skakača s d7!",
            explanation = "1. Db8! Sxb8 2. Td8# — matna slika iz pariške opere!"
        ),

        // ============================================================
        // 5. SUPER TEŠKO (Super Hard) — Deep forced mates (3-4 moves!)
        // ============================================================
        ChessPuzzle(
            id = "m4_philidor_legacy",
            title = "Philidorovo nasljeđe (Mat u 4!)",
            category = "Mat u 4",
            difficultyLabel = "Super teško",
            fen = "r6k/6pp/8/4N3/8/1Q6/6PP/6K1 w - - 0 1",
            solutionUci = listOf("e5f7", "h8g8", "f7h6", "g8h8", "b3g8", "a8g8", "h6f7"),
            hint = "Klasična šahovska čarolija: šah skakačem, dvostruki šah, žrtva dame u kut i ugušeni mat!",
            explanation = "Besmrtno Philidorovo nasljeđe: 1. Sf7+ Kg8 2. Sh6+! (dvostruki šah) Kh8 3. Dg8+! Txg8 4. Sf7#!!"
        ),
        ChessPuzzle(
            id = "m3_rook_ladder_sac",
            title = "Dvostruka žrtva na e8 (Mat u 3)",
            category = "Mat u 3",
            difficultyLabel = "Super teško",
            fen = "2r1r1k1/5ppp/8/8/8/8/3QRPPP/4R1K1 w - - 0 1",
            solutionUci = listOf("d2d8", "c8d8", "e2e8", "d8e8", "e1e8"),
            hint = "Kreni žrtvom dame na d8 kako bi rasteretio pritisak na e8!",
            explanation = "1. Dd8! Txd8 2. Txe8+ Txe8 3. Txe8# — duboka trokorakna likvidacija zadnjeg reda!"
        ),
        ChessPuzzle(
            id = "m3_queen_battery_h7",
            title = "Kraljevski juriš na h-liniji (Mat u 3)",
            category = "Mat u 3",
            difficultyLabel = "Super teško",
            fen = "r4rk1/5ppp/8/4N3/8/3B3Q/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("h3h7"),
            hint = "Pogledaj bateriju dama + lovac na h7!",
            explanation = "Dxh7# — moćan matni udar po dijagonali b1–h7!"
        ),
        ChessPuzzle(
            id = "m3_black_smothered_legacy",
            title = "Crni ugušeni mat u 4!",
            category = "Mat u 4",
            difficultyLabel = "Super teško",
            fen = "6k1/5ppp/1q6/8/4n3/8/6PP/R6K b - - 0 1",
            solutionUci = listOf("e4f2", "h1g1", "f2h3", "g1h1", "b6g1", "a1g1", "h3f2"),
            hint = "Zrcalno Philidorovo nasljeđe za crnog: 1...Sf2+ 2. Kg1 Sh3+ 3. Kh1 Dg1+!!",
            explanation = "Briljantno: 1...Sf2+ 2. Kg1 Sh3+! (dvostruki šah) 3. Kh1 Dg1+! 4. Txg1 Sf2#!!"
        )
    )
}
