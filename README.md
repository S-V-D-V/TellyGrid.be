# TellyGrid.be

TellyGrid.be is een Android TV- en Google TV-app met een tv-gids voor 13 Vlaamse zenders. Kies je een programma, dan opent de app de zender in VRT MAX, VTM GO of Play. De app speelt zelf geen streams af.

Dit is de Vlaamse variant van [lozza/TellyGrid](https://github.com/lozza/TellyGrid), een Britse gids-app. De Britse bronnen (BBC, Sky, Pluto, Freeview) zijn eruit. Home met de aanbevelingen van je apps, favorieten, herinneringen, zoeken, TiviMate en de Home-knop blijven.

## Status

- Alpha. De app is nog niet op een toestel getest.
- Elke build in GitHub Actions compileert de app en draait de unit tests. Die controleren de zenderlijst, de gidsparser, de zenderlinks en de filters.
- Of een zender echt opent in VRT MAX, VTM GO of Play, kan enkel een tv aantonen. Volg daarvoor [de toesteltest](docs/dev/toesteltest.md).
- GitHub Pages is nog niet ingesteld. Tot dan toont de app de gids die in de app zit. Die loopt tot 17 december 2026, daarna toont de app demodata.

## Zenders

| Nr. | Zender | App | Link die TellyGrid meestuurt |
|---|---|---|---|
| 1 | VTM | VTM GO | geen |
| 2 | VRT 1 | VRT MAX | www.vrt.be/vrtmax/livestream/video/vrt1/ |
| 3 | Play | Play | www.play.tv/live-kijken/play |
| 4 | VRT Canvas | VRT MAX | www.vrt.be/vrtmax/livestream/video/vrt-canvas/ |
| 5 | VTM 2 | VTM GO | geen |
| 6 | Play Fictie | Play | www.play.tv/live-kijken/play-fictie |
| 7 | VTM 3 | VTM GO | geen |
| 9 | VTM 4 | VTM GO | geen |
| 11 | Play Actie | Play | www.play.tv/live-kijken/play-actie |
| 12 | Ketnet | VRT MAX | www.vrt.be/vrtmax/livestream/video/ketnet/ |
| 14 | Play Crime | Play | www.play.tv/live-kijken/play-crime |
| 21 | Play Reality | Play | geen |
| 23 | VTM Gold | VTM GO | geen |

De nummers zijn die van Telenet. TellyGrid stuurt een link enkel naar een app die zegt dat ze die link kan openen. Anders opent de app op haar startscherm. Wat de tv-apps claimen, is gemeten in hun APK's:

- VRT MAX (`be.vrt.vrtnu`) claimt `https://www.vrt.be/vrtmax/livestream/`. De VRT-zenders openen dus vermoedelijk live.
- De tv-app van Play is `be.goplay.app.tv`. Die claimt `www.goplay.be` en niet `www.play.tv`. De Play-zenders openen dus vermoedelijk op het startscherm, tot een link op `www.goplay.be` op een toestel werkt.
- VTM GO (`be.vmma.vtm.zenderapp`) claimt `vtmgo://` en `https://link.vtmgo.be/vtmgo`, maar het formaat van een livelink is niet bekend. De VTM-zenders openen daarom de app zelf. play.tv heeft geen livepagina voor Play Reality.

## Gids

De gids komt van [open-epg.com](https://www.open-epg.com) en bevat titels, beschrijvingen en uren. open-epg laat één download per dag toe. Een tv haalt de gids daarom nooit rechtstreeks bij open-epg.

1. De workflow `.github/workflows/guide.yml` draait elke dag om 19:05 UTC (20:05 CET). Hij downloadt `belgium.xml.gz` één keer, filtert die met `scripts/filter-guide.py` tot de zenders in `epg/flanders.channels.xml`, en zet `guide.xml` op https://s-v-d-v.github.io/TellyGrid.be/guide.xml.
2. De app haalt de gids daar op en bewaart een kopie. Lukt dat niet, dan gebruikt ze de bewaarde kopie, daarna `app/src/main/assets/flanders-guide.xml`, en daarna demodata.

De workflow bewaart de download van vandaag in de Actions-cache. Start je de workflow een tweede keer op dezelfde dag, dan filtert hij die kopie opnieuw en downloadt hij niets.

Zo zet je de gids eenmalig aan, nadat de workflow op `main` staat:

1. Zet in **Settings → Pages** de bron op **GitHub Actions**.
2. Zet in het tabblad **Actions** de workflow **Update live guide** aan. GitHub schakelt geplande workflows in een fork standaard uit.
3. Start de workflow na 20:00 CET, of wacht op de geplande run.

Lokaal schrijft `scripts/update-guide.sh` de gids naar `build/guide.xml`, met hoogstens één download per dag. Gebruik `--force` niet zonder reden. Om de gids in de app te vernieuwen, kopieer je `build/guide.xml` naar `app/src/main/assets/flanders-guide.xml`. `scripts/update-channel-logos.py` haalt de zenderlogo's op die in `ChannelLogoCatalog.kt` staan.

## Bouwen

Je hebt lokaal geen Android SDK nodig. GitHub Actions bouwt en test de app:

```sh
gh workflow run "Android APK" --repo S-V-D-V/TellyGrid.be --ref vlaanderen-app
gh run list --repo S-V-D-V/TellyGrid.be --branch vlaanderen-app --limit 1
gh run watch <run-id> --repo S-V-D-V/TellyGrid.be --exit-status
gh run download <run-id> --repo S-V-D-V/TellyGrid.be --name TellyGrid-debug
```

Met JDK 17 en Android SDK 35 kan het ook lokaal: `./gradlew test assembleDebug`.

## Installeren met adb

1. Zet op de tv de ontwikkelaarsopties en netwerkfoutopsporing aan.
2. Verbind en installeer:

   ```sh
   adb connect <ip-van-de-tv>:5555
   adb install -r TellyGrid-debug.apk
   ```

3. Installeer VRT MAX, VTM GO en Play uit de Play Store en meld je in elke app aan.
4. Open TellyGrid. Wil je dat de Home-knop TellyGrid opent, zet dan **TellyGrid Home button override** aan bij Toegankelijkheid. Op Android 13 en later springt die schakelaar terug uit tot je dit uitvoert:

   ```sh
   adb shell appops set be.svdv.tellygrid ACCESS_RESTRICTED_SETTINGS allow
   ```

Faalt `adb install -r` met `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, dan is de nieuwe build met een andere debugsleutel ondertekend. Verwijder dan eerst de oude versie met `adb uninstall be.svdv.tellygrid`. Je instellingen gaan daarbij verloren.

De app heeft `be.svdv.tellygrid` als application id. Ze kan dus naast de Britse TellyGrid staan.

## Licentie en rechten

- Upstream lozza/TellyGrid heeft geen licentie. GitHub laat forken toe, maar de code hergebruiken of verspreiden mag niet zonder toestemming van de auteur. Verspreid geen APK's publiek zolang dat niet geregeld is.
- De rechten op de gidsgegevens en de zenderlogo's zijn niet geregeld. Deze repository is publiek. De gids in de app, de logo's en de gids op GitHub Pages zijn dus voor iedereen zichtbaar.

## Meer lezen

- [Onderzoek naar zenders, gidsbronnen en apps](docs/research/2026-12-16-onderzoek.md)
- [Toesteltest met adb](docs/dev/toesteltest.md)
- `docs/TECHNICAL.md` en `docs/HANDOFF-2026-09-27.md` beschrijven de Britse app van upstream.
