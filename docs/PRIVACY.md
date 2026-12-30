# Privacy

NexusDrive is a home screen app (launcher). It has no account, no advertising and no usage statistics, and it holds no recorder
or data collection. Nothing is sent to Hades Vault.
Every permission that Android asks about is optional. Without it only the part that needs it stays empty and says why.

## Permissions

| Permission | Why | When it is used |
|---|---|---|
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Speed, position on the map, place of the weather | While the home screen or the map is visible, and to find out in which country you are. Android asks first. |
| `INTERNET` | Weather, online map, download of a map file, OBD adapter on Wi-Fi | Weather and online map only while they are visible; you can switch both off. The map file of your country comes by itself, which you can switch off. The adapter on Wi-Fi only after you have chosen it. Nothing else in the app uses the internet. |
| `ACCESS_NETWORK_STATE` | Connection icon; finding the network that has internet, for example the one of your phone; finding the local network of a Wi-Fi OBD adapter | While a screen of the app is visible |
| `BLUETOOTH` (up to Android 11), `BLUETOOTH_CONNECT` (from Android 12) | Bluetooth icon; connection to an OBD adapter that is already paired in Android. The app does not search for devices. | The adapter that you have chosen. Without a choice, only paired devices with a usual name of such a plug (OBDII, OBD2, ELM327, V-LINK, VEEPEAK, Vgate and similar), one after the other. "No adapter" in the settings ends that. From Android 12 on Android asks first. |
| `CAMERA` | Direct camera preview, which is off by default, and Radar | The preview only after you switch it on, and only while it is visible. On a player that is not known only after you have answered a warning. Never beside a 360 app of its maker that NexusDrive knows, or an app of the player that looks like one: two programs at its cameras have crashed the camera service. Radar asks for it only when it needs a camera. Android asks first. |
| `READ_EXTERNAL_STORAGE` (up to Android 12), `READ_MEDIA_VIDEO` and `READ_MEDIA_VISUAL_USER_SELECTED` (newer) | The video that the 360 app of the player, or another recorder that you set up, writes, for Radar | Asked after the tap on the welcome page only when such an app is found, else on the page for the recorder. Radar only reads there; nothing is written, renamed or deleted. |
| `FOREGROUND_SERVICE_SPECIAL_USE` (from Android 14) | Radar | Only while Radar reads the recorder's video and you have not allowed the position. It gives no access to anything. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CAMERA`, `FOREGROUND_SERVICE_LOCATION`, `FOREGROUND_SERVICE_MEDIA_PROJECTION` | Radar goes on while another app is open; it uses the cameras, the speed from GPS and, if you choose that, a part of the screen | Only while Radar runs. A notification shows it and has a Stop button. Android asks each time before the screen is read. |
| `POST_NOTIFICATIONS` (from Android 13) | The notification of Radar with its Stop button | Asked once when you start Radar |
| `SYSTEM_ALERT_WINDOW` | Small floating window of Radar, off by default | Only after you switch it on and allow it in Android's settings |
| `RECEIVE_BOOT_COMPLETED` | "Start with the car" of Radar | Once after each start of the player. Off until you switch it on; on a player with a 360 app of its maker it is on after you have agreed to the notice of Radar, on the welcome page or in Radar. You can switch it off in Radar, Settings. |
| `REQUEST_DELETE_PACKAGES` | "Uninstall" in the app drawer | Opens Android's own question. The app cannot remove anything by itself. |
| Notification access (given in Android's settings) | Title, artist, cover and buttons of "Now playing", which is off by default, and of the app for the phone in the card "CarPlay / Android Auto" | Only if you allow it. The phone card never asks for it. Android allows access to the music only in this way. The app does not read notifications. |

The camera card also asks the player whether the car drives backwards, by reading three of its system properties. That needs no permission, and the answer is not stored.
If you choose the colours "With the headlamps", the app reads two settings of the player about them. It keeps only whether they can be used and the last value.

### Radar
Radar is built in. It looks at the cameras or the part of the screen that you choose, or at the video that the 360 app or the recorder of the player writes. To find another recorder than that of the 360 app it goes through the names in the folders that it may read, and does not keep them. It looks for people, animals
and vehicles, and for the lines of the lane, on the player, and uses the speed from GPS. Pictures are not recorded, stored or sent, and they are black in screenshots. The video of the recorder is only read from its USB stick, its memory card or the storage of the player, only while Radar runs or you change its set-up; nothing there is written, copied, renamed or deleted. The library that runs the detection, ONNX Runtime,
could report about its use to its maker; that is switched off, and its reporting part is taken out of the app.
If the separate app NexusRadar is installed too, the built-in Radar does not start, because only one of them can use the cameras.

While it runs, Radar also reads the turn signal, if the player tells it. To learn which value means left and which right, it compares it with the turns of the car by GPS. It keeps only the counts for each value, no place and no time.

### Installed apps
The app also sees the list of installed apps, because it has to show them and has to find your app for CarPlay or Android Auto. The list stays on the player.

### What leaves the player
- **Weather:** the position, rounded to two decimals (about one kilometre), goes to `api.open-meteo.com` over HTTPS.
- **Online map:** for a place that no map file covers, the app loads the pieces of the map that you see, and no others, from `tile.openstreetmap.org`
  over HTTPS. So that server sees **which area is shown, which is mostly where you are**, the internet address of the player, and the name and version of
  this app. It is run by the OpenStreetMap Foundation, see its [privacy policy](https://osmfoundation.org/wiki/Privacy_Policy). If you do not want this,
  switch off "Online map" in the map settings, or use a map file of your country.
- **Map file:** the app finds out by itself in which country the car is, with a small table inside the app. **The position is not sent for this.** Then it loads the
  list of maps of that part of the world and the file of the country, over HTTPS from `download.mapsforge.org` or a mirror that it names. Of a country in parts it looks at the first 60 bytes of
  the parts, compares their areas on the player and loads the part where the car is. So that server sees **which country or which part of it** is asked for, and the internet address, but no position.
  In another country its map comes too. Switch it off with "Download the map of my country by itself" in the map settings; then a map comes only after you have chosen it.
- **Google Maps button:** only when you tap it, Google Maps opens and gets the place on the map: the position of the car. What it does then is up to
  Google Maps. If you have chosen another navigation app, that one opens and gets no position.
- As with every connection, these services see the internet address of the player. They also see the name and version of this app.
- **OBD adapter:** read requests go to the adapter that you have chosen, or to a paired device with a usual name of an adapter. Wi-Fi adapters are reached only at private addresses,
  and only through a Wi-Fi or cable network that has this address. Mobile data and VPNs are never used for it: without such a network the
  app does not connect. The connection is not encrypted, because such adapters cannot do it.

### What is stored on the player
- Your settings, the chosen apps and widgets, the names of the apps in the dock, the address of the OBD adapter, chosen or found, and whether the car offers a hybrid battery value.
- The last weather report with its time and its place, rounded to two decimals.
- The last car position on the map, rounded to about 100 metres, and the zoom, so that the map opens at the right place.
- Pieces of the online map that you have seen, at most about 100 MB, the oldest go first. They show where you have been. You can delete them in the
  map settings.
- The map files, at most about 3 GB of those that came by themselves, the longest unused go first, and the names of their regions. They show in which countries you have been.
- Distance, time and average of the present trip are only in memory and end with it.
- The settings of Radar: chosen cameras and parts of the screen, their places and lines. For a part of the screen also a coarse print of a fixed spot, by which Radar
  notices that something else is shown there. Faults of Radar, for its own report, which goes only where you save it.
- Numbers of Radar about its speed, one line a minute while it runs: pictures a second, their age, time of the detection, processor time, memory and events such as "stick out". No picture, place or found object. At most 1 MB.
  Also which way of the detection was the fastest on this player.
- Crash traces, for the diagnostics. You can delete them under Settings, About, Diagnostics.
- Not stored: a list of driven routes, the vehicle number (VIN), names of songs, camera pictures.
- The Car data screen is closed to screenshots and to the pictures in Android's list of recent apps, so that the vehicle number cannot
  end up in one.
- Android's backup is switched off for the app. Uninstalling removes everything, except a file that you have saved somewhere else yourself.

### Diagnostics file
It is made only when you ask for it and goes only where you save it. It holds the app version, maker and model of the player,
Android version, screen size, memory class, crash traces, and the state of the widgets as numbers and fixed words, also how long home was shown and how often it was drawn. It holds no position, vehicle number or song names.
