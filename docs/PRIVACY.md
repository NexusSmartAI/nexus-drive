# Privacy

NexusDrive is a home screen app (launcher). It has no account, no advertising and no usage statistics, and it holds no recorder, screen capture
or data collection. Nothing is sent to Hades Vault.
Every permission that Android asks about is optional. Without it only the part that needs it stays empty and says why.

## Permissions

| Permission | Why | When it is used |
|---|---|---|
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Speed, position on the map, place of the weather, sunrise and sunset for the night colours | Only while something on the screen needs it. Android asks first. |
| `INTERNET` | Weather, download of a map file, OBD adapter on Wi-Fi | Weather only while its widget is visible; the map only after you start the download; the adapter only after you have chosen it |
| `ACCESS_NETWORK_STATE` | Connection icon; knowing whether there is a network; finding the local network of a Wi-Fi OBD adapter | While a screen of the app is visible |
| `BLUETOOTH` (up to Android 11), `BLUETOOTH_CONNECT` (from Android 12) | Bluetooth icon; connection to an OBD adapter that is already paired in Android. The app does not search for devices. | Adapter only after you have chosen it. From Android 12 on Android asks first. |
| `CAMERA` | Direct camera preview, which is off by default | Only after you switch the preview on, and only while it is visible. Android asks first. |
| `REQUEST_DELETE_PACKAGES` | "Uninstall" in the app drawer | Opens Android's own question. The app cannot remove anything by itself. |
| Notification access (given in Android's settings) | Title, artist, cover and buttons of "Now playing" | Android allows access to the music only in this way. The app does not read notifications. |

### Nexus Radar card
Off by default. If you switch it on, have our separate app Nexus Radar and approve NexusDrive there, Radar draws its live camera pictures into the card.
NexusDrive needs no permission for it, and does not store or send these pictures. They are black in screenshots. You can take the approval back in Radar.

### Installed apps
The app also sees the list of installed apps, because it has to show them. The list stays on the player.

### What leaves the player
- **Weather:** the position, rounded to two decimals (about one kilometre), goes to `api.open-meteo.com` over HTTPS.
- **Map file:** only after you tap "Download a map". The app loads the list of regions that you open, asks the server for the size of the map
  that you choose, and loads the file after you agree. HTTPS from `download.mapsforge.org` or a mirror that it names. No position is sent.
- **Navigation button:** opens your navigation app. No position is handed over.
- As with every connection, these services see the internet address of the player.
- **OBD adapter:** read requests go to the adapter that you have chosen. Wi-Fi adapters are reached only at private addresses,
  and only through a Wi-Fi or cable network that has this address. Mobile data and VPNs are never used for it: without such a network the
  app does not connect. The connection is not encrypted, because such adapters cannot do it.

### What is stored on the player
- Your settings, the chosen apps and widgets, the address of the chosen OBD adapter, and whether the car offers a hybrid battery value.
- The last weather report with its time and its place, rounded to two decimals.
- The last car position on the map, rounded to about 100 metres, and the zoom, so that the map opens at the right place.
- The map file, if you have downloaded or copied one, and the name of its region.
- Crash traces, for the diagnostics. You can delete them under Settings, About, Diagnostics.
- Not stored: driven routes, the vehicle number (VIN), names of songs, camera pictures.
- The Car data screen is closed to screenshots and to the pictures in Android's list of recent apps, so that the vehicle number cannot
  end up in one.
- Android's backup is switched off for the app. Uninstalling removes everything, except a file that you have saved somewhere else yourself.

### Diagnostics file
It is made only when you ask for it and goes only where you save it. It holds the app version, maker and model of the player,
Android version, screen size, memory class, crash traces, and the state of the widgets as numbers and fixed words. It holds no position, vehicle number or song names.
