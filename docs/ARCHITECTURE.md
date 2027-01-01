# NexusDrive: architecture

Requirement: [SPEC.md](SPEC.md). This file says who owns what and which contracts connect the parts.
The Java sources in `launcher/.../core` are the exact contract; the signatures below are copied from them.

NexusDrive is a home screen app (launcher) for Android car players. It is the Gradle module `launcher`, without third-party
libraries of its own.

The radar engine is **built in**: the launcher runs Radar by itself, with no separate app to install. It gets the engine from
the sibling project `../nexus-radar` as a Gradle **composite build** (`includeBuild` in `settings.gradle`), which substitutes
the modules `radar-host`, `radar-core` and `radar-client` (the small library with the interface between a launcher and Radar). `radar-host` is the shared radar host (all pages, foreground service, live
panel, widget, floating window and drawing) that NexusRadar and the launcher both use; it brings `radar-core` (the detection engine, ONNX
Runtime and the YOLOX model) with it. NexusRadar stays a separate app for players with other launchers. See
[radar in the launcher](#radar-built-in) below.

## 1. Build

Needs JDK 17 or newer, the Android SDK (platform 35, build-tools 34.0.0). `./gradlew` brings the right Gradle.
Versions of plugins and libraries are in `gradle/libs.versions.toml`.

| Command | Result |
|---|---|
| `./gradlew :launcher:testDebugUnitTest` | all unit tests |
| `./gradlew :launcher:assembleDebug` | debug APK |
| `./gradlew :launcher:assembleRelease` | shrunk release APK |

- To build side by side with another build, use your own output folder. Add
  `-PnexusdriveBuildDir=<folder> --project-cache-dir <other folder>`. The outputs of the included `nexus-radar` go below the same folder (`build/nexus-radar`):
  `settings.gradle` passes it on as `gradle.ext.radarBuildDir`. They once went to `nexus-radar/*/build` for every build, and two builds at the same time broke each other.
- Release builds remove unused code but keep all names, so that a crash trace from the car can be read without a mapping file.
- Release signing is used only when `NEXUSDRIVE_KEYSTORE`, `NEXUSDRIVE_KEYSTORE_PASSWORD`, `NEXUSDRIVE_KEY_ALIAS` and
  `NEXUSDRIVE_KEY_PASSWORD` are all set. Otherwise the release APK is unsigned.
- The build **needs `../nexus-radar` on the same machine** (the composite build above). The engine adds about 29 MB to the APK: `libonnxruntime.so` for `arm64-v8a` and
  `armeabi-v7a` (set by `abiFilters`, so no x86) plus the 3.6 MB model. `launcher/build.gradle` keeps ONNX Runtime's reporting
  classes in R8 (`keepRules ignoreFrom`), leaves the `.onnx` model uncompressed and uses legacy JNI packaging.
- Privacy: the launcher keeps INTERNET (maps and weather), but it removes ONNX Runtime's `TelemetryInitializer` provider
  (inherited from `radar-host`), so nothing from the detector leaves the player. There is no build-time privacy check on the
  launcher side as there is in NexusRadar, so do not add network code to the radar path.
- Android lint is skipped in an offline build. Then nothing warns when you call a method newer than API 26.
  Check the "Added in API level" note of every Android and Java library call; guard newer ones with `Build.VERSION.SDK_INT`.
  Not on API 26 to 28, for example: `Stream.toList`, `String.isBlank/strip/repeat/lines`, `InputStream.readAllBytes`,
  `Files.readString`, `Context.getMainExecutor` (28), `ImageDecoder` (28).
- No third-party runtime dependency may be added. The only runtime dependencies are `radar-client` (our own) and, via the
  composite build, our own `radar-host`/`radar-core` (which carry ONNX Runtime and the model). Unit tests are plain JVM tests;
  Android classes are empty stubs there.
  Shared test helper: `core.MemoryStore`, for `new Settings(new MemoryStore())`.

## 2. Packages

Base folder: `launcher/src/main/`. Java package: `com.hadesvault.nexusdrive.<name>`. Tests: the same package below `launcher/src/test/`.

| Package | Java | Strings | Other resources start with | Classes already named in the manifest |
|---|---|---|---|---|
| core | `core/` | `strings_core.xml` | `core_` | `NexusApp` |
| map | `map/` | `strings_map.xml` | `map_` | `MapActivity` |
| info | `info/` (speed, position, weather, media, camera, phone, radar) | `strings_info.xml` | `info_` | `MediaAccessService` |
| obd | `obd/` | `strings_obd.xml` | `obd_` | `ObdActivity` |
| home | `home/` | `strings_home.xml` | `home_` | `HomeActivity`, `HomeIconActivity`, `FirstRunActivity`, `SettingsActivity`, `AboutActivity`, `DiagnosticsActivity` |

Rules:
- Names of strings use the prefix of their package too. Put dimensions and colours, if any, in `values/<prefix>dimens.xml` and so on.
- Packages use only `core`, never each other. Two exceptions, both in core: `Core` creates the four
  `...Module` classes, and `Launch.settings()` opens `SettingsActivity`.
- The module classes and the classes in the manifest stay `public`, with an empty constructor.
- All permissions, activities, the service and the three receivers of the built-in Radar (`StatusWidget`, `SetUpReceiver`, `StartReceiver`, none exported) are already in the
  manifest. Declare no more there: register receivers in code while visible, with `RECEIVER_NOT_EXPORTED` from API 33 on (system broadcasts still arrive).
- `REQUEST_DELETE_PACKAGES` is for `Intent.ACTION_DELETE` in the drawer. `BLUETOOTH_CONNECT` is a runtime permission from API 31.
  There is no permission for Bluetooth scanning, or Wi-Fi details, and none is needed. `READ_EXTERNAL_STORAGE` (up to API 32), `READ_MEDIA_VIDEO` and `READ_MEDIA_VISUAL_USER_SELECTED` (newer) are only for Radar, which reads the video of a 360 app; the launcher itself opens no such file.

## 3. Start, threads, safe mode

1. `NexusApp.onCreate`: crash handler, `Core`, then `FeatureModule.register()` of home, map, info, obd. This is before the first
   frame: `register()` may only create light objects. No files, threads or system services.
2. `HomeActivity.onCreate`: draws frame with clock and dock (`DockMemory`: as it was seen last, until the apps are read), then creates the widgets one by one after the first frame.
3. Safe mode (`core.safeMode()`): 3 crashes in 2 minutes, measured with `elapsedRealtime`, make the next process start safe.
   Home then creates no widget, and modules are still registered so that their settings stay reachable. The start after it is normal.
   A mark on the disk (`safe_start.txt`) stands from before the views of safe mode are built until just after its first frame. A process that finds it (`core.plainStart()`) shows only
   `PlainPage`, made of Android's own views, and does not look after Radar. "Try again" removes the mark. `HomeActivity` has none of its parts then, so each of its callbacks asks `plain` first.

Threads: everything in the contracts is **main thread only** unless its comment says otherwise. Background work:
- `Exec.io` / `Exec.load`: two shared threads for short disk work, just below the priority of the screen; those of `fetch` are much lower. Never use them for the network.
- `Exec.fetch`: the same contract with three threads of its own, for `Https` and for copying a map file. A long transfer holds one, with pauses after each block (`map/Gentle`); the
  weather and at most two pieces of the online map (one during a transfer) use the others.
- Lack of memory in background work is reported and arrives as `failed`; `Core.report` then empties the caches, at most every 30 s.
- `Exec.lane(name, queue)`: one own thread for long work. Allowed: one in map (drawing), one in obd (link), one in info (camera,
  if Camera2 needs it, or a `HandlerThread` that lives only during the preview). Do not make other threads or timers. `radar-client` has its own
  short thread to close a panel and one timer on the main thread while it is connected.
- Cancelling interrupts the thread. A blocked Bluetooth or TCP read does not react to that: close the socket as well.
- Everything started in `show()` ends in `hide()`. Keep each `Cancel` and call it.

## 4. Core contracts

### Reaching core
```java
Core core = Core.get(context);
Context app();            boolean safeMode();        Exec exec();         Settings settings();
ThemeControl theme();     StatusBoard status();      Registry registry(); PositionSource position(); Internet internet();
void report(String tag, Throwable t);   // handled fault, any thread, tag a-z and _
String diagnosticsState();              // main thread
String diagnostics(String state);       // background; whole file text
void clearFaults();       String version();          static long elapsed();
```

### Module
```java
public interface FeatureModule { void register(Registry registry); }

// Registry, for modules:
void widget(WidgetSpec spec);
void settings(SettingsSection section);
void diagnostics(String name, DiagnosticsSource source);
void position(PositionSource source);       // info only
void cache(IntConsumer trim);               // caches that outlive a widget
void localAdapter(Supplier<byte[]> address); // obd only: a network with this address in it is not the internet
// Registry, for home:
Collection<WidgetSpec> widgets();     WidgetSpec widget(String id);
List<SettingsSection> sections();     SettingsSection section(String id);
WidgetRunner runner(WidgetSpec spec); Map<String, WidgetState> states();
Core core();                          // not inside register()
// For parts that follow others:
void home(HomeListener listener);     // home is shown, home is hidden, a key has reached home (only to know about it)
void facts(String name, FactSource source);   FactSource facts(String name);   // read-only facts, now "obd"
```
`Extras` also loads the modules named in the array `core_extras`. It is empty in this app (tested); a variant built from these sources can name its own.
`FeatureModule.register` gets no context. Create what needs one later, from `WidgetHost.core()` or `RowHost.core()`.
See "Context for a lazy service" below.

### Widget
```java
new WidgetSpec(String id, int titleRes, int iconRes, Supplier<Widget> factory)
// IDs: WidgetSpec.SPEED, MAP, WEATHER, CAMERA, OBD, MEDIA, RADAR, PHONE

public interface Widget {
    View create(WidgetHost host);  void show();  void hide();  void trim(int level);
    void destroy();                void theme(Palette palette); WidgetState state();
}
public interface Guard {
    void failed(Throwable fault);  Runnable guard(Runnable work);  PositionSource.Listener guard(PositionSource.Listener listener);
}
public interface WidgetHost extends Guard {
    Context context();  Core core();  Palette palette();
    void openSettings(String sectionId);  void requestPermissions(String... permissions);  boolean start(Intent intent);
    boolean startAndReturn(Intent intent);   // for a consent screen of another app; then hide() and show()
    boolean keepsPlace();        // the camera card has room for the window of the 360 app: do not move the cards
    void keepBars(boolean on);   // while the widget opens windows of other apps over its card; counted for each card
    boolean homeVisible();       // in hide(): false when home itself is hidden, true when only the drawer covers the widgets
    boolean untouchedSince(long elapsed);   // home was left alone: when it then disappears, something else has covered it
}
WidgetState.ok()   WidgetState.of(Status status, String code)   // OK, WAITING, NEEDS_SETUP, ERROR; code a-z and _
```
- Order: `create`, then `show`/`hide` in turns, then `destroy`. `WidgetRunner` guarantees it and catches exceptions; after one it
  calls `hide` and `destroy` once and nothing more. So `hide` and `destroy` must work in a half-started widget.
- Everything that calls a widget past `WidgetRunner` (listeners, timers, answers of `Exec`) goes through `host.guard(...)`. A fault then
  ends this widget only. `guard` may call `hide()` at once, also inside `show()`: check afterwards before you keep a new `Cancel`.
- Home draws the card (colour `surface`, radius `Ui.RADIUS`, clipped) and passes its view. The widget draws its content only and
  handles its own taps. Sizes from 200x120 dp up, on tight screens compact ones from 160x84 dp, any shape; check the real size in `onSizeChanged`.
- Missing permission, file or adapter: show `Ui.message(...)` with one button, state `NEEDS_SETUP`. In a low card the whole message
  becomes the button by itself.
- Check permissions again in each `show()`.
- No dead ends: what may come back is tried again by itself while visible, with `Retry` (growing pauses, one waiting try). `hide()` cancels it.
  Refused things (a permission, a consent) are only looked at, never asked for again without a tap.
- Format text when a value changes, not in `onDraw`.
- Do not handle `onTrimMemory` yourself; `NexusApp` passes it to `trim` and to `Registry.cache`.

| ID | Owner | Place on the home screen | A tap opens |
|---|---|---|---|
| speed | info | upper row | nothing |
| map | map | big place, second page | `MapActivity` |
| weather | info | upper row | refresh when older than 30 min; on the credit at the bottom: the weather settings with the links |
| camera | info | side tile, first page | the chosen camera app |
| obd | obd | upper row | `ObdActivity` |
| media | info | instead of weather | the playing app |
| radar | info | big place, first page, always | the live page of the built-in Radar |
| phone | info | side tile, second page | the app for CarPlay or Android Auto |

### Widget runner, for home
```java
WidgetRunner r = registry.runner(spec);
View v = r.create(host);        // null: failed, show an own card with "Try again" (new runner)
r.show(); r.hide(); r.theme(p); r.destroy(); r.failed(); r.state();
r.fail(e);                      // a fault in the view, caught by the card of home
```
After `show()` or `theme()` check `failed()`. Do not call `trim`.

### Position, for speed, map and weather
```java
public interface PositionSource {
    enum State { NO_RECEIVER, NO_PERMISSION, SWITCHED_OFF, SEARCHING, FIXED }
    interface Listener { void onFix(Fix fix); void onState(State state); }
    Cancel listen(Listener listener);  Fix last();  State state();  void permissionChanged();
}
Fix: double latitude, longitude; float speed (m/s, NaN unknown), bearing (deg, NaN), accuracy (m, NaN); long elapsedMs; boolean isFresh(long now)
```
- GPS runs only while there is a listener. The speed in `Fix` is already cleaned (standing still is 0, derived if absent).
- When the fix gets older than 3 s the source sends `SEARCHING`; the speed widget then shows `Units.DASH`.
- Info sets `StatusBoard.Light.GPS`.
- `NO_RECEIVER` means that the player offers no GPS to apps. Say so without a button: no setting can change it.
- Home calls `core.position().permissionChanged()` after any location permission answer.
- Never log or store a position, except: weather may keep its place rounded to 2 decimals, map its last view.

### Settings values
```java
Key.bool(name, def)  Key.number(name, def, min, max)  Key.text(name, def, maxLength)
Key.choice(name, enumDefault)  Key.list(name, List<String> def, maxItems)
settings.get(key)  settings.set(key, value)  settings.reset(key)  Cancel settings.listen(key, runnable)
```
Keep your keys in one class (`MapKeys`, `InfoKeys`, `ObdKeys`, `HomeKeys`) with names `<package>.<lower_case>`. `number` is a `Long`.
Shared: `CoreKeys.SPEED_UNIT, TEMPERATURE_UNIT, THEME`.

### Settings pages
```java
public interface SettingsSection {
    String id();  int titleRes();  int iconRes();  int order();  List<Row> rows(RowHost host);
    default void onResult(RowHost host, int code, int resultCode, Intent data);
    default void onPermissions(RowHost host, int code, boolean allGranted);
    default void onLeave();
    default List<SettingsTile> tiles(RowHost host);   // large tiles on the first page
    default boolean everyday();   // no longer asked
}
Row.info(title, summary)            Row.toggle(title, summary, Key<Boolean>)
Row.choice(title, summary, key, values, labels)   Row.text(title, summary, Key<String>)
Row.action(title, summary, Runnable)              Row.app(title, summary, Key<String>, suggest)
.onChanged(Runnable)  .enabled(boolean)

public interface RowHost {
    Activity activity();  Core core();  void refresh();  void startForResult(Intent intent, int code);
    void requestPermissions(int code, String... permissions);  void message(CharSequence text);
    void confirm(CharSequence title, CharSequence text, CharSequence yesLabel, Runnable yes);
}
```
- The section only describes rows. Home draws them, edits and saves the value, then calls `changed`.
- The player may kill the app while a file picker is open. So answers come to the section by ID and code, never to a lambda.
  Home saves the open section ID and code in the instance state.
- `Row.app` saves a flattened component name; open it with `Launch.app(context, component, boundsOrNull)`.

The first page of the settings holds large tiles (`FirstPage`): those that sections add with `tiles()`, then Radar sound, Theme, Internet, My apps, Player settings,
and "Finish set-up" while something is missing. Everything else stands behind "More" (`MorePage`) in these groups (`SettingsGroups`); a section that no group knows gets its own,
before the others. `EverySettingTest` and `SettingsGroupsTest` keep every setting reachable. `openSettings(id)` opens the group with that section.

| Group | Sections |
|---|---|
| Car | general, look |
| Radar | radar |
| Map | map, weather |
| Camera and phone | camera, phone |
| Car adapter | obd |
| Home screen | widgets, media, internet |
| Privacy | privacy |
| About | about |

| Section ID | Owner | Order | Holds |
|---|---|---|---|
| general | home | 0 | units, driver's side, home app, Android settings, other home app |
| look | home | 10 | theme |
| widgets | home | 20 | shown widgets, dock, hidden apps |
| internet | home | 90 | state of the internet, how the phone shares it |
| map | map | 100 | file, download, online map and its saved pieces, orientation, navigation app |
| radar | info | 210 | the pages of Radar and its set-up |
| camera | info | 200 | camera app, floating window, note about the 360 window, direct preview and camera ID |
| phone | info | 210 | app for CarPlay or Android Auto |
| weather | info | 300 | on/off of network use, credit, licence |
| media | info | 310 | notification access |
| obd | obd | 400 | adapter, shown values |
| privacy | home | 900 | what is used and why, Android app permissions |
| about | home | 910 | opens `AboutActivity` and `DiagnosticsActivity` |

### Work, network, launching
```java
Cancel Exec.main(Runnable)   Cancel Exec.later(long delayMs, Runnable)   Cancel Exec.io(Runnable)
<T> Cancel Exec.load(Callable<T> work, Consumer<T> done, Consumer<Exception> failed)   // answers on main, none after cancel
<T> Cancel Exec.fetch(...)                                                             // the same, for network and large files
Exec.Lane Exec.lane(String name, int queue);  Cancel Lane.run(Runnable);  void Lane.clear();

byte[] Https.get(String url, int maxBytes)   long Https.size(String url)
long Https.waiting(File target)   void Https.forget(File target)   Https.Beginning Https.beginning(String url, int bytes)   // the first bytes and the whole size
void Https.download(String url, File target, long maxBytes, Https.Step step)   // goes on with a part of the same file (PartMark, If-Range)
Https.Page Https.page(String url, int maxBytes, String etag, String modified)   // body null: the old copy is still right; Https.Refused: HTTP code

Internet.State state()   Internet.Way way()   Cancel listen(Listener)   // changed(came): true when a network with internet has appeared
new Retry(exec::later, long... pauses)   soon(Runnable)   cancel()   reset()
boolean FreeWindow.supported(Context)   Rect FreeWindow.over(View)   boolean FreeWindow.open(Context, Intent, Rect)

boolean Launch.start(Context, Intent)   boolean Launch.app(Context, String component, Rect boundsOrNull)
boolean Launch.settings(Context, String sectionId)   boolean Launch.ownAppInfo(Context)

PermissionQuestion q;  q.ask(activity, code, permissions...);  q.blocked(activity, permissions, results)   // Android no longer asks
```
`Https` is the only HTTP client. First hosts: `api.open-meteo.com`, `download.mapsforge.org` and `tile.openstreetmap.org`. A redirect may go to a mirror, but only by HTTPS.
A small reply has 30 s in all; a download needs at least 64 KB in each minute.
Only `info/WeatherService` and the map may call it. `InternetOnlyForWeatherAndMapTest` reads the sources and proves that nothing else opens a
connection, except the local socket of `obd/AdapterSocket`. It also proves that `radar-client` has no network code at all.

`Internet` chooses the network for each connection: Android must expect internet there; confirmed (`VALIDATED`) ones come first, then the standard
network, then the others, those with a login page last. Some players block Android's check, so an unconfirmed network is used too. A network in which
the chosen OBD adapter lives is left out as long as it is not confirmed. If one cannot be reached, `Https` tries the next, and that one goes to the end for
5 minutes. `Internet` always gives out the same `Network` object for a network, because Android keeps the open lines in that object: so `Https.page` uses its
line again, and there are at most two to the map server in one network. The callback of Android is registered only while somebody listens, that is while a card, the full map or the page in the settings is visible.

### Look
- `Theme`: `GRAPHITE, DUSK, TEAL`, stored by name in `core.theme`. Every other stored text, such as "day" of older versions, reads as Graphite.
- `Palette.of(theme)`: every colour of the app as one line with three columns. Text colours have 4.5:1 where they may stand (`ThemeTest`): `text`, `textDim`, `accentText` and
  `warning` on the ground, tiles and fields; on a chosen key only `text`. `accent` is for shapes. `lit0` and `lit1`, the light of dials and bars, have no colour: blue in a tile belongs to what Radar sees (`ThemeTest`). Do not define other colours. `MapColors` makes those of the map from it.
- `ThemeControl`: `palette()`, `choose()`, `listen()`. The window of the manifest is dark too, and `NexusActivity` colours it before the first frame, so nothing flashes white.
- `StillView` lies behind every activity: the ground and everything that never moves as **one opaque picture**, drawn by `Material` on an io thread once for each size, theme and content. It holds
  width x height x 4 bytes: 3,686,400 at 1280x720, for a moment twice while a new one is made, and the same once more as a texture. Only the present theme is kept, and the picture is given back
  when Android wants memory and the screen is not seen. `Still` draws into it; it runs in the background, so it holds only final values and never a view.
- `Material`: `ground, tile, key, app, well, wellRound, disc, raised, soft, across, upright, lit, shadow` and plain shapes. Blurred shadows work only there, on the canvas of a bitmap. `Landscape` is the ground of Dusk and Teal;
  its blurred copy is made at a quarter of the size. `Shapes` turns SVG path texts into paths.
- Home: `HomePane` puts the tiles of `HomePlan` into the picture; `WidgetHost.still()` adds the drawing of a card. Live values are drawn above by the views, with all objects made once. The two pages of the side tile have a clear `StillView` each, about 660 KB at 1280x720, so that a slide moves finished pictures. When the cards scroll, another clear `StillView` scrolls with them;
  otherwise it has no height and so holds no picture.
- `BakeOrder` (tested) adds up the parts that have to be drawn again. After a lack of memory the old picture stays, everything is tried again once after 5 seconds, and then with the next change.
- Lists that scroll take `Ui.tile`, `Ui.key` and `Ui.well`: the same material without a blur.
- `python tools/screens/screens.py` draws the real screens on a PC, with the real drawing of Radar in its place, and compares them with samples, see its README.
  `tools/pictures/make.py` takes the home screens of the README from it.
- The list of all apps has a `StillView` of its own, of the same size, only while it is open. `DrawerView.opened` gets the tile of the menu, so that its shadow falls on both.
- Keys: `HomeActivity` hands every key on (tested), and the app has no media session, so next, previous and play go to the app that plays. Voice and phone keys are left alone.
- `NexusActivity`: base of every activity. Use `core()`, `palette()` and `setContent(view)`; override `onPalette()` to recolour without
  a restart (home and map should).
- `Ui`: `dp`, `sp`, `text`, `figure` (fixed-width digits), `area`, `touchArea`, `button`, `iconButton`, `message`.
  `TEXT_MIN` 18 sp, `TOUCH` 64 dp, `GAP` 12 dp, `RADIUS` 16 dp. Views are built in Java; no layout XML is needed.
- Icons: vector drawables, 24x24 viewport, one colour, drawn for this project, tinted by code.
- `Units.of(settings)`: `speed`, `speedValue`, `speedLabel`, `temperature`, `temperatureLabel`, `distance`, `distanceLabel`,
  `Units.number(value, decimals)`. Input is metric, NaN becomes `Units.DASH`.

### Status lights and diagnostics
```java
core.status().set(StatusBoard.Light.OBD, StatusBoard.Level.ON);  get(light);  Cancel listen(Runnable);
registry.diagnostics("obd", out -> { out.number("replies", n); out.flag("adapter_chosen", b); out.code("link", "connected"); });
```
`core.work()` (`WorkCount`) counts the time until the first picture, calls on the main thread and pictures of each card; section `work` of the report.
Diagnostics accept only numbers, yes/no and fixed codes. Never give a coordinate, or a VIN in pieces, as a number.
Exception messages are dropped from traces except for a few harmless types, so give useful facts as codes.

### Context for a lazy service
`register()` has no context. A package service (position source, OBD link, map store) is a static holder in its own package:
```java
static ObdLink get(Core core) { if (link == null) link = new ObdLink(core); return link; }   // main thread
```
The position source is the one object that others call first. For it, `Core` is reachable through `Registry.core()`, which must be
called on first use and not inside `register()`.

## 5. Package contracts

### map
`MapModule`, `MapWidget`, `MapActivity`, `MapSection`, one shared `MapStore` (open file, tile cache registered with `Registry.cache`).
- The reader is free of Android types and takes a small `interface Bytes { long size(); void read(long at, byte[] to, int from, int count) throws IOException; }`,
  so tests can build files in memory. Every offset, count and length is checked against the file size and a fixed limit.
- File picker: `ACTION_OPEN_DOCUMENT` through `RowHost.startForResult`, then `takePersistableUriPermission`. Read it with a seekable
  `ParcelFileDescriptor`; if it is not seekable, offer to copy it into the app's files.
- Download: `MapChooser` shows the folders and files of the map server, which `MapCatalog` reads from its plain folder pages. Only links with a
  simple name in the same folder count, and every address is built from a checked path. 
- **Map by itself:** `AutoMap` is the only part with timers and Android; it asks the plain, tested classes. `SurePlace` waits for a sure position, `Countries` reads `res/raw/map_countries.txt` (name, folder, names on the server,
  side of the road, boxes, towns) and takes the country with the nearest town; near a border the answer is not `clear` and is asked again. `MapFinder` reads the folder page of the server, which is the truth about names, and the first 60 bytes of
  candidates (`MapBox`). `AutoRules` decides from facts what to do next. `MapTransfer` loads one file at a time and keeps `incoming.txt` (`PendingMap`), so that it goes on after a restart. `MapShelf`: files are named `auto+...` or `hand+...`; only the first kind is ever
  removed by itself. A user's own file (`COPIED`, `PICKED`) ends all of it. While `AutoRules.goesOn`, timers, GPS and the wait for the internet stay on without home; behind another app a sure place counts for 30 minutes.
  `MapKeys.UNREADABLE` keeps path and size of a complete file that the reader has refused.
- Download target: `getFilesDir()/maps/`. Check the free space first. Size is shown before the user confirms.
- The credit line is drawn in the widget (14 sp) and in `MapActivity` (18 sp), at any size, beside the buttons.
- Which layer: `Cover` says how much of a tile the file covers. Fully covered: only the file. Partly, not at all, or a hole in the file: the online map
  first, and until it is there the file or a coarser tile, so that nothing flickers. While the file is being opened nothing is asked for.
- `OnlineTiles` (tested, without Android) decides what is read and loaded: only what the last frame wanted, after a rest of 250 ms, two at a time.
  Failures pause all for 5 s up to 5 min; a new network ends that. A refusal of the server (403, 429, 5xx) pauses for 10 min and more, and nothing ends that
  earlier. `TileDisk` keeps the pieces in the cache folder: at least 7 days without asking, longer if the server says so, then with a conditional
  request; old ones are still shown. At most 100 MB, the oldest go first. No loading in advance, ever: the rules of the tile server forbid it.
- The pictures of the online map have small names. So except on fine screens the next coarser level is shown twice as large. In dark colours a colour matrix
  makes them dark (`MapColors.darkPicture`, contrast tested).
- On the home screen a missing map is not an empty area with an arrow: `MapPanel` shows one sentence, and `MapView.setQuiet` paints only the colour of the card, while it goes
  on looking for pieces.
  `TilePlan.nothing` decides: more than half of the view is blank **and** the place in the middle too. So a small country stays visible when zoomed out. `Cover.tooFar`: the file has the place, but only further in.
- A file that cannot be read is tried again with growing pauses; the online map helps meanwhile.
- `Navigation`: Google Maps gets `geo:` with the place, a chosen app only its normal start. Both only after a tap.
- Only the full screen map is moved by one finger. On the home screen `MapView` leaves that finger to the swipe between the pages; tap, buttons and two fingers work in both.
- Missing tiles are asked for after the frame, and their bitmaps are made on the lane: `onDraw` allocates nothing.

### info
`InfoModule`, `SpeedWidget`, `GpsSource implements PositionSource`, `WeatherWidget`, `CameraWidget`, `MediaWidget`, `RadarWidget`, `RadarKeeper`, `PhoneWidget`, sections `radar`, `camera`, `phone`, `weather`, `media`.
- Speed filter, weather parsing and media state are plain classes with tests. JSON: `org.json` is only a stub in unit tests, so parse in
  one thin class, or with `android.util.JsonReader` behind an own type, and test the rest.
- `MediaAccessService` never reads notifications. Sessions: `MediaSessionManager.getActiveSessions(new ComponentName(context, MediaAccessService.class))`.
- `PhoneWidget`: `PhoneRules.KNOWN` holds only package names that we are sure about, `InfoKeys.PHONE_APP` the choice of the user. `MediaLink` can be limited to one package; the card uses that
  for the sessions of this app, and only when the access is there. `PhoneFit` (tested) says what fits; the music gives way first. It makes no statement about a connection: the values that players
  store about it have no known meaning.
<a name="radar-built-in"></a>
- **Built-in Radar.** Service, panel, pages and start receiver come from `radar-host` and run in the process `:radar`, none of them exported. A fault or a lack of
  memory in the native detector ends that process only.
  - `NexusApp.onCreate()` also runs in `:radar`. There it only calls `RadarProcess.begin()`: no `Core`, modules, crash counter or safe mode. Never use anything of the
    launcher there except `RadarProcess` and `core.Reversing`, which needs no `Core`. Faults of Radar go into the report of Radar (its Settings), not into the diagnostics of the launcher.
  - Settings, faults and engine of Radar live only in `:radar`, because `SharedPreferences` are not safe across processes. The home screen reaches it only through
    the panel (AIDL). The colours go with the intent (`RadarPages`) and with `RadarPanel.night()`; Radar keeps the last ones for pages opened from the notification.
  - `RadarProcess` also holds the `RadarHost` of this launcher: which pages are left out, and what differs. Words that speak of the separate app are replaced in
    `strings_radar.xml` by texts with the same names; `BuiltInRadarTest` finds a name that is gone and a text that still says NexusRadar.
  - `RadarSign` holds text, state code and tap for each state. `RadarWidget` lends the surface to `RadarPanel`. `RadarCover` draws the sentence and the button over `CarScene` of
    `radar-host`, the still car with unlit cameras; it has the same colours in all themes, and `RadarCoverTest` checks the contrast. The connection is let go when nothing is set up, when
    the separate app is installed, and 2 minutes after "stopped", so that Android can free the process. `RadarProcess.STARTED`, a broadcast inside the app, brings the card back.
    When the process ends, `PanelLink` lets go and binds again after 1 s, growing to 30 s; it starts short again only after 60 s without an end.
    `RadarMemory` outlives the card: while nothing is set up, the notice was not read or the files may not be read, Radar is asked again only after its pages were opened from here, after the permission for files was given, or when it has said that it runs; the last message stands until the answer comes;
    a stopped Radar that Android ends to get memory is not called back; and the 2 minutes do not begin again after a lost connection.
    `hide()` waits up to 0.5 s for Radar to let go of the surface. Nothing lies over a picture that Radar draws.
  - Start without a tap: Android's message (`StartReceiver`, off in the manifest; `RadarProcess` switches it on at run time while "Start with the car" is on, which Radar sets itself beside a maker's 360 app) or the card, whichever comes first. `StartOnce` in `:radar` allows one
    for each start of the player, or sleep of a minute, and is also used up by every other start, so a stopped Radar stays stopped. A Radar whose process was ended while it ran comes back: Android starts its service again,
    and the card asks too after "ended".
  - `RadarKeeper` brings Radar back while another app is in front, when the card is hidden and has let go of Radar. It belongs to the process of home, not to a screen: 2 s after each start of that process it asks once (`StartReceiver.ask`).
    A connection to `RadarService` without `BIND_AUTO_CREATE` tells it when the process of Radar ends; then `RadarService.again()` follows after 3, 6, 12, 30 and 60 s, until Radar runs, and no more after that. While the separate app NexusRadar is installed, nothing of this starts our own process. Ten minutes without an end begin the pauses anew.
    A proper stop comes as `onBindingDied`, and nothing is started. Nothing is asked again and again. Whether Radar may go on is decided in `:radar` alone.
  - One rule for "a player with a 360 app of its maker": `View360.present` asks `MakerApp` of Radar. The welcome page asks for what `RadarNeeds.atFirst` names; it never reads the settings of Radar, which belong to `:radar`.
  - `RadarTraffic` tells Radar the side of the road (`CoreKeys.TRAFFIC`) through `TrafficSide`, a file that `:radar` reads: the drawing gives oncoming vehicles white lamps only when it knows it. The owner can choose another side in the settings of Radar.
  - `RadarHost.reversing()` gives Radar the answer of `core.Reversing`. With "no" for 5 s Radar goes on beside an app that holds a camera; see `CameraPlan` in NexusRadar.
  - `OwnCamera`: `DirectView` names the camera that it is about to open, `RadarView` passes it on with `RadarPanel.ownCamera()`. Without that Radar would take home for another app and close its cameras.
  - The separate app NexusRadar (`com.hadesvault.radar`) would use the same cameras. While it is installed and enabled, the built-in Radar does not start; card and page say so.
