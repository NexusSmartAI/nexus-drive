# NexusDrive: architecture

Requirement: [SPEC.md](SPEC.md). This file says who owns what and which contracts connect the parts.
The Java sources in `launcher/.../core` are the exact contract; the signatures below are copied from them.

NexusDrive is a home screen app (launcher) for Android car players. It is the Gradle module `launcher`, without libraries of others.
The second module, `radar-client`, is an unchanged copy of the small helper library of our project NexusRadar; see its [README](../radar-client/README.md).

## 1. Build

Needs JDK 17 or newer, the Android SDK (platform 35, build-tools 34.0.0) and Gradle 8.11.

| Command | Result |
|---|---|
| `gradle :launcher:testDebugUnitTest :radar-client:testDebugUnitTest` | all unit tests |
| `gradle :launcher:assembleDebug` | debug APK |
| `gradle :launcher:assembleRelease` | shrunk release APK |

- To build side by side with another build, use your own output folder. Add
  `-PnexusdriveBuildDir=<folder> --project-cache-dir <other folder>`.
- Release builds remove unused code but keep all names, so that a crash trace from the car can be read without a mapping file.
- Release signing is used only when `NEXUSDRIVE_KEYSTORE`, `NEXUSDRIVE_KEYSTORE_PASSWORD`, `NEXUSDRIVE_KEY_ALIAS` and
  `NEXUSDRIVE_KEY_PASSWORD` are all set. Otherwise the release APK is unsigned.
- Android lint is skipped in an offline build. Then nothing warns when you call a method newer than API 26.
  Check the "Added in API level" note of every Android and Java library call; guard newer ones with `Build.VERSION.SDK_INT`.
  Not on API 26 to 28, for example: `Stream.toList`, `String.isBlank/strip/repeat/lines`, `InputStream.readAllBytes`,
  `Files.readString`, `Context.getMainExecutor` (28), `ImageDecoder` (28).
- No runtime dependency may be added besides `radar-client`. Unit tests are plain JVM tests; Android classes are empty stubs there.
  Shared test helper: `core.MemoryStore`, for `new Settings(new MemoryStore())`.

## 2. Packages

Base folder: `launcher/src/main/`. Java package: `com.hadesvault.nexusdrive.<name>`. Tests: the same package below `launcher/src/test/`.

| Package | Java | Strings | Other resources start with | Classes already named in the manifest |
|---|---|---|---|---|
| core | `core/` | `strings_core.xml` | `core_` | `NexusApp` |
| map | `map/` | `strings_map.xml` | `map_` | `MapActivity` |
| info | `info/` (speed, position, weather, media, camera, radar) | `strings_info.xml` | `info_` | `MediaAccessService` |
| obd | `obd/` | `strings_obd.xml` | `obd_` | `ObdActivity` |
| home | `home/` | `strings_home.xml` | `home_` | `HomeActivity`, `HomeIconActivity`, `FirstRunActivity`, `SettingsActivity`, `AboutActivity`, `DiagnosticsActivity` |

Rules:
- Names of strings use the prefix of their package too. Put dimensions and colours, if any, in `values/<prefix>dimens.xml` and so on.
- Packages use only `core`, never each other. Two exceptions, both in core: `Core` creates the four
  `...Module` classes, and `Launch.settings()` opens `SettingsActivity`.
- The module classes and the classes in the manifest stay `public`, with an empty constructor.
- All permissions, activities and the service are already in the manifest. No receiver is declared there: register receivers in
  code while visible, with `RECEIVER_NOT_EXPORTED` from API 33 on (system broadcasts still arrive).
- `REQUEST_DELETE_PACKAGES` is for `Intent.ACTION_DELETE` in the drawer. `BLUETOOTH_CONNECT` is a runtime permission from API 31.
  There is no permission for Bluetooth scanning, storage, or Wi-Fi details, and none is needed.

## 3. Start, threads, safe mode

1. `NexusApp.onCreate`: crash handler, `Core`, then `FeatureModule.register()` of home, map, info, obd. This is before the first
   frame: `register()` may only create light objects. No files, threads or system services.
2. `HomeActivity.onCreate`: draws frame with clock and dock, then creates the widgets one by one after the first frame.
3. Safe mode (`core.safeMode()`): 3 crashes in 2 minutes, measured with `elapsedRealtime`, make the next process start safe.
   Home then creates no widget, and modules are still registered so that their settings stay reachable. The start after it is normal.

