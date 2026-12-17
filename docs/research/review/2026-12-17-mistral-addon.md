# Review: "Vlaamse TV-gids" (CleanYourTV add-on, afgeleid van TV Hub)

Scope: `/tmp/tg-review/code/addon` (Kotlin, Android Views), workflow `.github/workflows/addon.yml`, diff tegen het origineel `tv-hub` (na normalisatie van de package-rename `io.github.maxhayim.tvhub` → `be.svdv.tvgids`). 53 unit tests geteld in `app/src/test` (klopt met "CI is green"). Niet gebouwd (geen SDK), wel `make_m3u.py --check` lokaal gedraaid: passed.

De kern van de wijziging is klein en gericht: `RawChannel`/`StreamRef` krijgen `app: String?` (model/Models.kt:42,49), de parser herkent `tvg-app` en `app://` (parse/M3uParser.kt:66-68,100-115), de merge houdt twee apps per zender (parse/ChannelMerger.kt:32-33), en OK dispatcht via `Playback.choose` (player/Playback.kt:22-28) naar `AppLauncher` in plaats van de speler. De rest van de diff is vrijwel helemaal Nederlandse strings plus de ingebouwde bron (data/Repository.kt:59-74).

## 1. Correctheid van de app-route

Goed nieuws eerst: een app-zender kan **niet** in de Media3-speler terechtkomen, niet crashen en niet stil niets doen.

- `Channel.opensApp` is true zodra één stream een `app` heeft (Models.kt:69); `Playback.choose` stuurt zo'n zender altijd naar `OpenApp` (Playback.kt:25-26), ook als een andere bron dezelfde tvg-id ook als stream aanlevert (gedekt door `PlaybackTest.channelWithAnAppAndAStreamOpensTheApp`).
- De spelerqueue filtert app-zenders eruit (Playback.kt:27), dus zappen in de speler kan nooit op een app-zender landen (`playerQueueLeavesAppChannelsOutSoZappingCannotReachThem`). De speler krijgt bovendien alleen http/https-streams, want de parser skipt alles anders (M3uParser.kt:66-68, `isHttp`).
- `appSteps` is nooit leeg voor een app-zender (M3uParser garandeert `isPackage(app) && isAppLink(url)` vóór de entry wordt bewaard), dus de terugval eindigt altijd in de toast "Installeer … om … te kijken" (AppLauncher.kt:36-37), nooit in een stille no-op. `Playback.choose` geeft alleen `null` bij een ongeldige index; alle call sites (MainActivity.kt:183-189, ChannelsScreen.kt:42, GuideScreen.kt:112, HomeScreen.kt:65) coërcien naar een geldige index.
- Volgorde is: eerst alle deeplinks in streamvolgorde, dan de startschermen (Playback.kt:33-39) — `LineupTest` checkt dit exact voor Play/Play Actie/Play Reality.

### Findings

**F1 — minor — `Playback.appSteps` treats elke niet-`app://` URL van een app-stream als deeplink, ook een http-stream-URL.**
`player/Playback.kt:33-37`. Scenario: gebruiker voegt een eigen M3U toe met `tvg-id="Play.be" tvg-app="be.goplay.app.tv"` en URL `http://iptv-server/play.m3u8`; na merge staat die stream in de Play-zender, en OK stuurt `ACTION_VIEW` met de stream-URL naar de Play-apps vóór het startscherm. `resolveActivity` zal dat weigeren (Play accepteert alleen goplay.be/play.tv), dus het valt door naar het startscherm — geen crash, wel onbedoeld. Fix: in `appSteps` alleen links toelaten met een scheme die de app zelf claimt (https/http of app-eigen), of streams zonder deeplink-scheme overslaan.

**F2 — nit — "Een zender starten bij het openen" opent met deze lineup altijd een externe app.**
`ui/MainActivity.kt:168-179`. Alle 13 zenders zijn app-zenders, dus autoPlay (standaard uit, Prefs.kt:38) opent bij aanzetten VTM GO/VRT MAX/Play in plaats van af te spelen. Bedoeld gedrag, maar de operator moet het weten. Fix: geen code-wijziging nodig; wel documenteren in Instellingen.

## 2. Security: wat kan een M3U via `tvg-app` en de link