- `core.Reversing` reads the properties `sys.xy.backcar.status`, `runtime.backcar.status` and `runtime.backcar.type` through `PlayerProps` of `radar-core`, the one reader in each process (an answer is used again for 0.2 s), and answers `YES`, `NO`
  or `UNKNOWN`. Any value that is not a known idle one means `YES`. `CameraPreview` asks right before it opens a camera and each 300 ms while it is open, and closes it with the code
  `reversing`; that is no fault and does not lengthen the pauses. The camera window does not open by itself then either.
- With a maker's 360 app (`View360.present`: our known package, or the properties `sys.vendor.xy360.*`) `CameraRules.mode` gives only the shortcut, and `CameraPreview` refuses to open as the last lock.
- `CameraPreview` asks `CameraGuard.forbidden` of Radar before each opening, so one rule counts for both. On an unknown player it refuses until the owner has read the warning in Settings, More, Camera and phone, "Show a camera directly", or on the page of Radar. It is one answer for the home screen and for Radar (`CameraConsent`, a file that both processes read).
- `core.View360` holds what we know about the 360 app: package, main screen, size of its window in real pixels. Ways to embed it: [360-WINDOW.md](360-WINDOW.md).
- Direct camera preview: close in `hide()`, in `onDisconnected` and `onError`. `CameraTrouble` and `CameraRules.retryPause` allow tries with growing pauses up to
  15 min, only on a camera that Android calls free. Hiding home does not shorten a pause; a sleep of the player, a good run or a tap does. When a
  missing camera appears, the next try comes after 5 s. Only `refused` waits for a tap.
