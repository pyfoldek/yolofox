# YoloFox

A full Firefox for Android fork with a big, dense, rounded Material 3 interface in the style of
[Yologram](https://github.com/pyfoldek/yologram). It is built from Mozilla's Fenix sources
(Firefox 162.0.2), not a wrapper around a WebView or another browser.

## What is different

**Look**
- One accent colour drives every colour in the app; 12 presets, changed without a rebuild.
- Corner size and row spacing sliders, black theme for OLED screens.
- Large address bar pinned to the top, four large buttons pinned to the bottom; loading fills the bar itself.
- Home screen with big site tiles and Yologram-style switches; everything springs under the finger.
- Card settings with tonal icon tiles, own logo and font.

**Privacy, on from the first launch**
- Strict tracking protection, HTTPS-only in every tab, Global Privacy Control.
- Telemetry, experiments, crash reports, sponsored shortcuts, stories and search suggestions are off.
- No Mozilla onboarding and no consent screens.

**Extras** (in the menu of an open page and on the YoloFox screen)
- *Ghost mode*: nothing goes to history and sites cannot ask for permissions.
- *Burn site*: closes a site's tabs and deletes its cookies, storage, cache, permissions and history.
- *Eraser*: tap anything on a page to hide it for good.
- *Dark page*: darkens one site or all light sites.
- *No cookie notices*: presses "Reject" on known notices, never "Accept".
- *Play in the background* and *Video speed* (0.5× to 3×).
- *Reading position*: long pages offer to continue where you stopped; only hashes of addresses are kept.
- *uBlock Origin* installs with one tap from Mozilla add-ons.

## What still talks to Mozilla

Add-ons and their updates, Safe Browsing lists, certificate revocation, remote settings of the
engine, and Firefox Sync if you sign in.

## Install

Take `YoloFox-arm64-v8a.apk` from [Releases](https://github.com/pyfoldek/yolofox/releases). It installs
next to Firefox. On Android 10 and older the older screens keep the default purple accent.

**Updates are not automatic.** Security fixes from Mozilla arrive only with a new YoloFox build.

## How it is built

The repository holds only the changes. GitHub Actions takes the exact Firefox release named in
`upstream.env`, applies `patches/` and `overlay/`, compiles the app and signs it. Gecko itself is
Mozilla's own prebuilt binary of the same commit.

| Path | Purpose |
|---|---|
| `patches/` | edits to Firefox files |
| `overlay/` | new files |
| `tools/apply.sh` | puts both onto a clean checkout |
| `tools/export.sh` | saves edits made in `upstream/` back |
| `tools/colors.py`, `tools/brand.py` | regenerate XML colours and the logo |
| `ci/smoke.sh` | walks through the app on an emulator and takes screenshots |

Code is under the [MPL 2.0](https://www.mozilla.org/MPL/2.0/), the font under the
[OFL](brand/OFL.txt). Firefox is a trademark of the Mozilla Foundation; this project is not affiliated
with Mozilla.
