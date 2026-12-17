# Code-review: Vlaamse TV-gids (CleanYourTV add-on)

Review van het prototype in `/tmp/tg-review/code/addon` (en `.github/workflows/addon.yml`) vergeleken met het originele TV Hub (`/tmp/tg-review/cleanyourtv/addons/tv-hub`), het ontwerp (`ontwerp-cleanyourtv-addon.md`) en de gemeten deeplinks (`2026-12-16-deeplinks.md`).

---

## Samenvatting per aandachtsgebied

1. **App-route (`Playback.kt`, `AppLauncher.kt`, `MainActivity.kt`):** De scheiding tussen app-zenders en de Media3-speler is solide. Elke OK-actie en `autoPlayWhenReady()` loopt via `MainActivity.play()` → `Playback.choose()`. App-zenders kunnen niet in `PlayerActivity` terechtkomen en worden uit de zap-wachtrij gefilterd. `AppLauncher.open()` vangt `ActivityNotFoundException` en `SecurityException` op en toont bij falen altijd een duidelijke toast (*"Installeer … om … te kijken"*). Wel mist de `ACTION_VIEW`-intent `CATEGORY_BROWSABLE` (Major), blokkeert `resolveActivity(pm)` eigen schema's voor onbekende niet-TV-apps (Minor), en werkt een terugval op Play niet meer als "Dubbele zenders samenvoegen" uitstaat (Major).
2. **Beveiliging:** Goede basis: alleen permissie `INTERNET`, back-ups uit (`allowBackup="false"` + `data_extraction_rules.xml`), enkel `MainActivity` is `exported="true"` (leest enkel enum `EXTRA_PAGE`), `AppLauncher` gebruikt `Uri.parse()` (géén `Intent.parseUri()`, dus geen directe Intent-injectie via `intent:`-URI's), zet `setPackage(step.pkg)` zonder `FLAG_GRANT_*`-vlaggen, en `M3uParser` weigert `file:` en `content:` hoofdletterongevoelig. De regexen `PACKAGE` en `SCHEME` zijn lineair (geen ReDoS) en regels > 16 KB worden overgeslagen. **Verbeterpunten:** elke externe of door de gebruiker toegevoegde M3U mag elk pakket (`com.android.vending`, browsers, …) en vrijwel elk URI-schema (`intent:`, `javascript:`, `market:`, `pipoidc:`, …) aanroepen, en de `VIEW`-intent mist `CATEGORY_BROWSABLE`.
3. **Parsing (`M3uParser.kt`, `ChannelMerger.kt`):** `tvg-app` en `app://` worden netjes geparsed en gereset bij overgeslagen regels. Het samenvoegen van twee Play-regels met dezelfde `tvg-id` werkt bij de standaardinstelling, maar **faalt zodra "Dubbele zenders samenvoegen" uitstaat** (Major).
4. **Data / eerste start (`Repository.kt`):** `@Synchronized addDefaultSource()` is idempotent en herstelt correct na een crash op elk tussenpunt; het verwijderen van de standaardbron blijft behouden. Bij een offline eerste start of wanneer `flanders.m3u` op Pages nog 404 geeft, blijven de 13 gebundelde zenders én het opgeslagen `url-tvg`-adres behouden. Wel wordt `prefs.lastRefresh` bijgewerkt zelfs als alles faalt (12 uur geen automatische herpoging, Major), zijn fouten op de `url-tvg`-gids onzichtbaar onder *Bronnen* (Minor), en neemt een APK-update zonder gepubliceerde `flanders.m3u` geen nieuwe gebundelde links over (Minor).
5. **Regressies t.o.v. TV Hub:** Geen regressies gevonden voor stream-zenders, zappen, spoorselectie of de DB-migratie (v2 → v3 voegt netjes nullable kolom `app TEXT` toe; bovendien heeft de app een eigen `applicationId = be.svdv.tvgids` en botst dus niet met TV Hub). Wel geldt dat een samengevoegde app-zender een eigen streambron voor dezelfde `tvg-id` onbereikbaar maakt (gedocumenteerd als bewuste keuze).
6. **Zenderlijst (`lineup/`):** `flanders.tsv`, `lineup/flanders.m3u`, `app/src/main/assets/flanders.m3u` en `epg/flanders.channels.xml` komen exact overeen (`make_m3u.py --check` slaagt en beide `.m3u`-bestanden zijn byte-voor-byte identiek). `module_card.xml` voldoet volledig aan CleanYourTV spec 1. Enkele kleine punten in `make_m3u.py` en de CI-workflow (`lintDebug` ontbreekt).

---

## Bevindingen

### 1. [major] Willekeurige pakketten en te ruime URI-schema's toegestaan in M3U (`tvg-app`)
- **Locatie:** [M3uParser.kt:66-67](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/parse/M3uParser.kt#L66-L67), [M3uParser.kt:104-115](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/parse/M3uParser.kt#L104-L115), i.c.m. [AndroidManifest.xml:33-40](file:///tmp/tg-review/code/addon/app/src/main/AndroidManifest.xml#L33-L40)
- **Wat er mis is:** `isPackage(app)` laat elke syntactisch geldige Android-pakketnaam toe (zonder lijstbeperking of lengtelimiet tot 255 tekens), en `isAppLink(line)` weigert enkel `file:` en `content:`. Alle andere schema's (`intent:`, `javascript:`, `data:`, `android-app:`, `market:`, `tel:`, interne OAuth-callbacks zoals `pipoidc://` van VTM GO of `gigya://` / `fbconnect://` van VRT MAX) én lege URL's zoals `https://` of `http:a` worden aanvaard. Door `<queries>` voor `LEANBACK_LAUNCHER` en `ACTION_VIEW https` zijn ook browsers en Google Play Store (`com.android.vending`) zichtbaar voor `resolveActivity(pm)`.
  *(Opmerking: omdat `AppLauncher` `Uri.parse()` gebruikt en niet `Intent.parseUri()`, leidt een `intent://…#Intent;…;end`-URI niet tot directe Intent-injectie in deze app zelf, maar het schema doorgeven aan een doel-app blijft onnodig risico.)*
- **Concreet faalscenario:** Een kwaadaardige door de gebruiker toegevoegde M3U (of een gecompromitteerde externe `flanders.m3u`) bevat:
  ```m3u
  #EXTINF:-1 tvg-app="com.android.vending",VRT 1
  market://details?id=com.aanvaller.app
  ```
  of `tvg-app="com.android.chrome"` met `https://phishing.example`, of `tvg-app="be.vmma.vtm.zenderapp"` met `pipoidc://callback/vtm-go-android?code=…`. Drukken op OK op "VRT 1" opent Google Play op een vreemde app, opent een phishingpagina in een tv-browser, of triggert een OIDC-login-callback in VTM GO.
- **Voorgestelde oplossing:**
  - Blokkeer in `isAppLink()` expliciet gevaarlijke/onbedoelde schema's (`intent`, `android-app`, `javascript`, `data`, `blob`, `vbscript`, `market`, `tel`, `sms`, `mailto`) — of beter nog: gebruik een allowlist (`https`, `http`, `app`, plus eventuele expliciete omroepschema's zoals `vtmgo`, `lfvp-vtmgo`) en eis `://` met een niet-lege host/authority voor web-URL's.
  - Begrens pakketnamen in `isPackage()` op max. 255 tekens en negeer `step.pkg == activity.packageName` in `AppLauncher`.
  - Overweeg op langere termijn om voor `tvg-app`-pakketten buiten `Apps.KNOWN` eerst bevestiging te vragen (of een schakelaar per M3U-bron: *"Mag apps openen"*).

---

### 2. [major] `ACTION_VIEW`-intent mist `Intent.CATEGORY_BROWSABLE`
- **Locatie:** [AppLauncher.kt:22-23](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/player/AppLauncher.kt#L22-L23)
- **Wat er mis is:** De `ACTION_VIEW`-intent voor `AppStep.Link` voegt geen `Intent.CATEGORY_BROWSABLE` toe. Daardoor kan een link uit een externe M3U ook geëxporteerde `ACTION_VIEW`-activities starten die enkel `CATEGORY_DEFAULT` hebben en bewust géén `CATEGORY_BROWSABLE` declareren (omdat ze niet door externe links aangeroepen mogen worden). Alle vier de Vlaamse apps (`be.vrt.vrtnu`, `be.vmma.vtm.zenderapp`, `be.goplay.app.tv`, `be.goplay.app`) declareren volgens de APK-analyse wél `CATEGORY_BROWSABLE` op al hun deeplink-filters.
- **Concreet faalscenario:** Een externe M3U zet `tvg-app="<systeem- of derde-partij-pakket>"` met een URI die matcht met een geëxporteerde `VIEW`+`DEFAULT` (maar niet-`BROWSABLE`) activity van een zichtbare app → `resolveActivity(pm)` vindt die activity en `startActivity()` opent een intern scherm dat niet voor externe deeplinks bedoeld was.
- **Voorgestelde oplossing:** Voeg `.addCategory(Intent.CATEGORY_BROWSABLE)` toe aan de `Intent` in [AppLauncher.kt:22](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/player/AppLauncher.kt#L22).

---

### 3. [major] Uitzetten van "Dubbele zenders samenvoegen" splitst alle 5 Play-zenders in twee kopieën waarvan één kapot is op tv
- **Locatie:** [ChannelMerger.kt:19-28](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/parse/ChannelMerger.kt#L19-L28), [flanders.m3u:6-9](file:///tmp/tg-review/code/addon/lineup/flanders.m3u#L6-L9)
- **Wat er mis is:** In `flanders.m3u` heeft elke Play-zender twee regels met dezelfde `tvg-id` binnen dezelfde bron (`be.goplay.app.tv` en `be.goplay.app`). `ChannelMerger.merge()` voegt regels met dezelfde `tvg-id` echter **alleen** samen wanneer `mergeDuplicates == true` (omdat `base` alleen dan met `"tvg:"` begint). Wanneer `mergeDuplicates == false` wordt `base = "src:1:play.be"`, waarna de `else`-tak aparte sleutels `"src:1:play.be"` en `"src:1:play.be#2"` aanmaakt.
- **Concreet faalscenario:** Gebruiker zet in *Instellingen* → *Dubbele zenders samenvoegen* op **Uit** (de uitleg zegt: *"Uit: elke bron houdt haar eigen kopie"*) → de gids en zenderlijst tonen ineens **18 zenders i.p.v. 13**: Play, Play Fictie, Play Actie, Play Crime en Play Reality staan er elk dubbel met identiek nummer en identieke naam. Drukken op OK op het tweede exemplaar op een Android TV (waar alleen `be.goplay.app.tv` geïnstalleerd is) faalt met de toast *"Installeer Play (gsm-app) om Play te kijken"* zonder terugval op Play voor tv.
- **Voorgestelde oplossing:** Voeg binnen dezelfde bron (`sourceId`) opeenvolgende of gelijk-geïdentificeerde app-regels (`r.app != null && tvg != null`) met dezelfde `tvg-id` altijd samen tot één zender, ook wanneer `mergeDuplicates == false` (bv. door voor app-regels binnen een bron dezelfde `base`-sleutel te hergebruiken wanneer `byKey[base]` ook een app-zender van die bron is). Dek dit af met een unit test in `ChannelMergerTest`.

---

### 4. [major] `prefs.lastRefresh` wordt ook bijgewerkt na een volledig mislukte vernieuwing (offline eerste start)
- **Locatie:** [Repository.kt:127](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/data/Repository.kt#L127), [Repository.kt:87-90](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/data/Repository.kt#L87-L90), [MainActivity.kt:95](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/ui/MainActivity.kt#L95)
- **Wat er mis is:** `MainActivity.onCreate()` roept direct bij de eerste start `repo.refreshIfStale()` aan. In `runRefresh()` wordt `prefs.lastRefresh = System.currentTimeMillis()` altijd uitgevoerd, ook wanneer alle bronnen en/of de gids mislukten (`errors > 0`).
- **Concreet faalscenario:** De beheerder start de app voor het eerst terwijl de tv nog geen wifi heeft (of voordat `guide.xml` online staat). De 13 gebundelde zenders laden wel, maar `runRefresh()` faalt volledig en laat de gids leeg — en zet toch `lastRefresh = nu`. Vijf minuten later, met werkende wifi, heropent de beheerder de app. `refreshIfStale()` ziet dat `lastRefresh` jonger is dan 12 uur (`refreshHours = 12`) en doet niets. De gids blijft 12 uur leeg tot de gebruiker handmatig op *Vernieuwen* drukt.
- **Voorgestelde oplossing:** Werk `prefs.lastRefresh` alleen bij als er geen fouten waren (`if (errors == 0) prefs.lastRefresh = System.currentTimeMillis()`), of pas een korte retry-termijn toe bij fouten.

---

### 5. [minor] Fouten bij de header-gids (`url-tvg`) zijn onzichtbaar onder *Bronnen* en vertekenen de foutteller
- **Locatie:** [Repository.kt:112](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/data/Repository.kt#L112), [Repository.kt:123](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/data/Repository.kt#L123), [Repository.kt:130](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/data/Repository.kt#L130), [Repository.kt:146](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/data/Repository.kt#L146), [Repository.kt:165](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/data/Repository.kt#L165)
- **Wat er mis is:** De gids `guide.xml` komt uit de `#EXTM3U url-tvg`-kop van `flanders.m3u`, niet uit een aparte `SourceType.XMLTV`-bron. In `readGuides()` is `xmltvSource` daardoor `null`, zodat een mislukte gidsdownload nergens op een bron wordt opgeslagen. Daarnaast telt `errors` zowel het M3U-falen als het gidsfalen op als "bronnen". (Ook toont *Bronnen* bij succes `"18 zenders"` voor de ruwe M3U-regels, terwijl *Start* `"13 zenders"` zegt.)
- **Concreet faalscenario:**
  1. `flanders.m3u` staat online (200 OK), maar `guide.xml` is nog niet gepubliceerd of tijdelijk onbereikbaar (404). De navigatiebalk links wordt rood: `"1 bron kon niet gelezen worden"`. De gebruiker opent *Bronnen* om te zien wat misging, maar ziet bij *Vlaamse zenders* een normale groene/grijze status `"18 zenders · gelezen …"` zonder foutmelding.
  2. Zowel `flanders.m3u` als `guide.xml` falen (bv. offline): bij 1 geconfigureerde bron meldt de balk `"2 bronnen konden niet gelezen worden"`.
- **Voorgestelde oplossing:** Schrijf een gidsfout (wanneer `xmltvSource == null`) weg bij de bron(nen) die die `epgUrl` leverden, of meld in de statusbalk apart dat de gids niet gelezen kon worden.

---

### 6. [minor] `resolveActivity(pm)` in `AppLauncher` blokkeert links naar niet-TV-apps buiten `<queries>`
- **Locatie:** [AppLauncher.kt:22-23](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/player/AppLauncher.kt#L22-L23)
- **Wat er mis is:** `AppLauncher` controleert `.takeIf { it.resolveActivity(pm) != null }` alvorens `startActivity(intent)` aan te roepen. Voor de 4 Vlaamse apps (en de overige 12 in `Apps.KNOWN`) is dat geen probleem omdat ze expliciet in `<queries>` staan. Voor een door de gebruiker toegevoegde M3U met een onbekend pakket zonder `LEANBACK_LAUNCHER` en zonder `https`-filter (bv. een gsm-app met een eigen schema `myapp://` of `http://`) geeft `resolveActivity(pm)` op Android 11+ (`targetSdk = 34`) echter `null` terug wegens package visibility, hoewel `startActivity(intent)` zelf wél zou werken. Het commentaar noemt het voorkomen van een browser-fallback als reden, maar `setPackage(step.pkg)` voorkomt dat al volledig en `ActivityNotFoundException` wordt op regel 30 al opgevangen.
- **Concreet faalscenario:** Gebruiker voegt een M3U-regel toe met `tvg-app="com.andere.gsmapp"` (geïnstalleerd, geen `LEANBACK_LAUNCHER`, geen `https`-filter) en URL `andereapp://live/1`. `resolveActivity(pm)` geeft `null` → de link wordt overgeslagen en de gebruiker krijgt `"Installeer com.andere.gsmapp om … te kijken"`.
- **Voorgestelde oplossing:** Laat `.takeIf { it.resolveActivity(pm) != null }` weg en vertrouw op `setPackage(step.pkg)` + `catch (ActivityNotFoundException)` (met behoud van `CATEGORY_BROWSABLE` uit bevinding 2).

---

### 7. [minor] Gebundelde `assets/flanders.m3u` wordt bij een APK-update niet vernieuwd zolang Pages 404 geeft
- **Locatie:** [Repository.kt:65-75](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/data/Repository.kt#L65-L75)
- **Wat er mis is:** Zodra `addDefaultSource()` één keer gedraaid heeft, zet het `prefs.defaultSourceAdded = true` en keert het bij volgende starts direct terug.
- **Concreet faalscenario:** De beheerder installeert v0.1.0 terwijl `https://s-v-d-v.github.io/TellyGrid.be/flanders.m3u` nog niet op GitHub Pages staat. Na de eerste test op de tv worden verbeterde Play- of VTM GO-links in de APK gezet en als v0.1.1 over v0.1.0 geïnstalleerd (terwijl Pages nog 404 geeft). De app behoudt de oude v0.1.0-regels uit SQLite totdat `flanders.m3u` online staat of de app-gegevens op de tv gewist worden.
- **Voorgestelde oplossing:** Publiceer `flanders.m3u` op GitHub Pages, of laat `addDefaultSource()` zolang de standaardbron `lastRefresh == 0L` heeft de gebundelde `assets/flanders.m3u` opnieuw inlezen wanneer de inhoud (of `BuildConfig.VERSION_CODE`) gewijzigd is.

---

### 8. [minor] Samengevoegde app-zender maakt eigen streambron voor dezelfde `tvg-id` onbereikbaar
- **Locatie:** [Models.kt:70](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/model/Models.kt#L70), [Playback.kt:22](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/player/Playback.kt#L22)
- **Wat er mis is:** `Channel.opensApp` is `streams.any { it.app != null }` en `Playback.choose()` kiest dan altijd `OpenApp` zonder terugval op eventuele HTTP-streams in `ch.streams`. Dit is gedocumenteerd als bewuste ontwerpkeuze (`Playback.kt:17-18`), maar heeft als bijeffect dat een gebruiker die een eigen HDHomeRun of IPTV-playlist toevoegt met bv. `VRT1.be`, die stream nooit kan afspelen zolang *Vlaamse zenders* én *Dubbele zenders samenvoegen* aan staan — en uitzetten van samenvoegen triggert momenteel bevinding 3.
- **Concreet faalscenario:** Gebruiker voegt eigen M3U met speelbare `VRT1.be`-stream toe op een tv zonder VRT MAX → OK op VRT 1 toont `"Installeer VRT MAX om VRT 1 te kijken"` in plaats van de stream af te spelen.
- **Voorgestelde oplossing:** Zodra bevinding 3 opgelost is, kan de gebruiker desgewenst samenvoegen uitzetten of *Vlaamse zenders* uitschakelen; vermeld dit desnoods kort in de omschrijving onder *Bronnen* of *Instellingen*.

---

### 9. [minor] `.coerceAtLeast(0)` bij ontbrekende zenderindex opent zender 0 (pre-existing TV Hub)
- **Locatie:** [GuideScreen.kt:112](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/ui/GuideScreen.kt#L112), [ChannelViews.kt:86](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/ui/ChannelViews.kt#L86), [HomeScreen.kt:65](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/ui/HomeScreen.kt#L65)
- **Wat er mis is:** Wanneer `indexOfFirst { ... }` of `h.bindingAdapterPosition` gelijk is aan `-1` (`NO_POSITION`), zet `.coerceAtLeast(0)` dat om naar `0`, waardoor per ongeluk de eerste zender in de lijst wordt geopend. `Playback.choose(list, index)` vangt `-1` al veilig op met `list.getOrNull(index) ?: return null`.
- **Concreet faalscenario:** Gebruiker opent in de Gids het detaildialoog van Ketnet; op de achtergrond verwijdert een vernieuwing of bronwijziging Ketnet uit `shown`. Gebruiker klikt op *"Nu kijken"* → `indexOfFirst` geeft `-1` → `.coerceAtLeast(0)` geeft `0` → VTM GO wordt geopend i.p.v. niets te doen.
- **Voorgestelde oplossing:** Verwijder `.coerceAtLeast(0)` op alle drie de plekken.

---

### 10. [minor] Toevoegen van een bron tijdens lopende eerste vernieuwing slaat verversing stil over (pre-existing TV Hub)
- **Locatie:** [Repository.kt:92-95](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/data/Repository.kt#L92-L95), [Repository.kt:179-183](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/data/Repository.kt#L179-L183), [MainActivity.kt:95-96](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/ui/MainActivity.kt#L95-L96)
- **Wat er mis is:** Bij eerste start draait `refreshIfStale()` al op de achtergrond terwijl `OnboardingActivity` openstaat. Als de gebruiker tijdens die lopende refresh (bv. bij een trage netwerkverbinding of 15s time-out) een eigen bron opslaat, roept `saveSource()` `refreshAll()` aan, dat stil terugkeert omdat `refreshJob?.isActive == true`.
- **Concreet faalscenario:** Eerste start met traag netwerk → gebruiker voegt in Onboarding een eigen XMLTV-bron toe en slaat op → de lopende `runRefresh()` had de nieuwe bron niet in zijn lijst; de nieuwe bron blijft op *"Nog niet gelezen"* staan tot een handmatige vernieuwing.
- **Voorgestelde oplossing:** Markeer een openstaande herverversing (`pendingRefresh = true`) als `refreshAll()` tijdens een actieve job wordt aangeroepen, en voer die direct na afloop alsnog uit.

---

### 11. [nit] Kleine onvolkomenheden in `lineup/make_m3u.py`
- **Locatie:** [make_m3u.py:26](file:///tmp/tg-review/code/addon/lineup/make_m3u.py#L26), [make_m3u.py:55](file:///tmp/tg-review/code/addon/lineup/make_m3u.py#L55), [make_m3u.py:98](file:///tmp/tg-review/code/addon/lineup/make_m3u.py#L98)
- **Wat er mis is:**
  - Regel 26/55: `LINK` (`[^\s"]+`) laat enkele aanhalingstekens (`'`) toe, wat de shell-escaping `-d '{r['link']}'` op regel 98 zou breken; ook worden `intent:`/`javascript:` niet expliciet geweigerd.
  - Regel 98: `adb shell am start -W -a android.intent.action.VIEW -d '{r['link']}' {r['app']}` geeft `{r['app']}` als los positioneel argument mee in plaats van `-p {r['app']}` (zoals in `2026-12-16-deeplinks.md:27-32`). `[unverified]` of elke Android TV-build (SDK 26–34) een losse pakketnaam na `-d` consistent als `setPackage` aanvaardt.
- **Concreet faalscenario:** Een toekomstige URL met `'` levert een gebroken shell-opdracht op bij `--adb`; op een toestel waar `am start` een expliciete `-p`-vlag verwacht, kan het testcommando mislukken of zonder pakketbeperking starten `[unverified]`.
- **Voorgestelde oplossing:** Gebruik `shlex.quote(r["link"])` en `-p {r['app']}` in `adb()`, en verbied `'` plus ongewenste schema's in `mistakes()`.

---

### 12. [nit] CI draait geen `lintDebug`
- **Locatie:** [addon.yml:66](file:///tmp/tg-review/code/.github/workflows/addon.yml#L66), [build.gradle.kts:49-53](file:///tmp/tg-review/code/addon/app/build.gradle.kts#L49-L53)
- **Wat er mis is:** `app/build.gradle.kts` configureert Android Lint met `abortOnError = true` (specifiek voor banner- en Leanback-controles), maar CI voert enkel `./gradlew test assembleDebug` uit zonder `lintDebug`.
- **Concreet faalscenario:** Een toekomstige wijziging die een ontbrekende Leanback-banner, verkeerde manifest-vlag of SDK-API-fout introduceert, passeert CI onopgemerkt.
- **Voorgestelde oplossing:** Verander regel 66 in `./gradlew test lintDebug assembleDebug`.

---

### 13. [nit] Synchrone SQLite-lezing op de hoofdthread bij `autoPlay` (pre-existing TV Hub)
- **Locatie:** [MainActivity.kt:174-179](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/ui/MainActivity.kt#L174-L179)
- **Wat er mis is:** `autoPlayWhenReady()` draait in `MainScope()` (hoofdthread) en roept `repo.recents()` (synchrone `SQLiteDatabase.rawQuery`) rechtstreeks aan zonder `withContext(Dispatchers.IO)`.
- **Concreet faalscenario:** Bij ingeschakelde instelling *"Een zender starten bij het openen"* blokkeert een trage flash-opslag op een budget-tv kort de UI-thread tijdens opstart.
- **Voorgestelde oplossing:** Wikkel `repo.recents()` in `withContext(Dispatchers.IO)` (net zoals in [HomeScreen.kt:50](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/ui/HomeScreen.kt#L50)).

*(Extra achtergrondnoot bij grote bestanden, pre-existing uit TV Hub: `BufferedReader.readLine()` in [M3uParser.kt:37](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/parse/M3uParser.kt#L37) leest een volledige regel in RAM tot max. 64 MB vóór `line.length > MAX_LINE` kan ingrijpen, en [Http.kt:34](file:///tmp/tg-review/code/addon/app/src/main/java/be/svdv/tvgids/data/Http.kt#L34) staat een HTTPS→HTTP-redirect toe. Niet relevant voor de eigen GitHub Pages-bronnen, wel goed om te weten bij externe M3U's.)*

---

## Eindoordeel

**Veilig om op de eigen tv van de beheerder te installeren om te testen: JA.**

**Waarom:**
- Er zijn **geen blockers** voor een testinstallatie op de eigen tv.
- De app vraagt alleen de `INTERNET`-permissie, schakelt back-ups uit, exporteert enkel `MainActivity`, gebruikt een eigen `applicationId` (`be.svdv.tvgids`, dus geen conflict met TV Hub) en voldoet met `module_card.xml` aan CleanYourTV spec 1.
- De standaardzenderlijst (`flanders.m3u`) is door de beheerder zelf opgesteld, gebundeld in de APK en verwijst uitsluitend naar de vier bekende Vlaamse omroep-apps met schone `https://`- of `app://`-adressen. De app-route is crashvrij en voorkomt betrouwbaar dat app-zenders in de Media3-speler belanden.
- **Aandachtspunten tijdens het testen (en vóór verspreiding naar derden of gebruik met onvertrouwde M3U's):**
  1. Laat *Instellingen → Dubbele zenders samenvoegen* op **Aan** staan (anders splitst bevinding 3 alle Play-zenders).
  2. Zorg dat de tv bij de eerste start online is (of druk handmatig op *Vernieuwen* zodra `guide.xml` en `flanders.m3u` op GitHub Pages staan, wegens bevinding 4).
  3. Los vóór bredere verspreiding zeker **bevindingen 1 t.e.m. 4** op (`CATEGORY_BROWSABLE`, strengere `isAppLink`/`tvg-app`-beveiliging, `ChannelMerger` bij `mergeDuplicates = false`, en `lastRefresh` alleen bij succes bijwerken).
