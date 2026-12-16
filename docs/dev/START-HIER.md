# Start hier (stand: 17 december 2026, nacht)

Doel: een Vlaamse tv-gids (VRT, VTM, Play) op de Android TV. Vanuit de gids open je een zender in VRT MAX, VTM GO of Play. CleanYourTV blijft de launcher.

## Kort

- **Aanbeveling: de CleanYourTV-add-on "Vlaamse TV-gids"** (spoor B). Waarom staat in [beslissing-basis.md](beslissing-basis.md).
- Er zijn twee werkende prototypes, allebei groen in CI. Ze zijn nog niet op een tv getest.
- Alles staat samen op branch **`integratie`**. `main` van de fork is nog ongewijzigd upstream.

## Branches op https://github.com/S-V-D-V/TellyGrid.be

| Branch | Inhoud | CI |
|---|---|---|
| `vlaanderen` | onderzoek, ontwerpen, gidsscript | n.v.t. |
| `vlaanderen-app` | **Spoor A**: TellyGrid-fork voor 13 Vlaamse zenders, VK-code verwijderd (`be.svdv.tellygrid`) | groen, artefact `TellyGrid-debug` |
| `cyt-addon` | **Spoor B**: CleanYourTV-add-on op basis van TV Hub (MIT), map `addon/` (`be.svdv.tvgids`) | groen, artefact `vlaamse-tv-gids-debug` |
| `integratie` | A + B + docs, en de Pages-workflow publiceert `guide.xml` en `flanders.m3u` | zie Actions |

## Vandaag te doen (in volgorde)

1. **Kies.** B (aanbevolen), A, of allebei proberen.
2. **APK ophalen:**
   ```sh
   gh run download --repo S-V-D-V/TellyGrid.be -n vlaamse-tv-gids-debug   # add-on
   gh run download --repo S-V-D-V/TellyGrid.be -n TellyGrid-debug         # TellyGrid-fork
   ```
3. **Installeren op de tv:**
   ```sh
   adb connect <tv-ip>
   adb install -r app-debug.apk
   ```
   Daarna Home openen in CleanYourTV. Die vraagt één keer of de kaart "Vlaamse TV-gids" getoond mag worden. Zie `addon/README.md`.
4. **Deeplinks testen:** de commando's staan in `addon/README.md` ("Testen op een tv met adb") en `docs/dev/toesteltest.md`. Kijk eerst welke Play-app er staat:
   ```sh
   adb shell pm list packages | grep -E "vrtnu|vtm|goplay"
   ```
5. **Gids online zetten.** De app werkt pas met live gidsdata als GitHub Pages draait.
   - `integratie` in `main` mergen (PR in de eigen fork).
   - Settings → Pages → Source: **GitHub Actions**.
   - Actions → "Update live guide" inschakelen (geplande workflows staan in een fork standaard uit).
   - Daarna draait de workflow elke dag om 20:05 CET. Hij haalt open-epg één keer op en publiceert `https://s-v-d-v.github.io/TellyGrid.be/guide.xml` en `/flanders.m3u`.
   - Start hem niet handmatig op een dag waarop open-epg al gedownload is.
6. **Licentie.** Voor spoor A het bericht aan lozza versturen: [licentie-aanvraag.md](licentie-aanvraag.md). Spoor B heeft dit niet nodig (MIT).

## Wat bewezen is en wat niet

| | Status |
|---|---|
| Gidsdata open-epg: 13/13 zenders, 2 dagen | gemeten |
| GitHub Pages als snelste host (Fastly Brussel, ~0,14 s) | gemeten |
| VRT MAX (TV) neemt `https://www.vrt.be/vrtmax/livestream/...` aan | bewezen uit het APK-manifest |
| Play gsm-app neemt `play.tv`-links aan, de Play TV-app `goplay.be` | bewezen uit het manifest. De slugs voor de TV-app zijn afgeleid |
| VTM GO live-link | onbekend. Opent nu het startscherm van VTM GO. Te testen: `vtmgo://live/<seo-key>` |
| Of een link echt de live zender start (login, profielkeuze) | **enkel op de tv te bewijzen** |
| CleanYourTV-kaart in de dock | enkel op de tv te bewijzen |

## Documenten

- Onderzoek: [../research/2026-12-16-onderzoek.md](../research/2026-12-16-onderzoek.md), Gemini-rapporten in [../research/gemini/](../research/gemini/), deeplinks in [../research/apk-analyse/2026-12-16-deeplinks.md](../research/apk-analyse/2026-12-16-deeplinks.md)
- Ontwerpen: [ontwerp-cleanyourtv-addon.md](ontwerp-cleanyourtv-addon.md), [ontwerp-vlaanderen.md](ontwerp-vlaanderen.md)
- Codekaart TellyGrid: [upstream-codemap.md](upstream-codemap.md)

## Bekende open punten

- De gebundelde gids in spoor A verloopt op 17 december rond 16:35 UTC. Daarna toont de app demorijen tot Pages draait. De add-on toont zonder Pages wel de zenders, maar een lege gids.
- Spoor A: de UI is nog Engelstalig, en Home toont nog de tegels "MOVIES/SPORT". Spoor B is in het Nederlands.
- De rechten op gidsdata en logo's zijn niet geregeld. De fork is publiek, dus deel de APK's niet breed.
- Debug-builds van CI hebben een gecachete sleutel (spoor B) of een wisselende sleutel (spoor A). Als `adb install -r` weigert: eerst `adb uninstall`.
