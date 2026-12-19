# M1 — Feasibility Spike: does Netflix play?

**Goal:** before investing in a custom Fenix build, prove (or disprove) that Firefox for
Android on a Fire TV Stick can log into netflix.com and play video with a desktop
user-agent.

**Time budget:** ~1 hour. Only prerequisite: the Fire TV Stick with Developer Options
enabled and adb reachable over the network.

## Steps

1. **Find the Stick's Widevine level / generation** — Settings → My Fire TV → About;
   note device model and OS version. This sets expectations for max resolution
   (older sticks top out at Widevine L3 ⇒ ≤720p).
2. **Install stock Firefox for Android.** Fetch the official APK (from Mozilla's
   archive or a trusted mirror) and install over adb:
   ```
   adb connect <STICK_IP>:5555
   adb install firefox.apk
   adb shell monkey -p org.mozilla.firefox 1
   ```
3. **Set a desktop user-agent.** In Firefox: Settings → About Firefox → tap the logo 5x
   to unlock debugging? Simplest reliable path: install a UA-switcher first
   (e.g. desktop mode), or use `adb shell` to set the Gecko pref
   `general.useragent.override` via `about:config` (enabled in Nightly builds).
   Target UA: current desktop Firefox on Windows or Linux.
4. **Log into netflix.com** and attempt playback of a title.
5. **Record the verdict** in this file's Results section.

## Possible outcomes

| Outcome | Meaning | Next step |
|---|---|---|
| Video plays with sound | Spike passed | Proceed to M2 |
| "Streaming error" / black player, DRM test page works | Netflix is blocking this browser class, not DRM | Try M1.2 escalations below |
| DRM test page also fails | Widevine broken for this build on the stick | Different build (Nightly) or escalate stick generation |
| Redirect to app-store page | Netflix refuses desktop-player UA | Try M1.2 escalations |

### M1.2 escalation ladder (only if needed)

1. Try Firefox **Nightly** for Android (supports `about:config` and full extension
   install — also a better base for M3 anyway).
2. Try a **Linux desktop** UA instead of Windows (Netflix sometimes treats Linux
   Firefox differently).
3. Clear site data / try in a fresh profile between attempts.

## Verification without any Netflix account

Run these on the stick in the same browser session; they prove the DRM pipeline
independently of Netflix:

- https://bitmovin.com/demos/drm — pick Widevine
- https://shaka-player-demo.appspot.com — any Widevine-protected asset

If these play and Netflix doesn't, the problem is Netflix's policy, not our stack.

## Results

_To be filled in by the maintainer on the stick:_

- Fire TV generation / model: _
- Widevine demo plays: _
- Netflix login works: _
- Netflix playback verdict: _
- Max resolution observed: _
- Notes: _
