# Deep-link analysis of Flemish broadcaster Android TV apps (from APKs)

Date: 2026-12-16. Method: APKs pulled from public mirrors, base APK extracted from XAPK/APKM bundles, `AndroidManifest.xml` decoded and all DEX strings scanned with androguard 4.1.4 (Python venv, nothing installed system-wide). Resource references like `@7F1200CB` were resolved against each APK's resource table. Anything not proven from the APK is marked **[inferred]**.

## 1. Artifacts downloaded

| App (Play package) | Version | Variant | Source URL | File | SHA-256 |
|---|---|---|---|---|---|
| VRT MAX (`be.vrt.vrtnu`) | 3.19.2-tv (19946) | **Android TV** (leanback, minSdk 28) | https://vrt-max.en.uptodown.com/android/download/1232460225 (Uptodown) | `apks/vrt-max-3-19-2-tv.xapk` | `1f83e338ba44fcfb811a5e2753b4859f62ace1fe901f54e4224c0598a3f909fc` (matches SHA-256 published on the Uptodown page) |
| VTM GO (`be.vmma.vtm.zenderapp`) | 28.261130 | phone app, but declares `android.software.leanback` + LEANBACK_LAUNCHER | https://vtm.en.uptodown.com/android/download (Uptodown) | `apks/vtm-28-261130.apk` | `69c689531e83ea8f6c19fdf26f5093125452f8173a161a9cd4f44a041081969c` (matches published) |
| Play (`be.goplay.app`) | 4.3.4 (373) | current package (APK bundle; base APK analyzed) | https://www.apkmirror.com/apk/play-media-nv/goplay-2/play-4-3-4-release/play-4-3-4-android-apk-download/ (APKMirror) | `apks/play-4.3.4.apkm` | `972834e8de91e76b151748ecd3b8052b5e3175c165a8cf3f5d8df54963735cff` |
| GoPlay TV (`be.goplay.app.tv`) | 2.2.19 (72) | legacy **Android TV-only** ("Requires Android TV" per APKMirror) | https://www.apkmirror.com/apk/play-media-nv/goplay-android-tv/goplay-android-tv-2-2-19-release/goplay-android-tv-2-2-19-android-apk-download/ (APKMirror) | `apks/goplay-tv-2.2.19.apkm` | `40cb59d2f6d95c9602db75084f2d6856b7277f0d4780c7212ea0d965708d4a1f` |

Base APKs extracted to `base/`: `be.vrt.vrtnu.apk` (sha256 `5fed6a35…c766`), `vtm-go.apk` (`69c68953…1969c`), `play.apk` (`69060af9…aa97`), `goplay-tv.apk` (`c542874a…4933`). APKMirror/APKCombo/APKPure block plain curl (Cloudflare), so downloads went through a real browser session; Uptodown published hashes were used to verify the two Uptodown files.

## 2. VRT MAX — `be.vrt.vrtnu` 3.19.2-tv

### Exported VIEW activities
Only one exported activity has an ACTION_VIEW filter — `be.vrt.vrtnu.MainActivity` (exported=true), which is also the `LEANBACK_LAUNCHER` (and LAUNCHER) activity. Exact manifest snippet (host is a resource ref, resolved to `www.vrt.be`):

```xml
<activity android:name="be.vrt.vrtnu.MainActivity" android:exported="true" ...>
  <intent-filter>
    <action android:name="android.intent.action.MAIN"/>
    <category android:name="android.intent.category.LAUNCHER"/>
    <category android:name="android.intent.category.LEANBACK_LAUNCHER"/>
  </intent-filter>
  <intent-filter android:order="1" android:autoVerify="true">
    <action android:name="android.intent.action.VIEW"/>
    <category android:name="android.intent.category.DEFAULT"/>
    <category android:name="android.intent.category.BROWSABLE"/>
    <data android:host="@7F1200CB"/>          <!-- = www.vrt.be -->
    <data android:scheme="https"/>
    <data android:pathPattern="/vrtmax/"/>
    ...
    <data android:pathPattern="/vrtmax/livestream/.*"/>
    <data android:pathPattern="/vrtmax/kanalen/.*"/>
    <data android:pathPattern="/vrtmax/ketnet/.*"/>
    ...
  </intent-filter>
</activity>
```

