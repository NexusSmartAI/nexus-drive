# NexusDrive

**A calm home screen for the Android player in your car.** Free, open source, no account, no ads.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/pictures/home-still.webp" />
  <img src="docs/pictures/home.webp" width="100%" alt="Animation with made-up traffic: weather, speed and trip above, NexusRadar below. A person steps onto the road, NexusRadar says Careful, then Danger, and the road view gets calm again" />
</picture>

<p align="center"><sub>An animation with made-up traffic.</sub></p>

<p align="center">
  <b><a href="#install">Install</a></b> &nbsp;·&nbsp; <a href="https://nexus.hadesvault.com/nexus-drive/">Website</a> &nbsp;·&nbsp; <a href="docs/DETAILS.md">Details</a> &nbsp;·&nbsp; <a href="https://github.com/NexusSmartAI/nexus-drive/releases">Releases</a>
</p>

> [!WARNING]
> **Experimental. Only an aid.** Radar can miss things. Always look yourself.

## NexusRadar, built in

| Careful | Danger | Not watched |
|:---:|:---:|:---:|
| <img width="250" src="docs/pictures/radar-careful.webp" alt="An amber mark and the words Careful: Person, front" /> | <img width="250" src="docs/pictures/radar-danger.webp" alt="A red mark and the words Danger: Person, front" /> | <img width="250" src="docs/pictures/radar-not-watched.webp" alt="The left side is hatched, with the words Left: Not watched" /> |

## Swipe

| Map | CarPlay and Android Auto |
|:---:|:---:|
| <img width="400" src="docs/pictures/home-map-danger.webp" alt="The map in the large place, with a red plate of NexusRadar above it: Danger: Person, front" /> | <img width="400" src="docs/pictures/home-phone.webp" alt="The home screen with the tile for CarPlay and Android Auto at the right" /> |
| A Radar alert shows here too | Opens the app of your player, like the 360° tile |

## Three themes

| Graphite | Dusk | Teal |
|:---:|:---:|:---:|
| <img width="250" src="docs/pictures/home-still.webp" alt="The home screen in grey" /> | <img width="250" src="docs/pictures/home-dusk.webp" alt="The home screen in dark blue" /> | <img width="250" src="docs/pictures/home-teal.webp" alt="The home screen in dark green-blue" /> |

## What it does

- **Radar:** people, vehicles and animals that it noticed around your car
- **Map:** OpenStreetMap, also without internet
- **Speed and trip:** from GPS, in large figures
- **Weather:** now, with the age of the report
- **Car data:** from an ELM327 adapter, read only
- **Your apps:** favourites, search, one tap

## Install

Only while parked. You need Android 8.0 or newer.

1. Copy the APK from the [releases](https://github.com/NexusSmartAI/nexus-drive/releases) to a USB stick.
2. Open it on the player and install it.
3. Open **NexusDrive**, tap **Agree and set up** and choose it as home app.

**Before you drive,** [test your reversing view](docs/TEST_ON_CAR.md). [All steps](docs/DETAILS.md#install)

## Honest limits

- Only earlier versions were tried, in **one car**.
- In recordings of that car Radar marked only about half of the near things by day, and a third at night.
- The lanes need cameras that sit as in that car.
- The map does not guide you. Your navigation app does.
- Weather and map use the internet. [What leaves the player](docs/PRIVACY.md)

[All limits](docs/DETAILS.md#what-it-does-not-do)

## Build

JDK 17, Android SDK 35, and [nexus-radar](https://github.com/NexusSmartAI/nexus-radar) in the folder beside this one.

```sh
./gradlew :launcher:testDebugUnitTest
./gradlew :launcher:assembleDebug
```

## More

[Details](docs/DETAILS.md) · [Test in the car](docs/TEST_ON_CAR.md) · [Privacy](docs/PRIVACY.md) · [360 window](docs/360-WINDOW.md) · [Specification](docs/SPEC.md) · [Architecture](docs/ARCHITECTURE.md) · [Pictures](tools/pictures/README.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md)

[Apache License 2.0](LICENSE), without any warranty. Maps © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors, weather from [Open-Meteo](https://open-meteo.com), whose free service is for non-commercial use only. [Notices](docs/NOTICES.md)

© 2026 Prasad Madusanka. A project of [Hades Vault - Sri Lanka](https://hadesvault.com)
