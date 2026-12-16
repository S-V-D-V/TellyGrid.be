# Onderzoek: TellyGrid voor Vlaanderen (16 december 2026)

De ruwe Gemini-rapporten staan in [`gemini/`](gemini/). Dit document vat ze samen. Elk punt is **gemeten** (zelf gecontroleerd op 2026-12-16), **bron** (Gemini, met URL in het rapport) of **afgeleid**.

## Wat TellyGrid is

[lozza/TellyGrid](https://github.com/lozza/TellyGrid) is een Android TV / Google TV-app in Kotlin (Compose) voor het VK. **(gemeten)**

- Een tijdraster-tv-gids op basis van XMLTV. Die gids komt van een GitHub Action die iptv-org/epg draait tegen sky.com.
- Elke zender opent in de officiële app (BBC iPlayer, NOW, Pluto, discovery+), of via de Freeview-tuner op Philips-toestellen.
- Home-rijen uit de `PreviewPrograms`/`WatchNextPrograms` die geïnstalleerde apps publiceren via `TvContract`.
- Optionele vervanging van de Home-knop via een toegankelijkheidsdienst.

De repo heeft **geen licentie** (GitHub API: `license: null`). Forken of code kopiëren mag dus niet zonder toestemming van de auteur. **(gemeten)**

## Zenders (stand december 2026)

| Groep | Zenders | App (pakket) |
|---|---|---|
| VRT | VRT 1, VRT Canvas, Ketnet | VRT MAX (`be.vrt.vrtnu`) |
| DPG Media | VTM, VTM 2, VTM 3, VTM 4, VTM Gold | VTM GO (`be.vmma.vtm.zenderapp`) |
| Play Media (Telenet) | Play, Play Fictie, Play Actie, Play Reality, Play Crime | Play (`be.goplay.app`) |

- Play4 heet sinds oktober 2025 **Play**, Play5 heet **Play Fictie**, Play6 heet **Play Actie** en Play7 heet **Play Reality**. GoPlay werd **Play** (`play.tv`). **(gemeten:** de Telenet-kanaal-API geeft de nieuwe namen en `goplay.be` stuurt door naar `play.tv`**)**
- In december zendt Play Reality uit als "Play Kerst". **(gemeten)**
- De iptv-org-database gebruikt nog de oude ID's (`Play4.be`...). We houden die als sleutel. **(gemeten)**

## Gidsdata

| Bron | Dekking | Status |
|---|---|---|
| iptv-org/epg `telenet.tv` | alle 13 zenders, met afleveringen, genres en beelden | **werkt (gemeten):** 2 dagen, 13/13 zenders. Gemini meldt een vooruitblik van 14 dagen. |
| iptv-org/epg `vrt.be` | enkel VRT, met VRT MAX-links per aflevering | werkt (bron) |
| iptv-org/epg `play.tv` | enkel Play, met play.tv-links per aflevering | werkt (bron) |
| iptv-org/epg `vtm.be` | enkel VTM | stuk: een cookie uit 2021 en een DPG-toestemmingsmuur (bron) |
| iptv-org/epg `pickx.be` | alles | **stuk (gemeten: HTTP 403)**, issue #3304 |
| Betalende leveranciers | Bindinc (Benelux), Gracenote (levert Telenet), Plurimedia | enkel op offerte (bron) |

**Juridisch (bron, geen juridisch advies):** De gebruiksvoorwaarden van VRT verbieden scrapers uitdrukkelijk. **(gemeten:** de clausule staat op vrt.be**)** DPG verbiedt "screen scraping". Gidsdata vallen onder het databankenrecht (WER boek XI). Beschrijvingen, beelden en logo's zijn auteursrechtelijk of als merk beschermd. Voor een persoonlijke app of een hobbyproject is zelf de gids ophalen een grijze zone. Voor een publieke release is een licentie nodig (Bindinc of Gracenote) en schriftelijke toestemming voor logo's.

## Live tv en handoff naar de apps

- **Vlaanderen heeft geen gratis antenne-tv meer.** VRT stopte met DVB-T op 1 december 2018. TV Vlaanderen stopte met Antenne TV op 1 september 2024 (bron). De tunerroute van TellyGrid valt dus weg. Alles verloopt via apps.
- Elke app vereist een (gratis) login en is geo-geblokkeerd tot België. Live tv op Play werkt enkel in België (bron).
- Het Telenet TV-box draait RDK, geen Android TV. De app werkt er dus niet op. De Proximus V7/V7c-decoders draaien Android TV in de operatorversie, met een gesloten launcher (bron).

| App | Verified App Links | Live-URL per zender | Verwachting |
|---|---|---|---|
| VRT MAX | ja, `www.vrt.be` bevat `be.vrt.vrtnu` **(gemeten)** | `https://www.vrt.be/vrtmax/livestream/video/{vrt1,vrt-canvas,ketnet}/` → 200 **(gemeten)** | beste kans op een directe link naar de zender |
| Play | ja, `www.play.tv` bevat `be.goplay.app` **(gemeten)** | `https://www.play.tv/live-kijken/{play,play-fictie,play-actie,play-crime}` → 200. `play-reality` → 404 **(gemeten)** | goede kans |
| VTM GO | nee, `assetlinks.json` → 404 **(gemeten)** | `https://www.vtmgo.be/vtmgo/live-kijken/vtm` (bron) | vermoedelijk enkel het startscherm van de app (afgeleid) |

Of deze links echt de zender openen in de Android TV-versie van de app, en of de apps Preview/Watch Next-rijen publiceren, moet op een fysiek toestel getest worden. De `adb`-checklist staat in [het apps-rapport](gemini/2026-12-16-apps-en-toestellen.md#mandatory-physical-device-testing-checklist).

## Bruikbare referenties

- Kodi-add-ons van [github.com/add-ons](https://github.com/add-ons): `plugin.video.vrt.nu`, `plugin.video.vtm.go` en `plugin.video.play` documenteren API's, live-slugs en EPG.
- Home Assistant-gids met launch-URI's: `vrtnu://vrtnu`, `vtmgo://`.

## Voorstel voor de opzet

1. **Gids (beslist):** [open-epg.com `belgium.xml.gz`](https://www.open-epg.com/files/belgium.xml.gz), één keer per dag rond 20:00 CET, gefilterd tot onze zenders door `scripts/update-guide.sh`. Gemeten op 2026-12-16: 13/13 zenders, 1042 programma's, 2 dagen. Er zijn alleen titels en beschrijvingen, dus de Telenet-feed blijft de optie voor afleveringen, genres en beelden. Later kunnen we per aflevering verrijken met `vrt.be` en `play.tv` voor deeplinks. De opgehaalde gids publiceren we niet in een publieke repo of op een publieke URL.
2. **App:** een nieuwe Kotlin- en Compose for TV-app. We schrijven ze zelf, want upstream heeft geen licentie. Het ontwerp volgt TellyGrid: gids, handoff, Home-rijen. Zonder tuner.
3. **Handoff:** een tabel per zender: pakket, live-URL en terugval naar de app. Elke route krijgt een vlag "geverifieerd op toestel".
4. **Openstaand:** vraag lozza om een licentie (of om toestemming), kies een testtoestel, en beslis of de app persoonlijk blijft of publiek wordt. Die laatste keuze bepaalt de databron.
