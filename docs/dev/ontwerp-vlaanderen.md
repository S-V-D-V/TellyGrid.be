# Ontwerp: TellyGrid → Vlaanderen

Doel: de fork van TellyGrid toont een gids voor 13 Vlaamse zenders en opent elke zender in VRT MAX, VTM GO of Play. De gids komt van open-epg.com via GitHub Pages.

## Gekozen vorm

| | A. Tabellen vervangen, VK-modules schrappen | B. Regio-abstractie (VK + BE naast elkaar) |
|---|---|---|
| Diff | klein: data-tabellen + verwijderingen | groot: nieuwe laag door alle UI |
| Eigenaar van de zenderdata | `ChannelCatalog` + `ProviderRegistry`, zoals nu | per regio een catalogus plus een keuzemechanisme |
| Waarde voor de gebruiker | gelijk | geen extra waarde, want we hebben alleen Vlaanderen nodig |

**Keuze: A.** De zendertabel blijft de enige eigenaar van zender → app → link. Alle code die alleen voor het VK bestaat, verdwijnt.

## Datavorm

```kotlin
enum class ProviderId { VRT_MAX, VTM_GO, PLAY, OWNED_STREAM }

ProviderRegistry.vrtMax = ProviderApp(VRT_MAX, "VRT MAX", packageCandidates = ["be.vrt.vrtnu"], discoveryTerms = ["vrt", "vrt max", "vrtnu"], discoveryUris = ["https://www.vrt.be/vrtmax/"])
ProviderRegistry.vtmGo  = ProviderApp(VTM_GO,  "VTM GO",  ["be.vmma.vtm.zenderapp"], ["vtm", "vtm go"], ["https://www.vtmgo.be/vtmgo"])
ProviderRegistry.play   = ProviderApp(PLAY,    "Play",    ["be.goplay.app", "be.goplay.app.tv"], ["play", "goplay"], ["https://www.play.tv/"])
```

`CatalogChannel` verliest `terrestrialLcn`. `number` = het Telenet-zendernummer (vertrouwd voor Vlaamse kijkers, gemeten via de Telenet-kanaal-API op 2026-12-16).

| id | xmlTvId (open-epg) | nr | naam | app | channelUri | categorie |
|---|---|---|---|---|---|---|
| vtm | VTM.be | 1 | VTM | VTM GO | null | ENTERTAINMENT |
| vrt1 | VRT1.be | 2 | VRT 1 | VRT MAX | https://www.vrt.be/vrtmax/livestream/video/vrt1/ | ENTERTAINMENT |
| play | Play.be | 3 | Play | Play | https://www.play.tv/live-kijken/play | ENTERTAINMENT |
| vrt-canvas | CANVAS.be | 4 | VRT Canvas | VRT MAX | https://www.vrt.be/vrtmax/livestream/video/vrt-canvas/ | DOCUMENTARY |
| vtm2 | VTM2.be | 5 | VTM 2 | VTM GO | null | ENTERTAINMENT |
| play-fictie | PlayFictie.be | 6 | Play Fictie | Play | https://www.play.tv/live-kijken/play-fictie | ENTERTAINMENT |
| vtm3 | VTM3.be | 7 | VTM 3 | VTM GO | null | ENTERTAINMENT |
| vtm4 | VTM4.be | 9 | VTM 4 | VTM GO | null | ENTERTAINMENT |
| play-actie | PlayActie.be | 11 | Play Actie | Play | https://www.play.tv/live-kijken/play-actie | ENTERTAINMENT |
| ketnet | Ketnet.be | 12 | Ketnet | VRT MAX | https://www.vrt.be/vrtmax/livestream/video/ketnet/ | KIDS |
| play-crime | PlayCrime.be | 14 | Play Crime | Play | https://www.play.tv/live-kijken/play-crime | ENTERTAINMENT |
| play-reality | PlayReality.be | 21 | Play Reality | Play | null | ENTERTAINMENT |
| vtm-gold | VTMGold.be | 23 | VTM Gold | VTM GO | null | ENTERTAINMENT |

