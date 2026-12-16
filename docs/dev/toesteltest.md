# Toesteltest met adb

CI bewijst dat de app bouwt en dat de unit tests slagen. Deze test bewijst wat enkel een echte tv kan aantonen: of VRT MAX, VTM GO en Play de juiste zender openen, en of die apps rijen voor Home publiceren. De stappen volgen de checklist in [het apps-rapport](../research/gemini/2026-12-16-apps-en-toestellen.md#mandatory-physical-device-testing-checklist).

## Testmatrix

Op 16 december 2026 zijn de manifesten van de echte tv-APK's gelezen met androguard. Dit claimen de apps, en dit verwacht je in TellyGrid:

| App | Tv-pakket | Claimt (gemeten) | TellyGrid stuurt | Verwacht op de tv |
|---|---|---|---|---|
| VRT MAX 3.19.2-tv | `be.vrt.vrtnu` | `https://www.vrt.be/vrtmax/livestream/.*`, met `autoVerify` | `https://www.vrt.be/vrtmax/livestream/video/<zender>/` | De zender speelt live. |
| Play | `be.goplay.app.tv` | `https://www.goplay.be`, alle paden, met `autoVerify`. Niet `www.play.tv`. | `https://www.play.tv/live-kijken/<zender>` | Play opent op het startscherm, want de app claimt die link niet. |
| VTM GO | `be.vmma.vtm.zenderapp` | `vtmgo://`, `lfvp-vtmgo://` en `https://link.vtmgo.be/vtmgo*`. Het formaat van een livelink is niet bekend. | geen link | VTM GO opent op het startscherm. |

- Het pakket `be.goplay.app` is de telefoonapp van Play en heeft geen tv-launcher. TellyGrid probeert eerst `be.goplay.app.tv`.
- VTM GO heeft `WRITE_EPG_DATA` en een `PreviewChannelHelper`. De app publiceert dus vermoedelijk previewkanalen, die op Home van TellyGrid kunnen verschijnen. Stap 5 controleert dat.
- Afgeleid, niet gemeten: de tv-app van Play aanvaardt misschien `https://www.goplay.be/live-kijken/<slug>`, met de oude zendernamen als slug (`play4` tot `play7`). Stap 4 test dat.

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

1. Installeer VRT MAX, VTM GO en Play uit de Play Store van de tv.
2. Meld je in elke app aan en open er één keer een livezender.
3. Controleer de pakketnamen:

   ```sh
   adb shell pm list packages | grep -E 'be.vrt.vrtnu|be.vmma.vtm.zenderapp|be.goplay.app'
   ```

Je verwacht `be.vrt.vrtnu`, `be.vmma.vtm.zenderapp` en `be.goplay.app.tv`. Staat een app onder een andere naam op de tv, noteer die dan.

## 3. Welke links de apps aanvaarden

Lees de intentfilters op het toestel zelf en vergelijk ze met de testmatrix:

```sh
for pkg in be.vrt.vrtnu be.vmma.vtm.zenderapp be.goplay.app.tv; do
  echo "== $pkg"
  adb shell pm get-app-links "$pkg"
  adb shell dumpsys package "$pkg" | sed -n '/Activity Resolver Table:/,/Receiver Resolver Table:/p'
done
```

`pm get-app-links` bestaat vanaf Android 12 en toont of Android het domein op dit toestel geverifieerd heeft. Noteer elk verschil met de matrix.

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
| 3 | Play | Play opent op het startscherm | | | |
| 4 | VRT Canvas | VRT MAX speelt VRT Canvas live | | | |
| 5 | VTM 2 | VTM GO opent op het startscherm | | | |
| 6 | Play Fictie | Play opent op het startscherm | | | |
| 7 | VTM 3 | VTM GO opent op het startscherm | | | |
| 9 | VTM 4 | VTM GO opent op het startscherm | | | |
| 11 | Play Actie | Play opent op het startscherm | | | |
| 12 | Ketnet | VRT MAX speelt Ketnet live | | | |
| 14 | Play Crime | Play opent op het startscherm | | | |
| 21 | Play Reality | Play opent op het startscherm | | | |
| 23 | VTM Gold | VTM GO opent op het startscherm | | | |

Test daarna de links rechtstreeks. Dit is dezelfde intent die TellyGrid stuurt. `unable to resolve Intent` betekent dat de app de link niet claimt.

VRT MAX, die volgens de matrix moet werken:

```sh
adb shell am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -p be.vrt.vrtnu -d "https://www.vrt.be/vrtmax/livestream/video/vrt1/"
```

Play, met de link die TellyGrid nu stuurt en met de afgeleide links op `www.goplay.be`:

```sh
adb shell am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -p be.goplay.app.tv -d "https://www.play.tv/live-kijken/play"
for slug in play4 play5 play6 play7; do
  adb shell am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -p be.goplay.app.tv -d "https://www.goplay.be/live-kijken/$slug"
done
```

`play4` tot `play7` zijn de oude namen van Play, Play Fictie, Play Actie en Play Reality. Voor Play Crime is geen oude naam bekend. Speelt een `www.goplay.be`-link de juiste zender, noteer de werkende link per zender. Dan kunnen de Play-zenders in `ChannelCatalog.kt` die link krijgen.

VTM GO, met de schema's uit de matrix:

```sh
adb shell am start -a android.intent.action.VIEW -p be.vmma.vtm.zenderapp -d "vtmgo://"
adb shell am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -p be.vmma.vtm.zenderapp -d "https://link.vtmgo.be/vtmgo/live-kijken/vtm"
```

De tweede link is afgeleid, niet gemeten. Speelt VTM GO daarmee VTM live, noteer de exacte link. Dan kunnen de VTM-zenders ook een link krijgen.

## 5. Rijen voor Home

Kijk in elke app twee tot drie minuten naar een programma en lees dan de rijen die de apps aan Android TV geven:

```sh
adb shell content query --uri content://android.media.tv/preview_program --projection package_name:title:intent_uri
adb shell content query --uri content://android.media.tv/watch_next_program --projection package_name:title:intent_uri
adb shell content query --uri content://android.media.tv/channel --projection package_name:display_name
```

Noteer welke van `be.vrt.vrtnu`, `be.vmma.vtm.zenderapp` en `be.goplay.app.tv` rijen publiceren. Volgens de matrix publiceert VTM GO vermoedelijk previewkanalen. De `intent_uri` toont vaak hoe een app zelf naar een programma of zender springt. Noteer die links, ook als ze er vreemd uitzien.

Geeft de tv `Permission Denial`, sta dan in TellyGrid de app-aanbevelingen toe en kijk op Home naar **WATCH NEXT** en de rijen per app.

## 6. Home-knop en sessies

1. Zet **TellyGrid Home button override** aan bij Toegankelijkheid. Op Android 13 en later springt die schakelaar terug uit tot je dit uitvoert:

   ```sh
   adb shell appops set be.svdv.tellygrid ACCESS_RESTRICTED_SETTINGS allow
   ```

2. Druk op de Home-knop van de afstandsbediening. TellyGrid moet openen.
3. Laat de tv 24 tot 72 uur ongebruikt. Open dan opnieuw een zender per app en noteer of de app vraagt om opnieuw aan te melden.

## Resultaten noteren

Schrijf bij elke test de datum, het toestel, de Android-versie en de run-id van de APK. Kopieer de tabel uit stap 4 naar `docs/dev/toesteltest-<jjjj-mm-dd>.md` en vul ze daar in.