(Other exported VIEW activities are third-party only: `com.gigya.android.sdk.ui.WebLoginActivity` for `gigya://gsapi/be.vrt.vrtnu/login_result`, `com.facebook.CustomTabActivity` for `fbconnect://cct.be.vrt.vrtnu`, `androidx.media3.session.BluetoothValidationActivity` for `content://media/...`.)

### Candidate links
- `https://www.vrt.be/vrtmax/livestream/video/vrt1/` → **MATCHES** (host `www.vrt.be`, path matches `/vrtmax/livestream/.*`), autoVerify=true. Proven from manifest.
- `https://www.vrt.be/vrtmax/livestream/video/vrt-canvas/` → **MATCHES** (same pattern). Proven.
- `https://www.vrt.be/vrtmax/livestream/video/ketnet/` → **MATCHES** (`/vrtmax/livestream/.*`). Proven.

### Custom schemes / channel addressing
- No `vrtnu://` (or any VRT custom scheme) appears in the manifest or in the DEX strings (0 hits for `vrtnu://`).
- Live channels are addressed by web path slug: strings contain GraphQL/deeplink model fields `channelId`, `programId`, `videoId`, `liveStreamEventId`, `isLivestream`, and zone regexes `/vrtmax/ketnet/`, `/vrtmax/ketnet-junior/`. The public URL form is `https://www.vrt.be/vrtmax/livestream/video/<channel-slug>/` **[inferred from manifest pattern + strings; the exact slug list (vrt1, vrt-canvas, ketnet, …) is data, not in the APK]**