- Camera window: `CameraRules.autoOpen` allows it once for each `HomeActivity` or after a sleep of the player, not twice in 10 minutes, and once after a new
  start. `CameraWatch` must see all cameras free, and home must have the focus, in two looks 3 s apart, within 2 minutes. Android may tell
  home only after 10 s and more that it is hidden. So only after 20 s, with home there, untouched and without the focus, the window counts as `WORKS`; if home
  stops up to 60 s after the opening, that is taken back. If home stops within 20 s, untouched and with the screen on, `WindowTrial` becomes `DOUBT`, and the
  next time in a row `FULL_SCREEN`: the card is then only a shortcut. An app that always needs more than 20 s to cover home is not noticed.

### obd
`ObdModule`, `ObdWidget`, `ObdActivity`, `ObdSection`, `ObdLink`, and the gate:
```java
/** The only class that may hold the adapter's OutputStream. */
final class ObdGate {
    ObdGate(OutputStream out);
    void send(String command) throws IOException;      // checks, adds CR, writes; IllegalArgumentException if not allowed
    static boolean allowed(String command);            // exact fixed patterns: listed AT commands; services 01 02 03 07 09 0A
}
```
- No other class in the package may mention `OutputStream` or call `getOutputStream()` except the one line that builds the gate; add a unit
  test that reads the sources and proves it. Test every service byte 00 to FF.
