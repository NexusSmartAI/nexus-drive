# Privacy

NexusDrive is a home screen app (launcher). It has no account, no advertising and no usage statistics, and it holds no recorder, screen capture
or data collection. Nothing is sent to Hades Vault.
Every permission that Android asks about is optional. Without it only the part that needs it stays empty and says why.

## Permissions

| Permission | Why | When it is used |
|---|---|---|
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Speed, position on the map, place of the weather, sunrise and sunset for the night colours | Only while something on the screen needs it. Android asks first. |
| `INTERNET` | Weather, online map, download of a map file, OBD adapter on Wi-Fi | Weather and online map only while they are visible; you can switch both off. A map file only after you start the download; the adapter only after you have chosen it. Nothing else in the app uses the internet. |
| `ACCESS_NETWORK_STATE` | Connection icon; finding the network that has internet, for example the one of your phone; finding the local network of a Wi-Fi OBD adapter | While a screen of the app is visible |
| `BLUETOOTH` (up to Android 11), `BLUETOOTH_CONNECT` (from Android 12) | Bluetooth icon; connection to an OBD adapter that is already paired in Android. The app does not search for devices. | Adapter only after you have chosen it. From Android 12 on Android asks first. |
| `CAMERA` | Direct camera preview, which is off by default | Only after you switch the preview on, and only while it is visible. Android asks first. |
| `REQUEST_DELETE_PACKAGES` | "Uninstall" in the app drawer | Opens Android's own question. The app cannot remove anything by itself. |
| Notification access (given in Android's settings) | Title, artist, cover and buttons of "Now playing", which is off by default | Android allows access to the music only in this way. The app does not read notifications. |

### NexusRadar card
If you have our separate app NexusRadar and approve NexusDrive there, Radar draws its live camera pictures into the card.
NexusDrive needs no permission for it, and does not store or send these pictures. They are black in screenshots. You can take the approval back in Radar.
If "Start with the car" is on in Radar, the card also starts Radar, and so the cameras, by itself: once after each start of the player. It is off until you switch it on.
Without NexusRadar the card does nothing but look on this player whether it has been installed. You can switch the card off.

### Installed apps
The app also sees the list of installed apps, because it has to show them. The list stays on the player.

### What leaves the player
- **Weather:** the position, rounded to two decimals (about one kilometre), goes to `api.open-meteo.com` over HTTPS.
- **Online map:** for a place that no map file covers, the app loads the pieces of the map that you see, and no others, from `tile.openstreetmap.org`
  over HTTPS. So that server sees **which area is shown, which is mostly where you are**, the internet address of the player, and the name and version of
  this app. It is run by the OpenStreetMap Foundation, see its [privacy policy](https://osmfoundation.org/wiki/Privacy_Policy). If you do not want this,
  switch off "Online map" in the map settings, or use a map file of your country.
- **Map file:** only after you tap "Download the map of your country". The app loads the list of regions that you open, asks the server for the size of the map
  that you choose, and loads the file after you agree. HTTPS from `download.mapsforge.org` or a mirror that it names. No position is sent.
- **Google Maps button:** only when you tap it, Google Maps opens and gets the place on the map: the position of the car. What it does then is up to
  Google Maps. If you have chosen another navigation app, that one opens and gets no position.
- **"Get NexusRadar":** only when you tap it, the browser opens the page on GitHub.
- As with every connection, these services see the internet address of the player. They also see the name and version of this app.
- **OBD adapter:** read requests go to the adapter that you have chosen. Wi-Fi adapters are reached only at private addresses,
  and only through a Wi-Fi or cable network that has this address. Mobile data and VPNs are never used for it: without such a network the
  app does not connect. The connection is not encrypted, because such adapters cannot do it.

### What is stored on the player
- Your settings, the chosen apps and widgets, the address of the chosen OBD adapter, and whether the car offers a hybrid battery value.
- The last weather report with its time and its place, rounded to two decimals.
- The last car position on the map, rounded to about 100 metres, and the zoom, so that the map opens at the right place.
- Pieces of the online map that you have seen, at most about 100 MB, the oldest go first. They show where you have been. You can delete them in the
  map settings.
- The map file, if you have downloaded or copied one, and the name of its region.
- Crash traces, for the diagnostics. You can delete them under Settings, About, Diagnostics.
- Not stored: a list of driven routes, the vehicle number (VIN), names of songs, camera pictures.
- The Car data screen is closed to screenshots and to the pictures in Android's list of recent apps, so that the vehicle number cannot
  end up in one.
- Android's backup is switched off for the app. Uninstalling removes everything, except a file that you have saved somewhere else yourself.

### Diagnostics file
It is made only when you ask for it and goes only where you save it. It holds the app version, maker and model of the player,
Android version, screen size, memory class, crash traces, and the state of the widgets as numbers and fixed words. It holds no position, vehicle number or song names.