Waarom sommige `channelUri` null zijn:
- VRT en Play hebben Verified App Links: `assetlinks.json` op www.vrt.be en www.play.tv bevatten respectievelijk `be.vrt.vrtnu` en `be.goplay.app`. Deze URL's geven HTTP 200 (gemeten).
- `AppHandoffLauncher` stuurt een link alleen naar een app die verklaart hem te kunnen openen (`canHandle`), en valt anders terug op het startscherm van de app. Een foute link opent dus nooit een browser.
- VTM GO heeft geen `assetlinks.json` (404) en `play-reality` geeft 404. Die zenders openen daarom de app zelf, tot een test op een toestel iets beters aantoont.

## Wat verdwijnt (VK-only)

- Gidsbronnen: `SkyGuideRepository` (hernoemen naar `GuideRepository`), `PlutoGuideRepository`, `epg/sky-uk.channels.xml`, `epg/pluto-uk.channels.xml`, `scripts/update-sky-guide.ps1`, `scripts/merge-xmltv.mjs`, `assets/sky-guide.xml`.
- Programmalinks: `BbcIplayerCatalogue.kt`, `BbcIplayerProgrammeLink.kt`, `PrimeVideoProgrammeLink.kt`, `DiscoveryProgrammeLink.kt`, `playback/DiscoveryChannelAutomation.kt` en de BBC-shelf op Home.
- Tuner: `playback/NativeTvChannelLauncher.kt`, `ui/NativeTvPlayerScreen.kt`, `terrestrialLcn` en alle "Freeview wrapper"-logica in `UnifiedGuideApp.kt`. Vlaanderen heeft geen DVB-T meer.
- Gidsfilters `FREEVIEW` en `PLUTO` in `GuidePreferences.kt`. In de plaats komen filters per omroep: VRT, VTM en Play.
- VK-logo's in `assets/channel-logos/`.

## Wat blijft (generiek)

Gidsraster, zoeken, filters, favorieten, herinneringen, Home met Preview/Watch Next van geïnstalleerde apps, toegankelijkheidsdienst voor de Home-knop, afstandsbedieningsknoppen, Apps-scherm, `TiviMate` (een generieke IPTV-app die ook in België gebruikt wordt), Media3-speler (enkel voor gelicentieerde streams, nu ongebruikt).

## Gids

- `.github/workflows/guide.yml`: dagelijks om 19:05 UTC (20:05 CET), plus handmatig. Het haalt `belgium.xml.gz` één keer op, filtert met `scripts/filter-guide.py` tot `epg/flanders.channels.xml`, en publiceert `guide.xml` op GitHub Pages.
- `EPG_URL` standaard `https://s-v-d-v.github.io/TellyGrid.be/guide.xml`.
- Waarom Pages? Gemeten op 2026-12-16, 6 verzoeken per host vanaf deze machine. Pages (Fastly, server in Brussel) haalde warm ~0,14 s, met gzip en `max-age=600`. raw.githubusercontent ook ~0,14 s, maar zonder Pages-caching. jsDelivr ~0,18 s warm en 1,4 s koud. Pages heeft dus de snelste en stabielste route, en de TV's raken open-epg (max. 20 downloads/dag) nooit aan.
- `assets/flanders-guide.xml`: een momentopname als terugval. Die verloopt na 2 dagen, daarna toont de app de demodata.
- `hasUsableListings` voor de kern = minstens 2 van `vrt1`, `vtm` en `play` met echte programma's.

## Overige aanpassingen

- `applicationId` wordt `be.svdv.tellygrid`, zodat de app naast de VK-versie kan staan. De Kotlin-`namespace` blijft `io.github.lozza.tellygrid`, om de diff klein te houden.
- `AppUpdater` leest releases van `S-V-D-V/TellyGrid.be`, niet van lozza. Anders zou de app een VK-APK als update aanbieden.
- `SampleGuideRepository` krijgt Vlaamse demo-rijen.
- De UI-teksten vertalen naar het Nederlands gebeurt in een aparte, latere stap.

## Verificatie

- CI (`Android APK`-workflow) moet groen zijn: `./gradlew test assembleDebug`.
- Nieuwe unit tests:
  - (1) elke `xmlTvId` in `ChannelCatalog` staat in `epg/flanders.channels.xml`, en omgekeerd;
  - (2) de parser zet een open-epg-fragment om naar 13 kanalen met programma's;
  - (3) VRT- en Play-kanalen hebben een https-channelUri op hun geverifieerde domein, VTM-kanalen geen;
  - (4) er zijn geen dubbele zendernummers.
- Op een toestel (nog te doen): zie `docs/dev/toesteltest.md`.
