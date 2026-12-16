# Toesteltest met adb

CI bewijst dat de app bouwt en dat de unit tests slagen. Deze test bewijst wat enkel een echte tv kan aantonen: of VRT MAX, VTM GO en Play de juiste zender openen, en of die apps rijen voor Home publiceren. De stappen volgen de checklist in [het apps-rapport](../research/gemini/2026-12-16-apps-en-toestellen.md#mandatory-physical-device-testing-checklist).

## Wat je nodig hebt

- Een Android TV of Google TV met Android 8 of later, zoals een Chromecast met Google TV, een Google TV Streamer, een Nvidia Shield of een tv van Sony of Philips. De Telenet TV-box draait geen Android TV en werkt dus niet.
- Een computer met `adb` op hetzelfde netwerk als de tv.
- `TellyGrid-debug.apk` uit de laatste groene run van de workflow **Android APK**.
- Een account voor VRT MAX, VTM GO en Play, en een Belgische internetverbinding. Play toont live tv enkel in België.

## 1. Installeren

```sh
adb connect <ip-van-de-tv>:5555
adb install -r TellyGrid-debug.apk
adb shell am start -n be.svdv.tellygrid/io.github.lozza.tellygrid.MainActivity
```

TellyGrid opent op Home. De regel onderaan Home toont waar de gids vandaan komt:

| Tekst | Bron |
|---|---|
| `Live listings` | GitHub Pages |
| `Saved listings` | de kopie van de laatste download, minder dan 30 minuten oud |
| `Saved listings — refresh unavailable` | die kopie, omdat GitHub Pages niet bereikbaar was |
| `Listings bundled with this build` | de gids in de app |
| `Listings unavailable — showing demo data` | demodata |

Faalt de installatie met `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, voer dan eerst `adb uninstall be.svdv.tellygrid` uit. Elke CI-build kan een andere debugsleutel hebben.

## 2. Aanmelden in de drie apps

1. Installeer VRT MAX, VTM GO en Play uit de Play Store.
2. Meld je in elke app aan en open er één keer een livezender.
3. Controleer de pakketnamen:

   ```sh
   adb shell pm list packages | grep -E 'be.vrt.vrtnu|be.vmma.vtm.zenderapp|be.goplay.app'
   ```

TellyGrid kent ook het oudere pakket `be.goplay.app.tv`. Staat Play onder een andere naam op de tv, noteer die dan.

## 3. Welke links de apps aanvaarden

Een `assetlinks.json` op de website bewijst niet dat de tv-versie van de app de link ook opent. Lees daarom de intentfilters van de app op het toestel zelf:

```sh
for pkg in be.vrt.vrtnu be.vmma.vtm.zenderapp be.goplay.app; do
  echo "== $pkg"
  adb shell pm get-app-links "$pkg"
  adb shell dumpsys package "$pkg" | sed -n '/Activity Resolver Table:/,/Receiver Resolver Table:/p'
done
```

`pm get-app-links` bestaat vanaf Android 12. Noteer per app:

- VRT MAX: verwerkt de app `www.vrt.be` met een pad onder `/vrtmax/livestream/`?
- Play: verwerkt de app `www.play.tv` met een pad onder `/live-kijken/`?
- VTM GO: welke schema's en hosts verwerkt de app? Kijk vooral naar `vtmgo://` en `www.vtmgo.be`.

## 4. Elke zender openen

Open elke zender twee keer vanuit de gids van TellyGrid: koud en warm. Kies een programma dat nu loopt en druk op OK.

- Koud: sluit eerst de app van de zender af met `adb shell am force-stop <pakket>`.
- Warm: open de zender opnieuw zonder de app af te sluiten.

Volg in een tweede venster welke activiteit start:

```sh
adb logcat -c
adb logcat | grep -E 'START u0|Displayed'
```

Noteer ook of een profielkeuze, een toestemmingsvenster of een reclame het afspelen onderbreekt.

| Nr. | Zender | Verwacht | Koud | Warm | Opmerking |
|---|---|---|---|---|---|
| 1 | VTM | VTM GO opent op het startscherm | | | |
| 2 | VRT 1 | VRT MAX speelt VRT 1 live | | | |
| 3 | Play | Play speelt Play live | | | |
| 4 | VRT Canvas | VRT MAX speelt VRT Canvas live | | | |
| 5 | VTM 2 | VTM GO opent op het startscherm | | | |
| 6 | Play Fictie | Play speelt Play Fictie live | | | |
| 7 | VTM 3 | VTM GO opent op het startscherm | | | |
| 9 | VTM 4 | VTM GO opent op het startscherm | | | |
| 11 | Play Actie | Play speelt Play Actie live | | | |
| 12 | Ketnet | VRT MAX speelt Ketnet live | | | |
| 14 | Play Crime | Play speelt Play Crime live | | | |
| 21 | Play Reality | Play opent op het startscherm | | | |
| 23 | VTM Gold | VTM GO opent op het startscherm | | | |

Opent een VRT- of Play-zender enkel het startscherm, test dan de link rechtstreeks. Dit is dezelfde intent die TellyGrid stuurt:

```sh
adb shell am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -p be.vrt.vrtnu -d "https://www.vrt.be/vrtmax/livestream/video/vrt1/"
adb shell am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -p be.goplay.app -d "https://www.play.tv/live-kijken/play"
```

`unable to resolve Intent` betekent dat de app de link niet claimt. TellyGrid opent die app dan op haar startscherm.

Test ook of VTM GO een livelink aanvaardt:

```sh
adb shell am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -p be.vmma.vtm.zenderapp -d "https://www.vtmgo.be/vtmgo/live-kijken/vtm"
adb shell am start -a android.intent.action.VIEW -p be.vmma.vtm.zenderapp -d "vtmgo://"
```

Speelt VTM GO dan VTM live af, noteer de exacte link. Dan kunnen de VTM-zenders in `ChannelCatalog.kt` ook een link krijgen.

## 5. Rijen voor Home

Kijk in elke app twee tot drie minuten naar een programma en lees dan de rijen die de apps aan Android TV geven:

```sh
adb shell content query --uri content://android.media.tv/preview_program --projection package_name:title:intent_uri
adb shell content query --uri content://android.media.tv/watch_next_program --projection package_name:title:intent_uri
adb shell content query --uri content://android.media.tv/channel --projection package_name:display_name
```

Noteer welke van `be.vrt.vrtnu`, `be.vmma.vtm.zenderapp` en `be.goplay.app` rijen publiceren. De `intent_uri` toont vaak hoe een app zelf naar een programma of zender springt. Geeft de tv `Permission Denial`, sta dan in TellyGrid de app-aanbevelingen toe en kijk op Home naar **WATCH NEXT** en de rijen per app.

## 6. Home-knop en sessies

1. Zet **TellyGrid Home button override** aan bij Toegankelijkheid. Op Android 13 en later springt die schakelaar terug uit tot je dit uitvoert:

   ```sh
   adb shell appops set be.svdv.tellygrid ACCESS_RESTRICTED_SETTINGS allow
   ```

2. Druk op de Home-knop van de afstandsbediening. TellyGrid moet openen.
3. Laat de tv 24 tot 72 uur ongebruikt. Open dan opnieuw een zender per app en noteer of de app vraagt om opnieuw aan te melden.

## Resultaten noteren

Schrijf bij elke test de datum, het toestel, de Android-versie en de run-id van de APK. Kopieer de tabel uit stap 4 naar `docs/dev/toesteltest-<jjjj-mm-dd>.md` en vul ze daar in.