Threads: everything in the contracts is **main thread only** unless its comment says otherwise. Background work:
- `Exec.io` / `Exec.load`: two shared threads for short disk work. Never use them for the network.
- `Exec.fetch`: the same contract with three threads of its own, for `Https` and for copying a map file. A long transfer holds one; the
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
void home(HomeListener listener);     // home is shown, home is hidden
void facts(String name, FactSource source);   FactSource facts(String name);   // read-only facts, now "obd"
```
`Extras` also loads the modules named in the array `core_extras`. It is empty in this app (tested); a variant built from these sources can name its own.
`FeatureModule.register` gets no context. Create what needs one later, from `WidgetHost.core()` or `RowHost.core()`.
See "Context for a lazy service" below.

### Widget
```java
new WidgetSpec(String id, int titleRes, int iconRes, boolean canBeLarge, Supplier<Widget> factory)
// IDs: WidgetSpec.SPEED, MAP, WEATHER, CAMERA, OBD, MEDIA, RADAR

public interface Widget {
    View create(WidgetHost host);  void show();  void hide();  void trim(int level);
    void destroy();                void theme(Palette palette); WidgetState state();
}
public interface Guard {
    void failed(Throwable fault);  Runnable guard(Runnable work);  PositionSource.Listener guard(PositionSource.Listener listener);
}
public interface WidgetHost extends Guard {
    Context context();  Core core();  Palette palette();  boolean large();
    void openSettings(String sectionId);  void requestPermissions(String... permissions);  boolean start(Intent intent);
    boolean startAndReturn(Intent intent);   // for a consent screen of another app; then hide() and show()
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

| ID | Owner | Can be large | A tap opens |
|---|---|---|---|
| speed | info | yes | nothing |
| map | map | yes | `MapActivity` |
| weather | info | yes | refresh when older than 30 min; on the credit at the bottom: the weather settings with the links |
| camera | info | yes | the chosen camera app |
| obd | obd | yes | `ObdActivity` |
| media | info | no | the playing app |
| radar | info | yes | NexusRadar |

### Widget runner, for home
```java
WidgetRunner r = registry.runner(spec);
View v = r.create(host);        // null: failed, show an own card with "Try again" (new runner)
r.show(); r.hide(); r.theme(p); r.destroy(); r.failed(); r.state();
r.fail(e);                      // a fault in the view, caught by the card of home
```
After `show()` or `theme()` check `failed()`. Do not call `trim`.

### Position, for speed, map, weather and theme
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
- Info calls `core.theme().setPosition(lat, lon, utcMs, elapsedMs)` for new fixes (once a minute is enough) and sets `StatusBoard.Light.GPS`.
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
Shared: `CoreKeys.CAR_NAME, SPEED_UNIT, TEMPERATURE_UNIT, THEME, ACCENT`.

### Settings pages
```java
public interface SettingsSection {
    String id();  int titleRes();  int iconRes();  int order();  List<Row> rows(RowHost host);
    default void onResult(RowHost host, int code, int resultCode, Intent data);
    default void onPermissions(RowHost host, int code, boolean allGranted);
    default void onLeave();
    default List<Row> firstRun(RowHost host);   // the few rows for the welcome page; the same answers and codes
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

| Section ID | Owner | Order | Holds |
|---|---|---|---|
| general | home | 0 | car name, units, driver's side, home app, Android settings, other home app |
| look | home | 10 | theme, accent |
| widgets | home | 20 | shown widgets, large place, dock, hidden apps |
| internet | home | 90 | state of the internet, how the phone shares it |
| map | map | 100 | file, download, online map and its saved pieces, orientation, navigation app |
| camera | info | 200 | camera app, floating window, direct preview and camera ID |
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
void Https.download(String url, File target, long maxBytes, LongConsumer progress)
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
- `Palette`: `night, background, surface, raised, text, textDim, line, accent, onAccent, good, warning, danger`. All text colours have
  4.5:1 on `background`, `surface` and `raised` (tested). Do not define other text colours. Map colours belong to map.
- `ThemeControl`: `palette()`, `refresh()`, `setPosition()`, `listen()`. `NexusActivity` calls `refresh()` each minute while any of our
  screens is visible.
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
  simple name in the same folder count, and every address is built from a checked path. A fixed list of countries is not needed.
- Download target: `getFilesDir()/maps/`. Check the free space first. Size is shown before the user confirms.
- The credit line is drawn in the widget (14 sp) and in `MapActivity` (18 sp), at any size, beside the buttons.
- Which layer: `Cover` says how much of a tile the file covers. Fully covered: only the file. Partly, not at all, or a hole in the file: the online map
  first, and until it is there the file or a coarser tile, so that nothing flickers. While the file is being opened nothing is asked for.
- `OnlineTiles` (tested, without Android) decides what is read and loaded: only what the last frame wanted, after a rest of 250 ms, two at a time.
  Failures pause all for 5 s up to 5 min; a new network ends that. A refusal of the server (403, 429, 5xx) pauses for 10 min and more, and nothing ends that
  earlier. `TileDisk` keeps the pieces in the cache folder: at least 7 days without asking, longer if the server says so, then with a conditional
  request; old ones are still shown. At most 100 MB, the oldest go first. No loading in advance, ever: the rules of the tile server forbid it.
- The pictures of the online map have small names. So except on fine screens the next coarser level is shown twice as large. At night a colour matrix
  makes them dark (`MapColors.darkPicture`, contrast tested).
- A file that cannot be read is tried again with growing pauses; the online map helps meanwhile.
- `Navigation`: Google Maps gets `geo:` with the place, a chosen app only its normal start. Both only after a tap.
- Missing tiles are asked for after the frame, and their bitmaps are made on the lane: `onDraw` allocates nothing.

### info
`InfoModule`, `SpeedWidget`, `GpsSource implements PositionSource`, `WeatherWidget`, `CameraWidget`, `MediaWidget`, `RadarWidget`, sections `camera`, `weather`, `media`.
- Speed filter, weather parsing and media state are plain classes with tests. JSON: `org.json` is only a stub in unit tests, so parse in
  one thin class, or with `android.util.JsonReader` behind an own type, and test the rest.
- `MediaAccessService` never reads notifications. Sessions: `MediaSessionManager.getActiveSessions(new ComponentName(context, MediaAccessService.class))`.
- Radar card: `RadarSign` holds text, state code and tap for each state of Radar, and whether the connection stays. `RadarWidget` makes the surface and
  the helper `RadarPanel` only when Radar is installed, and ends them in `hide()` and when Radar is missing, disabled, not approved or has no panel; then
  it looks again after 5 s up to 60 s, behind the same message. "Stopped" stays connected, because Radar may start after home.
  `RadarStart` lets the card ask Radar to start once for each start of the player (the boot count is saved), and after a tap. Radar does it only if its owner has switched on
  "Start with the car" there. Nothing lies over a picture that Radar draws.
  `hide()` waits up to 0.5 s for Radar to let go of the surface. The card does not check that the installed package is the real Radar; it hands over
  only a surface. NexusDrive must be approved in Radar again when its signing key changes.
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
  When five small cards do not fit at 120 dp, `HomePlan` makes them compact in two steps before it lets them scroll.
- `HomeActivity` handles configuration changes itself; it lays the same widgets out again instead of creating them again.
- Widgets are shown in `onStart` and hidden in `onStop`, and hidden while the drawer covers them. `onNewIntent` closes the drawer.
- Android settings (`Settings.ACTION_SETTINGS`) and the factory home app are reachable from the drawer and the settings, also in safe mode.
- Default widgets: map large; speed, OBD, weather, camera, radar small. Media is off until the user switches it on.
- A card whose widget has failed starts again by itself after 10 s, 1, 5 and 15 minutes (`RestartRules`), only while visible; then it waits for a tap.
- `FirstRunActivity` shows the `firstRun` rows of all sections. It calls `onLeave` in `onPause`, before the settings can open the same section.
- Diagnostics export: `ACTION_CREATE_DOCUMENT`; if the player has no file picker, write to `getExternalFilesDir(null)` and show the place.
- `docs/PRIVACY.md` explains each permission of the manifest. Keep the two in step.

## 6. Limits to keep
Home below 90 MB PSS, first frame below 1 s. Map tile cache: at most 1/8 of `getMemoryClass()`. No wake locks, alarms, jobs or services
(except `MediaAccessService`, which Android requires for the music). The app holds no recorder, screen capture or data collection.
Every size from a file or the network has a limit before memory is taken. Files below about 600 lines.
