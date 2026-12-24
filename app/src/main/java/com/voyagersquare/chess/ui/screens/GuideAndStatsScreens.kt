package com.voyagersquare.chess.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyagersquare.chess.engine.ChessPuzzles
import com.voyagersquare.chess.model.GameStats
import com.voyagersquare.chess.ui.theme.DangerRed
import com.voyagersquare.chess.ui.theme.GoldAccent
import com.voyagersquare.chess.ui.theme.IvoryText
import com.voyagersquare.chess.ui.theme.MutedText
import com.voyagersquare.chess.ui.theme.ObsidianBg
import com.voyagersquare.chess.ui.theme.SurfaceBorder
import com.voyagersquare.chess.ui.theme.SurfaceCard
import com.voyagersquare.chess.ui.theme.WinGreen

@Composable
fun GuideScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val s = com.voyagersquare.chess.i18n.LocalStrings.current
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back, tint = IvoryText)
            }
            Text(s.guideHeader, color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GuideCard(
                title = "🎯 Cilj igre",
                body = "Šah se igra na ploči od 64 polja (8×8). Cilj je matirati protivničkog kralja — tj. napasti ga (šah) tako da nema nijednog legalnog poteza kojim bi se obranio, blokirao napad ili pojeo napadača."
            )
            GuideCard(
                title = "♟ Figure i njihovo kretanje",
                body = "• Pješak (1 bod): Ide 1 polje naprijed (2 na prvom potezu), jede dijagonalno.\n" +
                    "• Skakač (3 boda): Skače u obliku slova L i jedini može preskakati druge figure.\n" +
                    "• Lovac (3 boda): Kreće se dijagonalno na poljima iste boje.\n" +
                    "• Top (5 bodova): Kreće se ravno po redovima i linijama.\n" +
                    "• Kraljica (9 bodova): Najjača figura — spaja kretanje topa i lovca.\n" +
                    "• Kralj: Kreće se po 1 polje u svim smjerovima. Ne smije stati u šah!"
            )
            GuideCard(
                title = "✨ Posebni potezi (FIDE)",
                body = "• Rošada (O-O / O-O-O): Jedini potez u kojem se istovremeno pomiču kralj i top. Dopuštena je ako se nisu pomicali, polja između su prazna, a kralj nije u šahu niti prelazi napadnuto polje.\n" +
                    "• En passant ('u prolazu'): Ako protivnički pješak skoči 2 polja pored tvog pješaka, možeš ga odmah na sljedećem potezu pojesti dijagonalno kao da je stao samo 1 polje.\n" +
                    "• Promocija pješaka: Kada pješak stigne do zadnjeg reda, pretvara se u kraljicu, topa, lovca ili skakača."
            )
            GuideCard(
                title = "½ Uvjeti remija (neriješeno)",
                body = "• Pat: Igrač na potezu nema legalnih poteza, a nije u šahu.\n" +
                    "• Nedovoljan materijal: Npr. kralj protiv kralja, ili kralj + lovac/skakač protiv kralja.\n" +
                    "• Trostruko ponavljanje: Ista pozicija se ponovi 3 puta.\n" +
                    "• Pravilo 50 / 75 poteza: 50 poteza bez pomicanja pješaka i bez uzimanja daje pravo na zahtjev za remi (75 poteza = automatski remi).\n" +
                    "• Dogovoreni remi: Oba igrača se slože na neriješeno."
            )
            GuideCard(
                title = "⏱ Vremenske kontrole (šahovski sat)",
                body = "• Bullet (1+0, 2+1): Ispod 3 minute — munjeviti refleksi.\n" +
                    "• Blitz (3+0, 3+2, 5+0): 3 do 10 minuta — brza taktika.\n" +
                    "• Rapid (10+0, 15+10): 10 do 60 minuta — balans brzine i strategije.\n" +
                    "• Klasični (30+0, 60+0): Duge partije za duboko računanje.\n" +
                    "Drugi broj (npr. +2 u 3+2) je Fischerov dodatak u sekundama nakon svakog poteza."
            )
            GuideCard(
                title = "🎲 Varijante uključene u aplikaciju",
                body = "• Klasični šah: Standardna FIDE pravila.\n" +
                    "• Šah960 (Fischer Random): 960 različitih nasumičnih početnih pozicija zadnjeg reda!\n" +
                    "• Kralj brda: Pobijedi šah-matom ili dovedi svog kralja na d4, e4, d5 ili e5.\n" +
                    "• Tri šaha: Pobjeđuje tko prvi zada 3 šaha protivničkom kralju."
            )
            GuideCard(
                title = "🐟 Stockfish 19 & dizajn figura",
                body = "Za Klasični šah i Šah960 u aplikaciju je ugrađen pravi Stockfish 19 (ARM64, GPLv3) — najjači šahovski engine na svijetu! Možeš birati snagu od Početnika (~600) i Stockfisha 1320–2600 ELO pa sve do Stockfish MAX (~3600+ ELO).\n" +
                    "Za Kralj brda i Tri šaha automatski se koristi prilagođeni ugrađeni AI motor.\n\n" +
                    "U Postavkama možeš birati između 4 teme ploče i 6 dizajna figura (Klasični Staunton, Drvo i zlato, Mramor i bronca, Neon Cyber, Moderni minimal i Turnirski medaljoni)."
            )
            GuideCard(
                title = "🌐 Online igranje (Lichess.org & FICS)",
                body = "Aplikacija koristi službeni Lichess.org Board API — potpuno besplatni server bez reklama s milijunima igrača.\n" +
                    "• Izradi besplatni Lichess token s dozvolom 'board:play' jednim dodirom iz aplikacije.\n" +
                    "• Podržava brzu igru (10+0, 15+10, 15+15, 30+0), izazivanje prijatelja (uključujući Blitz!) i testnu igru protiv Lichess AI.\n" +
                    "• Tijekom online partije Stockfish savjeti i traka procjene su automatski isključeni radi poštene igre.\n\n" +
                    "Drugi poznati besplatni server je FICS (freechess.org) koji dopušta igru i kao gost bez registracije preko telnet protokola."
            )
            GuideCard(
                title = "🌍 Ostale poznate svjetske varijante",
                body = "Na velikim portalima (Lichess, Chess.com) još postoje i:\n" +
                    "• Crazyhouse: Pojedene figure možeš vraćati na ploču.\n" +
                    "• Atomic: Svako uzimanje stvara eksploziju oko polja.\n" +
                    "• Antichess: Cilj je izgubiti sve svoje figure.\n" +
                    "• Horde: Bijeli ima čak 36 pješaka protiv klasične crne vojske.\n" +
                    "• Racing Kings: Oba kralja se utrkuju do 8. reda bez šaha."
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun GuideCard(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceCard)
            .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Text(title, color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(6.dp))
        Text(body, color = IvoryText.copy(alpha = 0.92f), fontSize = 13.sp, lineHeight = 19.sp)
    }
}

