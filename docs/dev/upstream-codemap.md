# Codekaart van upstream TellyGrid (Gemini, how explorer, 2026-12-16)

Gemaakt door Gemini via de pstack-runner (read-only) op upstream-commit `c702d01`. Dit beschrijft de VK-code **vóór** de Vlaamse aanpassing. Gebruik het als kaart, controleer details in de code.

# TellyGrid → TellyGrid.be Adaptation Map

---

## 1. Architecture Overview

### Startup flow
1. **`MainActivity.onCreate`** ([MainActivity.kt:62-263](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/MainActivity.kt#L62-L263)) constructs `AppHandoffLauncher`, `TiviMateRecents`, `NativeTvChannelLauncher`, `TvAppDiscovery`, and initial placeholder channels from `SampleGuideRepository().channels()` (`MainActivity.kt:68, 99`).
2. Checks `HomeOverrideAccessibilityService.isEnabled(this)` and `SharedPreferences("home_override_setup")["skipped"]` (`MainActivity.kt:70-71`). If disabled and not skipped, renders `HomeOverrideSetupScreen` (`MainActivity.kt:160-169`); otherwise renders `UnifiedGuideApp` (`MainActivity.kt:171-260`).
3. Registers a dynamic `BroadcastReceiver` for `ACTION_PACKAGE_ADDED/REMOVED/CHANGED/REPLACED` to refresh `installedApps` and `suggestedApps` (`MainActivity.kt:74-85, 112-117`).
4. Instantiates `GuideViewModel` ([GuidePreferences.kt:273-327](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuidePreferences.kt#L273-L327)), which:
   - runs one-way legacy `SharedPreferences("provider_apps")` migration into DataStore `"tellygrid_guide"` (`GuidePreferences.kt:149-165, 284`),
   - clears `timeline_start_epoch_ms` before emitting settings so cold launch always starts on today (`GuidePreferences.kt:276-277`).
5. Launches 5 Compose `LaunchedEffect` coroutines (`MainActivity.kt:120-158`):
   - **Guide load**: `SkyGuideRepository(this).load()` on `Dispatchers.IO` → updates `channels` and `guideStatus`.
   - **Auto-update check**: `AppUpdater.checkIfDue(this)` (every 6h against `lozza/TellyGrid` GitHub Releases).
   - **Android TV recommendations**: if `READ_TV_LISTINGS` is granted, `TvPublishedRecommendationsRepository.load().withLocalWatchNext(tiviMateRecents.load())`.
   - **BBC iPlayer shelf**: if a BBC package candidate is installed, `BbcIplayerCatalogueRepository.load()`.
   - **Reminders**: `guideViewModel.reconcileReminders(notificationsAllowed)` via `AlarmManager`.

### Screens & navigation
Navigation is driven by boolean/nullable Compose state inside `UnifiedGuideApp` ([UnifiedGuideApp.kt:94-147, 312-550](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/UnifiedGuideApp.kt#L94-L147)), not Jetpack Navigation:

- **Setup gate**: `HomeOverrideSetupScreen` ([HomeOverrideSetupScreen.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/HomeOverrideSetupScreen.kt)) — first-run Accessibility setup (skippable).
- **Launcher mode (`showingHome == true`)**:
  - `LauncherHomeScreen` ([LauncherScreens.kt:148](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/LauncherScreens.kt#L148)) — rotating hero banner, Your Apps row, Watch Next, TiviMate row, BBC iPlayer row, app-published Preview Program shelves, `ON NOW`, `RECOMMENDED SERIES/MOVIES`, per-provider live TV shelves, Browse tiles, and launcher-setup footer.
  - `LauncherAppsScreen` (`showingApps`, [LauncherScreens.kt:534](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/LauncherScreens.kt#L534)) — All Apps grid + Home App Settings (reorder/pin apps, toggle Watch Next publishers).
  - `LauncherFavouritesScreen` (`showingFavourites`, [LauncherScreens.kt:1298](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/LauncherScreens.kt#L1298)) — 4-column grid of saved shows (`APP`, `BBC_IPLAYER`, `GUIDE`).
- **Guide & overlays (`showingHome == false`)**:
  - `GuideScreen` (default, [GuideScreen.kt:100](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/GuideScreen.kt#L100)) — top nav + selected programme summary/artwork, 3-day `GuideDateStrip`, 2-hour `TimelineHeader`, `LazyColumn` of `ChannelTimelineRow`s.
  - `ProgrammeDetailsScreen` (`details != null`, [ProgrammeDetailsScreen.kt:43](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/ProgrammeDetailsScreen.kt#L43)) — Watch, Add/Remove Favourite Show, Favourite Channel, Set/Cancel Reminder, Hide Channel.
  - `GuideFilterScreen` (`showingFilter`, [GuideFilterScreen.kt:43](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/GuideFilterScreen.kt#L43)) — category (`GuideFilter`) + provider (`ProviderId?`) filter picker.
  - `GuideSearchScreen` (`showingSearch`, [GuideSearchScreen.kt:56](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/GuideSearchScreen.kt#L56)) — local search across upcoming programmes grouped by On now / Starting soon / Later.
  - `ProviderSetupScreen` (`showingSetup`, [ProviderSetupScreen.kt:47](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/ProviderSetupScreen.kt#L47)) — Settings hub opening `AppUpdateScreen`, `RemoteButtonsScreen`, `GuidePreferencesScreen`, Android TV settings, and per-provider app binding + enable/disable.
  - `NativeTvPlayerScreen` (`nativeChannel != null`, [NativeTvPlayerScreen.kt:17](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/NativeTvPlayerScreen.kt#L17)) — in-app `TvView` tuner player (UK Freeview/Philips).
  - `PlayerScreen` (`playerTarget != null`, [PlayerScreen.kt:25](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/PlayerScreen.kt#L25)) — in-app Media3/ExoPlayer for `PlaybackTarget.LicensedStream` (unused by catalog).

### Data flow: XMLTV → Guide grid
1. **Feed generation**: Upstream [guide.yml](file:///home/steve/TellyGrid.be/.github/workflows/guide.yml) grabs Sky UK + Pluto UK via `iptv-org/epg`, merges with [merge-xmltv.mjs](file:///home/steve/TellyGrid.be/scripts/merge-xmltv.mjs), and deploys `guide.xml` to GitHub Pages. For Flanders, [update-guide.sh](file:///home/steve/TellyGrid.be/scripts/update-guide.sh) already downloads `open-epg.com/files/belgium.xml.gz` (once/day) and filters it by [flanders.channels.xml](file:///home/steve/TellyGrid.be/epg/flanders.channels.xml) into `build/guide.xml`, but it is not yet wired into `guide.yml` or bundled assets.
2. **Fetch & fallback (`SkyGuideRepository.load()`, [SkyGuideRepository.kt:20-86](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/SkyGuideRepository.kt#L20-L86))**:
   - Priority order: (a) cached `filesDir/sky-guide.xml` if `< 30 min` old → (b) HTTPS GET `BuildConfig.EPG_URL` (saved to `filesDir/sky-guide.xml`) → (c) stale `filesDir/sky-guide.xml` → (d) bundled `assets/sky-guide.xml` → (e) `SampleGuideRepository().channels()`.
   - Every XMLTV candidate (a–d) must pass `hasUsableSkyListings(channels)` (`SkyGuideRepository.kt:114-120`), which **hardcodes UK channel IDs** (`bbc-one`, `bbc-two`, `itv1`, `channel-4`, `five`).
   - Passing results run `mergeGuideSchedules()` (`SkyGuideRepository.kt:123-143`) to fill channels whose feed had only placeholders from bundled/demo fallback, then `PlutoGuideRepository.enrich()` overlays Pluto JSON API schedules.
3. **XMLTV parsing (`XmlTvGuideParser.parse()`, [XmlTvGuideParser.kt:14-126](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/XmlTvGuideParser.kt#L14-L126))**:
   - Streams `<programme>` elements only (`<channel>` elements are ignored); drops entries where `!endsAt.isAfter(now)`.
   - Maps strictly over `ChannelCatalog.channels`, joining by `catalog.xmlTvId`, deduplicating by `id`, sorting by `startsAt`, capping at `.take(96)`, and inserting a 24-hour `${catalog.xmlTvId}-listings-unavailable` placeholder when empty.
4. **Enrich, filter & sort**: `UnifiedGuideApp` appends `TiviMate.guideChannels(...)` (`UnifiedGuideApp.kt:149-152`), then `forGuideSettings()` (`GuidePreferences.kt:374-407`) drops hidden channels and disabled providers, applies `GuideFilter` + `providerFilter`, and orders by `channelOrder` (tie-breaking by `channel.number`).
5. **Grid rendering (`GuideScreen.kt:123-324, 660-738`)**: Renders a 120-minute window (`windowMinutes = 120L`), 3-day date strip (`sevenDayGuideDates`), and clips each channel's overlapping programmes to `[windowStart, windowEnd]` inside `ChannelTimelineRow`.

---

## 2. File-by-File Inventory & Classification

### Kotlin sources (`app/src/main/java/io/github/lozza/tellygrid/`)

#### Entry point
| File | Classification | Summary & key lines |
|---|---|---|
| [MainActivity.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/MainActivity.kt) | **ADAPT** | Activity lifecycle, permissions, DataStore ViewModel, and Compose root. Remove `TiviMateRecents`/`TiviMate` (L65, 139, 178-194), `NativeTvChannelLauncher` (L66, 220-226), `BbcIplayerCatalogueRepository`/episodes (L102, 144-154, 198-201); update `"Loading Sky listings…"` / fallback text (L100, 127) and `EXTRA_DESTINATION` if package changes (L362). |

#### `data/`
| File | Classification | Summary & key lines |
|---|---|---|
| [GuideModels.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuideModels.kt) | **ADAPT** | Core models (`ProviderId`, `GuideCategory`, `ProviderApp`, `ProviderProgrammeIntent`, `PlaybackTarget`, `Programme`, `GuideChannel`). Replace UK `ProviderId` entries (L5-16) with Flemish providers (`VRT_MAX`, `VTM_GO`, `PLAY`); optionally drop `GuideCategory.FAST` (L26), `terrestrialLcn` (L94), `PublishedChannel` (L98-101), `LicensedStream` (L75-78). |
| [ProviderRegistry.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/ProviderRegistry.kt) | **ADAPT** | Static registry of `ProviderApp` definitions (`all`, L73). Replace all 9 UK providers (L4-73) with VRT MAX (`be.vrt.vrtnu`), VTM GO (`be.vmma.vtm.zenderapp`), and Play (`be.goplay.app`). |
| [ChannelCatalog.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/ChannelCatalog.kt) | **ADAPT** | Authoritative channel lineup (`CatalogChannel`, `ChannelCatalog.channels`, `byId`, `byXmlTvId`). Replace UK channels, `nowChannelUri`, `plutoChannelUri`, and `terrestrialLcn` (L19-178) with the 13 Flemish channels and their open-epg `xmlTvId`s. |
| [ChannelLogoCatalog.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/ChannelLogoCatalog.kt) | **ADAPT** | Maps channel `id` → `"asset:///channel-logos/$channelId.png"` (L93-94) and stores upstream PNG URLs for the bundler script (L8-91). Replace with Flemish channel IDs/logos (or parse `<channel><icon>` from XMLTV). |
| [SkyGuideRepository.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/SkyGuideRepository.kt) | **ADAPT** | Fetches, caches, validates, and merges XMLTV guide data. Remove `PlutoGuideRepository` enrichment (L18, 77-85); replace UK core IDs in `hasUsableSkyListings` (L114-120); rename asset/cache `"sky-guide.xml"` (L16, 21) and `"Sky listings"` status strings (L30, 41, 54, 65, 73). |
| [SampleGuideRepository.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/SampleGuideRepository.kt) | **ADAPT** | Generates relative-time fallback demo schedule when live/cached/bundled guides are unusable. Replace UK channels/providers/LCNs (L13-20, 46) with Flemish channels. |
| [XmlTvGuideParser.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/XmlTvGuideParser.kt) | **ADAPT** | Streams XMLTV `<programme>` tags and maps them onto `ChannelCatalog.channels`. Remove `discoveryplus` episode-num branch (L56) and `DiscoveryProgrammeLink`/`BbcIplayerProgrammeLink` calls (L75-78); consider raising `.take(96)` (L95) for short-programme channels like Ketnet and optionally parsing `<channel><icon>` for logos. |
| [GuidePreferences.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuidePreferences.kt) | **ADAPT** | DataStore (`tellygrid_guide`) persistence, `GuideViewModel`, `GuideFilter`, `GuideSettings`, reminders codec, and `forGuideSettings()`. Remove UK `GuideFilter` entries `FREEVIEW`, `FAST`, `TIVIMATE` (L29-33, 385-390). |
| [FavouriteShows.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/FavouriteShows.kt) | **ADAPT** | Saved-show favourites model, Base64 codec, and `nextAiring()` matcher. Remove `FavouriteSource.BBC_IPLAYER`, `bbcEpisodeId`, `favouriteKeyForBbc`, `BbcIplayerEpisode.asFavourite` (L6, 24, 36, 49-56, 104, 126). |
| [GuideSearch.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuideSearch.kt) | **KEEP** | Local substring search over upcoming programmes grouped into On now / Starting soon / Later. Generic. |
| [GuideTimeline.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuideTimeline.kt) | **KEEP** | Calendar helpers (`availableGuideDates`, `sevenDayGuideDates` returning 3 days, `timelineStartForGuideDate`). Generic (only a comment mentions `Europe/London`, L42). |
| [TvPublishedRecommendations.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/TvPublishedRecommendations.kt) | **KEEP** | Reads Android TV `TvContract.PreviewPrograms` and `WatchNextPrograms` rows from installed apps. Generic. |
| [BbcIplayerCatalogue.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/BbcIplayerCatalogue.kt) | **REMOVE** | Fetches and parses BBC iBL "Most popular" JSON catalogue (`ibl.api.bbc.co.uk`). UK-only. |
| [BbcIplayerProgrammeLink.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/BbcIplayerProgrammeLink.kt) | **REMOVE** | Builds/validates Philips Freeview Play BBC AIT playback intents (`org.droidtv.epgdata`). UK-only. |
| [DiscoveryProgrammeLink.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/DiscoveryProgrammeLink.kt) | **REMOVE** | Validates `play.discoveryplus.com/video/watch/<uuid>/<uuid>` programme links. UK-only. |
| [PrimeVideoProgrammeLink.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/PrimeVideoProgrammeLink.kt) | **REMOVE** | Validates `primevideo.com` / `watch.amazon.co.uk` detail intents for `com.amazon.amazonvideo.livingroom`. UK-specific/unneeded for Flemish live guide. |
| [PlutoGuideRepository.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/PlutoGuideRepository.kt) | **REMOVE** | Enriches `PLUTO_TV` rows via `https://api.pluto.tv/v2/channels/<id>`. UK-only. |
| [TiviMate.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/TiviMate.kt) | **REMOVE** | Hardcoded TiviMate (`ar.tvplayer.tv`) Home/Guide integration and `TiviMateRecents` Watch Next shim. Out of scope (note: `withLocalWatchNext` on L159-164 is only used for `TiviMateRecents`). |

#### `playback/`
| File | Classification | Summary & key lines |
|---|---|---|
| [AppHandoffLauncher.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/AppHandoffLauncher.kt) | **ADAPT** | Launches provider handoffs (programme intent → contentUri → channelUri → Leanback/main app fallback), installed apps, and TV recommendations. Remove `PrimeVideoProgrammeLink`/`BbcIplayerProgrammeLink` (L45-48), `DiscoveryChannelAutomation` (L71-79), Pluto `plutotv://` & `EntryPoint` special cases (L26-27, 84-105), and `launch(BbcIplayerEpisode)` overload (L149-180). |
| [TvAppDiscovery.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/TvAppDiscovery.kt) | **KEEP** | Queries `PackageManager` for Leanback/Launcher apps, URI handlers, and `discoveryTerms`-based provider suggestions. Generic. |
| [HomeOverrideAccessibilityService.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/HomeOverrideAccessibilityService.kt) | **KEEP** | Optional `AccessibilityService` intercepting `KEYCODE_HOME` and user-remapped remote buttons. Generic. |
| [RemoteButtons.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/RemoteButtons.kt) | **KEEP** | Remappable remote key definitions, persistence (`tellygrid_remote_buttons`), and capture listener. Generic. |
| [ReminderScheduler.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/ReminderScheduler.kt) | **KEEP** | Local `AlarmManager` + notification scheduling and reboot reconciliation for programme reminders. Generic (update `ACTION_REMINDER` L61 if `applicationId` changes). |
| [DiscoveryChannelAutomation.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/DiscoveryChannelAutomation.kt) | **REMOVE** | Hardcoded map of 12 UK discovery+ `/channel/watch/` UUID links for `com.discovery.dplay`. UK-only. |
| [NativeTvChannelLauncher.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/NativeTvChannelLauncher.kt) | **REMOVE** | Queries Philips Freeview `content://org.droidtv.epgdvb/antenna/indextable` (`UK_DTT_ORIGINAL_NETWORK_ID = 9018`, L133) for DVB-T tuning. No free-to-air tuner in Flanders. |

#### `update/`
| File | Classification | Summary & key lines |
|---|---|---|
| [AppUpdater.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/update/AppUpdater.kt) | **ADAPT** | Checks GitHub Releases, downloads, verifies signer/versionCode, and opens Android installer. Must change `RELEASES_API` and `RELEASES_PAGE` (L42-43) from `lozza/TellyGrid` to `S-V-D-V/TellyGrid.be` (or disable auto-checks until public distribution is licensed). |
| [AppUpdateRelease.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/update/AppUpdateRelease.kt) | **KEEP** | Pure JSON release parser and semantic-version comparator. Generic. |

#### `ui/`
| File | Classification | Summary & key lines |
|---|---|---|
| [UnifiedGuideApp.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/UnifiedGuideApp.kt) | **ADAPT** | Root Compose state router and launch coordinator. Remove `isFreeviewWrapper()` (L42-45), TiviMate guide merge (L149-152), NOW/Freeview selection filtering (L171-173, 201-216), `NativeTvPlayerScreen` / `terrestrialLcn` resolution (L95, 225-233, 490-503), `FavouriteSource.BBC_IPLAYER` branch (L267-276), and `bbcIplayerEpisodes` plumbing (L55-56, 393-399). |
| [GuideScreen.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/GuideScreen.kt) | **ADAPT** | Time-grid EPG screen. Update `GuideFilter.compactLabel` (L975-988) to remove `FREEVIEW`/`FAST`/`TIVIMATE`; update `GuideSettings.headerFilterLabel` (L993-1006) with Flemish `ProviderId` names; optionally remove `terrestrialLcn` branch in `actionLabel` (L959). |
| [LauncherScreens.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/LauncherScreens.kt) | **ADAPT** | Home, Apps, and Favourites screens. Remove TiviMate Home shelf/filter (L317-329, 354), BBC iPlayer Home shelf & hero slides (L162-163, 331-352, 732-743), `FavouriteSource.BBC_IPLAYER` branches (L1358, 1363), `ProviderId.NOW` shelf naming (L396), `terrestrialLcn == null` filter (L215); adapt `isHomeStreamingApp()` (L663-670) to include Flemish broadcaster apps (`vrtnu`/`vrt max`, `vtm go`, `goplay`/`play`). |
| [ProviderSetupScreen.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/ProviderSetupScreen.kt) | **ADAPT** | Settings menu and provider-to-app selector. Remove UK `"Freeview Play"` wording (L107). |
| [ProgrammeDetailsScreen.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/ProgrammeDetailsScreen.kt) | **ADAPT** | Programme details overlay. Remove `terrestrialLcn` / local TV tuner copy (L138, 149) and `PublishedChannel` branch (L142, 153) if removed. |
| [HomeOverrideSetupScreen.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/HomeOverrideSetupScreen.kt) | **ADAPT** | First-run Accessibility guide. Generic, except L117 hardcodes `adb shell appops set io.github.lozza.tellygrid ...` (use `BuildConfig.APPLICATION_ID` if package changes). |
| [RemoteImage.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/RemoteImage.kt) | **KEEP** | In-memory + 60 MB disk image loader (`asset:///`, `content://`, `https://`) with CDN size-upgrade regexes (`largerArtworkUri`, L150-163 — `ichef.bbci.co.uk` rule on L157 is harmless). Generic. |
| [GuideFilterScreen.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/GuideFilterScreen.kt) | **KEEP** | D-pad category + provider filter picker; dynamically iterates `GuideFilter.values()` and `providers`. Generic. |
| [GuidePreferencesScreen.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/GuidePreferencesScreen.kt) | **KEEP** | Density toggle, hidden-channel restore, and Up/Down channel reordering. Generic. |
| [GuideSearchScreen.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/GuideSearchScreen.kt) | **KEEP** | Local search UI over `searchGuide()`. Generic. |
| [RemoteButtonsScreen.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/RemoteButtonsScreen.kt) | **KEEP** | UI for capturing and mapping remote buttons to `ButtonDestination`s. Generic. |
| [AppUpdateScreen.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/AppUpdateScreen.kt) | **KEEP** | UI for `AppUpdater` status, download progress, and release notes. Generic (follows `AppUpdater`). |
| [DpadLongPress.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/DpadLongPress.kt) | **KEEP** | Custom Compose modifier distinguishing short OK press vs. held OK repeat on Android TV remotes. Generic. |
| [TellyGridType.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/TellyGridType.kt) | **KEEP** | Plus Jakarta Sans variable font and `TellyGridTypography`. Generic. |
| [TvComponents.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/TvComponents.kt) | **KEEP** | Shared full-screen palette, `ScreenTitle`, `SettingsSection`, and `SettingsRow`. Generic. |
| [NativeTvPlayerScreen.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/NativeTvPlayerScreen.kt) | **REMOVE** | Full-screen Android `TvView` DVB-T tuner player. No terrestrial tuner in Flanders. |
| [PlayerScreen.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/PlayerScreen.kt) | **REMOVE** *(optional)* | Media3/ExoPlayer direct-stream screen for `LicensedStream`. Unused by the app; removing it lets you drop the 4 `androidx.media3` dependencies in `app/build.gradle.kts:60-63`. |

### Build, manifest, assets, EPG, scripts & workflows

| File | Classification | Summary & key lines |
|---|---|---|
| [app/build.gradle.kts](file:///home/steve/TellyGrid.be/app/build.gradle.kts) | **ADAPT** | Gradle config. Change default `EPG_URL` (L19-22) from `https://lozza.github.io/TellyGrid/guide.xml` to the fork's GitHub Pages URL; decide whether to change `applicationId` (L12); optionally drop `media3-*` deps (L60-63). |
| [app/src/main/AndroidManifest.xml](file:///home/steve/TellyGrid.be/app/src/main/AndroidManifest.xml) | **ADAPT** | App manifest. Replace all 16 UK `<package>` entries in `<queries>` (L51-66) with `be.vrt.vrtnu`, `be.vmma.vtm.zenderapp`, and `be.goplay.app`; remove `content://` `vnd.android.cursor.item/channel` query (L35-40) and `READ_EPG_DATA` (L5) if tuner is removed. |
| [app/src/main/res/values/strings.xml](file:///home/steve/TellyGrid.be/app/src/main/res/values/strings.xml) | **KEEP** *(or ADAPT)* | App name (`TellyGrid`) and accessibility service label/description. Generic (optionally localize to Dutch or rename to `TellyGrid.be`). |
| [app/src/main/assets/sky-guide.xml](file:///home/steve/TellyGrid.be/app/src/main/assets/sky-guide.xml) | **ADAPT** *(replace)* | Expired UK Sky XMLTV snapshot (dated `20260829`, 4,630 lines). Replace with a Flemish snapshot generated from `scripts/update-guide.sh`. |
| `app/src/main/assets/channel-logos/*.png` | **ADAPT** *(replace)* | Bundled 256×128 transparent PNGs for UK channels. Replace with Flemish channel logos (or switch to XMLTV `<channel><icon>`). |
| [epg/flanders.channels.xml](file:///home/steve/TellyGrid.be/epg/flanders.channels.xml) | **KEEP** | Already added on this fork: defines the 13 Flemish open-epg channel IDs (`VRT1.be` … `PlayCrime.be`) and display names. |
| [epg/sky-uk.channels.xml](file:///home/steve/TellyGrid.be/epg/sky-uk.channels.xml) | **REMOVE** | Curated 84-channel Sky UK lineup for `iptv-org/epg`. UK-only. |
| [epg/pluto-uk.channels.xml](file:///home/steve/TellyGrid.be/epg/pluto-uk.channels.xml) | **REMOVE** | Curated 28-channel Pluto TV UK lineup for `iptv-org/epg`. UK-only. |
| [scripts/update-guide.sh](file:///home/steve/TellyGrid.be/scripts/update-guide.sh) | **KEEP** | Already added on this fork: downloads `open-epg.com/files/belgium.xml.gz` (max 1×/day) and filters to `epg/flanders.channels.xml` → `build/guide.xml`. |
| [scripts/update-sky-guide.ps1](file:///home/steve/TellyGrid.be/scripts/update-sky-guide.ps1) | **REMOVE** | PowerShell wrapper running `iptv-org/epg` for Sky UK into `assets/sky-guide.xml`. UK-only. |
| [scripts/merge-xmltv.mjs](file:///home/steve/TellyGrid.be/scripts/merge-xmltv.mjs) | **REMOVE** | Node script merging Sky + Pluto XMLTV files for `guide.yml`. Unneeded with single open-epg feed. |
| [scripts/update-channel-logos.ps1](file:///home/steve/TellyGrid.be/scripts/update-channel-logos.ps1) | **ADAPT** *(or REMOVE)* | Parses `ChannelLogoCatalog.kt` regex `"id" to "https://..."` and writes 256×128 PNGs into `assets/channel-logos/`. Windows-only (`System.Drawing.Common`); replace with a Linux/Python script if bundling Flemish PNGs. |
| [pages/index.html](file:///home/steve/TellyGrid.be/pages/index.html) | **ADAPT** | GitHub Pages landing page deployed alongside `guide.xml`. Update `lang="en-GB"` (L2) and repo link `https://github.com/lozza/TellyGrid` (L21). |
| [.github/workflows/guide.yml](file:///home/steve/TellyGrid.be/.github/workflows/guide.yml) | **ADAPT** | Currently runs `iptv-org/epg` twice daily (`17 */12 * * *`, L5) for Sky + Pluto on `main`. Must be rewritten to run `scripts/update-guide.sh` **once daily around 20:00 CET** (e.g. `17 19 * * *` UTC) to respect the open-epg agreement, and publish `build/guide.xml` + `pages/index.html` to GitHub Pages. |
| [.github/workflows/android.yml](file:///home/steve/TellyGrid.be/.github/workflows/android.yml) | **ADAPT** | Runs `./gradlew test assembleDebug` and uploads `TellyGrid-debug.apk`. Update `push.branches` (L5) to include `vlaanderen` (or pass `-PEPG_URL=...` if overridden in CI). |

---

## 3. Exact Definition Sites & Type Signatures

### Where everything is defined
| Concept | Exact file(s) & lines |
|---|---|
| **Channels & channel numbers** | [ChannelCatalog.kt:55-181](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/ChannelCatalog.kt#L55-L181) (authoritative); [SampleGuideRepository.kt:12-20](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/SampleGuideRepository.kt#L12-L20) (demo fallback); [SkyGuideRepository.kt:115](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/SkyGuideRepository.kt#L115) (core validation IDs); [epg/flanders.channels.xml](file:///home/steve/TellyGrid.be/epg/flanders.channels.xml) (Flemish XMLTV filter). |
| **Providers (`ProviderId` & `ProviderApp`)** | Enum in [GuideModels.kt:5-16](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuideModels.kt#L5-L16); definitions in [ProviderRegistry.kt:3-74](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/ProviderRegistry.kt#L3-L74); short header labels in [GuideScreen.kt:993-1006](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/GuideScreen.kt#L993-L1006). |
| **Package names** | [ProviderRegistry.kt:7,14,21,28,35,42,50-51,59,68](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/ProviderRegistry.kt#L4-L71); [AndroidManifest.xml:51-66](file:///home/steve/TellyGrid.be/app/src/main/AndroidManifest.xml#L51-L66) (`<queries>`); hardcoded special cases in [AppHandoffLauncher.kt:26](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/AppHandoffLauncher.kt#L26), [DiscoveryChannelAutomation.kt:5](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/DiscoveryChannelAutomation.kt#L5), [BbcIplayerProgrammeLink.kt:13-14](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/BbcIplayerProgrammeLink.kt#L13-L14), [PrimeVideoProgrammeLink.kt:9](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/PrimeVideoProgrammeLink.kt#L9), [TiviMate.kt:17](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/TiviMate.kt#L17), [UnifiedGuideApp.kt:44,202-203](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/UnifiedGuideApp.kt#L44), [LauncherScreens.kt:512,668](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/LauncherScreens.kt#L668). |
| **Deep links (live channel & programme)** | Live channel `channelUri` in [ChannelCatalog.kt:19-28, 56-177](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/ChannelCatalog.kt#L19-L28); discovery+ `/channel/watch/` map in [DiscoveryChannelAutomation.kt:11-24](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/DiscoveryChannelAutomation.kt#L11-L24); Pluto `plutotv://live-tv/<id>` in [AppHandoffLauncher.kt:91-104](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/AppHandoffLauncher.kt#L91-L104); programme-level validators in [DiscoveryProgrammeLink.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/DiscoveryProgrammeLink.kt), [BbcIplayerProgrammeLink.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/BbcIplayerProgrammeLink.kt), [PrimeVideoProgrammeLink.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/PrimeVideoProgrammeLink.kt). |
| **Logos** | Lookup table & `"asset:///channel-logos/$channelId.png"` resolver in [ChannelLogoCatalog.kt:7-95](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/ChannelLogoCatalog.kt#L7-L95); wired in [ChannelCatalog.kt:48](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/ChannelCatalog.kt#L48) and [SampleGuideRepository.kt:42](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/SampleGuideRepository.kt#L42); loaded by [RemoteImage.kt:61-66](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/RemoteImage.kt#L61-L66); assets live in `app/src/main/assets/channel-logos/<id>.png`. |
| **Guide URL** | [app/build.gradle.kts:19-22](file:///home/steve/TellyGrid.be/app/build.gradle.kts#L19-L22) (`BuildConfig.EPG_URL`, default `"https://lozza.github.io/TellyGrid/guide.xml"`, overridable via `-PEPG_URL=...`), consumed in [SkyGuideRepository.kt:34-35](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/SkyGuideRepository.kt#L34-L35). |
| **Bundled guide snapshot** | Asset file [app/src/main/assets/sky-guide.xml](file:///home/steve/TellyGrid.be/app/src/main/assets/sky-guide.xml), opened in [SkyGuideRepository.kt:21](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/SkyGuideRepository.kt#L21); runtime cache file `File(context.filesDir, "sky-guide.xml")` in [SkyGuideRepository.kt:16](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/SkyGuideRepository.kt#L16). |

### Data types & class signatures (verbatim from source)

From [GuideModels.kt:5-129](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuideModels.kt#L5-L129):
```kotlin
enum class ProviderId {
    BBC_IPLAYER,
    ITVX,
    CHANNEL_4,
    FIVE,
    U,
    NOW,
    DISCOVERY_PLUS,
    HBO_MAX,
    PLUTO_TV,
    OWNED_STREAM
}

enum class GuideCategory {
    ENTERTAINMENT,
    MOVIES,
    SPORT,
    KIDS,
    NEWS,
    DOCUMENTARY,
    FAST,
}

data class ProviderApp(
    val id: ProviderId,
    val displayName: String,
    val packageCandidates: List<String>,
    val discoveryTerms: List<String>,
    val discoveryUris: List<String>,
)

data class ProviderProgrammeIntent(
    val packageName: String,
    val action: String,
    val providerPackageName: String = packageName,
    val componentClassName: String? = null,
    val mimeType: String? = null,
    val dataUri: String? = null,
    val categories: Set<String> = emptySet(),
    val stringExtras: Map<String, String> = emptyMap(),
)

sealed interface PlaybackTarget {
    data class LicensedStream(
        val streamUri: String,
        val drmLicenseUri: String? = null,
    ) : PlaybackTarget

    data class ProviderHandoff(
        val provider: ProviderApp,
        val channelId: String,
        val channelUri: String? = null,
        val contentUri: String? = null,
        val programmeIntent: ProviderProgrammeIntent? = null,
        val terrestrialLcn: Int? = null,
    ) : PlaybackTarget

    data class PublishedChannel(
        val programme: TvPublishedProgramme,
        val appLabel: String,
    ) : PlaybackTarget

    data class Unavailable(val reason: String) : PlaybackTarget
}

data class Programme(
    val id: String,
    val title: String,
    val synopsis: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val imageUri: String? = null,
    val episodeLabel: String? = null,
    val contentUri: String? = null,
    val programmeIntent: ProviderProgrammeIntent? = null,
)

data class GuideChannel(
    val id: String,
    val number: Int,
    val name: String,
    val providerLabel: String,
    val accentArgb: Long,
    val logoUri: String? = null,
    val category: GuideCategory = GuideCategory.ENTERTAINMENT,
    val playback: PlaybackTarget,
    val programmes: List<Programme>,
)
```

From [ChannelCatalog.kt:3-16](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/ChannelCatalog.kt#L3-L16) & [SkyGuideRepository.kt:9-12](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/SkyGuideRepository.kt#L9-L12):
```kotlin
data class CatalogChannel(
    val id: String,
    val xmlTvId: String,
    val number: Int,
    val displayName: String,
    val providerLabel: String,
    val accentArgb: Long,
    val logoUri: String?,
    val provider: ProviderApp,
    val channelUri: String? = null,
    val terrestrialLcn: Int? = null,
    val category: GuideCategory = GuideCategory.ENTERTAINMENT,
)

data class GuideLoadResult(
    val channels: List<GuideChannel>,
    val status: String,
)
```

From [GuidePreferences.kt:26-83](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuidePreferences.kt#L26-L83):
```kotlin
enum class GuideFilter(val label: String) {
    ALL("ALL CHANNELS"),
    FAVOURITES("FAVOURITES"),
    FREEVIEW("FREEVIEW"),
    FAST("PLUTO TV"),
    TIVIMATE("TIVIMATE"),
    ENTERTAINMENT("ENTERTAINMENT"),
    MOVIES("MOVIES"),
    SPORT("SPORT"),
    KIDS("KIDS"),
    NEWS("NEWS"),
    DOCUMENTARY("DOCUMENTARY"),
}

enum class GuideDensity { COMFORTABLE, COMPACT }

data class GuideSettings(
    val favouriteChannelIds: Set<String> = emptySet(),
    val hiddenChannelIds: Set<String> = emptySet(),
    val channelOrder: List<String> = emptyList(),
    val filter: GuideFilter = GuideFilter.ALL,
    val providerFilter: ProviderId? = null,
    val disabledProviderIds: Set<ProviderId> = emptySet(),
    val timelineStartEpochMillis: Long? = null,
    val selectedChannelId: String? = null,
    val selectedProgrammeId: String? = null,
    val density: GuideDensity = GuideDensity.COMFORTABLE,
    val providerSelections: Map<ProviderId, String> = emptyMap(),
    val launcherAppOrder: List<String> = emptyList(),
    val hiddenWatchNextPackages: Set<String> = emptySet(),
    val legacyMigrationComplete: Boolean = false,
    val reminders: Set<GuideReminder> = emptySet(),
    val favouriteShows: List<FavouriteShow> = emptyList(),
)
```

---

## 4. XMLTV Channel ID Mapping & Handoff Resolution

### Mapping XMLTV `channel` → `CatalogChannel` → `PlaybackTarget.ProviderHandoff`
1. In `XmlTvGuideParser.parse()` ([XmlTvGuideParser.kt:33-34, 61-83](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/XmlTvGuideParser.kt#L33-L83)), each `<programme channel="...">` is bucketed in `programmes: MutableMap<String, MutableList<Programme>>` keyed verbatim by the XMLTV `channel` attribute string (e.g., `"VRT1.be"`, `"CANVAS.be"`, `"Play.be"`). `<channel>` elements in the XMLTV are **not parsed at all** (so `<display-name>` and `<icon src="..."/>` on `<channel>` are currently ignored).
2. At [XmlTvGuideParser.kt:88-125](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/XmlTvGuideParser.kt#L88-L125), the parser iterates over the static `ChannelCatalog.channels` list and looks up `programmes[catalog.xmlTvId]` (exact case-sensitive string match!).
3. Each `CatalogChannel` separates its stable internal `id` (e.g. `"vrt-1"`, used in DataStore prefs and logo lookup) from `xmlTvId` (e.g. `"VRT1.be"`).
4. Each `CatalogChannel` becomes a `GuideChannel` whose `playback` is:
   ```kotlin
   PlaybackTarget.ProviderHandoff(
       provider = catalog.provider,     // ProviderApp with packageCandidates + discoveryTerms + discoveryUris
       channelId = catalog.id,
       channelUri = catalog.channelUri, // nullable live-channel deep link
       terrestrialLcn = catalog.terrestrialLcn, // null for Flanders
   )
   ```
5. When a user clicks a programme, `UnifiedGuideApp.launch()` ([UnifiedGuideApp.kt:193-245](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/UnifiedGuideApp.kt#L193-L245)) copies `programme.contentUri` and `programme.programmeIntent` onto the `ProviderHandoff` and calls `AppHandoffLauncher.launch(target, selectedPackage)` ([AppHandoffLauncher.kt:34-134](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/AppHandoffLauncher.kt#L34-L134)), which resolves candidate packages in order `[selectedPackage] + provider.packageCandidates + discovery.suggestedApps(provider)` and attempts:
   1. `verifiedProgrammeIntent` (`L44-56`),
   2. `contentUri` via `ACTION_VIEW` on packages that `discovery.canHandle(pkg, uri)` (`L58-68`),
   3. Provider-specific routes (discovery+ / Pluto — to be removed, `L71-105`),
   4. `channelUri` via `ACTION_VIEW` + `CATEGORY_BROWSABLE` on packages where `discovery.canHandle(pkg, uri)` is true (`L108-118`),
   5. **App-home fallback**: `getLeanbackLaunchIntentForPackage(pkg)` then `getLaunchIntentForPackage(pkg)` (`L122-131`),
   6. If all fail, returns `LaunchResult.Failed(...)` (and `UnifiedGuideApp.launchProviderTarget`, `L178-191`, makes one final fallback attempt via `linkedProviderApps[provider.id]`).

### What happens with an unknown XMLTV channel ID (and missing catalog IDs)?
- **Unknown XMLTV `channel` ID** (present in `guide.xml` but absent from `ChannelCatalog.channels[*].xmlTvId`):
  - Its `<programme>` elements are parsed into the temporary `programmes` map (`XmlTvGuideParser.kt:66`), then **silently discarded** when `ChannelCatalog.channels.map { ... }` runs (`XmlTvGuideParser.kt:88-89`). No crash, no log, and the channel does not appear in the guide.
- **Catalog channel missing from XMLTV** (or all its programmes have already ended):
  - `listedSchedule` is empty, so `XmlTvGuideParser.kt:97-107` synthesizes a single 24-hour placeholder `Programme(id = "${catalog.xmlTvId}-listings-unavailable", title = "Listings unavailable", ...)`.
  - If enough core channels fail `hasUsableSkyListings()`, `SkyGuideRepository.load()` rejects the entire feed and falls back to cache → bundled snapshot → `SampleGuideRepository`.

---

## 5. Unit Tests

There are **5 unit test files** with **47 `@Test` functions** under `app/src/test/java/io/github/lozza/tellygrid/`:

### 1. [PlaybackSafetyTest.kt](file:///home/steve/TellyGrid.be/app/src/test/java/io/github/lozza/tellygrid/PlaybackSafetyTest.kt) (31 tests)
| Lines | Test | What it asserts | Impact when UK data removed |
|---|---|---|---|
| L35-45 | `provider programme intent rejects guessed or incomplete destinations` | `ProviderProgrammeIntent.isComplete()` rejects missing extras/dataUri | **PASS** (uses UK package string literals only) |
| L48-59 | `provider programme intent requires the selected app package` | `matchesSelectedPackage()` allows `null` or exact match | **PASS** (uses UK package string literals only) |
| L62-71 | `prime video accepts only provider-issued detail links` | `PrimeVideoProgrammeLink.intentOrNull()` regex & component | **BREAKS (compile)** when `PrimeVideoProgrammeLink` removed |
| L74-81 | `bbc catalogue episode ids build the captured AIT launch format` | `BbcIplayerProgrammeLink.aitUrlForEpisode()` / `webUrlForEpisode()` | **BREAKS (compile)** when `BbcIplayerProgrammeLink` removed |
| L84-103 | `bbc catalogue parser keeps only real episodes` | `parseBbcIplayerEpisodes()` JSON filtering & deduplication | **BREAKS (compile)** when `BbcIplayerCatalogue.kt` removed |
| L106-122 | `bbc accepts only captured provider AIT episode links` | `BbcIplayerProgrammeLink.intentOrNull()` 4-field FVP intent | **BREAKS (compile)** when `BbcIplayerProgrammeLink` removed |
| L124-135 | `legacy provider migration imports missing choices without replacing new choices` | `mergeProviderSelections()` keeps existing over legacy | **BREAKS (compile)** — references `ProviderId.NOW`, `ProviderId.BBC_IPLAYER` (adapt to Flemish `ProviderId`s) |
| L138-144 | `provider filter combines safely with the visible guide` | `forGuideSettings(providerFilter = NOW)` returns `"sky-atlantic"` | **BREAKS (compile + assertion)** — adapt to Flemish provider & sample channel |
| L147-155 | `guide search groups current upcoming and later results without ended listings` | `searchGuide()` matches `"bbc"` → `"Morning Live"`, `"BBC News at One"` | **BREAKS (assertion)** — adapt query & titles to Flemish `SampleGuideRepository` |
| L158-168 | `search result returns the grid to its containing half hour` | `searchResultTimelineStart()` floors 12:47 → 12:30 | **PASS** (generic) |
| L171-182 | `guide date starts at local midnight across UK daylight saving changes` | `timelineStartForGuideDate()` DST handling for `Europe/London` | **PASS** (generic; optionally also test `Europe/Brussels`) |
| L185-191 | `disabled provider rows are excluded without changing saved choices` | `forGuideSettings(disabledProviderIds = setOf(NOW))` | **BREAKS (compile)** — references `ProviderId.NOW` (adapt) |
| L194-197 | `pluto filter is explicit rather than a generic FAST bucket` | `GuideFilter.FAST.label == "PLUTO TV"` & Pluto in catalog | **BREAKS (compile + assertion)** — remove |
| L200-213 | `guide date strip always offers three consecutive local dates across DST` | `sevenDayGuideDates()` returns 3 dates across DST | **PASS** (generic) |
| L216-228 | `reminder persistence format has a stable round trip and rejects corrupt values` | `encodeReminder`/`decodeReminder` round-trip & corruption handling | **PASS** (uses `"bbc-one"` string literal only) |
| L231-236 | `old reminder records can still match refreshed programme metadata` | 3-field legacy reminder `sameProgramme()` match | **PASS** (generic) |
| L239-254 | `bundled schedule fills a new row missing from the hosted guide` | `mergeGuideSchedules()` replaces `-listings-unavailable` placeholder | **PASS** (generic, as long as `SampleGuideRepository` is non-empty) |
| L257-268 | `only exact discovery plus programme links are accepted` | `DiscoveryProgrammeLink.verifiedOrNull()` | **BREAKS (compile)** — remove |
| L271-288 | `sample broadcaster channels never claim direct playback rights` | Every `SampleGuideRepository` channel is a `ProviderHandoff` in UK `broadcasterIds` | **BREAKS (compile + assertion)** — adapt `broadcasterIds` to Flemish `ProviderId`s |
| L291-295 | `Sky catalog always hands off to an authorised provider app` | No `ChannelCatalog` entry uses `ProviderId.OWNED_STREAM` | **PASS** (breaks compile only if `OWNED_STREAM` enum entry is removed) |
| L298-312 | `Pluto FAST channels use the verified Android TV entry route` | `>= 25` Pluto channels with `pluto.tv` URIs & categories | **BREAKS (compile + assertion)** — remove |
| L315-321 | `catalogue keeps a unique stable ID separately from upstream XMLTV ID` | Unique `id`s and non-blank `xmlTvId`s across `ChannelCatalog` | **PASS** (generic invariant — keep!) |
| L324-336 | `every advertised category filter has catalogue rows` | Asserts `>=5` MOVIES, `>=8` SPORT, `>=5` KIDS, `>=2` NEWS, `>=5` DOCUMENTARY | **BREAKS (assertion)** — 13 Flemish channels cannot meet these UK counts; adapt or remove |
| L339-345 | `NOW entertainment lineup includes advertised channels` | Specific Sky/NOW `xmlTvId`s in `ChannelCatalog` | **BREAKS (compile + assertion)** — remove |
| L348-355 | `every NOW channel has a channel-specific deep link` | Every `ProviderId.NOW` channel has `%22serviceKey%22` URI | **BREAKS (compile)** — remove |
| L358-369 | `discovery plus lineup includes its UK entertainment channels, not HGTV…` | 12 UK discovery+ channels present, `hgtv` absent | **BREAKS (compile + assertion)** — remove |
| L372-380 | `HBO Max lineup contains the four documented TNT Sports channels` | 4 TNT Sports channels under `HBO_MAX` with null `channelUri` | **BREAKS (compile + assertion)** — remove |
| L383-390 | `every discovery plus channel has a verified live link` | `DiscoveryChannelAutomation.liveChannelUri` for all `DISCOVERY_PLUS` | **BREAKS (compile)** — remove |
| L393-405 | `main terrestrial channels carry their Freeview logical channel numbers` | `bbc-one`..`five` have LCNs 1..5 | **BREAKS (runtime `NoSuchElementException`)** — remove |
| L408-425 | `retail BBC and ITV core channels have provider-owned live links` | `bbc-one`..`itv4` have non-null `channelUri` | **BREAKS (compile + runtime)** — remove |
| L428-432 | `expanded terrestrial lineup has unique Freeview channel numbers` | `>= 30` channels with unique `terrestrialLcn` | **BREAKS (assertion)** — remove |

### 2. [AppUpdateReleaseTest.kt](file:///home/steve/TellyGrid.be/app/src/test/java/io/github/lozza/tellygrid/AppUpdateReleaseTest.kt) (3 tests)
- Asserts semver + numeric pre-release comparison (`isNewerVersion`, `compareVersions`), selecting newest non-draft release with `.apk` asset (`parseNewestApkRelease`), and rejecting empty/HTTP-only releases.
- **Impact**: **ALL PASS** (generic).

### 3. [FavouriteShowsTest.kt](file:///home/steve/TellyGrid.be/app/src/test/java/io/github/lozza/tellygrid/FavouriteShowsTest.kt) (5 tests)
- Asserts Base64 round-trip with tabs/quotes (`encodeFavouriteShow`/`decodeFavouriteShow`), deduplication key normalization across rows, and `nextAiring()` priority (on-now first, then earliest upcoming with saved channel tie-breaker, `null` when only past airings exist).
- **Impact**: **ALL PASS** (uses synthetic `"c4"`/`"e4"` channels and `FavouriteSource.APP`/`GUIDE`, no `BBC_IPLAYER` or catalog dependency).

### 4. [RemoteButtonsTest.kt](file:///home/steve/TellyGrid.be/app/src/test/java/io/github/lozza/tellygrid/RemoteButtonsTest.kt) (4 tests)
- Asserts reserved keys cannot be remapped, media/color/settings/guide keys can be remapped and labeled, encode/decode round-trips, and malformed/reserved saved entries are dropped.
- **Impact**: **ALL PASS** (generic).

### 5. [TiviMateTest.kt](file:///home/steve/TellyGrid.be/app/src/test/java/io/github/lozza/tellygrid/TiviMateTest.kt) (4 tests)
- Asserts `TiviMate.guideChannels()` filters to live/channel items only, `GuideFilter.TIVIMATE` filtering, fallback resume row when no channels published, and `withLocalWatchNext()` ordering/deduplication.
- **Impact**: **ALL 4 BREAK (compile)** when `TiviMate.kt` and `GuideFilter.TIVIMATE` are removed — delete the test file along with `TiviMate.kt`.

---

## 6. Risks & Gotchas When Removing UK Providers

### Compilation breaks (exhaustive `when`, removed enum constants, direct references)
1. **`ProviderId` enum removal** ([GuideModels.kt:5-16](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuideModels.kt#L5-L16)) — directly referenced in:
   - [MainActivity.kt:145, 200](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/MainActivity.kt#L145) (`ProviderRegistry.bbc`, `ProviderId.BBC_IPLAYER`)
   - [XmlTvGuideParser.kt:77](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/XmlTvGuideParser.kt#L77) (`ProviderId.BBC_IPLAYER`, `DiscoveryProgrammeLink`, `BbcIplayerProgrammeLink`)
   - [GuidePreferences.kt:389](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuidePreferences.kt#L389) (`ProviderId.PLUTO_TV`)
   - [AppHandoffLauncher.kt:47, 71, 85, 150](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/AppHandoffLauncher.kt#L47) (`BBC_IPLAYER`, `DISCOVERY_PLUS`, `PLUTO_TV`, `ProviderRegistry.bbc`)
   - [UnifiedGuideApp.kt:171, 173, 202-203, 207](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/UnifiedGuideApp.kt#L171) (`NOW`, `BBC_IPLAYER`, `ITVX`)
   - [LauncherScreens.kt:331, 396](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/LauncherScreens.kt#L331) (`ProviderRegistry.bbc`, `ProviderId.NOW`)
   - [ChannelCatalog.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/ChannelCatalog.kt), [SampleGuideRepository.kt](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/SampleGuideRepository.kt), [DiscoveryProgrammeLink.kt:12](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/DiscoveryProgrammeLink.kt#L12), [PlutoGuideRepository.kt:27](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/PlutoGuideRepository.kt#L27), and [PlaybackSafetyTest.kt](file:///home/steve/TellyGrid.be/app/src/test/java/io/github/lozza/tellygrid/PlaybackSafetyTest.kt).
2. **`GuideFilter` exhaustive `when` blocks** ([GuidePreferences.kt:26-40](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuidePreferences.kt#L26-L40)):
   - [GuidePreferences.kt:382-397](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuidePreferences.kt#L382-L397) (`forGuideSettings`)
   - [GuideScreen.kt:975-988](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/GuideScreen.kt#L975-L988) (`compactLabel`)
   Removing `FREEVIEW`, `FAST`, or `TIVIMATE` must update both `when` blocks.
3. **`FavouriteSource` exhaustive `when` blocks** ([FavouriteShows.kt:6](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/FavouriteShows.kt#L6)):
   - [UnifiedGuideApp.kt:254-291](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/UnifiedGuideApp.kt#L254-L291) (`openFavourite`)
   - [LauncherScreens.kt:1356-1369](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/LauncherScreens.kt#L1356-L1369) (badge & caption)
   Removing `BBC_IPLAYER` must update both `when` blocks; if keeping backward-compatible `encodeFavouriteShow`/`decodeFavouriteShow` field count (`fields.size < 12`, `FavouriteShows.kt:114`), keep an empty slot or bump format version `"1"` → `"2"`.
4. **`PlaybackTarget` sealed interface exhaustive `when` blocks** ([GuideModels.kt:70-104](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/data/GuideModels.kt#L70-L104)):
   - [UnifiedGuideApp.kt:194-244](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/UnifiedGuideApp.kt#L194-L244)
   - [GuideScreen.kt:955-966](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/GuideScreen.kt#L955-L966)
   - [ProgrammeDetailsScreen.kt:135-155](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/ProgrammeDetailsScreen.kt#L135-L155)
   Removing `PublishedChannel` or `LicensedStream` requires updating all three sites.

### Silent runtime / behavioural traps
1. **Silent rejection of every Flemish XMLTV feed (`SkyGuideRepository.kt:114-120`)**: `hasUsableSkyListings()` checks `coreIds = setOf("bbc-one", "bbc-two", "itv1", "channel-4", "five")` and requires `>= 3` matches. If not replaced with Flemish core IDs (e.g. `vrt-1`, `vrt-canvas`, `vtm`, `play`), the app will **silently discard the live, cached, and bundled Flemish guides** and show `SampleGuideRepository()` demo data forever.
2. **Silent `"APP"` filter badge in Guide header (`GuideScreen.kt:993-1006`)**: `headerFilterLabel` switches on `it.name` as raw `String`s (`"BBC_IPLAYER"`, …, `"PLUTO_TV"`, `else -> "APP"`). This compiles without error after `ProviderId` changes, but selecting VRT MAX / VTM GO / Play in filters will display `"APP"` instead of `"VRT"` / `"VTM"` / `"PLAY"` unless updated.
3. **Missing Android 11+ package visibility (`AndroidManifest.xml:51-66`)**: Removing UK `<package>` entries without adding `be.vrt.vrtnu`, `be.vmma.vtm.zenderapp`, and `be.goplay.app` could prevent `getPackageInfo` / intent resolution if any Flemish app uses a non-standard launcher activity or deep link.
4. **Auto-updater pointing to upstream UK repo (`AppUpdater.kt:42-43`)**: `MainActivity.kt:132` automatically checks `https://api.github.com/repos/lozza/TellyGrid/releases` at startup. If `applicationId` stays `io.github.lozza.tellygrid`, it will offer upstream UK APKs (which will then fail signing-key verification in `AppUpdater.verify`, L197-200). Point `RELEASES_API`/`RELEASES_PAGE` at `S-V-D-V/TellyGrid.be` or disable `checkIfDue` until releases exist.
5. **Ketnet / short-programme truncation (`XmlTvGuideParser.kt:95`)**: `.take(96)` caps programmes per channel at 96. A 2-day guide for Ketnet (which airs many 5–15 min children's shows) can easily exceed 96 entries and truncate the second day; raise or remove this cap (e.g. `take(250)` or unbounded for a 2-day feed).
6. **Channel logos missing if `ChannelLogoCatalog` is empty (`ChannelLogoCatalog.kt:93-94`)**: `XmlTvGuideParser` ignores `<channel><icon src="..."/>` from open-epg.com, and `ChannelLogoCatalog.logoFor(id)` returns `null` for any ID not in its hardcoded map (falling back to 8-char text in `GuideScreen.kt:799-806`). Either populate `ChannelLogoCatalog` + `assets/channel-logos/` for the 13 Flemish IDs, or extend `XmlTvGuideParser` to read `<channel><icon>` and let `RemoteImage.kt` cache them on disk (note: check rights per `CLAUDE.md`).
7. **Home screen "YOUR APPS" default row (`LauncherScreens.kt:663-670`)**: `isHomeStreamingApp()` only matches Netflix, Prime Video, NOW TV, HBO Max, and Disney+. On a fresh install (`launcherAppOrder.isEmpty()`), VRT MAX, VTM GO, and Play will not appear in "YOUR APPS" or the "STREAMING" tab of Apps unless added to `isHomeStreamingApp()`.
8. **Empty category filters (`GuideFilter` vs. 13 Flemish channels)**: `GuideFilterScreen` lists every `GuideFilter` enum value (`GuideFilterScreen.kt:68`). If Flemish channels don't cover `MOVIES`, `SPORT`, `NEWS`, or `DOCUMENTARY`, those filters will show `"NO CHANNELS MATCH THIS FILTER"`. Also `LauncherScreens.kt:406` hardcodes 4 `BrowseTile`s (`LIVE TV`, `MOVIES`, `SPORT`, `KIDS`), all of which just call `onOpenGuide`.
9. **DataStore & SharedPreferences keys on upgrade (`GuidePreferences.kt:90-109`)**:
   - `provider_filter`, `disabled_provider_ids`, `filter`, and `favourite_shows_v1` all decode enum names safely (`runCatching { enumValueOf<...>(...) }` / `enumOrDefault`) — old UK enum values in an existing install will not crash.
   - `provider_selection_${providerId.name.lowercase()}` creates fresh keys for new `ProviderId` names; stale UK keys are ignored.
   - `favourite_channel_ids`, `hidden_channel_ids`, `channel_order`, `selected_channel_id` store `CatalogChannel.id` strings; stale UK IDs are harmlessly ignored.
   - If `applicationId` is changed (e.g. to `be.tellygrid` or `io.github.svdv.tellygrid`), also update `EXTRA_DESTINATION` ([MainActivity.kt:362](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/MainActivity.kt#L362)), `ACTION_REMINDER` ([ReminderScheduler.kt:61](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/playback/ReminderScheduler.kt#L61)), and the hardcoded `adb shell appops` hint ([HomeOverrideSetupScreen.kt:117](file:///home/steve/TellyGrid.be/app/src/main/java/io/github/lozza/tellygrid/ui/HomeOverrideSetupScreen.kt#L117)); `FileProvider` (`AndroidManifest.xml:126`) already uses `${applicationId}.updates`.
10. **GitHub Actions `guide.yml` cron schedule ([guide.yml:5](file:///home/steve/TellyGrid.be/.github/workflows/guide.yml#L5))**: Upstream runs every 12 hours (`17 */12 * * *`). When switching `guide.yml` to open-epg.com, change the cron to **once per day** around 20:00 CET to honour the open-epg download limit.