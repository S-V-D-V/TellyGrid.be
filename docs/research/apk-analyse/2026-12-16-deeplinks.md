# Deeplinks uit de APK's van VRT MAX, VTM GO en Play (16 december 2026)

Gemeten met androguard op de echte APK's. De scripts staan in deze map:
- `filters.py` geeft alle `VIEW`-intent-filters en de `LEANBACK_LAUNCHER`-entries.
- `deep.py` vertaalt resource-ID's naar hun waarde en zoekt in de dex-strings.

De hashes staan in `apk-sha256.txt`.

**Herkomst:** Mistral haalde de bestanden via de ingebouwde Orca-browser van APKMirror en Uptodown. Gewone downloads werden geblokkeerd door de lokale DNS-filter of door Cloudflare. Gemini weigerde die blokkades te omzeilen en leverde niets op. Mistral en Claude analyseerden onafhankelijk van elkaar. Claude miste eerst `<activity-alias>`-filters, en Mistral had die wel. De scripts lezen nu ook aliassen, en de tabel hieronder is opnieuw gemeten. Het volledige rapport van Mistral staat in `mistral-rapport.md`.

| App | Pakket, versie | TV-launcher | Wat de app aanneemt (`ACTION_VIEW`) | Gevolg |
|---|---|---|---|---|
| VRT MAX | `be.vrt.vrtnu` 3.19.2-tv | ja | `https://www.vrt.be` met o.a. `/vrtmax/livestream/.*`, `/vrtmax/kanalen/.*`, `/vrtmax/tv-gids/.*`, `autoVerify=true` | **Bewezen:** `https://www.vrt.be/vrtmax/livestream/video/{vrt1,vrt-canvas,ketnet}/` opent in de app |
| VTM GO | `be.vmma.vtm.zenderapp` 28.261130 | ja | `vtmgo://*`, `lfvp-vtmgo://*`, `https://link.vtmgo.be/vtmgo*` (`autoVerify`) | Er is een linkvorm, maar het pad voor live is afgeleid. Strings: `live-kijken`, `/live/play`, `/live/tv-guide`. Te testen: `vtmgo://live/<channelSeoKey>` (Mistral vond de interne route `lfvp-vtmgo://live` en `Live(channelSeoKey=…)`), `https://link.vtmgo.be/vtmgo/live-kijken/vtm` en `vtmgo://live-kijken/vtm`. |
| Play (TV) | `be.goplay.app.tv` 2.2.19 | ja | `https://www.goplay.be/*` (`autoVerify`, `ConsentActivity`) | Een `goplay.be`-link opent de app. De slug is afgeleid: strings `play4`…`play7`, `live`, `livestream`. Te testen: `https://www.goplay.be/live-kijken/play4`. |
| Play (gsm/tablet) | `be.goplay.app` 4.3.4 | **nee** | via `activity-alias` `DeepLinkMainActivity`: `http(s)://{play.tv, www.play.tv, app.play.tv, goplay.be, www.goplay.be}/*` (`autoVerify`) | **Bewezen:** `https://www.play.tv/live-kijken/play` opent deze app. Maar deze build heeft geen TV-launcher, dus op een Android TV staat meestal `be.goplay.app.tv`. Op het toestel nagaan welke er staat: `adb shell pm list packages \| grep goplay`. |

## Android TV-integratie

VTM GO heeft `WRITE_EPG_DATA`/`READ_EPG_DATA` en `PreviewChannelHelper`. Het publiceert dus previewkanalen op Android TV. Die verschijnen in de `TvContract`-tabellen die TellyGrid op Home toont. VRT MAX (TV) en Play (TV) vragen die rechten niet.

## Te testen op het toestel

Zie `docs/dev/toesteltest.md`. Kort:

```sh
adb shell am start -a android.intent.action.VIEW -d "https://www.vrt.be/vrtmax/livestream/video/vrt1/" -p be.vrt.vrtnu
adb shell am start -a android.intent.action.VIEW -d "https://link.vtmgo.be/vtmgo/live-kijken/vtm" -p be.vmma.vtm.zenderapp
adb shell am start -a android.intent.action.VIEW -d "vtmgo://live/vtm" -p be.vmma.vtm.zenderapp
adb shell am start -a android.intent.action.VIEW -d "vtmgo://live-kijken/vtm" -p be.vmma.vtm.zenderapp
adb shell am start -a android.intent.action.VIEW -d "https://www.play.tv/live-kijken/play" -p be.goplay.app
adb shell am start -a android.intent.action.VIEW -d "https://www.goplay.be/live-kijken/play4" -p be.goplay.app.tv
adb shell dumpsys package be.goplay.app.tv | sed -n '/Activity Resolver Table/,/Receiver Resolver/p'
```
