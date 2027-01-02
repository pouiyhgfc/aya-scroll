# Aya scroll: uitgebreide uitleg

[← Terug](../README.md)

Scrollen door korte Koranverzen in plaats van door social media, om Arabisch te leren lezen. Android-app voor eigen gebruik, in het Engels.

<img src="scherm.png" width="280" alt="Een vers in de app, met de knoppen om aan te geven of het makkelijk of moeilijk was">

**Stand (versie 1.4, 2 januari 2027):** gebouwd en getest in een browser met een nagebootste telefoon. Versie 1.4 is nog niet op een echte telefoon getest.

## Wat kan het
- De hele Koran, één kort stuk per scherm; lange verzen zijn geknipt
- Medina-schrift met duidelijke harakat
- Engelse vertaling, en bij een deel van de verzen een noot of korte uitleg
- Je geeft aan of een vers makkelijk of moeilijk was, en de app past zich daarop aan
- Recitatie van Yasser Al-Dosari, waarbij het woord dat klinkt oplicht
- Alle recitatie op je telefoon bewaren (1,5 GB). Staat alles erop, dan gebruikt de app alleen dat en start een vers meteen

## Installeren
1. Open `Aya-scroll.apk` op je telefoon en sta installeren toe als Android erom vraagt.
2. Had je al een versie? Installeer eroverheen. Verwijder de oude niet, want dan ben je je voortgang en opgeslagen verzen kwijt.
3. Recitatie zonder internet: open **Options** en tik op de knop achter **All recitation offline**.

## Problemen
- **"Phone is full":** de app stopt met downloaden als er minder dan 200 MB vrij is. Maak ruimte en tik opnieuw.
- **"No internet, waiting":** de download gaat vanzelf verder en stopt pas na tien minuten zonder internet.

## Privacy
Je voortgang blijft op je telefoon. De app haalt alleen recitatie op bij EveryAyah.com en woordbetekenis en timing bij Quran.com. Staat alle recitatie op je telefoon, dan gaat hij alleen nog het internet op als je op een woord tikt voor de betekenis.

## Bronnen en voorwaarden
- Arabische tekst en lettertype: King Fahd Complex (Medina), via Quran.ws
- Vertaling: Rowwad Translation Center, QuranEnc.com, versie 1.0.22
- Recitatie: Yasser Al-Dosari, via EveryAyah.com
- Timing zonder internet: QuranLab, CC BY 4.0. Woordbetekenis en timing met internet: Quran.com, hooguit een week bewaard
- De uitleg is samengevat door Claude (AI) en niet door een geleerde nagekeken

**De Android-app staat hier niet als download en is niet om te delen.** Voor het verspreiden van de recitatie en de gegevens van Quran.com is geen toestemming. Voor anderen is de versie in [`web/`](../web).

## Zelf bouwen
Zie [techniek.md](techniek.md), ook voor de webversie in `web/` en de tests.
