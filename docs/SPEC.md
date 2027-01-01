# NexusDrive: functional specification

By Hades Vault - Sri Lanka. NexusDrive is a home screen app (launcher) for Android car players. It does not replace the operating system.
This document says what the app does. It describes version 0.6.3.

## Target
- Any car, any Android car player. Left-hand and right-hand drive, km/h or mph, Celsius or Fahrenheit.
- Players with Android 8.0 or newer, landscape or portrait, from 800x480 to 1920x1080, with a weak CPU and little RAM, touch only, without Google services.
  Many players offer no ADB, so faults must be exportable as a file.
- minSdk 26, targetSdk 35, compileSdk 35. Java 17 source without Kotlin. No third-party runtime dependency.
- Application ID: `com.hadesvault.nexusdrive` (module `launcher`).
- All visible text is in Android string resources, in plain English.

## Launcher

### Home screen
One screen made of live widgets. The driver must understand it in one glance.
Every widget has its fixed place, so that the hand and the eye find it without searching. In landscape:
- The menu rail (all apps, favourites, settings) over the full height at the left. With the driver on the right the whole screen can be mirrored.
- The top bar over the whole width: at the left the time as `18:12`, 24 hours, digits of equal width; at the right the date as `2030-01-01, Tuesday` and the signs for OBD, GPS, network and Bluetooth. Where that is too wide, the name of the day goes first and then the date.
- The speed is a lying oval dial, as high as its tile, so that its number is large in a low tile. Its light runs around the number. A warning of Radar lights the part of the dial on the side of the car where the danger is, also while the map is seen; then a plate over the map shows the words of Radar, and a tap on it opens Radar.
- The upper row has two tiles of the same width: Weather, Speed and compass in one, the trip or the car data in the other. The lower row, about four times as high: a big tile with Radar and Map, and the side tile with the 360 view and the phone (CarPlay / Android Auto).
- **Blue in a tile belongs to what Radar sees.** The light of dials and bars, the 360 drawing and the keys of the map have no colour. Kept from before: the blue of water on the map and of rain in the weather, and words that can be tapped.
- **Radar and Map are two pages of the big place.** A swipe to the side with one finger or a tap on one of the two keys beside it ("Radar", "Map", one above the other, next to the menu) changes the page. Radar comes first after each start of the player, also after it has slept for a minute or more; in between the chosen page stays. The page that is not seen does no work on the screen; Radar itself goes on watching with its own sounds and notices.
- **The 360 view and the phone are two pages of the side tile.** The 360 view comes first after each start. A swipe or a tap on the dots below changes the page. While the window of a 360 app is open over this tile, that app gets the finger: there is no swipe and no tap on the dots then.
- So the menu has a key for the phone as well, with a steering wheel: it opens the same app full screen. It is not there when no such app is found or chosen, when the chosen one has been removed, or when that app is a favourite already.
- While Radar warns, the car data and the side tile get darker, but never while the car drives backwards.

On 1024x600 and 800x480 the same two rows stand with smaller drawings; on 800x480 the average of the trip and the fourth car value are left out.
In portrait and on small or unusual screens the same widgets stand in the same order in more rows, and a wide side tile shows the 360 view and the phone beside each other, without pages; nothing is cut off, and only a screen that is too small for all scrolls.
**Radar cannot be switched off.** The others can be hidden; then a neighbour in the same row takes the room, but the place of the 360 window stays where it is. Without the map Radar stands alone, without keys beside it; without the phone or the 360 view the other one stands alone, without dots. What the owner has switched off in an earlier version stays off. "Now playing" is an option, off by default, and stands in the place of the weather.
The clock ticks only while the home screen is visible, and it is drawn again only at a new minute.
Live means: each card updates by itself while it is visible, and comes back by itself after a fault, a lost link, a permission given later, or when the
other app has started later. All tries have growing pauses and end while the card is hidden. A card that fails again and again waits for a tap in the end.
1. **Speed.** Large number from GPS. Shows a dash with no fix or a fix older than 3 s, never a stale speed. Standing-still noise reads 0. Use the fix's own speed; derive from distance only if absent.
2. **Map.** Live, follows the position, heading-up or north-up, zoom, recentre by itself after a pause. It works at once, without a download.
   For each place, in this order: a map file that covers it; the online map of openstreetmap.org; saved pieces of the online map, also old ones, with
   their age; a calm message. The online map can be switched off. A button opens Google Maps, if it is installed, at the present place, in a window over
   the card where the player allows that, but full screen while the camera card keeps the place of the 360 window; only after a tap.
   Far zoomed out, a saved map stays visible as long as it has the place in the middle; when it does not go so far out, the card says so and offers to zoom in. A navigation app chosen in the settings takes its place.
   *Map file:* works with no internet from a map file in the public mapsforge binary format (`.map`, versions 3 to 5), downloaded over HTTPS or chosen by the user with the system file picker.
   *Map of the country by itself:* on by default, one switch. When the internet works and the position has been sure for some seconds, a table in the app says in which country the car is; the position is not sent. The matching file
   of download.mapsforge.org is loaded in the background: first look 45 seconds after home (3 minutes when there is a map already). Until the map is there it goes on behind other apps too. One file at a time, with small pauses, much slower while the player is busy, and not while the car drives backwards. After a lost internet or
   a switched off engine it goes on where it stopped, if the server still has the same file. Of a country in parts, or one above 1200 MB, the part around the car. 1 GB of storage stays free. In another country its map comes too; at most
   3 GB of such files are kept, the longest unused goes first, never one that the user has chosen. Card and settings show the percent; the settings also the size, with a stop. A stopped map does not come back by itself. With a file of the user nothing is loaded. A complete file that cannot be used is not loaded again before the server has another one; the settings say so.
   Any region of the server can still be chosen by hand, after its size is shown. Day and night colours. Tap for full screen; there a finger also moves the map. On the home screen one finger changes the page instead. "Map data (c) OpenStreetMap contributors" always visible on the map.