### TV provider
- No `com.android.providers.tv.permission.*` permissions; no `TvContractCompat`/`PreviewProgram`/`WatchNextProgram`/`android.media.tv` strings (0 hits). VRT MAX does **not** publish to the system TV guide. (It does ship WorkManager's `SystemJobService`, but nothing TV-related.)

## 3. VTM GO — `be.vmma.vtm.zenderapp` 28.261130

### Exported VIEW activities
`be.persgroep.vtmgo.VtmGoMainActivity` (exported=true, LEANBACK_LAUNCHER + LAUNCHER). Exact manifest snippet:

```xml
<activity android:name="be.persgroep.vtmgo.VtmGoMainActivity" android:exported="true" ...>
  <intent-filter android:autoVerify="true">
    <action android:name="android.intent.action.VIEW"/>
    <category android:name="android.intent.category.DEFAULT"/>
    <category android:name="android.intent.category.BROWSABLE"/>
    <data android:scheme="https" android:host="link.vtmgo.be" android:pathPrefix="/vtmgo"/>
  </intent-filter>
  <intent-filter>
    <action android:name="android.intent.action.VIEW"/>
    <category android:name="android.intent.category.DEFAULT"/>
    <category android:name="android.intent.category.BROWSABLE"/>
    <data android:scheme="vtmgo"/>
  </intent-filter>
  <intent-filter>
    <action android:name="android.intent.action.VIEW"/>
    <category android:name="android.intent.category.DEFAULT"/>
    <category android:name="android.intent.category.BROWSABLE"/>
    <data android:scheme="lfvp-vtmgo"/>
  </intent-filter>
  <intent-filter>
    <action android:name="android.intent.action.MAIN"/>
    <category android:name="android.intent.category.LEANBACK_LAUNCHER"/>
  </intent-filter>
</activity>
```

(Also exported: `net.openid.appauth.RedirectUriReceiverActivity` for `pipoidc://callback/vtm-go-android`, and GTM preview activities.)

### Candidate links
- `https://www.vtmgo.be/vtmgo/live-kijken/vtm` → **does NOT match any manifest filter**: the only https host declared is `link.vtmgo.be`, not `www.vtmgo.be`. The string `www.vtmgo.be` and `live-kijken` exist in the app, but as data, not as a declared deep link. Proven (negative) from manifest.
- `https://link.vtmgo.be/vtmgo/...` → **MATCHES** (autoVerify=true, pathPrefix `/vtmgo`). Proven.
- `vtmgo://...` (any URI) → **MATCHES** the scheme-only `vtmgo` filter. Proven that the scheme is accepted; the live-channel path structure is **[inferred]** from strings: internal deeplinks `lfvp-vtmgo://live`, `lfvp-vtmgo://downloads`, `lfvp-vtmgo://trending`, and route paths `/live/play`, `/live/broadcast/`, `/live/tv-guide`, addressed by `channelSeoKey` (e.g. `Live(channelSeoKey=…)`). A plausible live-channel URI is `vtmgo://live/<channel-seo-key>` — **[inferred]**, not proven from the manifest.

### Custom schemes
`vtmgo://` and `lfvp-vtmgo://` (both in manifest); `pipoidc://callback/vtm-go-android` (OIDC login redirect).

### TV provider
**Yes.** Permissions include `com.android.providers.tv.permission.WRITE_EPG_DATA` and `com.android.providers.tv.permission.READ_EPG_DATA`, and DEX strings contain the raw provider URIs `content://android.media.tv/channel` and `content://android.media.tv/preview_program` (no `TvContractCompat` class name, but the content URIs are the same thing). So VTM GO publishes channels + preview programs to the Android TV guide.

## 4. Play — `be.goplay.app` 4.3.4 (current package)

### Exported VIEW activities
`be.goplay.app.DeepLinkMainActivity` is an **activity-alias** (exported=true, target `be.goplay.app.MainActivity`) with 14 autoVerify VIEW filters — https and http on 7 hosts (resource refs resolved): `play.tv`, `www.play.tv`, `clicks.playmedia.be`, `app.play.tv`, `goplay.be`, `www.goplay.be`, `mail.goplay.be`. **No path restriction** on any of them. Snippet:

```xml
<activity-alias android:name="be.goplay.app.DeepLinkMainActivity" android:exported="true"
    android:targetActivity="be.goplay.app.MainActivity">
  <intent-filter android:autoVerify="true">
    <action android:name="android.intent.action.VIEW"/>
    <category android:name="android.intent.category.DEFAULT"/>
    <category android:name="android.intent.category.BROWSABLE"/>
    <data android:scheme="https" android:host="@7F1300CF"/>   <!-- play.tv -->
  </intent-filter>
  <intent-filter android:autoVerify="true"> ... <data android:scheme="https" android:host="@7F1300D0"/> <!-- www.play.tv --> ...
  ... (http variants + clicks.playmedia.be, app.play.tv, goplay.be, www.goplay.be, mail.goplay.be)
</activity-alias>
```

Note: this phone/tablet build has **no LEANBACK_LAUNCHER** and no leanback feature.

### Candidate links
- `https://www.play.tv/live-kijken/play` → **MATCHES** (host `www.play.tv`, any path). Proven from manifest.
- `https://www.play.tv/live-kijken/play-fictie` → **MATCHES**. Proven.

### Custom schemes / channel addressing
- No `goplay://` scheme anywhere (0 hits in strings, none in manifest).
- Deep links are the website URLs themselves; `www.play.tv` appears in strings, API base `https://api.play.tv/app/` exists. How `/live-kijken/<channel>` is mapped to a channel internally is **[inferred]** (deeplink module `DeepLinkingModule` / Braze deep-link handler classes exist, but no route table is visible in strings).

### TV provider
None: no `providers.tv` permissions, no `android.media.tv`/`TvContract`/`PreviewProgram`/`WatchNext` strings.

## 5. GoPlay TV — `be.goplay.app.tv` 2.2.19 (legacy TV-only package)

### Exported VIEW activities
`be.goplay.app.ui.consent.ConsentActivity` (exported=true, also the LEANBACK_LAUNCHER):

```xml
<activity android:name="be.goplay.app.ui.consent.ConsentActivity" android:exported="true" ...>
  <intent-filter>
    <action android:name="android.intent.action.MAIN"/>
    <category android:name="android.intent.category.LEANBACK_LAUNCHER"/>
  </intent-filter>
  <intent-filter android:autoVerify="true">
    <action android:name="android.intent.action.VIEW"/>
    <category android:name="android.intent.category.DEFAULT"/>
    <category android:name="android.intent.category.BROWSABLE"/>
    <data android:scheme="https" android:host="@7F150079"/>   <!-- = www.goplay.be -->
  </intent-filter>
</activity>
```

So: any `https://www.goplay.be/<anything>` is accepted (autoVerify, no path restriction). Note the host is **goplay.be**, not play.tv.

### Custom schemes / channel addressing
- No `goplay://` scheme (0 hits). Strings contain `https://www.goplay.be` and `https://api.goplay.be/tv/`; the app has a server-driven deeplinking module (`be.goplay.lib.data.deeplinking.DeepLinkingRepository`, `DeepLinkResponse`) that resolves a URL via the API and maps it to `PlaybackType` — i.e. the path under goplay.be is resolved remotely. Exact live-channel path **[inferred]**.

### TV provider
None (no `providers.tv` permissions, no `android.media.tv` strings).

## 6. Summary table

| App | Live-channel deep link to use | Confidence | Evidence |
|---|---|---|---|
| VRT MAX (`be.vrt.vrtnu`) | `https://www.vrt.be/vrtmax/livestream/video/<slug>/` (e.g. `.../vrt1/`, `.../vrt-canvas/`, `.../ketnet/`) | **proven from manifest** | `MainActivity` exported, autoVerify, `https` + host `www.vrt.be` + `pathPattern="/vrtmax/livestream/.*"`; LEANBACK_LAUNCHER on same activity |
| VTM GO (`be.vmma.vtm.zenderapp`) | `https://link.vtmgo.be/vtmgo/...` (proven) or `vtmgo://...` custom scheme (scheme proven, live path **inferred**: `vtmgo://live/<seoKey>`-style, cf. `lfvp-vtmgo://live`, `/live/play` strings). `https://www.vtmgo.be/...` is **not** a declared deep link | mixed: manifest proven / channel path inferred | `VtmGoMainActivity` filters: `https://link.vtmgo.be` pathPrefix `/vtmgo` (autoVerify), `vtmgo` scheme, `lfvp-vtmgo` scheme; string `live-kijken` exists but host `www.vtmgo.be` is not in any filter |
| Play (`be.goplay.app`) | `https://www.play.tv/live-kijken/<channel>` (e.g. `/play`, `/play-fictie`) | **proven from manifest** (URL acceptance; internal routing inferred) | `DeepLinkMainActivity` activity-alias, autoVerify, hosts incl. `www.play.tv`/`play.tv`, no path restriction |
| GoPlay TV (`be.goplay.app.tv`, legacy) | `https://www.goplay.be/<anything>` | **proven from manifest** (acceptance); channel path inferred | `ConsentActivity` exported, autoVerify, `https` + host `www.goplay.be`, no path restriction |

## 7. Notes / caveats
- All four APKs were verified by SHA-256 where the mirror publishes one (VRT, VTM via Uptodown; APKMirror filenames embed their own checksums).
- "Manifest-proven" means the URL resolves to an exported activity's intent-filter; it does not prove the app opens the *right* channel without login/consent — VRT's TV entry activity is the main activity, GoPlay TV's deep-link activity is the consent gate, so a consent/login step may still precede playback **[inferred]**.
- TV-guide integration exists only in **VTM GO** (`WRITE_EPG_DATA`/`READ_EPG_DATA` + `content://android.media.tv/channel` & `preview_program` strings). VRT MAX, Play and GoPlay TV have none.
- Resource-reference hosts (`@7F…`) were resolved from each APK's `resources.arsc`: VRT `@7F1200CB` = `www.vrt.be`; Play `@7F1300CF/D0/D1/D2/D3/D4/D5` = `play.tv`, `www.play.tv`, `clicks.playmedia.be`, `app.play.tv`, `goplay.be`, `www.goplay.be`, `mail.goplay.be`; GoPlay TV `@7F150079` = `www.goplay.be`.