@Composable
fun StatsScreen(
    stats: GameStats,
    solvedCount: Int,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    val total = stats.totalGames
    val winRate = if (total > 0) (stats.wins * 100f / total) else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Natrag", tint = IvoryText)
            }
            Text("Statistika", color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        }

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCard)
                .border(1.dp, SurfaceBorder, RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Text("Partije protiv računala", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BigStat("Ukupno", total.toString(), IvoryText)
                BigStat("Pobjede", stats.wins.toString(), WinGreen)
                BigStat("Remi", stats.draws.toString(), GoldAccent)
                BigStat("Porazi", stats.losses.toString(), DangerRed)
            }
            Spacer(Modifier.height(16.dp))
            Text("Postotak pobjeda: ${String.format("%.1f", winRate)}%", color = MutedText, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (winRate / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = WinGreen,
                trackColor = Color(0xFFE4E0D8)
            )
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCard)
                .border(1.dp, SurfaceBorder, RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Text("Taktičke zagonetke", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BigStat("Riješeno", "$solvedCount/${ChessPuzzles.ALL.size}", WinGreen)
                BigStat("Trenutni niz", stats.puzzleStreak.toString(), IvoryText)
                BigStat("Najbolji niz", stats.bestPuzzleStreak.toString(), GoldAccent)
            }
            Spacer(Modifier.height(14.dp))
            val puzzleProgress = (solvedCount.toFloat() / ChessPuzzles.ALL.size.coerceAtLeast(1)).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { puzzleProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = GoldAccent,
                trackColor = Color(0xFFE4E0D8)
            )
        }

        Spacer(Modifier.weight(1f))

        OutlinedButton(
            onClick = onReset,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Poništi svu statistiku", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun BigStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
        Spacer(Modifier.height(2.dp))
        Text(label, color = MutedText, fontSize = 11.sp)
    }
}