**F3 — minor — geen allowlist voor `tvg-app`; elke scheme behalve file/content is toegestaan.**
`parse/M3uParser.kt:100-115` (`appOf`, `isPackage`, `isAppLink`), `player/AppLauncher.kt:20`, `AndroidManifest.xml:14-41`. Scenario: een door de gebruiker toegevoegde (remote) M3U met `tvg-app="<willekeurig pakket>"` en link `intent://…`, `javascript:…` of `data:…` laat de app een `ACTION_VIEW` naar dat pakket sturen als dat pakket zichtbaar is en de URI afhandelt. Beperkingen die al goed zijn: `Intent(...).setPackage(pkg)` (AppLauncher.kt:20) beperkt de intent tot één pakket — geen arbitrary component, geen selector; er worden geen URI-permissions granted (file:/content: worden door de parser geweigerd, M3uParser.kt:112-113); package visibility is strak (alleen `<queries>`-pakketten + LEANBACK_LAUNCHER-apps + https-VIEW-handlers; geen QUERY_ALL_PACKAGES), dus `resolveActivity`/`getLaunchIntentForPackage` geven null voor onzichtbare pakketten en de stap wordt overgeslagen. Bestaat er een kraak? Nee: eigen pakket `be.svdv.tvgids` heeft geen ACTION_VIEW-handler (alleen MAIN), dus een M3U kan de app zelf niet via VIEW aanslaan. Limiet per regel is 16 KB (M3uParser.kt:19), dus geen noemenswaardige DoS via lange strings. Fix (verdediging in de diepte): scheme-allowlist in `isAppLink` (http/https + app-eigen schemes; blokkeer `intent:`, `javascript:`, `data:`), en/of `tvg-app` beperken tot `Apps.KNOWN` tenzij de gebruiker expliciet bevestigt.

**F4 — nit — `intent:`-URI's worden als data doorgegeven, niet geparsed.**
`AppLauncher.kt:20` gebruikt `Intent(ACTION_VIEW, Uri.parse(uri))`; Android parseert `intent:`-URI's alleen via `Intent.parseUri`, dat hier niet gebeurt. De intent zelf kan dus niet worden geïnjecteerd. [unverified] een ontvangende app die de URI zelf nogmaals parseert zou een redirect kunnen doen — dat is een lek in die app, niet hier. Fix: zie F3 (scheme blokkeren).

Positief: manifest exporteert alleen `MainActivity` (logisch voor een TV-add-on met DOCK_CARD); `PlayerActivity`, `OnboardingActivity` en `SourceEditorActivity` zijn `exported="false"` (AndroidManifest.xml:53-80). `EXTRA_PAGE` wordt met `runCatching { Page.valueOf(it) }` gevalideerd (MainActivity.kt:89).

## 3. Parsing en merging

**F5 — geen findings.** `tvg-app` wint boven `app://` in de URL (M3uParser.kt:100-102); `app://<pkg>` zonder geldige pakketnaam wordt geskippt en geteld (`unusableAppEntriesAreSkippedAndCounted` dekt `tvg-app="not a package"`, `file://`, kale `app://` en `vtmgo://` zonder tvg-app). Twee app-regels met dezelfde tvg-id mergen tot één zender met beide streams in volgorde (ChannelMerger.kt:32-33; `sameLinkForTwoAppsKeepsBoth` dekt twee apps met dezelfde link). Dubbele rows met identieke url+app worden gededupt. `make_m3u.py --check` valideert de tsv (kolommen, pakketregex, linkregex, geen `"`, tvg_id-consistentie met `epg/flanders.channels.xml`) en ik heb hem lokaal gedraaid: beide m3u-bestanden matchen.

## 4. Data / eerste start

**F6 — major — de gepubliceerde gids bevat geen Vlaamse zenders en `flanders.m3u` staat (nog) niet op Pages.**
`code/.github/workflows/guide.yml:46-74` publiceert `guide.xml` als merge van alleen `sky-guide.xml` + `pluto-guide.xml`; `scripts/update-guide.sh` (open-epg belgium → guide.xml, gefilterd op `epg/flanders.channels.xml`) wordt door géén enkele workflow aangeroepen, en niets kopieert `addon/lineup/flanders.m3u` naar het Pages-artifact. De bundled m3u noemt `url-tvg="https://s-v-d-v.github.io/TellyGrid.be/guide.xml"` (lineup/flanders.m3u:1; Repository.kt:230-234). Scenario: operator installeert de app, ziet 13 zenders (uit de gebundelde kopie — die werkt, zie hieronder), maar de gids is overal leeg ("Voor dit uur staat niets in de gids", GuideScreen.kt:126) en bij Vernieuwen verschijnt een 404-fout bij "Vlaamse zenders" in Bronnen. Geen crash: bij een mislukte bron blijven de DB-kanalen staan (Repository.kt:114-118) en als alle gidsen falen houdt `KeepOldGuide` de vorige gids (Repository.kt:172-174). Fix: `guide.yml` uitbreiden met `scripts/update-guide.sh` en `addon/lineup/flanders.m3u` naast `guide.xml` deployen (de README noemt dit zelf als TODO, README.md:95; de licentie op open-epg-data is nog niet geregeld, README.md:194).