- `ObdFacts` offers the state of the link and, on request, what adapter and car tell about themselves (`CarFacts`). Of the vehicle number it gives only the
  part with maker and model.
- Without a choice (`Kind.AUTO`) `AdapterSearch` (tested) picks the paired devices with a usual name; `LinkRunner` gets another one for each attempt, so the pauses stay the same. None there: it looks again every 2 minutes, without a thread.
- `TripView` shows `TripMeter` (tested) while no adapter answers. Only when the user has to do something for an adapter that he has named does the card say so.
- `ObdLink` counts its viewers (`Cancel watch(Rate rate, Runnable changed)`) and closes the link when none is left.
- `ObdKeys.choices` leaves a hybrid-only value out of the settings until the connected car has offered it. The live page shows only what the car offers.
- Wi-Fi address: numeric private IPv4 only (10/8, 172.16/12, 192.168/16); no name lookup. The socket is always bound to a Wi-Fi or cable
  network with a direct route to it; without one the phase is `NO_LOCAL_NETWORK`. Never `new Socket()` (tested).
- `ObdActivity` is exported: ignore all extras and data of the intent. Its window is `FLAG_SECURE` because of the VIN.

### home
`HomeModule`, the six activities, app list, drawer (an overlay in `HomeActivity`, not an own activity), dock, widget layout, page renderer for `Row`.
- `HomeIconActivity` is the launcher icon of the app. It shows nothing and opens `HomeActivity`. Our own drawer leaves it out.
- `HomeActivity` hides the system bars (immersive, a swipe shows them); its sheets do too. Not in the floating
  camera window mode: Android shows the bars next to such a window anyway, and the cards would move away from under it.
