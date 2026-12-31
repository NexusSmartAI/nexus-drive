# NexusDrive

<p align="center">
  <img src="docs/pictures/logo.svg" alt="NexusDrive" width="180" />
</p>

<div align="center">

<b>A calm home screen for the Android player in your car</b>

[![Android](https://img.shields.io/badge/Android-8.0%2B-6A2FD6)](#what-you-need)
[![Car data](https://img.shields.io/badge/car%20data-read%20only-6A2FD6)](#what-it-does-not-do)
[![License](https://img.shields.io/badge/license-Apache%202.0-B07CFF)](LICENSE)
[![Status](https://img.shields.io/badge/status-experimental-orange)](#state)

[What it does](#what-it-does) / [What it does not do](#what-it-does-not-do) / [Install](#install) / [Build](#build) / [Privacy](#privacy) / [Documents](#documents) / [Releases](https://github.com/NexusSmartAI/nexus-drive/releases)

</div>

NexusDrive is a free, open source home screen app (launcher) for Android car players that puts speed, map, weather, your
camera, your phone app and Radar on one screen, in large figures.

<p align="center">
  <img src="docs/pictures/home-dark.png" alt="The dark home screen: menu at the left, date and time above, then weather, speed and trip, below them Radar with the road from above and the map as its second page, the app for the phone and the camera app" />
  <br /><sub><b>The home screen,</b> with the lanes of Radar switched on. All values and what Radar shows are an example. Drawn on a PC from the layout, words, colours
  and drawing code of the app.</sub>
</p>

## State

**Experimental.** This page describes version 0.6.0.

- It was tried in **one car**, on one player with Android 9 and a screen of 1280x720, on several days, with the version before this one. What is new in
  0.6.0 was tested on a PC only.
- **Worked there:** home screen, speed, weather, the online map, the map of the country that comes by itself, internet from the Wi-Fi hotspot
  of a phone, and Radar with the video of the player's recorder.
- **Not tried in a car yet:** the new Radar with lanes, an OBD adapter, internet over Bluetooth, and a direct camera picture on the card.
- **Radar misses a lot:** in recordings of that car about half of the near things had a mark at a given moment by day, and a third at night. [All numbers](https://github.com/NexusSmartAI/nexus-radar#state).
- Nobody knows yet how it works on other players.

## What it does

- **Speed.** One large number from GPS, in km/h or mph. Without a fresh position it shows a dash, never an old speed.
- **Radar.** Our app [NexusRadar](https://github.com/NexusSmartAI/nexus-radar) is **built in**: the road from above, with the people, vehicles and
  animals it noticed, and hints about them. What is in your lane is bright and what is in other lanes is paler; a "?" says that it is not sure. This needs a 360 recorder that Radar knows and cameras that sit as in the one car that was measured:
  say it in the settings of Radar, **Lanes and places in metres**. Else it shows only the side.
  It is only an aid, not a collision warning. If you have the separate app, remove it: only one of the two can run.
- **Map.** Swipe Radar to the side, or tap **Map**. It turns with the car. It starts with the online map of OpenStreetMap; the map of your country
  comes by itself in the background and then works without internet. A button opens Google Maps or the navigation app that you choose.
- **Weather.** Now and, where there is room, the next hours. It always says how old the report is.
- **Trip and car data.** Time, distance, average and direction from GPS. With an ELM327 adapter also values such as engine speed, coolant and battery, and a full page with a graph, fault
  codes, self-tests and the vehicle number.
- **Phone.** One big card opens the app of your player for CarPlay or Android Auto.
- **Camera.** One tap opens the camera app of your player. For one common 360 app the card has the size of its floating window, so that you can
  [park the window there](docs/360-WINDOW.md).
- **Now playing**, if you want it: title, artist, cover and buttons of your music. It is off at first.
- **All your apps**, with search, a dock for your favourites, and apps you can hide.

If one card fails, the others stay, and it comes back by itself. After three crashes within two minutes NexusDrive starts in a safe mode with your apps and settings but
without cards.

<table align="center">
  <tr>
    <td align="center" width="50%">
      <img src="docs/pictures/home-map.png" alt="The home screen with the map in the large place: a road with the car as an arrow, buttons to zoom, and a button for Google Maps" />
      <br /><sub>The map as the second page</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/pictures/home-reversing.png" alt="The home screen at 4 km/h: in the picture of Radar a red cone behind the car with a person in it, and the words Danger: Person, rear" />
      <br /><sub>Reversing: Radar noticed a person</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/pictures/home-360-window.png" alt="The dark home screen with the floating window of a 360 app standing on the camera card" />
      <br /><sub>With the floating window of a 360 app on the camera card</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/pictures/home-light.png" alt="The same home screen in light colours" />
      <br /><sub>Light colours, always or with the headlamps, if you choose them</sub>
    </td>
  </tr>
</table>

<p align="center"><sub>All values, the map and what Radar shows are an example. The 360 window belongs to another app and is only a grey stand-in here.</sub></p>

## What it does not do

- **It does not replace the operating system.** It is one app. Your factory home screen stays, and you can go back to it at any time.
- **It does not guide you.** The map shows where you are. The way is the work of your navigation app.
- **It changes nothing in your car.** Every request to the adapter passes one gate with a fixed list of reading requests. It cannot clear fault codes.
- **It opens no camera beside a 360 app that it knows.** Radar reads the video that the recorder writes instead. A player that it does not know counts as one with a 360 app: a camera is used there only after
  you have read a warning and allowed it. If your player has a 360 app, do not allow it: opening a camera can stop the 360 picture, also while you drive backwards.
- **It does not show CarPlay, Android Auto or a 360 app inside a card.** Android does not let one app show another in its own screen.
- **It does not always know that you drive backwards.** Only some players tell apps. Test your reversing view while parked.
- **It does not say that the way is clear.** When Radar shows nothing, something can still be there.
- **It is not an instrument.** Speed from GPS may be late or wrong. The instruments of the car are what counts.

## What you need

- A car player or other device with Android 8.0 or newer, an ARM processor and a touch screen from 800x480. No root and no Google services.
- GPS, for speed, trip, map and weather.
- Internet only for weather and map, for example from your phone. You can also bring a map file on a USB stick: a `.map` file for mapsforge, version 3 to 5.
- For Radar: a recorder with one to four views in one video, or one video for each camera; or a camera that the player gives to apps. Only one recorder was tried, with Android 9.
  [More about that](https://github.com/NexusSmartAI/nexus-radar#what-you-need).
- For car data: an ELM327 adapter with Bluetooth or Wi-Fi. Unplug it when you leave, because it may drain the battery.

## Install

Only while parked.

1. Look on the [releases page](https://github.com/NexusSmartAI/nexus-drive/releases) for version 0.6.0 (about 30 MB). If only older ones are there, [build it yourself](#build): this page does not describe them.
   Copy the APK to a USB stick.
2. Open it with the file manager of the player, and allow that app to install others if Android asks.
3. Play Protect may warn, because the app does not come from the Play Store. Go on only if the file is from the page above and you trust it.
4. Open **NexusDrive**, read the welcome page and tap **Agree and set up**. Android asks for the position, and for files (videos on Android 13 and newer) if your player has a 360 app.
5. Android's choice of the home app opens: tap **NexusDrive**. Keep the factory home app installed.
6. For weather and map share the internet of your phone, best by Wi-Fi hotspot.
7. **Before you drive,** go through the [test in the car](docs/TEST_ON_CAR.md), above all the reversing view.

The map of your country, the 360 app, the app for the phone, a paired adapter and the side of the driver are found by themselves. What you want different is in **Settings**, most
of it under **More**. Has your player a recorder that Radar does not know? Then Radar asks how its picture is divided and which side each part shows:
[the steps](https://github.com/NexusSmartAI/nexus-radar/blob/main/docs/GUIDE.md#set-up).

## Build

You need JDK 17 or newer and the Android SDK 35 with build-tools 34.0.0. Clone [nexus-radar](https://github.com/NexusSmartAI/nexus-radar) into the same parent folder, because Radar is
built in:

```sh
./gradlew :launcher:testDebugUnitTest
./gradlew :launcher:assembleDebug
```

The debug APK is in `launcher/build/outputs/apk/debug`. More: [build and sign](docs/ARCHITECTURE.md#1-build). The pictures of this page come from [one command](tools/pictures/README.md).

## Privacy

- **No account, no advertising, no usage statistics.** Nothing is sent to us, and no camera picture leaves the player.
- **Weather** sends your position, rounded to about one kilometre, to Open-Meteo.
- **The online map** loads the pieces that you see from OpenStreetMap, so its server sees which area is shown. The map file of your country tells its server only
  which country, or which part of it, is asked for.
- You can switch off all three.

Every permission, and what leaves the player: [privacy](docs/PRIVACY.md). When you report a fault, do not post your location or pictures with licence plates.

## Documents

- [Test in the car: install, set up and check, step by step](docs/TEST_ON_CAR.md)
- [The floating window of a 360 app: what is possible](docs/360-WINDOW.md)
- [Specification](docs/SPEC.md) and [architecture](docs/ARCHITECTURE.md)
- [Data, services and notices](docs/NOTICES.md)
- [Contributing](CONTRIBUTING.md) and [security](SECURITY.md)

## Licence

Copyright 2026 Prasad Madusanka, Gampaha, Sri Lanka. [Apache License 2.0](LICENSE), without any warranty. See also [NOTICE](NOTICE).

Map and weather data have [their own licences](docs/NOTICES.md): maps © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors, map files from
[mapsforge](https://github.com/mapsforge/mapsforge), weather from [Open-Meteo](https://open-meteo.com). The free weather service is for non-commercial use only: if you use this code
commercially, for example in a player that you sell, read the note there first. Radar contains ONNX Runtime (MIT, Microsoft) and the model YOLOX-Nano (Apache 2.0, Megvii).

A project of [Hades Vault - Sri Lanka](https://hadesvault.com)
