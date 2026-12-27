# NexusOS: functional specification

By Hades Vault - Sri Lanka. NexusOS is a home screen app (launcher) for Android car players. It does not replace the operating system.
This document says what the app does. Version 0.1.0 is its first public version.

## Target
- Any car, any Android car player. Left-hand and right-hand drive, km/h or mph, Celsius or Fahrenheit. The car name is optional.
- Players with Android 8.0 or newer, landscape or portrait, from 800x480 to 1920x1080, with a weak CPU and little RAM, touch only, without Google services.
  Many players offer no ADB, so faults must be exportable as a file.
- minSdk 26, targetSdk 35, compileSdk 35. Java 17 source without Kotlin. No third-party runtime dependency.
- Application ID: `com.hadesvault.nexusos` (module `launcher`).
- All visible text is in Android string resources, in plain English.

## Launcher

### Home screen
One screen made of live widgets. The driver must understand it in one glance.
1. **Speed.** Large number from GPS. Shows a dash with no fix or a fix older than 3 s, never a stale speed. Standing-still noise reads 0. Use the fix's own speed; derive from distance only if absent.
2. **Offline map.** Live, follows the position, heading-up or north-up, pan and zoom, recentre by itself after a pause. Works with no internet from a map file in the public mapsforge binary format (`.map`, versions 3 to 5), chosen by the user with the system file picker or downloaded over HTTPS after the user taps and sees the size (any region offered at download.mapsforge.org). Day and night colours. Tap for full screen. A button opens the user's navigation app. "Map data (c) OpenStreetMap contributors" always visible on the map.
3. **Weather.** Now and the next hours from Open-Meteo over HTTPS. Position rounded to 2 decimals. Cached; shows its age; refresh at most every 30 min and only when visible. Credit shown.
4. **Camera** (360, front or reversing). Android does not let a normal app embed another app. In this order, as the user sets it up:
   a. *Direct preview* with Camera2, only if the player exposes the camera and the user turns it on for a chosen camera ID. Off by default, because holding a camera may disturb the factory reversing view. Released at once when the screen is hidden, another app takes the camera, or an error occurs. Never retry in a loop.
   b. *Floating window*: open the chosen camera app with launch bounds over the widget, when the device supports freeform windows.
   c. *Shortcut*: a card that opens the chosen camera app full screen.
   The camera app is suggested by name but confirmed by the user. Nothing opens by itself unless the user turns that on.
5. **OBD.** Live values chosen by the user (default: engine speed, coolant temperature, battery voltage, engine load). Shows connected, connecting, off. Tap opens the OBD app screen.
6. **Now playing.** Title, artist, cover, previous, play/pause, next, from the active media session (needs notification access; the card explains how to give it).
7. Clock, date, connection icons and a dock of favourite apps.
8. **Nexus Radar**, off until the user switches it on. The live panel of our separate app Nexus Radar (`com.hadesvault.radar`): Radar opens the
   cameras and draws pictures and alerts into the card, after the user has approved NexusOS in Radar. The card says when Radar is not installed, not
   approved, stopped or not available, and never leaves an old picture standing. A tap opens Radar. Without Radar, or with the card off or out
   of sight, there is no connection and no surface. The panel is an aid; no text may suggest that the way is clear or that driving gets safe.

The user can choose which widgets are shown and which one gets the large place. A hidden widget does no work at all.

### Launcher basics
- Is a proper HOME app; survives restart, app install and removal, process death and rotation.
- App drawer with search, sorted by name, live updates; long press: open, add to or remove from dock, hide, app info, uninstall.
- Dock editing. Hidden apps can be shown again. Android settings and the factory home app are always reachable, also when a widget fails.
- Safe mode: after 3 crashes within 2 minutes the next start shows only clock, dock, drawer and settings.
- First run: one short page that asks only for what is needed and can be skipped. Every permission is optional and the matching widget explains what is missing.
- Settings: car name, units, theme (auto by sun position, day, night), accent colour, widgets, map file, camera, OBD adapter, privacy, about, export diagnostics.
- Diagnostics file: app version, device, crash traces, widget states. No position, VIN, or names of played songs.
- About: "Developed and maintained by Hades Vault - Sri Lanka", version, notices.

### OBD app screen
Its own icon in the app drawer, same APK, own activity.
- Adapter: ELM327 by classic Bluetooth (already paired in Android) or Wi-Fi (private LAN address only).
- Live dashboard of the values the car reports as supported (hybrid values only if the car offers them); a small history graph for a selected value; fault codes stored, pending and permanent, with a generic meaning when known; readiness monitors; VIN hidden until tapped and never stored.
- **Read only, enforced in one place.** Every byte sent goes through one gate class with a fixed allow list:
  - To the adapter: only the AT commands needed for set-up and voltage. None that open raw sending, change headers to arbitrary modules, or write adapter memory.
  - To the car: SAE J1979 read services 01, 02, 03, 07, 09, 0A only. Exact pattern match. Everything else throws, including service 04 (clear codes), 08 (control), and every UDS service (10, 11, 14, 22, 27, 28, 2E, 2F, 31, 34, 36, 3E, 85 and others).
  - No free-text console. No setting, intent or file can widen the list.
- Polling adapts to the adapter's speed, one request at a time, slows down when only the small widget is visible, stops when nothing shows it. Reconnect with growing pauses. No connection attempt is made until the user has chosen an adapter.
- Robust parsing: echo, spaces, multiple ECUs, multi-frame, NO DATA, SEARCHING, STOPPED, UNABLE TO CONNECT, garbage from clones. A missing value shows a dash, never zero.

## Memory and speed
- Targets: cold start to first frame under 1 s on a weak player, under 90 MB total PSS on home, no work when hidden, no wake locks, no polling timers when nothing is visible, no background service except what Android requires for media access.
- No allocation in draw methods. Bitmaps are pooled and sized to the view. Map cache has a fixed limit taken from the device memory class. onTrimMemory frees caches.
- All disk and network work off the main thread, on a small shared executor. Widgets are created after the first frame.

## Security and privacy
- No accounts, ads, analytics, recorder, screen capture, data collection, self-update or listening ports. HTTPS only, cleartext disabled, except the raw OBD Wi-Fi socket to a private address.
- Only the home activity, its icon and the OBD activity are exported, plus the notification listener protected by its system permission. Intents from outside are treated as untrusted. No implicit broadcasts with data. PendingIntents immutable. allowBackup false.
- Map files, network replies and adapter replies are untrusted: bound every length, count and size; bad input gives an error state, never a crash or huge allocation.
- Least permissions, each explained in docs/PRIVACY.md.

## Look
Original design. Calm instrument-panel feeling: deep neutral background at night, soft light one by day, one accent (blue by default), large tabular numerals for speed, few borders, touch targets of at least 64 dp, text at least 18 sp in the driving view, contrast at least 4.5:1. No blur or heavy shadows. Icons are drawn for this project as vector drawables.

## Not included
Camera alerts of its own (they come from the separate project Nexus Radar, whose panel a card can show). Own turn-by-turn navigation, video player, themes store, phone mirroring, voice, languages other than English.
