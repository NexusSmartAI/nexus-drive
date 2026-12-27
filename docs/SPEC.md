# NexusDrive: functional specification

By Hades Vault - Sri Lanka. NexusDrive is a home screen app (launcher) for Android car players. It does not replace the operating system.
This document says what the app does. It describes version 0.2.0.

## Target
- Any car, any Android car player. Left-hand and right-hand drive, km/h or mph, Celsius or Fahrenheit. The car name is optional.
- Players with Android 8.0 or newer, landscape or portrait, from 800x480 to 1920x1080, with a weak CPU and little RAM, touch only, without Google services.
  Many players offer no ADB, so faults must be exportable as a file.
- minSdk 26, targetSdk 35, compileSdk 35. Java 17 source without Kotlin. No third-party runtime dependency.
- Application ID: `com.hadesvault.nexusdrive` (module `launcher`).
- All visible text is in Android string resources, in plain English.

## Launcher

### Home screen
One screen made of live widgets. The driver must understand it in one glance.
By default there are six, all visible at once: map (large), speed, OBD, weather, camera and NexusRadar. On 1024x600, 1280x720 and 1920x1080 they fit
without scrolling at usual densities. "Now playing" is there as an option and is off.
Live means: each card updates by itself while it is visible, and comes back by itself after a fault, a lost link, a permission given later, or when the
other app has started later. All tries have growing pauses and end while the card is hidden. A card that fails again and again waits for a tap in the end.
1. **Speed.** Large number from GPS. Shows a dash with no fix or a fix older than 3 s, never a stale speed. Standing-still noise reads 0. Use the fix's own speed; derive from distance only if absent.
2. **Map.** Live, follows the position, heading-up or north-up, pan and zoom, recentre by itself after a pause. It works at once, without a download.
   For each place, in this order: a map file that covers it; the online map of openstreetmap.org; saved pieces of the online map, also old ones, with
   their age; a calm message. The online map can be switched off. A button opens Google Maps, if it is installed, at the present place, in a window over
   the card where the player allows that; only after a tap. A navigation app chosen in the settings takes its place.
   *Map file:* works with no internet from a map file in the public mapsforge binary format (`.map`, versions 3 to 5), chosen by the user with the system file picker or downloaded over HTTPS after the user taps and sees the size (any region offered at download.mapsforge.org). Day and night colours. Tap for full screen. "Map data (c) OpenStreetMap contributors" always visible on the map.
3. **Weather.** Now and the next hours from Open-Meteo over HTTPS. Position rounded to 2 decimals. Cached; shows its age; without internet for longer than the forecast reaches (24 hours) the last values stay, in grey and with their age in days; refresh by itself, at most every 30 min and only when visible, and soon after the internet has come back. Credit shown.
4. **Camera** (360, front or reversing). Android does not let a normal app embed another app. In this order, as the user sets it up:
   a. *Direct preview* with Camera2, only if the player exposes the camera and the user turns it on for a chosen camera ID. Off by default, because holding a camera may disturb the factory reversing view. Released at once when the screen is hidden, another app takes the camera, or an error occurs. It tries again by itself with growing pauses, at most every 15 min in the end, and soon after a missing camera has appeared. Only when Android refuses the camera it waits for a tap.
   b. *Floating window*: open the chosen camera app with launch bounds over the widget, when the device supports freeform windows. If the user has chosen this, the window opens by itself
      when home opens: at most once for each start of home, never twice within 10 minutes, and only while home has the focus and no camera is in use.
      If home disappears soon after the opening without a touch, twice in a row, the app counts as one that covers the whole screen: the card becomes a
      shortcut, says so, and nothing opens by itself any more. Once is not enough, because CarPlay may just have started. Android does not tell apps
      that the car drives backwards; a free camera is the only sign there is.
   c. *Shortcut*: a card that opens the chosen camera app full screen.
   The camera app is suggested by name but confirmed by the user. Nothing opens by itself unless the user turns that on.
5. **OBD.** Live values chosen by the user (default: engine speed, coolant temperature, battery voltage, engine load). Shows connected, connecting, off. Connects again by itself. Tap opens the OBD app screen.
6. **Now playing**, off by default. Title, artist, cover, previous, play/pause, next, from the active media session (needs notification access; the card explains how to give it).
7. Clock, date, connection icons and a dock of favourite apps.
8. **NexusRadar**. The live panel of our separate app NexusRadar (`com.hadesvault.radar`): Radar opens the
   cameras and draws pictures and alerts into the card, after the user has approved NexusDrive in Radar. The card says when Radar is not installed, not
   approved, stopped or not available, with one tap to the next step, looks again by itself, and never leaves an old picture standing. A tap opens Radar, or starts it if its owner has allowed that in Radar with "Start with the car".
   With the same permission the card also starts Radar by itself, once after each start of the player; a Radar that the user has stopped stays stopped until a tap or the next start of the player. Without Radar, or with the card off or out
   of sight, there is no connection and no surface. The panel is an aid; no text may suggest that the way is clear or that driving gets safe.

The user can choose which widgets are shown and which one gets the large place. A hidden widget does no work at all.

### Internet
Only the weather and the map use the internet; a test over the sources, also those of `radar-client`, proves it. The phone shares its internet with the player by Wi-Fi hotspot or
Bluetooth. Android does that; the app only uses it. It chooses a network that really has internet, also when Android calls none confirmed, and never
the Wi-Fi of an OBD adapter. When such a network appears, weather and map refresh within some seconds. Without it everything else keeps working. A page
in the settings shows the state and explains the two ways.

### Launcher basics
- Is a proper HOME app; survives restart, app install and removal, process death and rotation.
- App drawer with search, sorted by name, live updates; long press: open, add to or remove from dock, hide, app info, uninstall.
- Dock editing. Hidden apps can be shown again. Android settings and the factory home app are always reachable, also when a widget fails.
- Safe mode: after 3 crashes within 2 minutes the next start shows only clock, dock, drawer and settings.
- First run: one short page that asks only for what is needed and can be skipped: car name, position, home app, camera app and how to show it, and the offer of a map file. It does not ask for notification access. Every permission is optional and the matching widget explains what is missing.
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
Camera alerts of its own (they come from the separate project NexusRadar, whose panel a card can show). Own turn-by-turn navigation, video player, themes store, phone mirroring, voice, languages other than English.
