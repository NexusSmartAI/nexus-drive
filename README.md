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

NexusDrive is a free, open source home screen app (launcher) for Android car players. Radar, map, speed, car data, weather, your 360
camera and the way into CarPlay or Android Auto stand on one screen, in large figures that you can read in one glance.

Despite its name it does not replace the operating system. It is one app. Your factory home screen stays on the player,
and you can go back to it at any time.

**This is early development.** Earlier versions were tried in one car. **This version has not been tried in a car yet**; it
has been tested only by unit tests and with recordings of the cameras of that car.

## Quick start

Only while parked.

1. Download the signed APK from the [releases page](https://github.com/NexusSmartAI/nexus-drive/releases) and copy it to a
   USB stick. If there is no release yet, build the app yourself as shown below.
2. Open it with the file manager of the player, and allow that app to install others if Android asks.
3. Play Protect may ask or warn, because the app does not come from the Play Store and Google does not know it. We cannot
   switch that off. Go on only if the file is from the page above and you trust it, or build the app yourself.
4. Open **NexusDrive**. Read the welcome page and tap **Agree and set up**. That is the only tap in the app. Android then asks its own questions: position, and files if your player has a 360 app.
5. Android's choice of the home app opens by itself: tap **NexusDrive** there. Keep the factory home app installed. That is all; with a 360 app of the player Radar starts by itself too.
6. For weather and map share the internet of your phone, by Wi-Fi hotspot or Bluetooth.

The map of your country, your 360 app, the app for the phone, a paired OBD adapter and the side of the driver are found by themselves. What you want different is in
**Settings**; most of it under **More**:

| Page | What you do there |
|---|---|
| **Internet from your phone** | See whether it works, and how to share it |
| **Map** | See how far the map of your country is, stop it, or choose another map; switch the online map off |
| **Camera** | Choose another camera app, and how the card shows it |
| **CarPlay / Android Auto** | Choose the app that connects your phone, if it was not found by itself |
| **Car data** | Choose the OBD adapter, if it was not found by itself |
| **Now playing** | Only if you want the titles and buttons of the music: allow access to the music that is playing |
| **Home screen** | Hide widgets you do not need, and choose the apps in the menu |
| **Look** | Dark, or light if you want it, always or with the headlamps |

To build it yourself you need JDK 17 or newer and the Android SDK 35 with build-tools 34.0.0. Clone
[nexus-radar](https://github.com/NexusSmartAI/nexus-radar) into the same parent folder, because Radar is built in:

```sh
./gradlew :launcher:testDebugUnitTest
./gradlew :launcher:assembleDebug
```

The debug APK is in `launcher/build/outputs/apk/debug`. More: [build and sign](docs/ARCHITECTURE.md#1-build).

<table align="center">
  <tr>
    <td align="center" width="50%">
      <img src="docs/pictures/home-dark.svg" alt="Drawing of the dark home screen: menu at the left, date and time above, then weather, speed and car data, below them Radar with the map as its second page, the app for the phone and the 360 camera" />
      <i><b>Dark</b>, unless you change it. Here with room for a floating 360 window</i>
    </td>
    <td align="center" width="50%">
      <img src="docs/pictures/home-light.svg" alt="Drawing of the same home screen in light colours" />
      <i><b>Light</b>, if you choose it in the settings</i>
    </td>
  </tr>
</table>

<p align="center"><sub>These are drawings made from the layout in the code, not screenshots. The Radar pictures and all values are invented.</sub></p>

## What you get

- **Speed.** One large number from GPS, in km/h or mph. Without a fresh position it shows a dash, never an old speed.
- **A live map.** It shares the big place with Radar: swipe to the side, or tap its name. It turns with the car. With internet it works at once, with the map of OpenStreetMap, and keeps
  what you have seen. The map of your country comes by itself in the background; then it needs no internet at all. A button opens Google Maps at the
  place of the car, if it is installed, or the navigation app that you choose.
- **Weather.** Now and, where there is room, the next hours. It always shows how old the report is, and values of an earlier day are grey.
- **Your camera.** One tap opens the 360, front or reversing camera app of your player. If the player allows it, the app
  opens by itself in a floating window over the card, or the card shows a camera directly (never on a player with a 360 app of its maker). For one common 360 app the card is as
  big as its floating window, so that you can [park the window there](docs/360-WINDOW.md).
- **Car data.** Values such as engine speed, coolant and battery, through an ELM327 adapter. Without one the card shows time, distance, average and direction of the trip from GPS. A second app icon opens the
  full page, with a graph, fault codes, self-tests of the car and the vehicle number.
- **Radar.** Our camera app [NexusRadar](https://github.com/NexusSmartAI/nexus-radar), built in: the card
  shows your car from above with what it has found around it, and alerts. On a player with a 360 app of its maker it reads the video that the recorder writes and opens no camera. It has the big place on the home screen and comes first after each start of the player. It is in early development too, and only an aid.
- **CarPlay / Android Auto.** One big card opens the app of your player that connects the phone, such as ZLINK. Android does not let us show its
  picture inside the card.
- **Now playing**, if you want it. Title, artist, cover and buttons for the app that plays your music. It is off by default.
- **All your apps.** A list with search, a dock for your favourites, and apps you can hide.

## Why NexusDrive

- **It only reads your car.** Every request to the adapter passes one gate with a fixed list. The app has no way to clear
  fault codes or change a setting of the car.
- **Private.** No account, no advertising, no usage statistics, and nothing is sent to us. Only weather and
  map use the internet. The weather service gets your position rounded to about one kilometre, and the map server sees which
  area is shown, or which country the map file is for. You can switch off both.
- **Honest.** A missing value is a dash, not a zero. A card that cannot work says why, and offers the next step.
- **It keeps going.** If one widget fails, the others stay, and it comes back by itself. Without internet everything but weather
  and new parts of the map works as usual. After three crashes within two minutes it starts in a safe
  mode, with your apps and settings but without widgets.
- **For any car.** Left-hand or right-hand drive, landscape or portrait. The colours are dark, which is easier on the eyes in a car, or light if you choose that. No
  root and no Google services needed.
- **Frugal.** About 30 MB, nearly all of it the detector of Radar. The home screen itself is small and uses no code
  libraries of others. Widgets you do not see do no work.

## What you need

- A car player or other device with Android 8.0 or newer, and a touch screen from 800x480.
- GPS, for speed, map and weather.
- Internet only for the weather and the map, for example from your phone. You can also bring a map file on a USB stick: a `.map` file for
  mapsforge, version 3 to 5.
- For car data: an ELM327 adapter with Bluetooth or Wi-Fi. What you see depends on what your car reports.
- For the camera card: a camera app on the player. A direct picture works only if the player gives its camera to apps.

## Documentation

#### Using NexusDrive

- [Test in the car: install, set up and check, step by step](docs/TEST_ON_CAR.md)
- [The floating window of a 360 app: what is possible](docs/360-WINDOW.md)
- [Privacy: every permission, and what leaves the player](docs/PRIVACY.md)

#### How it is made

- [Architecture](docs/ARCHITECTURE.md) and [specification](docs/SPEC.md)
- [Data, services and notices](docs/NOTICES.md)
- [The link to NexusRadar](https://github.com/NexusSmartAI/nexus-radar/blob/main/docs/LAUNCHER_API.md)
- [Contributing](CONTRIBUTING.md) and [security](SECURITY.md)

## Good to know

- Nobody knows yet how fast or how reliable NexusDrive is on a real player. The goals for speed and memory in the
  specification have not been measured.
- The list of maps fits the pages of the real map server, but no map has been downloaded with the app on a player yet, and the table of countries is coarse near borders. If it
  fails, choose a map file yourself.
- The online map and the choice of the phone's internet have not been tried on a player either. Not every player can get internet
  over Bluetooth.
- Android does not tell apps when the car drives backwards, and only some players do. NexusDrive opens the camera window by itself only while no camera is
  in use, but test this while parked.
- The map shows where you are. It does not guide you; that is the work of your navigation app.
- Android does not let one app show another inside its own screen, so on many players the camera app opens full screen. After the second time it then opens only after a tap. If something else, such as CarPlay, was the reason, choose "Try the window again" in the camera settings.
- A direct camera picture is off by default, because it may disturb the factory reversing view. Test that while parked.
- Speed from GPS may be late or wrong. The instruments of the car are what counts.
- An OBD adapter may drain the battery of a parked car. Unplug it when you leave.
- Texts are in English only so far.
- When you report a fault, do not post your location or pictures with licence plates.

## License

Copyright 2026 Prasad Madusanka, Gampaha, Sri Lanka. [Apache License 2.0](LICENSE), without any warranty. See also [NOTICE](NOTICE). Map and weather data have
[their own licences](docs/NOTICES.md). The free weather service is for non-commercial use only: if you use this code
commercially, for example in a player that you sell, read the note there first.

## Acknowledgements

- [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors - The map data and the online map
- [mapsforge](https://github.com/mapsforge/mapsforge) - The open map file format, and the server with the map files
- [Open-Meteo](https://open-meteo.com) - The weather data
- [JUnit 4](https://junit.org/junit4/) - Runs our tests

Developed and maintained by [Hades Vault - Sri Lanka](https://hadesvault.com)