3. **Weather.** Now and the next hours from Open-Meteo over HTTPS. Position rounded to 2 decimals. Cached; shows its age; without internet for longer than the forecast reaches (24 hours) the last values stay, in grey and with their age in days; refresh by itself, at most every 30 min and only when visible, and soon after the internet has come back. Credit shown. The card shows the sign of the sky and the temperature; one older than an hour is grey, with its age.
4. **Camera** (360, front or reversing). Android does not let a normal app embed another app. In this order, as the user sets it up:
   a. *Direct preview* with Camera2, only if the player exposes the camera and the user turns it on for a chosen camera ID. Off by default, because holding a camera may disturb the factory reversing view. **Not offered and never done beside a 360 app of its maker that NexusDrive knows, or an app of the player that looks like one**: a second program at its cameras has crashed the camera service there; the card is then a shortcut with the place for its window. Released at once when the screen is hidden, another app takes the camera, or an error occurs. It tries again by itself with growing pauses, at most every 15 min in the end, and soon after a missing camera has appeared. Only when Android refuses the camera it waits for a tap. An unknown player is treated in the same way until its owner has read a plain warning and allowed it.
   b. *Floating window*: open the chosen camera app with launch bounds over the widget, when the device supports freeform windows. If the user has chosen this, the window opens by itself
      when home opens: at most once for each start of home, never twice within 10 minutes, and only while home has the focus and no camera is in use.
      If home disappears soon after the opening without a touch, twice in a row, the app counts as one that covers the whole screen: the card becomes a
      shortcut, says so, and nothing opens by itself any more. Once is not enough, because CarPlay may just have started. Android does not tell apps
      that the car drives backwards; besides the properties of some players (below) a free camera is the only sign there is.
   c. *Shortcut*: a card that opens the chosen camera app full screen.
   The camera app is suggested by name but confirmed by the user; only the 360 app that we know is taken over by itself. Nothing opens by itself unless the user turns that on.
   *Place for the 360 window:* that app draws a window of 364x486 pixels above everything. In landscape, when it is installed and the screen has room, the side tile is at
   least that big and the owner moves the window onto it. That place does not move when other cards are hidden. A small key in the card says how, and can be switched off. See [360-WINDOW.md](360-WINDOW.md).
   *Reversing:* on players that tell it in their system properties, this card opens no camera and keeps none open while the car drives backwards. Any unknown value counts as reversing.
   Radar has its own rule, see 9.
   *Beside Radar:* the direct preview and Radar can show different cameras at the same time, if the player can open both; never the same one.
5. **OBD.** Live values chosen by the user (default: engine speed, coolant temperature, battery voltage, engine load), side by side in one row and in one size. Shows connected, connecting, off. Connects again by itself. Tap opens the OBD app screen. Without a named adapter, and while none answers, the card asks for nothing: it shows the time of the trip, its distance and the average while driving, all from GPS, with a dash until GPS has told a place; the compass beside the speed shows the direction. Where the home screen was hidden, the distance is the straight line and is marked with "≥". A trip ends after 30 minutes without driving. No height: that of GPS can be wrong by up to 100 m.
6. **Now playing**, off by default. Title, artist, cover, previous, play/pause, next, from the active media session (needs notification access; the card explains how to give it).
7. **CarPlay / Android Auto.** The way into the app of the player that connects the phone: a drawing and the two names; a tap anywhere opens it full screen, as the key in the menu does. Android does not
   let us show the picture of that app here. ZLINK, AutoKit and Headunit Reloaded are found by themselves; any other installed app can be chosen in the settings. Without one, a sentence and a button to choose.
   The card does not say whether a phone is connected, because no player tells that in a way that we know to be right. When notification access has been given anyway and this
   app has a media session, title, artist and previous, play/pause, next stand below. The card never asks for that access.
