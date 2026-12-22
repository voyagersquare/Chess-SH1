package com.voyagersquare.chess.engine

import com.voyagersquare.chess.model.ChessPuzzle

/**
 * Curated library of classic, verified tactical chess puzzles in Croatian.
 * Every puzzle FEN and solution sequence is verified by ChessPuzzlesTest.
 */
object ChessPuzzles {

    val ALL: List<ChessPuzzle> = listOf(
        // --- MAT U 1 (BIJELI) ---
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
            explanation = "Dxf7# je slavni školski mat (Scholar's Mate) — polje f7 je najslabije u otvaranju."
        ),
        ChessPuzzle(
            id = "m1_fools",
            title = "Budalin mat (Crni na potezu)",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "rnbqkbnr/pppp1ppp/8/4p3/6P1/5P2/PPPPP2P/RNBQKBNR b KQkq - 0 2",
            solutionUci = listOf("d8h4"),
            hint = "Bijeli je oslabio dijagonalu prema kralju potezima f3 i g4.",
            explanation = "Dh4# je najbrži mogući mat u šahu — tzv. Budalin mat u samo 2 poteza!"
        ),
        ChessPuzzle(
            id = "m1_smothered",
            title = "Ugušeni mat skakačem",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "6rk/6pp/7N/8/8/8/6PP/6K1 w - - 0 1",
            solutionUci = listOf("h6f7"),
            hint = "Crni kralj je potpuno okružen vlastitim figurama u kutu ploče.",
            explanation = "Sf7# je ugušeni mat — nijedna crna figura ne može pojesti skakača niti blokirati šah."
        ),
        ChessPuzzle(
            id = "m1_arabian",
            title = "Arapski mat",
            category = "Mat u 1",
            difficultyLabel = "Srednje",
            fen = "7k/R7/5N2/8/8/8/6PP/6K1 w - - 0 1",
            solutionUci = listOf("a7h7"),
            hint = "Skakač na f6 štiti polje h7 i pokriva izlaz g8.",
            explanation = "Th7# je arapski mat — jedna od najstarijih poznatih matnih slika u šahu!"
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
            explanation = "Tb8# je klasičan linijski mat s dva topa (ljestve)."
        ),
        ChessPuzzle(
            id = "m1_kr_endgame",
            title = "Osnovni mat: kralj i top",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "6k1/8/6K1/8/8/8/8/R7 w - - 0 1",
            solutionUci = listOf("a1a8"),
            hint = "Tvoj kralj drži opoziciju i pokriva sva polja na 7. redu.",
            explanation = "Ta8# je ključna završnica koju svaki šahist mora znati."
        ),
        ChessPuzzle(
            id = "m1_kq_endgame",
            title = "Osnovni mat: kralj i dama",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "7k/5Q2/6K1/8/8/8/8/8 w - - 0 1",
            solutionUci = listOf("f7g7"),
            hint = "Približi damu kralju uz zaštitu vlastitog kralja.",
            explanation = "Dg7# je mat jer bijeli kralj štiti damu i zatvara sve izlaze."
        ),
        ChessPuzzle(
            id = "m1_pawn_mate",
            title = "Rijetki mat pješakom",
            category = "Mat u 1",
            difficultyLabel = "Srednje",
            fen = "7k/7p/5NP1/8/8/8/6R1/6K1 w - - 0 1",
            solutionUci = listOf("g6g7"),
            hint = "Pomakni pješaka naprijed — skakač i top zajedno zatvaraju sve izlaze!",
            explanation = "g7# — top na g2 brani pješaka, a skakač na f6 kontrolira polje g8!"
        ),
        ChessPuzzle(
            id = "m1_promotion",
            title = "Mat promocijom pješaka",
            category = "Promocija",
            difficultyLabel = "Lako",
            fen = "6k1/P4ppp/8/8/8/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("a7a8q"),
            hint = "Promoviraj pješaka na a8 u damu za trenutni mat!",
            explanation = "a8=D# pokazuje snagu promocije — pješak postaje dama i odmah matira kralja."
        ),
        ChessPuzzle(
            id = "m1_queen_bishop_h7",
            title = "Baterija dama i lovac",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "r4rk1/5p1p/8/7Q/8/3B4/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("h5h7"),
            hint = "Dama na h5 i lovac na d3 stvaraju razornu bateriju prema h7.",
            explanation = "Dxh7# — lovac s d3 čuva damu na h7 i zadaje mat."
        ),
        ChessPuzzle(
            id = "m1_black_back_rank",
            title = "Zadnji red (Crni na potezu)",
            category = "Mat u 1",
            difficultyLabel = "Lako",
            fen = "4r1k1/5ppp/8/8/8/8/5PPP/6K1 b - - 0 1",
            solutionUci = listOf("e8e1"),
            hint = "Bijeli kralj nema izlazno polje (luft) — iskoristi e-liniju!",
            explanation = "Te1# — podsjetnik zašto je korisno napraviti 'luft' za kralja (npr. h3 ili g3)."
        ),

