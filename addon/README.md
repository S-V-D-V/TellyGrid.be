# Vlaamse TV-gids

Een add-on voor de launcher [CleanYourTV](https://github.com/Gathin23/cleanyourtv): een tv-gids voor 13 Vlaamse zenders. OK op een zender opent VRT MAX, VTM GO of Play op die zender, of op het startscherm van de app. De add-on levert zelf geen streams.

De zenders, met hun Telenet-nummer: VTM (1), VRT 1 (2), Play (3), VRT Canvas (4), VTM 2 (5), Play Fictie (6), VTM 3 (7), VTM 4 (9), Play Actie (11), Ketnet (12), Play Crime (14), Play Reality (21) en VTM Gold (23).

De add-on is afgeleid van TV Hub (zie [Herkomst](#herkomst)). Alles van TV Hub werkt nog: andere bronnen toevoegen en eigen streams afspelen in de ingebouwde speler.

## Installeren

De APK komt uit GitHub Actions (workflow `Add-on APK`, artifact `vlaamse-tv-gids-debug`). Er is geen lokale Android SDK nodig.

1. Haal de APK van de laatste groene build:

   ```bash
   id=$(gh run list --repo S-V-D-V/TellyGrid.be --branch cyt-addon --workflow addon.yml --status success --limit 1 --json databaseId --jq '.[0].databaseId')
   gh run download "$id" --repo S-V-D-V/TellyGrid.be --name vlaamse-tv-gids-debug
   ```

2. Zet netwerkfoutopsporing (ADB) aan op de tv en installeer:

   ```bash
   adb connect <ip-van-de-tv>
   adb install -r vlaamse-tv-gids-debug.apk
   ```

Of op de manier van CleanYourTV. `tools/manage.py install` zet een add-on zonder eigen script met `tools/tv.py` op de tv. Doe dezelfde twee stappen vanuit een checkout van CleanYourTV:

```bash
TV_HOST=<ip-van-de-tv> tools/venv/bin/python -I tools/tv.py --push vlaamse-tv-gids-debug.apk /data/local/tmp/addon.apk
TV_HOST=<ip-van-de-tv> tools/venv/bin/python -I tools/tv.py 'pm install -r /data/local/tmp/addon.apk; rm -f /data/local/tmp/addon.apk'
```

Elke build van `cyt-addon` is getekend met dezelfde debugsleutel, zodat `install -r` over een vorige build gaat. De sleutel staat in de cache van GitHub Actions. Als er 7 dagen geen build is, vervalt die cache en maakt de volgende build een nieuwe sleutel. Verwijder dan eerst de oude app met `adb uninstall be.svdv.tvgids`. Het log van de stap "Check the APK is signed with the kept key" toont de digest van de sleutel. Nu begint die met `f5543cc5abc5`.

## De kaart in CleanYourTV

De app geeft een kaart volgens [card spec 1](https://github.com/Gathin23/cleanyourtv/blob/main/docs/specs/card.md): label "Vlaamse TV-gids", bijschrift "VRT VTM en Play", gloed `#4FA3E0`. De kaart toont de banner van de app.

1. Ga na de installatie naar het startscherm van CleanYourTV.
2. CleanYourTV vraagt of de kaart mag verschijnen. De vraag noemt "Vlaamse TV-gids", het pakket `be.svdv.tvgids` en de eerste 12 tekens van de sleutel (`f5543cc5abc5`). "Keep hidden" heeft eerst de focus. Kies "Show card".
3. De kaart staat dan in de dock, of als eerste tegel na de dock. In de dock toont ze het label, in het raster label en bijschrift.
4. OK op de kaart opent de add-on op de gids.

Later aan- of uitzetten: houd OK ingedrukt op de pil Settings van CleanYourTV. De lijst "Module cards" toont de kaart; OK wisselt tussen Shown en Hidden.

Controleren:

```bash
adb shell pm dump be.svdv.tvgids | grep -B2 -A6 DOCK_CARD
adb logcat -d -s TvHomeCards    # geen regel over be.svdv.tvgids = de kaart is aanvaard
```

## Eerste start

- De zenderlijst staat er meteen als bron "Vlaamse zenders". Er is niets in te stellen.
- Het welkomstscherm zegt dat de zenders klaarstaan. "Naar de gids" opent de gids. Andere bronnen toevoegen kan daar, of later onder Bronnen.
- De app opent op de gids. De rail links heeft Start, Zenders, Gids, Favorieten, Bronnen en Instellingen. Zolang de focus in de gids staat, klapt de rail weg en krijgt de gids de volle breedte. Links aan de rand van de gids of Terug haalt de rail terug.
- De app leest de bron opnieuw als de laatste keer meer dan 12 uur geleden is (Instellingen, "Vernieuwen bij het openen"), of met Bronnen, "Alles vernieuwen". Er draait niets op de achtergrond.

## Hoe app-zenders werken

Een app-zender is een gewone M3U-regel met een extra attribuut `tvg-app`, het pakket van de app. Het adres eronder is de link die de app opent. `app://<pakket>` betekent: geen link, open het startscherm van de app.

```m3u
#EXTM3U url-tvg="https://s-v-d-v.github.io/TellyGrid.be/guide.xml"
#EXTINF:-1 tvg-id="VRT1.be" tvg-chno="2" group-title="VRT" tvg-app="be.vrt.vrtnu",VRT 1
https://www.vrt.be/vrtmax/livestream/video/vrt1/
#EXTINF:-1 tvg-id="VTM.be" tvg-chno="1" group-title="VTM" tvg-app="be.vmma.vtm.zenderapp",VTM
app://be.vmma.vtm.zenderapp
```

- Regels met dezelfde `tvg-id` worden één zender, zoals bij gewone streams. Zo krijgt een zender meer dan één app, in de volgorde van de lijst.
- OK op een app-zender probeert eerst elke link, in volgorde. Een link gaat alleen naar zijn eigen app, en alleen als die app verklaart dat ze hem opent. Een foute link opent dus nooit een browser. Lukt geen link, dan opent het startscherm van de eerste app die op de tv staat. Staat geen enkele app er, dan zegt de add-on welke app je moet installeren, bijvoorbeeld "Installeer VTM GO om VTM te kijken".
- Een zender met een app gaat nooit naar de ingebouwde speler, ook niet met zender op en neer in de speler.
- Een link mag ook het eigen schema van de app gebruiken, zoals `vtmgo://…`. Adressen met `file:` of `content:` worden geweigerd.
- Elke gekozen zender komt in Laatst bekeken op Start.

De gids komt van open-epg.com, één keer per dag gefilterd en op GitHub Pages gezet (`guide.xml`). De add-on leest geen zenderlogo's uit de gids, dus een tv spreekt open-epg nooit rechtstreeks aan. De logo's zitten in de app (`app/src/main/assets/logos/<tvg_id>.png`) en `flanders.m3u` verwijst ernaar met `file:///android_asset/logos/...`.

## De zenderlijst aanpassen

De enige bron van waarheid is [`lineup/flanders.tsv`](lineup/flanders.tsv): per app één rij met `tvg_id` (open-epg), `number`, `name`, `group`, `app`, `link` en `status`. De rijen van één zender staan samen, in de volgorde waarin de apps geprobeerd worden. Een lege link opent het startscherm. `status` zegt hoe zeker een link is: `proven`, `inferred` of `home` (zie de tabel hieronder).

```bash
python3 lineup/make_m3u.py           # schrijft lineup/flanders.m3u en de kopie in de app
python3 lineup/make_m3u.py --check   # faalt bij een fout in de tabel of een verouderde kopie (ook in CI)
python3 lineup/make_m3u.py --adb     # de adb-opdrachten om elke regel op een tv te openen
```

Het script controleert ook dat de `tvg_id`'s dezelfde zijn als in `epg/flanders.channels.xml`, de zenderlijst van de gids.

De add-on leest de lijst van `https://s-v-d-v.github.io/TellyGrid.be/flanders.m3u`. Een gewijzigde link heeft dus geen nieuwe APK nodig: tv's lezen de nieuwe lijst bij de volgende vernieuwing. Tot die lijst op Pages staat, gebruikt de app de kopie in de APK. Bronnen toont dan een fout bij "Vlaamse zenders", maar de zenders werken.

Nog te doen buiten deze map: de workflow die `guide.xml` op Pages zet, moet `addon/lineup/flanders.m3u` ernaast zetten.

## Wat bewezen is en wat een tv moet tonen

### Bewezen zonder tv

| Wat | Bewijs |
| :- | :- |
| De parser leest `tvg-app`, `app://` en eigen schema's, en slaat onbruikbare regels over | `M3uParserTest` |
| Een app-zender gaat nooit naar de speler; de speler slaat app-zenders over; eerst alle links, dan de startschermen | `PlaybackTest` |
| Regels met dezelfde `tvg-id` worden één zender; twee apps met dezelfde link blijven allebei | `ChannelMergerTest` |
| De 13 zenders, hun nummers, de app en link per zender; elke zender krijgt programma's uit een stukje echte open-epg-gids | `LineupTest` |
| Tabel, M3U, de kopie in de APK en `epg/flanders.channels.xml` stemmen overeen | `make_m3u.py --check` in CI |
| De APK heeft pakket `be.svdv.tvgids`, de kaart, de `<queries>` voor de vier apps en `flanders.m3u` | gelezen uit de gebouwde APK met androguard |
| Elke build heeft dezelfde sleutel | CI vergelijkt de digest van `apksigner` met de bewaarde sleutel |

### De links per app

"Bewezen" betekent: het manifest van de app aanvaardt de link (gemeten met androguard op de APK's van de apps). Of de app dan ook die zender start, toont alleen een tv.

| Zenders | App | Link | Status |
| :- | :- | :- | :- |
| VRT 1, VRT Canvas, Ketnet | VRT MAX `be.vrt.vrtnu` | `https://www.vrt.be/vrtmax/livestream/video/<vrt1, vrt-canvas, ketnet>/` | bewezen: VRT MAX 3.19.2-tv aanvaardt `https://www.vrt.be/vrtmax/livestream/.*` |
| Play, Play Fictie, Play Actie, Play Reality, Play Crime | Play voor tv `be.goplay.app.tv` | `https://www.goplay.be/live-kijken/<play4, play5, play6, play7, play-crime>` | afgeleid: de app (2.2.19) aanvaardt elk pad op `https://www.goplay.be`, maar het pad is gegokt |
| Play, Play Fictie, Play Actie, Play Crime | Play-gsm-app `be.goplay.app` | `https://www.play.tv/live-kijken/<play, play-fictie, play-actie, play-crime>` | bewezen: de app (4.3.4) aanvaardt `play.tv` en `goplay.be` via `DeepLinkMainActivity`. Ze heeft geen tv-startscherm, dus op een tv staat ze meestal niet. |
| Play Reality | Play-gsm-app `be.goplay.app` | startscherm | `play.tv` heeft geen pagina voor Play Reality |
| VTM, VTM 2, VTM 3, VTM 4, VTM Gold | VTM GO `be.vmma.vtm.zenderapp` | startscherm | er is geen bekende link naar een livezender |

### Alleen een tv kan dit tonen

- Elke link opent de juiste zender, niet alleen de app.
- Play voor tv opent de gegokte `goplay.be`-paden.
- Een link naar een livezender in VTM GO. Kandidaten (afgeleid, niet getest): `https://link.vtmgo.be/vtmgo/live-kijken/<zender>`, `vtmgo://live/<seo-sleutel>` en `lfvp-vtmgo://live/<seo-sleutel>`. De seo-sleutel per zender is niet bekend; `vtm`, `vtm2`, `vtm3`, `vtm4` en `vtm-gold` zijn gokken.
- De terugval: zonder de eerste app opent de tweede, of verschijnt de melding om te installeren.
- De vraag van CleanYourTV over de kaart, en de kaart zelf.
- De eerste start zonder instellen, en de gids zodra `guide.xml` en `flanders.m3u` op Pages staan.

## Testen op een tv met adb

Elke regel van de zenderlijst openen zoals de add-on dat doet (lijst gemaakt met `python3 lineup/make_m3u.py --adb`):

```bash
# VRT MAX, bewezen
adb shell am start -W -a android.intent.action.VIEW -d 'https://www.vrt.be/vrtmax/livestream/video/vrt1/' be.vrt.vrtnu
adb shell am start -W -a android.intent.action.VIEW -d 'https://www.vrt.be/vrtmax/livestream/video/vrt-canvas/' be.vrt.vrtnu
adb shell am start -W -a android.intent.action.VIEW -d 'https://www.vrt.be/vrtmax/livestream/video/ketnet/' be.vrt.vrtnu
# Play voor tv, afgeleid
adb shell am start -W -a android.intent.action.VIEW -d 'https://www.goplay.be/live-kijken/play4' be.goplay.app.tv
adb shell am start -W -a android.intent.action.VIEW -d 'https://www.goplay.be/live-kijken/play5' be.goplay.app.tv
adb shell am start -W -a android.intent.action.VIEW -d 'https://www.goplay.be/live-kijken/play6' be.goplay.app.tv
adb shell am start -W -a android.intent.action.VIEW -d 'https://www.goplay.be/live-kijken/play7' be.goplay.app.tv
adb shell am start -W -a android.intent.action.VIEW -d 'https://www.goplay.be/live-kijken/play-crime' be.goplay.app.tv
# Play-gsm-app, bewezen (als ze op de tv staat)
adb shell am start -W -a android.intent.action.VIEW -d 'https://www.play.tv/live-kijken/play' be.goplay.app
adb shell am start -W -a android.intent.action.VIEW -d 'https://www.play.tv/live-kijken/play-fictie' be.goplay.app
adb shell am start -W -a android.intent.action.VIEW -d 'https://www.play.tv/live-kijken/play-actie' be.goplay.app
adb shell am start -W -a android.intent.action.VIEW -d 'https://www.play.tv/live-kijken/play-crime' be.goplay.app
# Startschermen: VTM GO, en de Play-gsm-app voor Play Reality
adb shell monkey -p be.vmma.vtm.zenderapp -c android.intent.category.LEANBACK_LAUNCHER -c android.intent.category.LAUNCHER 1
adb shell monkey -p be.goplay.app -c android.intent.category.LEANBACK_LAUNCHER -c android.intent.category.LAUNCHER 1
```

Kandidaten voor VTM GO (vervang `vtm` door de zender):

```bash
adb shell am start -W -a android.intent.action.VIEW -d 'https://link.vtmgo.be/vtmgo/live-kijken/vtm' be.vmma.vtm.zenderapp
adb shell am start -W -a android.intent.action.VIEW -d 'vtmgo://live/vtm' be.vmma.vtm.zenderapp
adb shell am start -W -a android.intent.action.VIEW -d 'lfvp-vtmgo://live/vtm' be.vmma.vtm.zenderapp
```

Werkt een kandidaat, zet de link dan in de kolom `link` van `lineup/flanders.tsv`, met status `proven`, en publiceer de lijst opnieuw.

Of een app een link aanvaardt zonder hem te openen (dezelfde controle als de add-on):

```bash
adb shell cmd package resolve-activity --brief -a android.intent.action.VIEW -d 'https://www.vrt.be/vrtmax/livestream/video/vrt1/' be.vrt.vrtnu
```

Wat de add-on deed bij OK op een zender:

```bash
adb logcat -s TvGids
# VRT 1: opened be.vrt.vrtnu with its link
# VTM: opened be.vmma.vtm.zenderapp with its start screen
```

De terugval en de installatiemelding testen. Zet een app tijdelijk uit, druk OK op een zender van die app, en zet de app terug aan:

```bash
adb shell pm disable-user --user 0 be.goplay.app.tv
# OK op Play: de Play-gsm-app opent, of de melding "Installeer Play om Play te kijken"
adb shell pm enable be.goplay.app.tv
```

## Grenzen

- De zenderlogo's zitten in de app, maar het recht om ze te verspreiden is niet geregeld. Ze komen uit spoor A (`app/src/main/assets/channel-logos/`, oorspronkelijk van open-epg.com). Deel de APK daarom niet publiek.
- De Play-logo's zijn nog de oude (PLAY4 tot PLAY7). Daarom staat de zendernaam naast elk logo.
- Zappen naar een andere zender gebeurt in de app van de omroep, niet in de add-on.
- Play Kerst (december) ontbreekt: het zendt hetzelfde uit als Play Reality.
- De rechten op de gidsgegevens zijn niet geregeld. De testgids `app/src/test/resources/flanders-guide.xml` houdt daarom alleen de zendernamen en per zender twee titels met uren (gemaakt met `tools/make_guide_fixture.py`).

## Herkomst

Deze add-on is afgeleid van [TV Hub](https://github.com/Gathin23/cleanyourtv/tree/30b33f18004ff56db85a6c015cdfa75e6cf711fd/addons/tv-hub) van maxhayim, onder de MIT-licentie. De licentie staat in [LICENSE](LICENSE), de vermelding in [NOTICE](NOTICE). De algemene werking van TV Hub staat in de [README](https://github.com/Gathin23/cleanyourtv/blob/30b33f18004ff56db85a6c015cdfa75e6cf711fd/addons/tv-hub/README.md) en de [testlijst](https://github.com/Gathin23/cleanyourtv/blob/30b33f18004ff56db85a6c015cdfa75e6cf711fd/addons/tv-hub/docs/TESTING.md) van TV Hub.

Veranderd ten opzichte van TV Hub:

- Pakket `be.svdv.tvgids`, appnaam en kaart "Vlaamse TV-gids", een eigen banner.
- App-zenders: `tvg-app` en `app://` in M3U, en één plek die beslist wat OK doet (`player/Playback.kt`).
- De Vlaamse zenderlijst als ingebouwde bron, met de lijst in de APK als terugval.
- De app opent op de gids, en de teksten zijn Nederlands.
