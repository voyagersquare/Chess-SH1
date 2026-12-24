# Šah za Android (Chess-SH1) v2.2

Kompletna, moderna **Šah** Android aplikacija izrađena u **Kotlinu** i **Jetpack Compose (Material 3)** — potpuno na hrvatskom jeziku, s ugrađenim **Stockfish 19** (ARM64) engineom, **6 dizajna figura** i **online igranjem na Lichess.org**!

## Što je novo u v2.2
- **Ispravak pokretanja nove partije:** nakon predaje ili remija nova partija se odmah pokreće u svim modovima bez ponovnog pokretanja aplikacije
- **Ručno podešavanje vremena** dostupno je u svim offline modovima (uključujući Analizu) i u online modu (Lichess)
- **Svijetla (bijela) tema** za bolju čitljivost
- **Vodoravna traka procjene (Evaluation Bar)** ispod ploče i veća šahovska ploča
- **Kopiranje FEN-a** i **učitavanje PGN zapisa** izravno u Analizi
- **Pregled povijesti poteza (`Nazad` / `Naprijed`)** s **zadržavanjem tipke (press-and-hold)** za brzo listanje poteza — radi i nakon predaje, remija ili završetka partije (offline i online)

## Online igranje (v2.1+)
- **Lichess.org (službeni Board API, HTTPS/NDJSON)** — najveći besplatni šahovski server bez reklama:
  - Brza igra (seek: `10+0`, `15+10`, `15+15`, `30+0` ili ručno ≥ 8 min) za Klasični, Šah960, Kralj brda i Tri šaha
  - Izazivanje prijatelja po korisničkom imenu (podržava i **Blitz** `3+2`, `5+0` te bilo koje ručno vrijeme)
  - Testna partija protiv **Lichess cloud AI**
  - **Poštena igra:** tijekom online partije Stockfish savjeti, traka procjene i vraćanje poteza automatski su isključeni
- *(U aplikaciji je dokumentiran i **FICS — freechess.org**, klasični besplatni server koji omogućuje igru i kao gost.)*

## Značajke od v2.0
- **Pravi Stockfish 19 engine (ARM64 Universal, GPLv3)** preko UCI protokola:
  - Radi za **Klasični šah** i **Šah960 (Fischer Random)** (uključujući Chess960 UCI rošadu)
  - Podesiva snaga (`UCI_LimitStrength` / `UCI_Elo`) + neograničeni **Stockfish MAX (~3600+ ELO)**
  - Koristi **Stockfish 19** i za **savjete (hint)** te **traku procjene (eval bar)**
  - Automatski se prebacuje na ugrađeni Kotlin AI za varijante *Kralj brda* i *Tri šaha* ili uređaje izvan `arm64-v8a`
- **6 dizajna figura (vektorski prikaz visoke oštrine):**
  1. **Klasični Staunton**
  2. **Drvo i zlato**
  3. **Mramor i bronca**
  4. **Neon Cyber**
  5. **Moderni minimal** (potpuno nove geometrijske siluete)
  6. **Turnirski medaljoni** (gravirani simboli u kružnicama)

## 6 razina težine
1. **Početnik (~600)** — ugrađeni AI za učenje pravila
2. **Lako (1320 ELO)** — Stockfish 19
3. **Srednje (1650 ELO)** — Stockfish 19
4. **Teško (2100 ELO)** — Stockfish 19
5. **Majstor (2600 ELO)** — Stockfish 19
6. **Stockfish MAX (~3600+ ELO)** — Stockfish 19 bez ograničenja

## Ostale značajke
- Sva **FIDE pravila** (rošada, *en passant*, promocija, šah, mat, pat, nedovoljan materijal, trostruko ponavljanje, pravilo 50/75 poteza)
- **4 varijante:** Klasični šah, Šah960, Kralj brda, Tri šaha
- **Načini igre:** Protiv računala, 2 igrača na jednom uređaju, Slobodna ploča / Analiza (**FEN/PGN**)
- **Šahovski sat:** Bez sata, Bullet (`1+0`, `2+1`), Blitz (`3+0`, `3+2`, `5+0`), Rapid (`10+0`, `15+10`), Klasični (`30+0`, `60+0`) i **Ručno podešavanje** (`0–180 min + 0–60 s`)
- **18 provjerenih taktičkih zagonetki**, **4 teme ploče**, proceduralni zvuk, vibracija, statistika, automatsko spremanje partije i hrvatski vodič

## Izgradnja iz koda

```bash
# 1. Preuzmi službeni Stockfish 19 ARM64 binarni paket (GPLv3)
./scripts/download_stockfish.sh

# 2. Pokreni unit testove (19 testova: Perft, varijante, AI, zagonetke)
gradle testDebugUnitTest

# 3. Izgradi potpisani release APK
gradle assembleRelease
```

## Licenca
Ugrađeni binarni paket **Stockfish 19** distribuira se pod licencom **GPLv3** (https://github.com/official-stockfish/Stockfish).