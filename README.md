# firetv-fox-flix

A custom **Firefox for Android** build for **Amazon Fire TV Stick**: a TV-remote-navigable
browser that loads Netflix with a bundled, force-enabled **uBlock Origin**.

## Goals

- Netflix in a real browser engine (Gecko), not the stock Netflix app.
- uBlock Origin pre-bundled, stock config, default filter lists, non-removable.
- Desktop-Firefox user-agent so Netflix serves the desktop web player (the path where
  uBlock is known to work on the user's desktop).
- Full remote (D-pad) navigation: browse, log in, play, subtitles, resume.
- In-app auto-updater that downloads the latest APK from this repository's GitHub Releases.

## Architecture

| Component | Choice |
|---|---|
| Browser core | Firefox for Android (Fenix), pinned release tag |
| Ad blocker | uBlock Origin as a force-installed built-in extension |
| User-agent | Desktop Firefox by default, overridable |
| Navigation | D-pad focus navigation; virtual-cursor fallback deferred |
| Updater | GitHub Releases check → APK download → install prompt |
| Distribution | Public GitHub Releases (anonymous downloads work) |

## Milestones

1. **M1 — Feasibility spike**: stock Firefox for Android on the Fire TV Stick with a desktop
   UA. Does Netflix log in and play? Gate for all further work. See
   [docs/m1-spike.md](docs/m1-spike.md).
2. **M2 — Custom build pipeline**: Fenix builds from source in GitHub Actions, APK attached
   to a Release.
3. **M3 — Bundle uBlock Origin**, force-enabled, dashboard remote-navigable.
4. **M4 — TV ergonomics**: D-pad focus, leanback launcher presence, back-button behavior.
5. **M5 — Auto-updater**: version check against Releases, download, install intent; verified
   by shipping a bumped release.
6. **M6 — Polish**: settings for UA override and homepage lock.

## Testing strategy

1. **Automated, account-free (CI per build):** app launches; uBlock installed and enabled;
   blocked-domain requests never hit the network; DRM test players (Bitmovin/Widevine demo)
   render video + audio.
2. **On-stick, account-free:** remote navigation of a free DRM site; updater against a fake
   newer release.
3. **Disposable account (optional layer):** throwaway ad-tier account for the ad-blocking
   comparison vs. the stock Netflix app.
4. **Real account, final acceptance — by the user only:** playback parity with the stock
   app, ad-tier ads removed, one full episode end-to-end, one updater cycle.

The maintainer's real Netflix account is never used by the developer or by automation.

## Status

Prototype implemented (commit history below):

- **Kiosk app** (`app/`): Netflix in a DRM-capable WebView with a desktop-Firefox
  user-agent, fullscreen, TV-remote-driven.
- **Ad blocker**: host-based request filter (`app/src/main/assets/blocklist.txt`)
  wired through `shouldInterceptRequest` — the prototype stand-in for the uBlock
  engine; full uBlock Origin arrives with the Fenix core (M2/M3).
- **Navigation**: D-pad moves a virtual cursor; center/OK clicks at the cursor; MENU
  toggles between cursor mode and scroll mode; BACK is browser back.
- **Auto-updater**: on launch, checks this repo's latest GitHub Release; if the tag
  differs from the installed `versionName`, downloads the APK and prompts install.
- **CI** (`.github/workflows/ci.yml`): builds the APK on every push and smoke-tests it
  on a headless Android TV emulator (D-pad input, logcat marker assertions, crash
  detection, screenshot artifacts). Local reproduction: [docs/emulator.md](docs/emulator.md).
- **Releases** (`.github/workflows/release.yml`): every push to `main` builds an APK
  whose `versionName` is `0.1.<run number>` and publishes it as GitHub Release
  `v0.1.<run number>` — the feed the in-app updater checks. No manual release steps.

Prototype scope note: this shell uses Android's WebView (Widevine L3-capable) rather
than a custom Fenix build — the M2 milestone swaps in the Gecko core with real
uBlock Origin. Everything around it (navigation, blocker mechanism, updater, CI,
emulator testing) is production-shaped already.

**Next:** M1 feasibility spike on the real stick (see [docs/m1-spike.md](docs/m1-spike.md)),
then M2.
