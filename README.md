# Chess-SH1 za Android (v2.5.0)

Kompletna, moderna **Chess-SH1** Android aplikacija izrađena u **Kotlinu** i **Jetpack Compose (Material 3)** — na **8 jezika** (hrvatski, engleski, njemački, francuski, talijanski, ruski, kineski, hindi), s ugrađenim **Stockfish 19** (ARM64) engineom, **6 dizajna figura**, **proširenom knjigom otvaranja + 37 sinkroniziranih GM partija** i **online igranjem na Lichess.org**!

## Što je novo u v2.5.0
- **Vraćanje i igranje drugog poteza u AI i Analiza modu** — nakon povratka gumbom `Nazad` (ili klikom na raniji potez u popisu), možete odmah odabrati i odigrati **drugu figuru ili drugi potez** (tapom, povlačenjem ili klikom na *book move*), uz prikaz legalnih točaka izravno na povijesnoj poziciji
- **Ispravak gumba `Poništi` dok gledate povijest** — vraća ploču točno na odabranu poziciju (umjesto brisanja zadnjeg poteza s kraja partije) i odmah nastavlja igru bez potrebe za pokretanjem nove partije
- **Proširena baza velemajstorskih (GM) partija na 37 provjerenih klasika** (dodano 17 novih partija: Steinitz, Capablanca, Kasparov–Karpov, Kasparov–Short, Morphy, Légalov mat, Réti–Tartakower, Lasker–Bauer, Carlsen–Caruana, Fischer–Petrosian, Rubinstein, Alekhine, Botvinnik, Kramnik–Topalov, Ding–Nepomniachtchi, Karpov–Topalov)

## Što je novo u v2.4.0
- **Ispravak plutajućih figura pri povlačenju** (jedinstveni `pointerInput(Unit)` handler uz zajamčeno čišćenje u `finally`)
- **Poništavanje poteza (`Poništi`) u AI modu** — jasni gumb u donjoj traci koji radi i dok AI razmišlja ili nakon završetka partije
- **Sinkronizirana GM baza s igranim otvaranjem** (klasične GM partije automatski poredane prema igranom otvaranju / istoj poziciji uz brze filter gumbe)
- **Proširena knjiga otvaranja (100+ ECO linija)** i bolja PGN podrška (zalijepljeni rezultati `O-O1-0`, simboli ocjene, lokalne oznake figura `S/L/T/D`, otvaranje GM partija od prvog poteza)
- **Prirodniji akustični drveni zvukovi** (tvrdo drvo na drvenoj ploči, bez elektronskih tonova)
- **Duži Splash Screen (~2,9 s)** s animacijom i zvukom slaganja figura na ploču

## Što je novo od v2.3.0
- **Preimenovano u `Chess-SH1`** + **animacija pokretanja sa šahovskim motivom**
- **Knjiga otvaranja (ECO) i baza velemajstorskih (GM) partija** u AI i Analiza modu — prikaz naziva otvaranja, klikabilni prijedlozi book poteza, **mala knjižica 📖** kao pop-up iznad odigranih book poteza
- **Neograničeni Pre-Move (Pred potez)** sa strelicama i brojevima redoslijeda (`1`, `2`, `3`...) u offline AI i online Lichess modu
- **Popravak učitavanja FEN/PGN iz međuspremnika** (Android `ClipboardManager` gumbi *Zalijepi i učitaj*, otpornost na BOM/NBSP/pametne navodnike/crtice, inline greške) i **poboljšano držanje tipki `Nazad` / `Naprijed`**
- **Prirodni drveni zvukovi** (višeslojni udarac drva, dvostruki zvuk uzimanja, rošada, klizanje po ploči, zvuk pred poteza i book poteza)
- **8 jezika u Postavkama** uz trenutno prebacivanje bez ponovnog pokretanja
- **32 taktičke zagonetke** (filteri u 5 razina: *Lako*, *Srednje*, *Teško*, *Vrlo teško*, *Super teško*)

## Što je novo od v2.2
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