- `HomePlan` works out all places without Android classes (tested): screen, density, shown places, side of the dock, and the size of the 360 window or 0. Landscape with
  enough room has two rows, else front, car data, big place and side tile stand below each other; it scrolls only when a card would get lower than 100 dp or narrower than 144 dp. `HomePane` puts the views there and asks for a new
  layout only when something has changed. `WidgetChoice` says which widgets stand in which `Place`; Radar is always there.
  The side tile is as wide whatever else is hidden, because the window of the 360 app is parked on it by hand.
- `Place.BIG` has two widgets as pages, Radar and map, in `BigPlace`; `BigPlan` (tested) says where its keys and the page lie in the tile. `Place.SIDE` has camera and phone in `SidePlace`, with `PageDots`, or both beside each other when `HomePlan.sideBySide`.
  The switches and their settings belong to the widgets, so they outlive a new layout.
- `Pages` does the same for both places: swipe, slide and which page is seen. `PageState` (tested) holds its rules without Android classes. `Swipe` tells a swipe from a tap and from scrolling. Only the page that is seen and rests is
  "on screen" for `WidgetDeck`. So both widgets are hidden first, which gives Radar's surface back, then the page slides, then the new one is shown: a surface of Android 9 does not
  move together with the views around it. In the side tile the old page slides out as well, because both are only pictures then.
  An open 360 window takes the finger over the side tile. Nothing here can see or change that. A page gets its widget when it is seen for the first time; only the phone gets its own behind the 360 view, last of all and without being started, so that the first swipe brings a finished card.