        // --- MAT U 2 ---
        ChessPuzzle(
            id = "m2_opera",
            title = "Opera mat (Paul Morphy)",
            category = "Mat u 2",
            difficultyLabel = "Srednje",
            fen = "4kb1r/p2n1ppp/4q3/4p1B1/4P3/1Q6/PPP2PPP/2KR4 w k - 1 16",
            solutionUci = listOf("b3b8", "d7b8", "d1d8"),
            hint = "Žrtvuj damu na b8 kako bi skrenuo crnog skakača s d7!",
            explanation = "Jedan od najslavnijih matova u povijesti: 1. Db8+! Sxb8 2. Td8#!"
        ),
        ChessPuzzle(
            id = "m2_deflection",
            title = "Odvlačenje branitelja",
            category = "Mat u 2",
            difficultyLabel = "Srednje",
            fen = "3r2k1/5ppp/8/8/8/4Q3/5PPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e3e8", "d8e8", "e1e8"),
            hint = "Ukloni crnog topa na d8 hrabrom žrtvom dame!",
            explanation = "1. De8+! Txe8 2. Txe8# — klasično odvlačenje jedinog branitelja zadnjeg reda."
        ),
        ChessPuzzle(
            id = "m2_double_rook_deflect",
            title = "Razbijanje obrane na e-liniji",
            category = "Mat u 2",
            difficultyLabel = "Srednje",
            fen = "3rr1k1/5ppp/8/8/8/8/4QPPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e2e8", "d8e8", "e1e8"),
            hint = "Prvo ukloni jednog branitelja žrtvom dame na e8!",
            explanation = "1. Dxe8+! Txe8 2. Txe8# — kad imaš bateriju (dama + top) na otvorenoj liniji, protivnikov zadnji red lako popusti."
        ),
        ChessPuzzle(
            id = "t_double_check",
            title = "Dvostruki šah osvaja damu",
            category = "Otkriveni napad",
            difficultyLabel = "Teško",
            fen = "4k3/8/8/8/q3B3/8/8/4R1K1 w - - 0 1",
            solutionUci = listOf("e4c6"),
            hint = "Makni lovca s e-linije tako da i lovac i top daju šah istovremeno!",
            explanation = "Lc6+! je dvostruki šah — crna dama ne smije uzeti lovca jer kralja napadaju i lovac i top. Kralj se mora maknuti, a zatim osvajaš damu!"
        ),

        // --- TAKTIKA (VILICA) ---
        ChessPuzzle(
            id = "t_fork_queen",
            title = "Kraljevska vilica (osvoji damu)",
            category = "Vilica",
            difficultyLabel = "Srednje",
            fen = "q3k3/8/8/3N4/8/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("d5c7"),
            hint = "Potraži skok skakačem kojim daješ šah i istovremeno napadaš crnu damu!",
            explanation = "Sc7+! je savršena kraljevska vilica — napada kralja na e8 i damu na a8."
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
        )
    )
}
