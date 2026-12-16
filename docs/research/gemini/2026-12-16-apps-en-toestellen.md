# Belgian / Flemish Android TV App & Device Landscape (for a Flemish TellyGrid)

Research grounded in `lozza/TellyGrid` ([GitHub](https://github.com/lozza/TellyGrid)), direct inspection of Google Play Store listings (`gl=BE`), broadcaster `/.well-known/assetlinks.json` files, official broadcaster/operator documentation, and the Belgian Kodi `add-ons` repositories. Every unverified claim is explicitly marked **`[inferred]`**.

---

## 1. Flemish & Belgian Android TV Apps Matrix

### Summary Table

| Service | Play Store Package Name | Native Android TV / Google TV? | Live TV Channels? | Verified App Links (`assetlinks.json`) / Known Deep Links | Preview Programs / Watch Next (`TvContract`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **VRT MAX** (VRT 1, VRT Canvas, Ketnet) | `be.vrt.vrtnu` ([Play Store](https://play.google.com/store/apps/details?id=be.vrt.vrtnu)) | **Yes** (`Phone`, `Tablet`, `TV`) | **Yes** — VRT 1, VRT Canvas, Ketnet, Ketnet Jr, Sporza, VRT NWS, Events 1–3, visual radio ([data.py](https://github.com/add-ons/plugin.video.vrt.nu/blob/master/resources/lib/data.py)) | `assetlinks.json` on `www.vrt.be` verifies `be.vrt.vrtnu` ([assetlinks](https://www.vrt.be/.well-known/assetlinks.json)). Live web URLs: `https://www.vrt.be/vrtmax/livestream/video/{vrt1,vrt-canvas,ketnet,ketnet-jr,sporza,vrtnws}/` (old `/een/` and `/canvas/` redirect). Custom scheme: `vrtnu://vrtnu` ([HA guide](https://community.home-assistant.io/t/android-tv-remote-app-links-deep-linking-guide/567921)). | Unconfirmed on current builds; community reports mixed/partial support across Flemish apps **`[inferred]`** — verify on device. |
| **VTM GO** (DPG Media) | `be.vmma.vtm.zenderapp` ([Play Store](https://play.google.com/store/apps/details?id=be.vmma.vtm.zenderapp)) | **Yes** (`Phone`, `Tablet`, `TV`) | **Yes** — VTM, VTM 2, VTM 3, VTM 4, VTM Gold, Kids/radio streams ([vtmgo](https://github.com/add-ons/plugin.video.vtm.go/blob/master/resources/lib/modules/__init__.py)) | **No `assetlinks.json`** on `www.vtmgo.be`, `vtmgo.be`, `www.vtm.be`, or `vtm.be` (all return HTTP 404). Custom scheme: `vtmgo://` ([HA guide](https://community.home-assistant.io/t/android-tv-remote-app-links-deep-linking-guide/567921)). Web live URLs: `https://www.vtmgo.be/vtmgo/live-kijken/{vtm,vtm2,...}` (web serves DPG privacy gate). | No public documentation confirming Watch Next / Preview Channel publishing **`[inferred]`** — verify on device. |
| **Play** *(formerly **GoPlay** — rebranded Oct 2025)* | `be.goplay.app` ([Play Store](https://play.google.com/store/apps/details?id=be.goplay.app)) *(legacy TV ID `be.goplay.app.tv` now 404s on Play Store)* | **Yes** (`Phone`, `Tablet`, `TV`; Android TV 7.1+, [play.tv/app](https://www.play.tv/app)) | **Yes** — Play (ex-Play4), Play Fictie (ex-Play5), Play Actie (ex-Play6), Play Crime, pop-up channels ([play.tv/live-kijken](https://www.play.tv/live-kijken); [plugin.video.play](https://github.com/add-ons/plugin.video.play/blob/master/resources/lib/play/content.py)) | `assetlinks.json` on **both** `www.play.tv` ([link](https://www.play.tv/.well-known/assetlinks.json)) and `www.goplay.be` ([link](https://www.goplay.be/.well-known/assetlinks.json)) verifies `be.goplay.app` for `*` (excludes `/afrekenen*`, `/tv-gids*`, `/login/*`, `/registreren*`; **`/live-kijken/*` is NOT excluded**). Confirmed HTTP 200 live URLs: `https://www.play.tv/live-kijken/{play,play-fictie,play-actie,play-crime}`. No documented custom scheme; HA uses `market://launch?id=be.goplay.app` ([HA guide](https://community.home-assistant.io/t/android-tv-remote-app-links-deep-linking-guide/567921)). | No public documentation confirming Watch Next / Preview Channel publishing **`[inferred]`** — verify on device. |
| **Ketnet / Ketnet Junior** | Ketnet standalone: **discontinued** (`be.vrt.ketnet.ketnet` is 404). Ketnet Junior: `be.vrt.ketnet.ketnetjr` ([Play Store](https://play.google.com/store/apps/details?id=be.vrt.ketnet.ketnetjr)) | **No** (Ketnet Junior is `Phone`/`Tablet` only; Ketnet moved into VRT MAX, [MM.be](https://www.mm.be/news-nl-80167-media-ketnet-verhuist-naar-vrt-max)) | Live Ketnet & Ketnet Jr are inside **VRT MAX** (`be.vrt.vrtnu`). | Route Ketnet via VRT MAX: `https://www.vrt.be/vrtmax/livestream/video/ketnet/` and `.../ketnet-jr/`. | Handled (if at all) via `be.vrt.vrtnu`. |
| **Streamz** (DPG Media + Telenet) | `be.dpgmedia.streamz` ([Play Store](https://play.google.com/store/apps/details?id=be.dpgmedia.streamz)) | **Yes** (`Phone`, `Tablet`, `TV`) | **No** — SVOD / on-demand only ([Play Store](https://play.google.com/store/apps/details?id=be.dpgmedia.streamz)). | `assetlinks.json` on `www.streamz.be` verifies `be.dpgmedia.streamz` ([assetlinks](https://www.streamz.be/.well-known/assetlinks.json)). Custom scheme: `streamz://www.streamz.be/streamz` (subpaths `/series`, `/mijn-lijst`, [HA guide](https://community.home-assistant.io/t/android-tv-remote-app-links-deep-linking-guide/567921)). | Unconfirmed on current builds **`[inferred]`** — relevant only for Home/Watch Next shelves, not live TV grid. |
| **Pickx (Proximus)** | `be.proximus.pickx.app.rn` ([Play Store](https://play.google.com/store/apps/details?id=be.proximus.pickx.app.rn)) *(legacy mobile: `be.belgacom.mobile.adeleeverywhere`)* | **No public retail Android TV app** (`Phone`, `Tablet` only on Google Play; Android TV version is exclusive to Proximus V7/V7c decoders, [Proximus Forum](https://nl.forum.proximus.be/proximus-pickx-7/pickx-app-in-google-play-store-61625)). | **Yes** (paid Proximus TV lineup). | `www.pickx.be/.well-known/assetlinks.json` verifies `be.proximus.pickx.app.rn` (mobile only, [assetlinks](https://www.pickx.be/.well-known/assetlinks.json)). No public retail TV deep links. | N/A on retail Android TV; V7/V7c uses a closed 3SS operator launcher **`[inferred]`**. |
| **Telenet TV** *(replaces discontinued **Yelo Play**)* | `be.telenet.tv` ([Play Store](https://play.google.com/store/apps/details?id=be.telenet.tv)) *(old `be.telenet.yelo`, `be.telenet.tvetg`, `be.telenet.telenettv` are 404)* | **Yes** (`Phone`, `Tablet`, `TV`; requires certified Android TV 10+ & Telenet TV subscription, [Telenet](https://www2.telenet.be/residential/nl/producten/telenet-tv/telenet-tv-app.html)) | **Yes** — full Telenet cable/IP lineup + 7-day replay + cloud DVR. | `www.telenet.tv/.well-known/assetlinks.json` ([link](https://www.telenet.tv/.well-known/assetlinks.json)) and `www.telenettv.be/.well-known/assetlinks.json` verify `be.telenet.tv` (plus `com.libertyglobal.horizonx.telenet`). Per-channel Android TV deep links undocumented **`[inferred]`**. | Keeps discovery inside its own Horizon UI; no public TvContract/TIF support **`[inferred]`**. |
| **TV Vlaanderen (App TV / Live TV)** | `nl.streamgroup.vlaanderen` ([Play Store](https://play.google.com/store/apps/details?id=nl.streamgroup.vlaanderen)) *(Canal+ Luxembourg / M7 Group)* | **Yes** (`Phone`, `Tablet`, `TV`; certified Android TV 10+, [TV Vlaanderen](https://www.tv-vlaanderen.be/klantenservice/tv-via-internet/compatibiliteit/android-tv-en-google-tv/)) | **Yes** — full Flemish & EU lineup (standalone paid *App TV* or included with satellite). | `livetv.tv-vlaanderen.be/.well-known/assetlinks.json` verifies `nl.streamgroup.vlaanderen` ([assetlinks](https://livetv.tv-vlaanderen.be/.well-known/assetlinks.json)). M7/Solocoo white-label TV apps are normally opened via `LEANBACK_LAUNCHER`; per-channel deep links undocumented **`[inferred]`**. | Closed M7/Solocoo UI; no public TvContract/TIF exposure **`[inferred]`**. |
| **Bonus: BASE TV / Orange TV** | **BASE TV**: `be.base.tv` ([Play Store](https://play.google.com/store/apps/details?id=be.base.tv)). **Orange TV Go**: `be.orange.nexx4.mobile.android` ([Play Store](https://play.google.com/store/apps/details?id=be.orange.nexx4.mobile.android)) | **BASE TV: Yes** (`Phone`, `Tablet`, `TV`, Telenet Group). **Orange TV Go: No** (`Phone`, `Tablet` only). | **Yes** (paid subscriptions). | Not publicly documented **`[inferred]`**. | Not publicly documented **`[inferred]`**. |

### Critical Naming & Packaging Notes
* **GoPlay → Play rebrand (October 2025):** Play Media consolidated **GoPlay** and **Play4** into **Play** (`https://www.play.tv/`; `https://www.goplay.be/` now redirects there), and renamed **Play5 → Play Fictie**, **Play6 → Play Actie**, **Play7 → Play Reality** (alongside **Play Crime**) ([Retriever Media](https://www.retrievermedia.be/news/play-sets-a-new-course-one-strong-brand-visible-on-every-screen)). Note that in our live HTTP check, `/live-kijken/play-reality` returned 404 while `play`, `play-fictie`, `play-actie`, and `play-crime` returned 200 — check the live channel roster when mapping the EPG.
* **GoPlay/Play package consolidation:** Google Play currently serves a unified **`be.goplay.app`** listing covering `Phone`, `Tablet`, and `TV`, while the older Android TV package **`be.goplay.app.tv`** (still mirrored on APKMirror) returns HTTP 404 on Google Play. Keep both `be.goplay.app` and `be.goplay.app.tv` in `packageCandidates` (as TellyGrid does in [`ProviderRegistry.kt`](https://github.com/lozza/TellyGrid/blob/main/app/src/main/java/io/github/lozza/tellygrid/data/ProviderRegistry.kt)) to handle devices with older sideloaded/unmigrated installs **`[inferred]`**.
* **Yelo Play retired:** Yelo Play was discontinued in favor of the Telenet TV app (`be.telenet.tv`) ([Netweters](https://www.netweters.be/t5/Telenet-apps-platformen/Hoe-Yelo-Play-op-Chromecast-Google-TV-installeren/td-p/113822/page/2)).
* **No `assetlinks.json` for VTM GO:** Because `vtmgo.be` and `vtm.be` have no `assetlinks.json`, Android 12+ will **not** auto-verify HTTPS App Links to `be.vmma.vtm.zenderapp`. Any HTTPS intent must explicitly call `intent.setPackage("be.vmma.vtm.zenderapp")` (and will still only work if the TV APK's manifest declares an `intent-filter` for that URL) **`[inferred]`**.

---

## 2. Live-TV Routes & Operator Hardware in Flanders

### Terrestrial (DVB-T / DVB-T2): Completely Dead in Flanders
* **VRT free-to-air DVB-T switched off December 1, 2018:** Verified. VRT cited ~1% viewership (<45,000 viewers) and >€1M DVB-T2 upgrade costs, directing viewers to VRT NU (now VRT MAX) ([VRT](https://www.vrt.be/nl/over-ons/nieuws-over-vrt/vrt-stopt-op-1-december-met-haar-dvb-t-signaal)).
* **TV Vlaanderen Antenne TV (paid DVB-T2) switched off September 1, 2024:** Verified. After VRT left free-to-air DVB-T, TV Vlaanderen carried VRT + commercial channels over encrypted DVB-T2, but permanently shut Antenne TV down on September 1, 2024 ([TV Vlaanderen press release](https://www.tv-vlaanderen.be/pers/05-02-2024-antenne-tv-van-tv-vlaanderen-stopt-in-september/)).
* **Implication for TellyGrid:** Unlike the UK (where `lozza/TellyGrid`'s [`NativeTvChannelLauncher.kt`](https://github.com/lozza/TellyGrid/blob/main/app/src/main/java/io/github/lozza/tellygrid/playback/NativeTvChannelLauncher.kt) tunes Freeview DVB-T/T2 broadcasts via `TvView`), **there is no local Flemish free-to-air terrestrial broadcast signal to tune**.

### Operator Hardware & TIF (`TvInputService` / `TvContract` / `TvView`)
* **Telenet TV-box is NOT Android TV:** Telenet's TV-box (Liberty Global EOS / Horizon 4 platform) runs **RDK (RDK-Video)** over hybrid DVB-C + IP, with a closed operator app store and no Google Play Store ([Netweters](https://www.netweters.be/t5/De-nieuwe-Telenet-TV-box-TV-app/Tv-box-api-control/td-p/57441)). TellyGrid cannot run on it. *(Telenet's budget OTT sub-brand **TADAAM** does use an Android TV box — Askey `STI6160`, [Android TV Guide](https://www.androidtv-guide.com/pay-tv-provider/telenet-tadaam-box/) — and Telenet's `be.telenet.tv` / `be.base.tv` apps run on retail Android TV boxes.)*
* **Proximus V7 / V7c (and upcoming V8) decoders ARE Android TV (Operator Tier):**
  * V7: Technicolor/Vantiva `UIW4020PXM` (*Sapphire*), Android TV 9→11→12 ([Android TV Guide](https://www.androidtv-guide.com/pay-tv-provider/proximus-v7-decoder/)).
  * V7c: Vantiva `UIW4068PXM` (*Quartz*), Wi-Fi 6, Android TV 12; runs a 3SS (3 Screen Solutions) operator launcher.
  * **Orange Belgium** also ships Operator-Tier Android TV boxes (`ZC4455V-ORB`, `UIW5087ORB`, [Android TV Guide](https://www.androidtv-guide.com/pay-tv-provider/europe-middle-east-africa/)).
* **TV Vlaanderen Satellite (DVB-S2):** Uses encrypted satellite reception (CI+ CAM or dedicated M7 decoder). Even on an Android TV set with a built-in DVB-S2 tuner + CI+ CAM, stock Android TV blocks third-party apps from enumerating `TvContract.Channels` (as documented in TellyGrid's own [`NativeTvChannelLauncher.kt`](https://github.com/lozza/TellyGrid/blob/main/app/src/main/java/io/github/lozza/tellygrid/playback/NativeTvChannelLauncher.kt), which only works on Philips TVs via a Philips-proprietary read-only channel index).
* **Do Belgian operator apps/boxes expose a third-party-tunable `TvInputService` (TIF)?** **No.** None of VRT MAX, VTM GO, Play, Telenet TV, TV Vlaanderen App TV, or Proximus Pickx publish a public `TvInputService` that a third-party guide/launcher can tune via `TvContract`/`TvView` **`[inferred]`**. Operator boxes (Proximus V7/V7c, Orange) lock down their operator launcher and keep DRM IPTV playback inside their own middleware; retail TV apps (`be.telenet.tv`, `nl.streamgroup.vlaanderen`, `be.base.tv`) keep playback entirely inside their own UI.

---

## 3. Login, Geo-Blocking & EU Portability Requirements

Every major Flemish streaming app requires an account — unlike UK Freeview/Pluto, there is **no anonymous live streaming** on Flemish Android TV apps:

* **VRT MAX (`be.vrt.vrtnu`):**
  * **Mandatory free VRT profile** for all video and livestreams ([VRT MAX Login](https://www.vrt.be/vrtmax/login/)).
  * **Geo-blocked to Belgium.** Under the EU Portability Regulation (EU 2017/1128), Belgian residents travelling temporarily in the EU/EEA get full access **only after verifying Belgian residency** via Belgian SMS or eID / *itsme* / *Mijn Burgerprofiel* ([VRT portability info](https://www.vrt.be/nl/over-ons/nieuws-over-vrt/ik-ga-op-reis-en-ik-neem-mee-vrt)).
* **VTM GO (`be.vmma.vtm.zenderapp`):**
  * **Mandatory free DPG Media account** (paid **VTM GO+** removes ads/adds features).
  * **Geo-blocked to Belgium.** Temporary EU travel requires verifying a **Belgian mobile number** via SMS ([VTM GO Help](https://customerservice.vtmgo.be/hc/nl/articles/15015276569617-Kan-ik-VTM-GO-gebruiken-in-het-buitenland)). Reddit/Play Store users also frequently report periodic forced re-logins on the Android TV app.
* **Play / ex-GoPlay (`be.goplay.app`):**
  * **Mandatory free Play account** ([Tweakers](https://tweakers.net/nieuws/177456/sbs-brengt-in-belgie-gratis-streamingdienst-goplay-uit.html)).
  * **Strict live-TV geo-blocking:** While VOD works temporarily in other EU countries after Belgian residency verification, **live TV on Play is restricted to Belgium only** (blocked even inside the EU) ([Play Support](https://support.play.tv/hc/nl/articles/12963854352657-Play-in-EU-landen)).
* **Paid services (Streamz, Telenet TV, TV Vlaanderen App TV, BASE TV, Pickx):**
  * Active paid Belgian subscription + login mandatory; paid services provide EU-wide temporary portability under Regulation (EU) 2017/1128 ([Streamz/VTM GO Help](https://customerservice.vtmgo.be/hc/nl/articles/16383323745554-Kan-ik-Streamz-gebruiken-in-het-buitenland), [TV Vlaanderen Play listing](https://play.google.com/store/apps/details?id=nl.streamgroup.vlaanderen)).
* **Handoff implication:** TellyGrid must assume the user has already signed in to each broadcaster app; deep links may still be intercepted by profile pickers (VRT MAX, VTM GO, Streamz) or expired sessions **`[inferred]`**.

---

## 4. Existing Similar Projects & Flemish Community Efforts

### 1. Belgian Kodi `add-ons` Organization on GitHub
The actual GitHub organization is **[`github.com/add-ons`](https://github.com/add-ons)** (Belgian Kodi community maintainers, including Dag Wieers, Michaël Arnauts, et al.). These repos are an authoritative reference for channel lists, API endpoints, live slugs, and EPG schemas:
* **[`add-ons/plugin.video.vrt.nu`](https://github.com/add-ons/plugin.video.vrt.nu)** (126 stars, actively maintained through Nov 2026) — documents VRT MAX livestream URLs (`vrt1`, `vrt-canvas`, `ketnet`, `ketnet-jr`, `sporza`, `vrtnws`), `vualto_*` stream IDs, and VRT EPG IDs.
* **[`add-ons/plugin.video.vtm.go`](https://github.com/add-ons/plugin.video.vtm.go)** (82 stars, updated Nov 2024) — documents DPG Media's `lfvp-api.dpgmedia.net` / `lfvp-android-api.dpgmedia.net`, channel keys (`vtm`, `vtm2`, `vtm3`, `vtm4`), and VTM GO's EPG API (`vtmgoepg.py`).
* **[`add-ons/plugin.video.play`](https://github.com/add-ons/plugin.video.play)** (19 stars, actively maintained through Aug 2026) — supersedes the archived **[`add-ons/plugin.video.viervijfzes`](https://github.com/add-ons/plugin.video.viervijfzes)** (49 stars); documents the rebranded `https://www.play.tv` and `https://api.play.tv/tv/v1/liveStreams` + Play EPG (`epg.py`).
* **[`add-ons/plugin.video.streamz`](https://github.com/add-ons/plugin.video.streamz)** (22 stars), **[`add-ons/plugin.video.tvvlaanderen`](https://github.com/add-ons/plugin.video.tvvlaanderen)** (14 stars, Solocoo/M7 EPG), **[`add-ons/plugin.video.telenettv`](https://github.com/add-ons/plugin.video.telenettv)** (4 stars, 2021).
* **[`add-ons/service.iptv.manager`](https://github.com/add-ons/service.iptv.manager)** (115 stars, archived Dec 2023) — historically unified the above Kodi add-ons into a single Kodi PVR TV Guide; functionally the closest Belgian predecessor to TellyGrid, though it relied on direct Widevine playback inside Kodi rather than native app handoffs.

### 2. Belgian EPG / XMLTV Projects
* **[`iptv-org/epg`](https://github.com/iptv-org/epg/tree/master/sites)** includes open-source grabbers for **`vrt.be`**, **`vtm.be`**, **`play.tv`**, **`telenet.tv`**, **`pickx.be`**, and **`mon-programme-tv.be`** — directly reusable for TellyGrid's XMLTV pipeline (`XmlTvGuideParser.kt`).
* Belgian **TiviMate** users also rely on aggregated community XMLTV feeds such as `epgshare01` (`BE2`) and `bevy.be` to fill missing Flemish EPG data.

### 3. Android TV Community Tools & Regulatory Context
* **Projectivy Launcher + TiviMate:** Widely used by Flemish cord-cutters on `r/belgium` and Tweakers (on Nvidia Shield, Chromecast/Google TV Streamer, Nokia Streaming Box) for an ad-free launcher + IPTV EPG, but Projectivy cannot pull TiviMate's EPG into its home screen, and neither offers a legal "unified Flemish EPG → official broadcaster app handoff" experience (users on `r/belgium` still hack together scripts/launchers to achieve this).
* **Home Assistant `androidtv_remote` community:** Documents working launch URIs for Flemish apps (`vrtnu://vrtnu`, `vtmgo://`, `streamz://www.streamz.be/streamz`, `market://launch?id=be.goplay.app`) ([Home Assistant Community](https://community.home-assistant.io/t/android-tv-remote-app-links-deep-linking-guide/567921)).
* **Flemish "must-carry" / prominence regulation (July 2025):** Flanders introduced prominence rules for VRT MAX, VTM GO, and GoPlay/Play on smart TV platforms ([Broadband TV News](https://www.broadbandtvnews.com/2025/07/07/must-carry-introduced-for-flemish-media-apps/)), reinforcing long-term Android TV / Google TV app support by local broadcasters **`[inferred]`**.

---

## 5. Recommendations: Realistic MVP & Physical-Device Testing Plan

### Realistic MVP Scope (Aligned with `lozza/TellyGrid` Architecture)
1. **Drop `NativeTvChannelLauncher` / TIF tuning for Flanders MVP:** With DVB-T/T2 gone and operator boxes either RDK (Telenet) or locked Operator-Tier Android TV (Proximus V7/V7c), the Flemish build should be **100% OTT app-handoff + `TvContract` Home rows**.
2. **Tier 1 MVP Live-TV Providers (Free-to-stream "Big 3" — covers the core Flemish channels):**
   * **VRT MAX (`be.vrt.vrtnu`):** VRT 1, VRT Canvas, Ketnet (+ optional Ketnet Jr, Sporza, VRT NWS). **Highest probability of true channel-level deep linking** because `www.vrt.be/.well-known/assetlinks.json` verifies `be.vrt.vrtnu` and clean `/vrtmax/livestream/video/<slug>/` routes exist. Fallback: `vrtnu://vrtnu` or `LEANBACK_LAUNCHER`.
   * **Play (`packageCandidates = ["be.goplay.app", "be.goplay.app.tv"]`):** Play, Play Fictie, Play Actie, Play Crime (+ Play Reality if live stream is available). **Second-best deep-link candidate** because `www.play.tv/.well-known/assetlinks.json` verifies `be.goplay.app` and leaves `/live-kijken/*` unexcluded. Fallback: `LEANBACK_LAUNCHER`.
   * **VTM GO (`be.vmma.vtm.zenderapp`):** VTM, VTM 2, VTM 3, VTM 4 (+ VTM Gold). **Expect app-home fallback in MVP** unless on-device testing proves `be.vmma.vtm.zenderapp` handles package-scoped `ACTION_VIEW` intents for `vtmgo://...` or `https://www.vtmgo.be/vtmgo/live-kijken/<slug>` **`[inferred]`**.
3. **Tier 2 / Post-MVP Providers:**
   * **Streamz (`be.dpgmedia.streamz`):** Include in **Home / Watch Next** app discovery only (no live grid channels).
   * **Pay-TV single-app handoff (optional setting):** Allow Telenet TV (`be.telenet.tv`), TV Vlaanderen (`nl.streamgroup.vlaanderen`), or BASE TV (`be.base.tv`) subscribers to route all Flemish channels to their pay-TV app (likely app-home launch unless live-channel intents are discovered on device).
   * **Exclude from MVP:** **Proximus Pickx** (no public retail Android TV app), **Ketnet standalone** (discontinued → VRT MAX), **Yelo Play** (discontinued → Telenet TV).
4. **EPG Pipeline:** Reuse `iptv-org/epg`'s `vrt.be`, `vtm.be`, and `play.tv` grabbers (or directly mirror the EPG endpoints documented in `add-ons/plugin.video.vrt.nu`, `plugin.video.vtm.go`, and `plugin.video.play`) to feed TellyGrid's `XmlTvGuideParser.kt` **`[inferred]`**.

### Mandatory Physical-Device Testing Checklist
Install the official Belgian Play Store builds on a retail Android TV / Google TV device (e.g., Chromecast with Google TV, Google TV Streamer, Nvidia Shield, or Philips/Sony Android TV) with ADB enabled, log in to each app, and verify:

1. **Extract real Android TV `AndroidManifest.xml` intent filters** (web `assetlinks.json` proves domain authorization, *not* that the Android TV build's Leanback activity actually handles live-channel paths):
   ```bash
   for pkg in be.vrt.vrtnu be.vmma.vtm.zenderapp be.goplay.app be.dpgmedia.streamz be.telenet.tv nl.streamgroup.vlaanderen; do
     adb shell dumpsys package "$pkg" | sed -n '/Activity Resolver Table:/,/Receiver Resolver Table:/p'
   done
   ```
   Look for exact `Scheme:`, `Authority:`, `Path:`, and exported TV activity names (especially for `be.vmma.vtm.zenderapp`, which has no `assetlinks.json`, and `be.goplay.app`, to confirm the TV APK honors `/live-kijken/*`).

2. **Test direct live-channel `ACTION_VIEW` handoffs** (both **cold start** after `am force-stop` and **warm start**, noting whether a profile picker or ad/consent wall intercepts playback):
   ```bash
   adb shell am start -a android.intent.action.VIEW -d "https://www.vrt.be/vrtmax/livestream/video/vrt1/" -p be.vrt.vrtnu
   adb shell am start -a android.intent.action.VIEW -d "https://www.play.tv/live-kijken/play" -p be.goplay.app
   adb shell am start -a android.intent.action.VIEW -d "https://www.vtmgo.be/vtmgo/live-kijken/vtm" -p be.vmma.vtm.zenderapp
   ```
   *(If VTM GO or Play ignores deep links and drops to home, evaluate whether D-pad accessibility automation like TellyGrid's [`DiscoveryChannelAutomation.kt`](https://github.com/lozza/TellyGrid/blob/main/app/src/main/java/io/github/lozza/tellygrid/playback/DiscoveryChannelAutomation.kt) is worth maintaining or whether clean app-home fallback is better.)*

3. **Audit `TvContract` Preview Programs & Watch Next rows** (after watching 2–3 minutes of an episode in VRT MAX, VTM GO, Play, and Streamz):
   ```bash
   adb shell content query --uri content://android.media.tv/channel
   adb shell content query --uri content://android.media.tv/preview_program
   adb shell content query --uri content://android.media.tv/watch_next_program
   ```
   Inspect `package_name` and **`intent_uri`** on every returned row:
   * Confirms which Flemish apps actually populate rows readable by TellyGrid's [`TvPublishedRecommendations.kt`](https://github.com/lozza/TellyGrid/blob/main/app/src/main/java/io/github/lozza/tellygrid/data/TvPublishedRecommendations.kt).
   * Frequently reveals **undocumented internal deep-link URI formats** (e.g., custom schemes or activity extras) that the broadcaster's own Android TV app uses to jump straight into playback!

4. **Verify Android 13/14+ Home-button override & session persistence:** Test TellyGrid's `ACCESS_RESTRICTED_SETTINGS` flow on Google TV Streamer / Android TV 14, and check how VTM GO / Play behave after 24–72 hours of idle time (token expiry / forced re-login).