- `PageMemory` (tested) keeps the chosen page of each place until the next start of the player (`Settings.Global.BOOT_COUNT`) or a sleep of a minute.
- `PhoneKey` (tested) finds the app for the key of the rail in the list of apps that is read anyway, with the help of `info.PhoneApps`; `DockMemory` keeps it, so that the rail does not jump after a start.
- `MapKeySide` (tested) says at which edge the keys of the map are and whether the key for Google Maps is wide, for the map and for the plate over it. `KeyPlan.carX` and `lowest` keep the car clear of both.
  Names of streets lie along the street (`Label.turn`).
- `RadarNews.askSound` answers false when Radar cannot be reached. While the page with the switch is open, `RadarWatch` first binds again and then hands the last wish on.
- `StripView` draws the clock at the left, and date and icons at the right. `HomeActivity` wakes it at each full second (`ClockText.pause`, so it does not drift), only while home is visible and the drawer is closed.
  It is drawn again only at a new minute or another state.
- `WarnPlate` (over the map) and `Veil` (darker tiles) follow `RadarNews`, as `SpeedView` does with the lit part of its dial. `SpeedPlan` (tested) holds the form of the dial and how far its light goes. They come and go at once.
- The drawing of the camera card follows `RadarNews.views()`, which Radar sends as `onWatched` and repeats each second; after 3 seconds without it, and at the end of the connection, nothing is known.
  `ViewHold` (tested) decides when it is drawn again: a lost view at once, a view that is back after 4 quiet seconds, all else 2 seconds apart.
