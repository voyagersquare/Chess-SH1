# Šah za Android (Chess-SH1)

Kompletna, moderna **Šah** Android aplikacija izrađena u **Kotlinu** i **Jetpack Compose (Material 3)** — potpuno na hrvatskom jeziku i 100% funkcionalna offline.

## Značajke

### Pravila i FIDE točnost
- Svi legalni potezi za pješaka, skakača, lovca, topa, kraljicu i kralja
- Posebni potezi: **rošada** (`O-O`, `O-O-O`), **en passant** i **promocija pješaka** (dama, top, lovac, skakač)
- Detekcija **šaha**, **šah-mata** i **svih uvjeta remija**:
  - Pat
  - Nedovoljan materijal (K vs K, K+B vs K, K+N vs K, istobojni lovci)
  - Trostruko ponavljanje pozicije (automatski / zahtjev)
  - Pravilo 50 poteza (zahtjev) i 75 poteza (automatski remi)
  - Dogovoreni remi i predaja

### Načini igre i varijante
- **Protiv računala (AI)** — igraj kao bijeli, crni ili nasumično
- **Dva igrača** na jednom uređaju (uz opciju automatskog okretanja ploče)
- **Slobodna ploča / Analiza** s uvozom i izvozom **FEN / PGN** zapisa
- **Varijante šaha**:
  - **Klasični šah**
  - **Šah960 (Fischer Random)** s punih 960 Scharnagl pozicija i ispravnom Šah960 rošadom
  - **Kralj brda (King of the Hill)** — pobjeda dolaskom kralja na `d4`, `e4`, `d5` ili `e5`
  - **Tri šaha (Three-Check)** — pobjeda s 3 zadana šaha
- **Taktičke zagonetke** — 18 provjerenih zadataka (mat u 1, mat u 2, vilica, otkriveni dvostruki šah, promocija) sa savjetima i praćenjem niza

### 5 razina težine AI motora
1. **Početnik (~400 ELO)**
2. **Lako (~800 ELO)**
3. **Srednje (~1200 ELO)**
4. **Teško (~1550 ELO)**
5. **Majstor (~1850 ELO)**

Ugrađeni motor koristi iterativno produbljivanje, alpha-beta pretragu, quiescence pretragu, transpozicijsku tablicu, MVV-LVA sortiranje, killer poteze, knjigu otvaranja i evaluaciju prilagođenu varijanti.

### Šahovski sat i dodatci
- Vremenske kontrole s Fischerovim dodatkom: Bez sata, **Bullet** (`1+0`, `2+1`), **Blitz** (`3+0`, `3+2`, `5+0`), **Rapid** (`10+0`, `15+10`), **Klasični** (`30+0`, `60+0`)
- Traka procjene pozicije (evaluation bar) i savjet najboljeg poteza
- Klikabilni zapis poteza (SAN notacija) za pregled povijesti partije
- 4 teme ploče (Klasično drvo, Turnirsko zelena, Kraljevsko plava, Tamni škriljevac)
- Proceduralni zvučni efekti i haptička povratna informacija
- Automatsko spremanje nedovršene partije, statistika i ugrađeni vodič kroz pravila šaha

## Pokretanje i testiranje

```bash
# Pokreni unit testove (Perft, varijante, AI, zagonetke)
gradle testDebugUnitTest

# Izgradi debug APK
gradle assembleDebug
```

Izgrađeni APK nalazi se u `app/build/outputs/apk/debug/app-debug.apk`.