**F7 — minor — bij een crash midden in `addDefaultSource` kan de eerste start half werk achterlaten, maar de volgende start herstelt.**
`data/Repository.kt:59-74`. De flag `default_source_added` wordt als laatste gezet en de bron wordt bij herstart op URL teruggevonden (`firstOrNull { it.first.url == LINEUP_URL }`), dus idempotent; "verwijderen blijft sticken" klopt. Wel: als `assets.open`/`parse` zou gooien, staat de flag níét, maar faalt de coroutine vóór `reload()` — de zenderlijst laadt dan pas bij de volgende start. [unverified] in de praktijk: de asset zit in de APK, dus dit vereist een corruptie. Fix: `try/finally` rond de seeding zodat `reload()` altijd draait, of de flag in een transactie met de seeding.

**Geverifieerd zonder finding:** offline eerste start werkt (gebundelde `assets/flanders.m3u` seedt de bron vóór de eerste refresh, Repository.kt:63-68); als de remote lijst 404t blijven de gebundelde zenders in de DB staan en toont Bronnen een fout — precies zoals de README beschrijft. DB-migratie is correct: versie 2→3 voegt kolom `app` toe via `ALTER TABLE` (Db.kt:14,30-33); bij een verse installatie (nieuw pakket `be.svdv.tvgids`) draait `onCreate` met de kolom al aanwezig.

## 5. Regressies tegen TV Hub

Geen regressies gevonden. Stream-zenders, zappen, favorieten/recents (op stabiele `tvg:`-keys), Dispatcharr/HDHomeRun/XMLTV en de speler zijn ongewijzigd afgezien van vertalingen; de app-route is op één plek beslist (`Playback.choose`) en de spelerqueue sluit app-zenders uit. DB-schema is achterwaarts compatibel (alleen een kolom erbij). Klein nit: de DB heet nog `tvhub.db` (Db.kt:14) — cosmetisch, nieuw app-pakket dus geen migratie in de praktijk.

## 6. Lineup

`flanders.tsv` (18 rows, 13 zenders, Telenet-nummers 1-23), `make_m3u.py`, gegenereerde `lineup/flanders.m3u` en de gebundelde kopie `app/src/main/assets/flanders.m3u` zijn byte-identiek (`diff` + `--check` geverifieerd). Volgorde per Play-zender is TV-app eerst, dan gsm-app — dat is de terugvalvolgorde in de app.

**F8 — minor — de goplay.be-deeplinks zijn "inferred" (gegokte slugs).**
`lineup/flanders.tsv:3,7,10,13,16` (`play4`…`play7`, `play-crime` op goplay.be). [unverified] op een echte TV: als een slug verkeerd is, opent OK de Play-app wel, maar niet het juiste kanaal (de app toont dan zijn eigen fout/startpagina; de add-on valt niet verder terug, want de link resolvet wél). VTM-zenders hebben bewust alleen `app://` (startscherm) — zie deeplink-rapport. Fix: op het toestel testen met `make_m3u.py --adb` en slugs met status `proven` markeren.

## Verdict

**Ja — veilig om op de eigen TV van de operator te installeren voor testdoeleinden.** Er is geen blocker: de app-route is sluitend (app-zenders kunnen nooit in de speler, crashen of stil falen; elke fallback eindigt in een zichtbare melding), de intent-constructie is strak (`setPackage`, geen grant-flags, file/content geblokkeerd, package visibility zonder QUERY_ALL_PACKAGES) en er zijn geen regressies tegen TV Hub. Wel twee kanttekeningen voor de test: (1) de gids is leeg en "Vlaamse zenders" toont een 404 bij vernieuwen todat `guide.yml` de Vlaamse gids en `flanders.m3u` publiceert (F6) — de zenderlijst zelf werkt wel via de gebundelde kopie; (2) OK opent bij elke zender een externe app — VRT MAX, VTM GO of Play moeten op de TV geïnstalleerd zijn, anders verschijnt de "Installeer …"-melding; de goplay.be-slugs zijn nog niet op een toestel geverifieerd (F8).