8. Clock, date, connection icons and a dock of favourite apps.
9. **Radar**, built in from our project NexusRadar; nothing else has to be installed. Its pages open from the card and from the settings: cameras or a part of the
   screen, the check of the reversing camera, features, alerts, "Start with the car", the floating window. While Radar runs, the card shows the road around the car, from behind and above, with what Radar has found
   around it, and the alerts. With the four views of a 360 recorder, in the car whose cameras were measured (the owner says so in the settings of Radar), it shows the own lane and each thing in its lane; the side of the road comes from the country that NexusDrive knows. When Radar has started by itself the card simply shows it. The settings of Radar can bring the camera pictures back instead. A tap opens the live page. When nothing is set up it says so and leads to the cameras; when only the notice was not read yet, it leads to that; when Radar is
   stopped it offers to start it. These sentences stand over a dim car whose cameras are not lit, so that nobody takes it for a Radar that watches. It never leaves an old picture standing.
   *With a 360 app of the maker* Radar needs no set-up: it opens no camera, reads the video that the recorder writes, and starts with the car after its one notice was read, on the welcome page or on its own pages. Without the files the card says so and has a button for them; Radar starts after the answer.
   *Names:* a thing gets an exact name only when that is likely right, else a plain word: Vehicle, Animal, Road sign or Object. While the front picture stands large on the live page and the car drives, thin lines mark the lane where Radar surely sees its paint. No mark and no line never means that the way is clear.
   With "Start with the car" Radar starts by itself, once after each start of the player; a sleep of a minute or more counts as a start. A Radar that the user has stopped stays stopped until a tap or the next start. A Radar
   whose process was ended while it ran comes back by itself, at most five times in ten minutes, also when the home screen was ended too and a map or phone app is in front.
   *Reversing:* without a tap Radar opens no camera while the car drives backwards. When another app uses a camera, Radar closes its own at once. It goes on after a tap, or by itself when
   the player has said for 5 seconds that the car does not drive backwards; so a 360 app that always holds a camera does not keep Radar away. On a player that tells nothing about
   reversing it needs the tap. A running Radar goes on while reversing: the owner has tested that before he could switch on "Start with the car".
   Radar runs in a process of its own, so a fault in it does not end the home screen. It does not start while the separate app NexusRadar is installed; card and page say so in one sentence.
   With the card out
   of sight, also behind the map, there is no connection and no surface. The panel is an aid; no text may suggest that the way is clear or that driving gets safe.

A hidden widget does no work at all.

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
- **One-tap set-up.** One page without scrolling (1280x720) says what Android will ask and why, and what Radar cannot do. Its one button, "Agree and set up", is the only tap in our app. Everything after it comes without another one:
  1. Android's questions in one go, only for what is missing: position, Bluetooth from Android 12, files only with a recording 360 app. No camera and no notification access.
  2. Radar's notice counts as read. Beside a 360 app of the maker Radar starts now and from then on with the car.
  3. If NexusDrive is not the home app yet, Android's choice opens by itself. After the choice home comes back by itself.
  4. The page closes. Map, 360 app, app for the phone, OBD adapter and weather go on by themselves.
  - A refused permission does not stop the rest and is not asked for again by itself: the card that needs it says so, with one button. An interrupted set-up (sleep, end of the process, another app, the reversing view) goes on at the next opening of home without a new tap. No step begins over a reversing view.
  - "Skip" and Back accept nothing; Radar's card then offers its notice. A page that nobody answers comes five times at most. The settings show the tile "Finish set-up" while something is missing.
  - After an update the page comes once more only when a new permission or a new notice about Radar needs it, and names only what is missing.
- Nothing else comes up by itself in normal use. Sheets and questions only follow a tap.
- What finds itself: 360 app, app for the phone, OBD adapter, map of the country, side of the driver (from the side of the road in that country).
- Settings: first General, Look, Map and Radar; **More** holds widgets, internet, camera, phone, weather, media, car data, privacy and about with the diagnostics.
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
- Polling adapts to the adapter's speed, one request at a time, slows down when only the small widget is visible, stops when nothing shows it. Reconnect with growing pauses. Without a choice of the user only devices that are paired in Android and have a usual name of an adapter are tried, one at a time, with pauses growing to a minute; the one that has worked comes first. "No adapter" switches that off.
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
Original design. Calm instrument-panel feeling: tiles with depth on a dark ground, keys that stand out, fields that lie lower, large tabular numerals for speed, touch targets of 64 dp where there is room and never below 48 dp, text at least 18 sp in the driving view (only the unit beside the speed, small names on the map and the credits may be smaller, down to 15 sp), contrast at least 4.5:1. Light, shadows and landscapes are drawn once into one picture for each screen; nothing is blurred while something moves.
One design in **three themes**: Graphite (the first one), Dusk and Teal, chosen by one tap in the settings. All are dark, day and night, with a dark map and without a white flash at any start. Nothing else changes the colours. Amber and red are only for warnings of Radar and real faults. What a camera sees is drawn in blue in every theme: four green-blue arcs around the car would read as if all were well. Icons are drawn for this project as vector drawables.

## Not included
Camera alerts of its own (they come from the built-in Radar). Own turn-by-turn navigation, video player, themes store, phone mirroring, voice, languages other than English.
