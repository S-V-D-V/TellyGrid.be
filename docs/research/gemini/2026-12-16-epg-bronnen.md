# Flemish EPG / TV-Listings Data Sources Research (for a Flemish TellyGrid)

> **Important 2025–2026 Flemish Lineup Update (Affects Channel Names & IDs)**
> - **Play Media (Telenet)** rebranded its channels and app in **October 2025**: **Play4 → Play**, **Play5 → Play Fictie**, **Play6 → Play Actie**, **Play7 → Play Reality**, and **GoPlay (`goplay.be`) → Play (`play.tv`)**, while **Play Crime** kept its name ([Play Media / Wikipedia via search](https://www.play.tv/), [`iptv-org/epg` PR #3255](https://github.com/iptv-org/epg/pull/3255)). In December 2026, the Play Reality (`zeven`) slot temporarily airs as **Play Kerst** (live check of Telenet channel API, `2026-12-16`: `https://spark-prod-be.gnp.cloud.telenet.tv/eng/web/linear-service/v2/channels?cityId=28001&language=nl&productClass=Orion-DASH`).
> - **DPG Media** runs **VTM, VTM 2, VTM 3, VTM 4**, plus **VTM Gold** and the former VTM Kids / VTM Non-Stop slot (evolved into VTM Life / VTM Series, seasonally **VTM XMAS** in Dec 2026) ([Telenet live channels API](https://spark-prod-be.gnp.cloud.telenet.tv/eng/web/linear-service/v2/channels?cityId=28001&language=nl&productClass=Orion-DASH), [`iptv-org/database` channels.csv](https://raw.githubusercontent.com/iptv-org/database/master/data/channels.csv)).
> - **VRT** linear TV channels are **VRT 1** (formerly één), **VRT Canvas** (formerly Canvas), and **Ketnet**, streamed via **VRT MAX** ([`iptv-org/epg` `vrt.be.channels.xml`](https://github.com/iptv-org/epg/blob/master/sites/vrt.be/vrt.be.channels.xml)).

---

## 1. `iptv-org/epg` Coverage for Belgian / Flemish Channels

### 1.1 Relevant Site Configs, Lookahead & Reliability

Checked live against `master` of [`iptv-org/epg`](https://github.com/iptv-org/epg) (`SITES.md`, site `*.config.js`, `*.channels.xml`, GitHub issues/PRs) and probed directly on `2026-12-16`:

| Site config | Status in `SITES.md` | Flemish Target Coverage | Default / Live Max Days Ahead | Metadata & Notes | Reliability / Known Issues |
|---|---|---|---|---|---|
| [`telenet.tv`](https://github.com/iptv-org/epg/tree/master/sites/telenet.tv) | 🟢 (260 ch) | **ALL** (VRT 1, VRT Canvas, Ketnet, VTM 1–4, VTM Gold, Play/4, Play Fictie/5, Play Actie/6, Play Reality/7, Play Crime) | Config `days: 2` / **Live API: 14 days** (today + 13d; +14d returns 404) | Richest feed (Gracenote-backed `gn.tv` CRIDs): title, subtitle, long/short desc, genres, cast/directors/producers, S/E, year, country, Kijkwijzer rating, audio/subtitles/sign language, 3 image intents | **High.** Actively maintained: fixed endpoint ([PR #3148](https://github.com/iptv-org/epg/pull/3148)), dedup/caching/metadata ([PR #3254](https://github.com/iptv-org/epg/pull/3254)), stills/wordmarks (`d61e84f`, Sep 2026). Caveat: `telenet.tv.channels.xml` still has legacy `Play4`–`Play7` display names and blank `xmltv_id` for VRT 1 & VRT Canvas. |
| [`vrt.be`](https://github.com/iptv-org/epg/tree/master/sites/vrt.be) | 🟢 (10 ch) | **VRT only** (VRT 1, VRT Canvas, Ketnet + 7 VRT radio stations) | Config `days: 2` / **Live GraphQL: 7 days** (today + 6d; +7d returns 0 edges) | Title, description, `images.vrt.be` template URL, **VRT MAX episode & program deep URLs** (`/vrtmax/a-z/...`) | **Good, recently fixed.** Added Mar 2026 ([PR #3044](https://github.com/iptv-org/epg/pull/3044)); cursor/pagination & missing currently-airing programme fixed Aug–Sep 2026 ([PR #3253](https://github.com/iptv-org/epg/pull/3253), commit `8f5a3f5`). |
| [`play.tv`](https://github.com/iptv-org/epg/tree/master/sites/play.tv) | 🟢 (5 ch) | **Play only** (Play, Play Fictie, Play Actie, Play Reality, Play Crime) | Config `days: 2` / **Live HTML: up to 13 days** (today + 12d; +9d was blank on test date) | Title, episode title, synopsis, genre, S/E, stills, **Play episode & program URLs** (`play.tv/...`) | **Good.** Added Aug 2026 ([PR #3255](https://github.com/iptv-org/epg/pull/3255)); episode/program URL fix Sep 2026 (`410a33d`). Parses Next.js RSC fragments (`self.__next_f.push`), so frontend refactors can break it [inferred]. |
| [`vtm.be`](https://github.com/iptv-org/epg/tree/master/sites/vtm.be) | 🟢 (7 ch) | **VTM only** (VTM, VTM 2, VTM 3, VTM 4, VTM Gold, VTM Non-Stop, Qmusic) | Config `days: 2` | Title, synopsis, genre, image from `window.__EPG_REDUX_DATA__` | **Effectively broken / fragile** despite 🟢 status. [`vtm.be.config.js`](https://github.com/iptv-org/epg/blob/master/sites/vtm.be/vtm.be.config.js) hardcodes a Nov 2021 Akamai/consent cookie; unauthenticated `https://vtm.be/tv-gids/vtm` redirects to DPG Media's consent gate (`myprivacy.dpgmedia.be`). No functional code update since 2021 ([PR #225](https://github.com/iptv-org/epg/pull/225)). |
| [`pickx.be`](https://github.com/iptv-org/epg/tree/master/sites/pickx.be) | 🔴 (404 ch) | **ALL** (SD & HD variants of VRT, VTM, Play) | Config `days: 2` | Historically rich (title, subtitle, desc, poster, S/E, actors, director) | **BROKEN.** Open issue [#3304](https://github.com/iptv-org/epg/issues/3304) (opened `2026-10-23`): `Error: React app version hash not found` + HTTP 400/403. Live check confirms `www.pickx.be/nl/televisie/tv-gids` now redirects to `tv.pickx.be` without `"hashes"`, and `api.proximusmwc.be/tiams/v3/graphql` resets connections. |
| [`mon-programme-tv.be`](https://github.com/iptv-org/epg/tree/master/sites/mon-programme-tv.be) | 🟢 (111 ch) | Partial (VRT 1/één, Canvas, Ketnet, VTM 1–4, Play4/VIER, Play5/VIJF; **no Play6/7**) | Config `days: 2` | **French-language (`lang="fr"`)** HTML scrape; basic title, episode, category, image | Working (fixed highlights rollover in [PR #3307](https://github.com/iptv-org/epg/pull/3307), Oct 2026), but French metadata makes it poor for a Flemish guide [inferred]. |
| [`programme-tv.net`](https://github.com/iptv-org/epg/tree/master/sites/programme-tv.net) | 🟢 (299 ch) | Partial (één, Canvas, Ketnet, VTM 1–4, Vier, Play5) | Config `days: 2` | **French-language (`lang="fr"`)** | Working, but French-only and missing Play6/Play7. |
| [`tvgids.nl`](https://github.com/iptv-org/epg/tree/master/sites/tvgids.nl) | 🟢 (115 ch) | **VRT + Play4 only** (`vrt1`, `canvas`, `ketnet`, `play4`) — **NO VTM, NO Play5/6/7** | Config `days: 2` / **Live HTML: 8 days** (today + 7d; +8d silently returns today's schedule!) | Dutch title, description, thumbnail; HTML scrape (stop time inferred from next start) | Working, updated Jan 2025 ([PR #2621](https://github.com/iptv-org/epg/pull/2621)), but incomplete for Flemish commercial channels. |
| [`ziggogo.tv`](https://github.com/iptv-org/epg/tree/master/sites/ziggogo.tv) / [`webtv.delta.nl`](https://github.com/iptv-org/epg/tree/master/sites/webtv.delta.nl) | 🟢 (160 / 247 ch) | **VRT only** (VRT 1, VRT Canvas, Ketnet) | Config `days: 2` | Same Liberty Global API as `telenet.tv` (for `ziggogo.tv`, per [PR #3254](https://github.com/iptv-org/epg/pull/3254)) | Working, but Dutch lineups carry only VRT, not VTM or Play. |
| [`tv.blue.ch`](https://github.com/iptv-org/epg/tree/master/sites/tv.blue.ch) | 🟢 (1148 ch) | **NONE** of the Flemish targets | Config `days: 2` | Swisscom Blue TV; only Belgian channel in [`tv.blue.ch.channels.xml`](https://github.com/iptv-org/epg/blob/master/sites/tv.blue.ch/tv.blue.ch.channels.xml) is French-speaking `AB3.be@SD` (`site_id="1081"`) | Not usable for Flemish channels. |

*Note: In `iptv-org/epg`, `days: 2` in `*.config.js` is only the grabber default and can be overridden via `--days=N` up to whatever the upstream site/API actually serves (see live max days above) ([`iptv-org/epg` README](https://github.com/iptv-org/epg)).*

### 1.2 Exact Channel IDs (`site_id` / `xmltv_id`) per Target Channel

Sources: [`telenet.tv.channels.xml`](https://github.com/iptv-org/epg/blob/master/sites/telenet.tv/telenet.tv.channels.xml), [`vrt.be.channels.xml`](https://github.com/iptv-org/epg/blob/master/sites/vrt.be/vrt.be.channels.xml), [`vtm.be.channels.xml`](https://github.com/iptv-org/epg/blob/master/sites/vtm.be/vtm.be.channels.xml), [`play.tv.channels.xml`](https://github.com/iptv-org/epg/blob/master/sites/play.tv/play.tv.channels.xml), [`pickx.be.channels.xml`](https://github.com/iptv-org/epg/blob/master/sites/pickx.be/pickx.be.channels.xml), [`tvgids.nl.channels.xml`](https://github.com/iptv-org/epg/blob/master/sites/tvgids.nl/tvgids.nl.channels.xml), [`iptv-org/database` `channels.csv`](https://raw.githubusercontent.com/iptv-org/database/master/data/channels.csv).

| Channel (2026 Name / Legacy) | Canonical `iptv-org` `xmltv_id` | `telenet.tv` `site_id` | Broadcaster config `site_id` | `pickx.be` `site_id` (HD / SD, 🔴 broken) | `tvgids.nl` `site_id` |
|---|---|---|---|---|---|
| **VRT 1** (één) | `VRT1.be` | `eenhd` *(xmltv_id blank in repo)* | `vrt.be`: `vrt1` | `UID50208` / `UID50037` | `vrt1` |
| **VRT Canvas** (Canvas) | `VRTCanvas.be` | `ketnetcanvashd` *(xmltv_id blank in repo)* | `vrt.be`: `vrt-canvas` | `UID50306` / `UID50084` | `canvas` |
| **Ketnet** | `Ketnet.be` | `ketnet` | `vrt.be`: `ketnet` | `UID0248` / `UID50310` | `ketnet` |
| **VTM** | `VTM.be` | `vtmhd` | `vtm.be`: `vtm` | `UID50297` / `UID50040` | — |
| **VTM 2** | `VTM2.be` | `2behd` | `vtm.be`: `vtm2` | `UID0039` / `UID50044` | — |
| **VTM 3** | `VTM3.be` | `vitaya` | `vtm.be`: `vtm3` | `UID0155` / `UID50082` | — |
| **VTM 4** | `VTM4.be` | `acht` | `vtm.be`: `vtm4` | `UID2073` / `UID50301` | — |
| *(Bonus)* **VTM Gold** | `VTMGold.be` | `caz2` | `vtm.be`: `vtmgold` | `UID0313` (SD) | — |
| **Play** (Play4 / VIER) | `Play.be` / `Play4.be` | `vierhd` | `play.tv`: `play` | `UID2120` / `UID50083` | `play4` |
| **Play Fictie** (Play5 / VIJF) | `PlayFictie.be` / `Play5.be` | `vijfhd` | `play.tv`: `fictie` | `UID2121` / `UID50066` | — |
| **Play Actie** (Play6 / ZES) | `PlayActie.be` / `Play6.be` | `zes` | `play.tv`: `actie` | `UID0147` / `UID0146` | — |
| **Play Reality** (Play7 / Play Kerst) | `PlayReality.be` / `Play7.be` | `zeven` | `play.tv`: `reality` | `UID2293` (HD) | — |
| *(Bonus)* **Play Crime** | `PlayCrime.be` | `playcrime` | `play.tv`: `crime` | `UID2540` (HD) | — |

*(Note: **VRT MAX**, **VTM GO**, and **Play/GoPlay** are VOD/live-streaming apps rather than single linear channels, so they do not have standalone linear EPG channels — they serve as the Android TV handoff target apps for each broadcaster's linear channels above [inferred].)*

---

## 2. Official Broadcaster Schedule Endpoints

None of the three Flemish broadcasters offer a **public, documented, open-license EPG API** for third-party app developers. All three expose only undocumented internal web/app endpoints and restrict automated scraping in their terms of use.

### 2.1 VRT (`vrt.be` / VRT MAX)
- **Public / documented EPG API?** **No.** The old unauthenticated JSON schedule URL (`https://www.vrt.be/bin/epg/schedule.YYYY-MM-DD.json`) used by legacy plugins is deprecated / 404 ([GitHub issue via search](https://github.com/add-ons/plugin.video.vrt.nu)). **VRT Open Media** ([`vrtopenmedia.be`](https://vrtopenmedia.be/)) is a B2B/partner programme for news/video embeds (VRT NWS, Sporza, Karrewiet), not a public EPG API.
- **Internal web endpoints (undocumented):** VRT MAX's web guide calls `POST https://www.vrt.be/vrtnu-api/graphql/public/v1` (with `x-vrt-client-name: WEB`) using `ElectronicProgramGuidePage` for page IDs `/vrtmax/tv-gids/{channel}/{YYYY-MM-DD}/`, plus `https://www.vrt.be/vrtnu-api/graphql/v1` for the currently-airing snapshot ([`vrt.be.config.js`](https://github.com/iptv-org/epg/blob/master/sites/vrt.be/vrt.be.config.js), [`add-ons/plugin.video.vrt.nu` `tvguide.py`](https://github.com/add-ons/plugin.video.vrt.nu/blob/master/resources/lib/tvguide.py)). Live probe (`2026-12-16`) confirms **7 days** (today + 6d) without login, returning titles, descriptions, `images.vrt.be` URLs, and VRT MAX episode/program deep links.
- **Terms of Use:** VRT's official Terms of Use ([`vrt.be/nl/info/gebruiksvoorwaarden`](https://www.vrt.be/nl/info/gebruiksvoorwaarden)) explicitly include **`programmagegevens`** and **`metadata`** in protected "VRT-content", assert copyright and **`databankrechten`**, include an explicit **TDM opt-out**, and state verbatim: *"Het gebruik van scripts, spiders (webcrawlers), scrapingtools en/of (AI-)bots t.a.v. de VRT-onlinediensten en VRT-content is dan ook strikt verboden, tenzij met de voorafgaande, specifieke schriftelijke toestemming van VRT."*

### 2.2 DPG Media (`vtm.be` / VTM GO)
- **Public / documented EPG API?** **No.**
- **Internal web/app endpoints (undocumented):**
  - Web guide (`https://vtm.be/tv-gids/{channel}`) and the internal JSON endpoint (`https://vtm.be/tv-gids/api/v2/broadcasts/{date}`, documented in [`add-ons/plugin.video.vtm.go` `vtmgoepg.py`](https://github.com/add-ons/plugin.video.vtm.go/blob/master/resources/lib/vtmgo/vtmgoepg.py)) both currently redirect unauthenticated clients to DPG Media's consent gate (`https://myprivacy.dpgmedia.be/consent?...`) (live check `2026-12-16`).
  - VTM GO's mobile/TV app API requires user authentication tokens and pinned client versions (frequently breaking third-party Kodi addons with HTTP 426 errors) ([`add-ons/plugin.video.vtm.go`](https://github.com/add-ons/plugin.video.vtm.go)).
- **Terms of Use:** DPG Media's General Terms ([`dpgmedia.be/nl/gebruiksvoorwaarden`](https://www.dpgmedia.be/nl/gebruiksvoorwaarden) / DPG Media terms) assert copyright and database rights and explicitly prohibit automated extraction / **"screen scraping"** except where strictly necessary for personal, non-commercial use or statutory scientific TDM.

### 2.3 Play Media (`play.tv`, formerly `goplay.be`)
- **Public / documented EPG API?** **No.**
- **Internal web endpoints (undocumented):** `https://www.play.tv/tv-gids/{slug}/{YYYY-MM-DD}` serves server-rendered Next.js pages embedding structured schedule JSON inside `self.__next_f.push(...)` fragments without login, covering Play, Play Fictie, Play Actie, Play Reality, and Play Crime up to ~12 days ahead with titles, episode titles, synopses, genres, S/E numbers, video stills, and `play.tv` deep URLs ([`play.tv.config.js`](https://github.com/iptv-org/epg/blob/master/sites/play.tv/play.tv.config.js), live probe `2026-12-16`).
- **Terms of Use:** Governed by Play Media's General Terms ([`playmedia.be/algemene-voorwaarden`](https://www.playmedia.be/algemene-voorwaarden)), which reserve IP rights over site content [inferred from standard Play Media terms; full page requires JS/browser rendering to read complete clauses].

---

## 3. Belgian Telecom Operator Guides

| Operator | Public Web / API Status | Data Quality, Images & Episode Metadata |
|---|---|---|
| **Telenet** (`telenet.tv`) | **Public unauthenticated JSON API** on Liberty Global's Horizon/Orion cloud (`staticqbr-prod-be.gnp.cloud.telenet.tv` for 6-hour multi-channel segments + `spark-prod-be.gnp.cloud.telenet.tv` for channel list & per-event details) ([`telenet.tv.config.js`](https://github.com/iptv-org/epg/blob/master/sites/telenet.tv/telenet.tv.config.js)). **258 channels, 14 days (today + 13d)** (live check `2026-12-16`). | **Best free operator dataset.** Backed by **Gracenote** (live events carry `crid://gn.tv/...` IDs). Provides short & long Dutch synopses, episode title, season/episode numbers, genres, actors, directors, producers, production year, country, Kijkwijzer rating, audio/subtitle/deaf-signed tracks, premiere flag, plus **3 image intents** via `image-service/intent/{id}/{intent}`: `posterTile` (2:3), `episodeStill` (16:9, ~91% hit rate), and `titleTreatment` wordmark (~66% hit rate) ([`telenet.tv.config.js`](https://github.com/iptv-org/epg/blob/master/sites/telenet.tv/telenet.tv.config.js)). |
| **Proximus Pickx** (`pickx.be` / `tv.pickx.be`) | **Broken for existing scrapers** since Oct 2026 ([issue #3304](https://github.com/iptv-org/epg/issues/3304)). Guide moved to `https://tv.pickx.be/nl/televisie/tv-gids`; legacy `px-epg.azureedge.net` returns 400/403 and `api.proximusmwc.be/tiams/v3/graphql` resets connections (live check `2026-12-16`). | Historically high quality across 404 channels (NL/FR/DE): episode titles, descriptions, translated categories, season/episode numbers, actors, director, and EPG posters (`experience-cache.cdi.streaming.proximustv.be`) ([`pickx.be.config.js`](https://github.com/iptv-org/epg/blob/master/sites/pickx.be/pickx.be.config.js)). |
| **Orange BE** (`orange.be`) | **App / decoder only (login-gated).** 14-day guide via Orange TV Box and Orange TV Plus / Go app ([`orange.be` Orange TV Plus](https://www.orange.be/nl/opties-en-diensten/orange-apps/orange-tv-plus-app)). No unauthenticated public web TV guide or `iptv-org/epg` site config. | Good subscriber UX (14-day guide, replay/recording), but inaccessible without Orange credentials [inferred]. |
| **Scarlet** (`scarlet.be`) | **Decoder-only.** Runs on Proximus TV platform; EPG is accessed via the Scarlet TV Box / MyScarlet, with no standalone public web TV guide ([Scarlet TV info via search](https://www.scarlet.be/)). | Inherits Proximus's underlying TV platform EPG on set-top boxes, not publicly scrapable [inferred]. |

---

## 4. Other Sources & Paid Licensed EPG Vendors

### 4.1 Independent Web Guides & Free XMLTV Aggregators

| Source | Coverage of Target Flemish Channels | Window & Metadata | Caveats / Reliability |
|---|---|---|---|
| **[`tvgids.nl`](https://www.tvgids.nl/gids/vrt1)** (Bindinc) | **Partial:** VRT 1, VRT Canvas, Ketnet, Play4 only (**missing all VTM & Play5/6/7**) | **8 days** (today + 7d; silently returns today at +8d); title, Dutch desc, thumbnail | HTML scrape only; incomplete for Flanders. |
| **[`humo.be/tv-gids`](https://www.humo.be/tv-gids)** (DPG Media) | Full Flemish lineup (editorial TV magazine) [inferred] | Redirects to `myprivacy.dpgmedia.be` consent gate (live check `2026-12-16`) | DPG Media anti-scraping ToS + consent wall. |
| **[`tvvisie.be/tvgids`](https://tvvisie.be/tvgids)** | Flemish & Dutch channels (VRT, VTM, Play, etc.) | HTML web guide (`tvvisie.be/tvgids/{slug}/{YYYY-MM-DD}`) | No API or `iptv-org/epg` config; HTML scrape only. |
| **[`open-epg.com`](https://www.open-epg.com/files/belgium.xml.gz)** | **Full:** 273 BE channels incl. `VRT1.be`, `CANVAS.be`, `Ketnet.be`, `VTM.be`, `VTM2.be`–`VTM4.be`, `Play.be`, `PlayFictie.be`, `PlayActie.be`, `PlayReality.be`, `PlayCrime.be` | **4 days** (`2026-12-14`..`17` on live check); basic title, desc, `xmltv_ns` (no rich cast/images in sample) | Ready-to-use free `.xml.gz`, but unlicensed upstream scraping (Gracenote-like numeric IDs [inferred]); no SLA. |
| **[`epgshare01.online`](https://epgshare01.online/epgshare01/epg_ripper_BE2.xml.gz)** (`BE2`) | **Full:** 601 channels incl. `VRT.1.be`, `VRT.Canvas.HD.be`, `Ketnet.be`, `VTM.HD.be`, `VTM.2.be`–`4.be`, `VTM.GOLD.be`, `Play.be`, `Play.Fictie.be`, `Play.Actie.be`, `Play.Reality.be` | **5 days** (`2026-12-15`..`19` on live check); rich NL title/desc, actors, year, categories | Very popular free community XMLTV; unlicensed aggregator, unsuitable for commercial redistribution. |
| **`epg.pw`** | **None** (`epg_BE.xml.gz` returns HTTP 404 on live check `2026-12-16`) | N/A | Dead/missing for Belgium. |
| **`xmltv.se`** | **None** (Nordic-focused) | N/A | Not useful for Belgium. |
| **[`WebGrab+Plus`](https://webgrabplus.com/epg-channels)** | Covers Belgian channels via community `.ini` configs | Depends on chosen site.ini | Scraper framework (same legal risk as `iptv-org/epg`); license fee for heavy channel counts [inferred]. |
| **Consumer IPTV EPG resellers** ([`epg.best`](https://epg.best/), [`iptv-epg.com`](https://iptv-epg.com/)) | Claim Belgian channel packs (VRT/VTM/Play) | Trial (e.g., 5 days on `epg.best`) + low-cost personal subscriptions | Consumer IPTV player feeds — **not** licensed for B2B app redistribution [inferred]. |

### 4.2 Paid Licensed EPG Vendors Operating in Belgium

| Vendor | Belgium / Flemish Fit | Public Pricing | Licensing Model & Notes |
|---|---|---|---|
| **[Schedules Direct](https://www.schedulesdirect.org/)** (Gracenote-backed) | **Confirmed covers Belgium (`BEL`)** — verified live via [`available/countries`](https://json.schedulesdirect.org/20141201/available/countries) (`postalCodeExample: "2018"`). | **US$35/year** (or US$9 / 2 months; 7-day free trial) ([`schedulesdirect.org`](https://www.schedulesdirect.org/)) | **Personal / non-commercial ONLY.** Subscriber agreement ([`schedulesdirect.org/sagreement`](https://www.schedulesdirect.org/sagreement)) strictly **forbids redistributing or republishing** data and requires [Approved Software](https://www.schedulesdirect.org/approvedsoftware). Works only in a **BYO-account** model (each end user pays $35/yr). |
| **[Bindinc.](https://www.bindinc.nl/)** | **Top local Benelux specialist** (Netherlands + Flanders; runs `tvgids.nl` and Program Data Services for Benelux operators/apps). | Custom B2B quote (no public rate card) | Licensed schedules, Dutch editorial synopses, cast, cleared imagery. Ideal first contact for a Flemish public app [inferred]. |
| **[Gracenote (Nielsen)](https://gracenote.com/)** | **Already powers Telenet's Belgian EPG** (verified via `gn.tv` CRIDs in Telenet API). Deep metadata + global VOD IDs. | Custom enterprise B2B quote (typically higher tier) | Priced by channel count, metadata tier (basic vs. enriched/images), and active users/devices. |
| **[Plurimedia](https://www.plurimedia.fr/)** | Strong European/Francophone & Benelux EPG + editorial metadata provider (useful if ever expanding to Wallonia/RTBF/RTL). | Custom B2B quote | Licensed API/XML feeds with optional imagery and editorial recommendations. |
| **[Media Press](https://www.mediapress.tv/)** | Pan-European EPG & metadata supplier covering Western/Central Europe including Belgium. | Custom B2B quote | Modular licensing (schedules, synopses, images, IDs). |
| **[Red Bee Media](https://www.redbeemedia.com/)** | Major global broadcast/content-discovery vendor covering European/Belgian lineups. | Custom enterprise B2B quote | Geared toward medium/large TV platforms and operators. |

*(Note: **`epgdata.com`** ceased operations; **Telenet** is a downstream Gracenote licensee rather than a public B2B EPG data vendor [inferred]. Exact B2B EPG pricing is universally NDA/quote-based, typically starting in the hundreds to low-thousands EUR/month for small commercial apps depending on channel count, image rights, and MAU [inferred].)*

---

## 5. Legal Analysis (Belgium & EU + TellyGrid's Own Warnings)

*(Not formal legal advice — summary of Belgian/EU IP & contract frameworks relevant to EPG aggregation.)*

### 5.1 Belgian Statutory Rights (Code of Economic Law / *Wetboek van Economisch Recht*, Book XI)
1. **Copyright in databases (Art. XI.186 WER, transposing [Directive 96/9/EC](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:31996L0009)):** Protects a database's *structure/selection* only if it is an "author's own intellectual creation" (originality). Bare factual schedules (channel, broadcast time, programme title) generally lack originality and are not copyrightable. **However**, **programme synopses/descriptions, episode stills, posters, and broadcaster logos/trademarks** ARE individually protected by copyright and trademark law.
2. ***Sui generis* database right (Art. XI.306–XI.307 WER, transposing [Directive 96/9/EC](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:31996L0009)):** Protects a database producer who proves a **substantial investment** in *obtaining, verifying, or presenting* its contents (15-year term, renewable on substantial updates). **Art. XI.307 WER** explicitly forbids **repeated and systematic extraction or re-use of even insubstantial parts** that conflicts with normal exploitation or unreasonably prejudices the producer — the exact clause invoked against daily web scraping.

### 5.2 Key EU & Belgian/Benelux Case Law
- ***Magill* (CJEU Joined Cases C-241/91 P & C-242/91 P, 1995) ([EUR-Lex](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:61991CJ0241)):** Broadcasters abusing copyright over weekly schedules to prevent a new comprehensive third-party TV guide can violate EU competition law (Art. 102 TFEU). Does **not** create a free right to scrape; it concerns compulsory licensing on fair terms by dominant undertakings.
- ***British Horseracing Board v William Hill* (CJEU C-203/02, 2004) ([EUR-Lex](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:62002CJ0203)) & *Football Dataco v Yahoo!* (CJEU C-604/10, 2012) ([EUR-Lex](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:62010CJ0604)):** Established the **"creation vs. obtaining" (spin-off) rule**: investment spent *creating* data (e.g., a broadcaster scheduling its own programmes) does **not** qualify for *sui generis* database protection. This weakened broadcasters' own *sui generis* claims over raw schedules (mirrored in Dutch *NPO / De Telegraaf* TV-listings litigation). **Crucial distinction:** Multi-channel **aggregators** (Telenet, Proximus, Gracenote, Bindinc, Humo) invest substantially in *obtaining, verifying, and presenting* third-party channels' schedules — giving *them* a much stronger Art. XI.306–307 *sui generis* claim than a single broadcaster [inferred].
- ***Ryanair Ltd v PR Aviation BV* (CJEU C-30/14, 2015) ([EUR-Lex](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:62014CJ0030)):** **The decisive scraping trap.** If a database is *not* protected by copyright or *sui generis* right, the Database Directive does not apply at all — meaning website owners are **legally free to prohibit scraping via contractual Terms of Use** under national contract law. Both **VRT** ([ToS](https://www.vrt.be/nl/info/gebruiksvoorwaarden)) and **DPG Media** explicitly forbid automated scraping in their terms.
- **Belgian media litigation & regulatory context:** There is no Belgian precedent granting third-party apps an unfettered right to scrape enriched EPGs [inferred]. Flemish broadcasters (VRT, Medialaan/DPG, SBS/Play) have actively litigated against unauthorized aggregator platforms (e.g., *Bhaalu* on neighbouring rights/copyright, Art. XI.205+ WER) and can additionally invoke **unfair market practices / economic parasitism** (*oneerlijke marktpraktijken* / civil liability) against systematic free-riding. Note that the Flemish **Mediadecreet**'s EPG fairness/prominence rules (supervised by VRM) govern **broadcasters' access to distributors' EPGs** (Telenet/Proximus), not third-party hobby apps' access to broadcaster APIs.

### 5.3 What the UK `lozza/TellyGrid` Repo Itself Warns About
In [`docs/TECHNICAL.md`](https://github.com/lozza/TellyGrid/blob/main/docs/TECHNICAL.md) and [`docs/epg-api-contract.md`](https://github.com/lozza/TellyGrid/blob/main/docs/epg-api-contract.md), TellyGrid explicitly warns:
- **Code license ≠ data license:** *"The EPG project's Unlicense covers its source code, not necessarily Sky's underlying programme metadata, images or trademarks. Confirm permission and applicable terms before distributing an app or republishing the generated listings commercially."*
- **Pre-release legal gates:** Phase 0 and "Proposed release checks" require: *"Obtain written EPG/logo usage rights"*, *"Every EPG field, logo and image has documented redistribution rights"*, *"Images are returned only when the licence permits redistribution at the requested size"*, and *"Legal/content-rights review is complete before public distribution."*
- **Architecture rule:** Run the grabber server-side once or twice daily (`-PEPG_URL=...`) — *"do not run the [scraper] on every television."*

---

## 6. Recommendation

### 6.1 Best Source for an MVP (Personal / Open-Source Hobby App)
1. **Primary EPG source — `iptv-org/epg` with `telenet.tv` (server-side daily cron → static XMLTV):**
   - Covers **every single target Flemish channel** (VRT 1, VRT Canvas, Ketnet, VTM 1–4, VTM Gold, Play/4, Play Fictie/5, Play Actie/6, Play Reality/7, Play Crime) in one fast, unauthenticated, actively maintained grabber with up to **14 days** lookahead, Gracenote-backed synopses, season/episode numbers, Kijkwijzer ratings, and both 16:9 stills and 2:3 posters ([`telenet.tv.config.js`](https://github.com/iptv-org/epg/blob/master/sites/telenet.tv/telenet.tv.config.js)).
   - Maintain a curated `epg/flemish.channels.xml` (just like TellyGrid's `epg/sky-uk.channels.xml`) with clean 2026 display names (`Play`, `Play Fictie`, `Play Actie`, `Play Reality`) and populated `xmltv_id`s for `eenhd` (`VRT1.be`) and `ketnetcanvashd` (`VRTCanvas.be`).
   - **Avoid** `pickx.be` (broken, [#3304](https://github.com/iptv-org/epg/issues/3304)) and `vtm.be` (stale 2021 cookie behind DPG consent gate).
2. **Optional deep-link enrichment — `vrt.be` + `play.tv`:**
   - If you want programme/episode deep links (not just channel-level handoffs) into **VRT MAX** and **Play**, run `vrt.be` (7-day window) and `play.tv` (up to 12-day window) alongside `telenet.tv` and merge their `<url system="episode">` / `<url system="program">` fields onto the Telenet timeline [inferred].
3. **Keep the public GitHub repo legally clean (TellyGrid pattern):**
   - **Do not commit scraped XMLTV schedules, synopses, or broadcaster artwork** to a public repo or host a public unauthenticated XMLTV mirror for everyone. Let each self-hoster generate their own guide via a build script + `-PEPG_URL=...` (or point the app at a user-supplied XMLTV URL such as `epgshare01`'s `BE2` or `open-epg`'s `belgium.xml.gz` during rapid UI prototyping) [inferred].

### 6.2 Best Source for a Public Release (Google Play / Public Hosted Service)
- **Option A — Licensed B2B EPG Feed (recommended for a turnkey public app):**
  - Request quotes from **[Bindinc.](https://www.bindinc.nl/)** (best Benelux/Flemish focus), **[Gracenote](https://gracenote.com/)** (identical data quality to Telenet's feed), **[Plurimedia](https://www.plurimedia.fr/)**, and **[Media Press](https://www.mediapress.tv/)**, explicitly requesting **app redistribution rights for schedules, Dutch synopses, and programme images**, and ask VRT / DPG Media / Play Media directly for written permission to use their channel logos and official Android TV deep-link URIs (following TellyGrid's Phase 0 checklist in [`docs/TECHNICAL.md`](https://github.com/lozza/TellyGrid/blob/main/docs/TECHNICAL.md)). Serve the normalized guide from your own caching backend per [`docs/epg-api-contract.md`](https://github.com/lozza/TellyGrid/blob/main/docs/epg-api-contract.md).
- **Option B — Zero-Data-Cost Public App via BYO Schedules Direct (`BEL`) / BYO XMLTV:**
  - If B2B EPG licensing costs are prohibitive for an open-source/indie release, ship the Android TV app **without bundled or hosted listings** and integrate **[Schedules Direct](https://www.schedulesdirect.org/)** (`BEL` lineup, US$35/yr paid by each end user after applying for [Approved Software](https://www.schedulesdirect.org/approvedsoftware) status) plus a custom XMLTV URL field. This avoids redistributing licensed/scraped data yourself while still giving Flemish users clean, Gracenote-backed EPG data [inferred].
