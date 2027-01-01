# Aya scroll: techniek

| Map | Wat |
|---|---|
| `app/` | De Android-app voor eigen gebruik (`nl.ltc.ayascroll`), met recitatie zonder internet |
| `web/` | De webversie voor anderen, zonder recitatie en woordbetekenis |
| `tests/` | Tests voor het downloaden en het afspelen |

## Hoe de app werkt
- `app/src/main/assets/www/index.html` is het hele scherm, inclusief het algoritme. In `c/` staan de verzen, in `items.json` de stukjes waarin lange verzen zijn geknipt.
- `MainActivity.java` toont die pagina, bewaart je voortgang en haalt woordbetekenis en timing op.
- `Store.java` en `Offline.java` halen de recitatie op (1,5 GB) en bewaren die op de telefoon. Dat gaat in stukken van 8 MB uit één groot bestand. `assets/pakket.bin` zegt waar elk vers in dat bestand staat.

## Bouwen
Nodig: Linux, Java 17, Gradle en Python 3. Geen Android SDK.

1. Zet `sleutel.p12` en `wachtwoord.txt` in deze map. Ze zitten in `Aya-scroll-broncode-en-sleutel.zip` en horen **nooit** op GitHub.
2. Verhoog bij een update `versionCode` in `app/src/main/AndroidManifest.xml`.
3. Draai `./build.sh`. De app staat daarna in `build/aya-scroll.apk`.

Alleen met dezelfde sleutel kan een nieuwe versie over de oude heen, met behoud van voortgang en opgeslagen verzen.

## Tests
- `tests/afspelen.py`: hoe snel een vers begint te spelen, ook zonder internet (Python met Playwright).
- `tests/nl/ltc/ayascroll/T.java`: downloaden met onderbrekingen. Vraagt de recitatie als `-Dmp3=map` en `-Dzip=bestand`.
- `app/src/test/`: test van de Android-code. Nog nooit geslaagd: Maven Central weigert steeds één hulpbestand (fout 429). De app is ook nog niet op een emulator getest.

De eerste twee stoppen met een fout als iets niet klopt.

## Bekende punten (techniek)
- Webversie: laden de verzen de eerste keer niet, dan helpt "Try again" niet en moet je de pagina verversen. In de Android-app is dit opgelost.
- Gegevens van Quran.com worden na een week gewist zodra je de app opent. Blijft de app langer dicht, dan staan ze tot die tijd nog op de telefoon.
- Het veld `z` in `c/` (waar een stukje begint) is deels berekend met de timing van Quran.com.
