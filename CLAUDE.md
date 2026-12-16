# TellyGrid.be

Vlaamse variant van [TellyGrid](https://github.com/lozza/TellyGrid): een Android TV / Google TV-app met een tv-gids (tijdraster) voor VRT, VTM en Play, die elke zender opent in de officiële app (VRT MAX, VTM GO, Play). De app levert zelf geen streams.

Deze repo is een fork: `origin` = https://github.com/S-V-D-V/TellyGrid.be, `upstream` = https://github.com/lozza/TellyGrid. Twee sporen: de TellyGrid-fork (`app/`, branch `vlaanderen-app`) en de CleanYourTV-add-on "Vlaamse TV-gids" (`addon/`, op basis van TV Hub, MIT, branch `cyt-addon`). Alles samen staat op `integratie`. De aanbeveling is de add-on, want Steve gebruikt CleanYourTV als launcher.

Start bij `docs/dev/START-HIER.md`.

## Werkwijze

- Gebruik pstack (`pstack:poteto-mode` als ingang). Onderzoek gaat naar Gemini (agy), zie `~/.claude/pstack-models.md`.
- De pstack-runner beperkt agy tot `view_file`, dus zonder web, en kent Mistral niet. Voor onderzoek met volledige toegang: `ask-gemini [-C map] [-o uit.md] "prompt"` en `ask-mistral [-C map] [-o uit.md] "prompt"` (in `~/.local/bin`).
- Onderzoeksverslagen staan in `docs/research/`, ontwikkelnotities in `docs/dev/`.
- Lokaal staat geen Android SDK, en Steve wil die niet laten installeren. Bouwen en testen gebeurt in GitHub Actions: `Android APK` (app/) en `Add-on APK` (addon/), via `gh workflow run <naam> --repo S-V-D-V/TellyGrid.be --ref <branch>`.
- Deeplinks van de apps: zie `docs/research/apk-analyse/2026-12-16-deeplinks.md`. Analyseer APK's met de scripts in die map. Die lezen ook `<activity-alias>`.

## Belangrijke feiten

- Upstream heeft **geen licentie**. GitHub laat forken toe, maar hergebruik en verspreiding van de code zijn niet toegestaan. Er ligt een conceptbericht aan de auteur klaar in `docs/dev/licentie-aanvraag.md`. Verspreid geen APK's publiek voor dat geregeld is.
- Gidsdata komt van https://www.open-epg.com/files/belgium.xml.gz (2 dagen, minstens 2× per dag vernieuwd). Afspraak met open-epg: **hoogstens één download per dag**, rond 20:00 CET, limiet 20 per bestand per dag. Een TV mag open-epg nooit rechtstreeks aanspreken. De gefilterde gids wordt één keer per dag door een GitHub Action naar GitHub Pages gezet, en de app haalt hem daar.
- `scripts/update-guide.sh` dwingt lokaal één download per dag af met `build/belgium.xml.gz.date`. Gebruik `--force` niet zonder reden.
- open-epg levert alleen titel, beschrijving, uren en zenderlogo. Er zijn geen afleveringsnummers, genres of beelden. Play4–7 heten sinds okt. 2025 Play, Play Fictie, Play Actie en Play Reality. Play Kerst (december) dubbelt Play Reality.
- In Vlaanderen bestaat geen gratis antenne-tv (DVB-T) meer. De tunerroute van upstream heeft hier geen nut.
- De rechten op gidsdata, logo's en beelden zijn niet geregeld.

## Bouwen

- Gids lokaal: `scripts/update-guide.sh` → `build/guide.xml`, gefilterd tot de zenders in `epg/flanders.channels.xml`. Het script faalt als een zender geen programma's heeft.
- App/add-on: `gh workflow run "Android APK"` of `"Add-on APK"` op de gewenste branch, daarna `gh run download --repo S-V-D-V/TellyGrid.be -n TellyGrid-debug` of `-n vlaamse-tv-gids-debug`.
- Zenderlijst van de add-on: `addon/lineup/flanders.tsv` → `addon/lineup/make_m3u.py` → `flanders.m3u`. CI faalt bij afwijking.