- `Dial` and `LitArc` are shared by the trip and the car values: `Dial.bake()` for the picture behind the screen, the object itself for number and light.
- `HomeKeys.forgetOld` removes the settings of versions with movable widgets and a car name.
- `HomeActivity` handles configuration changes itself; it lays the same widgets out again instead of creating them again.
- Widgets are shown in `onStart` and hidden in `onStop`, and hidden while the drawer covers them. `onNewIntent` closes the drawer.
- Android settings (`Settings.ACTION_SETTINGS`) and the factory home app are reachable from the drawer and the settings, also in safe mode.
- Default widgets: all but media, which is off until the user switches it on and then stands in the place of the weather.
- A card whose widget has failed starts again by itself after 10 s, 1, 5 and 15 minutes (`RestartRules`), only while visible; then it waits for a tap.
- **One-tap set-up.** `SetUpChain` (tested, free of Android) holds the steps `TAP`, `PERMISSIONS`, `HOME_APP`, `END` and stores each one before the next begins, so it goes on after an end of the process. `HomeActivity.offerWelcome` asks it each time home comes into view;
  `FirstRunActivity` carries the steps out; `WelcomeView` is the page; `SetUp` knows the permissions. Asked permissions are kept by name: a new one in `SetUp.wanted` brings the page back once. Raise `SetUpChain.NOTICE` when the notice about Radar says something new.
  - The home app: `HomeApps.askForHome` opens Android's page (one tap there), else Android's question (two). While that page is open, `FirstRunActivity` looks once a second whether NexusDrive was chosen, and brings home back.
  - The notice goes to `:radar` as an ordered broadcast inside the app: `RadarSetUp` to `SetUpReceiver` of `radar-host`. Radar saves it itself, so its settings have one writer. The answer comes after the file is written; without it home sends the word again next time.
    `Radar.get` has done `AutoSetUp` before, and `RadarSettings.recorderNoticeRead` keeps it from taking the notice back later.
- Diagnostics export: `ACTION_CREATE_DOCUMENT`; if the player has no file picker, write to `getExternalFilesDir(null)` and show the place.
- `docs/PRIVACY.md` explains each permission of the manifest. Keep the two in step.

## 6. Limits to keep
Home below 90 MB PSS, first frame below 1 s. Map tile cache: at most 1/8 of `getMemoryClass()`. No wake locks, alarms, jobs or services
(except `MediaAccessService`, which Android requires for the music). The app holds no recorder, screen capture or data collection.
Every size from a file or the network has a limit before memory is taken. Files below about 600 lines.
