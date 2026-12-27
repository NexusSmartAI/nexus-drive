# NexusDrive

<p align="center">
  <img src="docs/pictures/logo.svg" alt="NexusDrive" width="180" />
</p>

<div align="center">

<b>A calm home screen for the Android player in your car</b>

[![Android](https://img.shields.io/badge/Android-8.0%2B-6A2FD6)](#what-you-need)
[![Car data](https://img.shields.io/badge/car%20data-read%20only-6A2FD6)](#why-nexusdrive)
[![License](https://img.shields.io/badge/license-Apache%202.0-B07CFF)](LICENSE)
[![Status](https://img.shields.io/badge/status-early%20development-orange)](#good-to-know)

[Quick start](#quick-start) / [What you get](#what-you-get) / [Why NexusDrive](#why-nexusdrive) / [Guides](#documentation) / [Download](https://github.com/NexusSmartAI/nexus-drive/releases)

</div>

## Description

NexusDrive is a free, open source home screen app (launcher) for Android car players. Speed, map, weather, camera, car data
and music stand on one screen, in large figures that you can read in one glance.

Despite its name it does not replace the operating system. It is one app. Your factory home screen stays on the player,
and you can go back to it at any time.

**This is early development.** The code has been tested only by unit tests. It has **not been tried in a car** or on a
car player yet.

## Quick start

Only while parked.

1. Download the signed APK from the [releases page](https://github.com/NexusSmartAI/nexus-drive/releases) and copy it to a
   USB stick. If there is no release yet, build the app yourself as shown below.
2. Open it with the file manager of the player, and allow that app to install others if Android asks.
3. Play Protect may ask or warn, because the app does not come from the Play Store and Google does not know it. We cannot
   switch that off. Go on only if the file is from the page above and you trust it, or build the app yourself.
4. Open **NexusDrive**. On the welcome page tap **Choose home app** and choose NexusDrive. Keep the factory home app installed.
5. Allow the position, if you want speed, map and weather. Then tap **Go to the home screen**.

Everything else is optional, and waits for you in **Settings**:

| Page | What you do there |
|---|---|
| **Map** | Download a map of your region, or choose a map file of your own |
| **Camera** | Choose the camera app of your player |
| **Car data** | Choose the OBD adapter that reads your car |
| **Now playing** | Allow access to the music that is playing |
| **Home screen** | Choose the widgets, the large one, and the apps in the dock |

To build it yourself you need JDK 17 or newer, Gradle 8.11 and the Android SDK 35 with build-tools 34.0.0:

```sh
gradle :launcher:testDebugUnitTest :radar-client:testDebugUnitTest
gradle :launcher:assembleDebug
```

The debug APK is in `launcher/build/outputs/apk/debug`. More: [build and sign](docs/ARCHITECTURE.md#1-build).

<table align="center">
  <tr>
    <td align="center" width="50%">
      <img src="docs/pictures/home-day.svg" alt="Drawing of the home screen by day: speed, car data, weather, camera and music on the left, the map on the right" />
      <i><b>Day</b>: the dock on the left, for left-hand drive</i>
    </td>
    <td align="center" width="50%">
      <img src="docs/pictures/home-night.svg" alt="Drawing of the home screen at night: the map on the left, the other widgets and the dock on the right" />
      <i><b>Night</b>: the dock on the right, for right-hand drive</i>
    </td>
  </tr>
</table>

<p align="center"><sub>These are drawings made from the layout in the code, not screenshots. The map and all values are invented.</sub></p>

## What you get

- **Speed.** One large number from GPS, in km/h or mph. Without a fresh position it shows a dash, never an old speed.
- **A map without internet.** It turns with the car, by day and by night. You load the map of your region once. A button
  opens your own navigation app.
- **Weather.** Now and, where there is room, the next hours. It always shows how old the report is.
- **Your camera.** One tap opens the 360, front or reversing camera app of your player. If the player allows it, the card
  can also open it in a floating window, or show a camera directly.
- **Now playing.** Title, artist, cover and buttons for the app that plays your music.
- **Car data.** Values such as engine speed, coolant and battery, through an ELM327 adapter. A second app icon opens the
  full page, with a graph, fault codes, self-tests of the car and the vehicle number.
- **Nexus Radar.** A card for the live panel of our separate camera app [Nexus Radar](https://github.com/NexusSmartAI/nexus-radar).
  It is off until you switch it on. Radar is in early development too, and only an aid.
- **All your apps.** A list with search, a dock for your favourites, and apps you can hide.

## Why NexusDrive

- **It only reads your car.** Every request to the adapter passes one gate with a fixed list. The app has no way to clear
  fault codes or change a setting of the car.
- **Private.** No account, no advertising, no usage statistics, and nothing is sent to us. The weather service gets your
  position rounded to about one kilometre, and you can switch the weather off.
- **Honest.** A missing value is a dash, not a zero. A card that cannot work says why, and offers the next step.
- **It keeps going.** If one widget fails, the others stay. After three crashes within two minutes it starts in a safe
  mode, with your apps and settings but without widgets.
- **For any car.** Left-hand or right-hand drive, landscape or portrait, day and night colours that follow the sun. No
  root and no Google services needed.
- **Small.** The app is well under 1 MB without a map, and contains no code libraries of others. Widgets you do not see
  do no work.

## What you need

- A car player or other device with Android 8.0 or newer, and a touch screen from 800x480.
- GPS, for speed, map and weather.
- Internet only for the weather and to download a map. You can also bring a map file on a USB stick: a `.map` file for
  mapsforge, version 3 to 5.
- For car data: an ELM327 adapter with Bluetooth or Wi-Fi. What you see depends on what your car reports.
- For the camera card: a camera app on the player. A direct picture works only if the player gives its camera to apps.

## Documentation

#### Using NexusDrive

- [Test in the car: install, set up and check, step by step](docs/TEST_ON_CAR.md)
- [Privacy: every permission, and what leaves the player](docs/PRIVACY.md)

#### How it is made

- [Architecture](docs/ARCHITECTURE.md) and [specification](docs/SPEC.md)
- [Data, services and notices](docs/NOTICES.md)
- [The link to Nexus Radar](radar-client/README.md)
- [Contributing](CONTRIBUTING.md) and [security](SECURITY.md)

## Good to know

- Nobody knows yet how fast or how reliable NexusDrive is on a real player. The goals for speed and memory in the
  specification have not been measured.
- The list of maps fits the pages of the real map server, but no map has been downloaded with the app on a player yet. If it
  fails, choose a map file yourself.
- The map shows where you are. It does not guide you; that is the work of your navigation app.
- Android does not let one app show another inside its own screen, so most camera apps open full screen.
- A direct camera picture is off by default, because it may disturb the factory reversing view. Test that while parked.
- Speed from GPS may be late or wrong. The instruments of the car are what counts.
- An OBD adapter may drain the battery of a parked car. Unplug it when you leave.
- Texts are in English only so far.
- When you report a fault, do not post your location or pictures with licence plates.

## License

[Apache License 2.0](LICENSE), without any warranty. See also [NOTICE](NOTICE). Map and weather data have
[their own licences](docs/NOTICES.md). The free weather service is for non-commercial use only: if you use this code
commercially, for example in a player that you sell, read the note there first.

## Acknowledgements

- [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors - The map data
- [mapsforge](https://github.com/mapsforge/mapsforge) - The open map file format, and the server with the map files
- [Open-Meteo](https://open-meteo.com) - The weather data
- [JUnit 4](https://junit.org/junit4/) - Runs our tests

Developed and maintained by [Hades Vault - Sri Lanka](https://hadesvault.com)
