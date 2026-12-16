# Credits and attribution

[Русский](CREDITS.ru.md)

The project builds on other people's open-source work. The rule is simple:
**everything borrowed is credited.** This file is kept up to date and linked from the
repository README.

## Foundation

- **Clash Meta for Android (CMFA)** — MetaCubeX, GPL-3.0.
  ducker started as a CMFA fork. The base of the VPN service, the core wrapper, and the core build are their work.
- **mihomo** — MetaCubeX, GPL-3.0. The core.
- **zashboard** — Zephyruso, MIT. The diagnostics dashboard under **Help and diagnostics**: the
  release `v3.29.1` (`dist-no-fonts.zip`, checked by its SHA-256), downloaded during the build.
- **uTLS** — The Go Authors and refraction-networking, BSD 3-Clause. TLS fingerprints for the core.
  The project fork is `duckerapp/utls`, branch `ducker`.
- **sing-mux** — nekohasekai (SagerNet), GPL-3.0 or later. Multiplexing for the core. The project fork is
  `duckerapp/sing-mux`.
- **meta-rules-dat** — MetaCubeX. The country and site databases (`geoip.metadb`, `geosite.dat`)
  behind the country and category rules, downloaded during the build; that project builds them from
  Loyalsoldier/v2ray-rules-dat, v2fly/domain-list-community and the other sources it lists. It
  publishes only a daily `latest`, so each release's notes give the SHA-256 of the databases inside.
- **mihomo-rule-sets** — Davoyan. Rule sets that ducker's built-in template loads from jsDelivr: Russian sites
  (`category-ru`) and addresses (`ips-for-ru`), Telegram's extra addresses.
- **mihomo-rule-sets** — legiz-ru. Rule sets of the same template: torrent trackers, clients and sites, Discord's
  voice servers, sites blocked in Russia (`category-ban-ru`) and Russian apps (`ru-app-list`).

## Libraries in the app

Under their own licences, unmodified: AndroidX, Jetpack Compose and Kotlin's libraries (Google,
JetBrains; Apache 2.0); **Coil** with OkHttp (Apache 2.0) — images; **zxing-cpp** (Apache 2.0) —
the QR scanner; **QR Code generator** by Project Nayuki (MIT) — QR codes; **sora-editor** by Rosemoe
(LGPL 2.1) — the config editor; **SnakeYAML** (Apache 2.0); libyuv (BSD 3-Clause) inside CameraX.
Their licences ship inside the app, in `app/src/main/assets/licenses/`: `libraries.txt` for these,
`core.txt` for Go and every Go module of the core (written by `scripts/core-licenses.py`).

## Font and icons

- **Onest** — The Onest Project Authors (Dmitri Voloshin, Andrey Kudryavtsev), SIL Open Font
  License 1.1. The interface font: version 2.001 from Google Fonts with a narrower word space
  (`scripts/onest-space.py`). Its license and
  notice ship inside the app, in `app/src/main/assets/licenses/`. The website is set in it too,
  cut down to Latin and Cyrillic, weights 400–900 (`site/docs/assets/fonts/`, with its license).
- **Material Symbols** — Google, Apache License 2.0. Every icon in the app: style Rounded, weights
  500, 600 and 700, outlines from the npm packages `@material-symbols/svg-500`, `-600` and `-700`
  0.47.6, stored unmodified in `ui/components/Symbols.kt` and `SymbolWeights.kt` by
  `scripts/material-symbols.py`; small icons are drawn with a widened line. License and notice in
  `app/src/main/assets/licenses/`.

## Code

- **AndroidLiquidGlass** — Kyant, Apache License 2.0. The shaders of the liquid glass style are
  adapted from its `backdrop/.../internal/Shaders.kt` (commit `65ab177`): the rounded-rectangle
  distance field, the rim refraction, the seven-band dispersion and the rim highlight, changed in
  `ui/components/LiquidGlass.kt`. The library is not a dependency. Notice in
  `app/src/main/assets/licenses/`.

## Borrowed ideas and code

Each record states what was borrowed, its source (repository, branch, commit), and whether
it is an idea or code.

| What | Source | Idea or code |
|-----|----------|--------------|
| Provider headers kept in a file in the profile directory; HWID from `ANDROID_ID` without hashing, with the accompanying device headers, and its screen in settings | Prizrak-Box-android, branch `prizrak`, commit `5237799` (`ProfileProcessor.kt:216-234`, `:1427-1543`, `ProfileManager.kt:268-320`, HWID dialogs); for the device headers also FlClashX, commit `dc77f6f`, `lib/utils/device_info_service.dart:112-151` | idea |
| A single Go export for “links + template → config.yaml” | same source, `core/src/main/golang/native/convert.go:19-88` | idea. ducker's implementation uses `ConvertsV2Ray` |
| Receiving a subscription on a TV over the home network | same source, `app/.../tv/TvImportServer.kt`, `app/src/main/assets/tv_import_web.html` (a local web page) | idea. Scan the TV's QR code in ducker on Android or open it in a browser on an iPhone or another device. Both methods encrypt the transfer |
| Applying provider settings “only when adding / on every update” | FlClashX, `lib/controller.dart:302-319` | idea, for `ducker-override-user`: ducker applies it on every update |
| Xray multiplexing (mux.cool) with UDP and XUDP; Xray-compatible REALITY (ML-KEM, ML-DSA-65) | jesus (Jolymmiles), via legiz-ru/Prizrak-Core, branch `v1-19-31`: 13 commits from `2197a3ca` to `9090c2c0`; upstream: MetaCubeX/mihomo#2980 | code in the `ducker` core branch with original authorship preserved |
| Skipping a broken node in a provider rather than rejecting the entire provider | legiz-ru/Prizrak-Core `e265e713` (ported from Medium1992/mihomo-proxy-ros) | code |
| REALITY reports the newest Xray release in use (26.11.10), so a server's `minClientVer` for current Xray clients lets it in | legiz-ru/Prizrak-Core `588b6623` | idea. ducker's own commit in the `ducker` core branch |
| ML-DSA-65 signatures for REALITY in uTLS | jesus, via legiz-ru/prizrak-utls `80ad7038` | code in `duckerapp/utls`, branch `ducker`, with original authorship preserved |
| Firefox 156 and 160 fingerprints from browser captures, Firefox 160 as the Auto Firefox fingerprint, and the private keys of secondary classical key shares kept in uTLS | legiz-ru/prizrak-utls `36e99b0`, `f7b2359`, `29a80f9`, `2807fc7` | code in `duckerapp/utls`, branch `ducker`, with original authorship preserved |
| Edge 157 as the Auto Edge fingerprint and uniform `crypto/rand` extension shuffling for Chrome/Edge in uTLS | Medium1992 (`Medium1992/utls` `d59d171`, `6953ee5`, `2935b6f`), via legiz-ru/prizrak-utls `23ac8de3dc4c` | code in `duckerapp/utls`, branch `ducker`, with original authorship preserved |
| The `random` and `randomized` fingerprints always offer X25519MLKEM768 with its key share | legiz-ru/Prizrak-Core `a44096ba` | code in the `ducker` core branch with original authorship preserved |
| `udp-443: reject` on a proxy or a provider override | zxc-rv, `8076d9ae` | code in the `ducker` core branch with original authorship preserved; ducker dropped its `quic` alias, which broke TrustTunnel nodes |
| `pqv` and `vcn` in VLESS share links; URL-safe base64 and a byte order mark in subscriptions | legiz-ru/Prizrak-Core `657c9de1` | code, ported in a ducker commit without the rest of that commit |
| `unified-delay` keeps the first answer's delay when the second `HEAD` stalls, and `/proxies/{name}/delay` returns 504 only on a failed check | Medium1992 (`Medium1992/mihomo-proxy-ros` `b1ebde0`), via legiz-ru/Prizrak-Core `792bfaf4` | code in the `ducker` core branch with original authorship preserved |
| Settings shared between the app's processes: a `SharedPreferences` file owned by the service and a content provider for the interface | RikkaApps/RikkaX, `multiprocess` 1.0.0, MIT | idea. ducker implements the same design in its own code |
| Backup addresses and moves of a subscription: `fallback-url`, `new-url`, `new-domain`, and `#name: value` lines at the top of the file | Happ's conventions | idea; compatible, read as Happ writes them |
| The generator of the Binder code between the interface and the service, and its runtime (`kaidl/`, `service/src/main/java/com/github/kr328/kaidl/`) | Kr328/kaidl, branch `main`, commit `7710f43` (version 1.15), MIT — `kaidl/LICENSE` | code; Clash Meta for Android takes it as a binary, here the generator and the runtime were rewritten on that basis and live in the tree; what differs — `kaidl/README.md` |

## Recording borrowed work

1. **When borrowing code**, preserve the license header, name the source (repository, branch, commit)
   in the commit message, and add a row to the table above.
2. **When borrowing an idea**, add a table row and write a separate implementation.
3. **Verification is mandatory.** Someone else's solution may be wrong, outdated, or intended
   for a different version. Check against the source and on a device.
