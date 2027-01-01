# The pictures of the README files

Three commands, after a debug build of `:launcher`. `tools/screens` draws the frames with the classes of the app, `moving.py` packs them into the WebP pictures that the README files show, and `make.py` makes the other pictures of the documents.

```sh
python tools/screens/screens.py build/frames --fonts FONTS --only "home|radar|still/.*"
python tools/pictures/moving.py build/frames
python tools/pictures/make.py --fonts FONTS
```

The first one takes about five minutes. Its two films and the stills can also be made at the same time, with `--only home`, `--only radar` and `--only "still/.*"`, but then each in a copy of this folder, because they share `build/screens`.

## moving.py: what the README files show

```sh
python tools/pictures/moving.py FRAMES
```

It needs Python 3 with Pillow. `FRAMES` is the folder that `LoopShots` of `tools/screens` fills, with PNG files in twice the size of the screen:

| In FRAMES | Shape | Becomes |
|---|---|---|
| `home/0000.png`, `0001.png` ... | the whole screen, 1280x720 | `nexus-drive/docs/pictures/home.webp` |
| `radar/0000.png`, `0001.png` ... | only the view of Radar, 780x488 | `nexus-radar/docs/pictures/radar.webp` |
| `still/home-still.png`, `-map-danger`, `-phone` | 1280x720 | the same names as `.webp`, NexusDrive |
| `still/home-still.png`, `home-dusk.png`, `home-teal.png` | 1280x720 | one picture in three colours, `home-themes.webp`, NexusDrive |
| `still/radar-normal.png` | 780x488 | the same name, NexusRadar |
| `still/radar-careful.png`, `-danger`, `-not-watched` | 780x488 | the part with the sign and its words, under the same names, both projects |

- The traffic is made up in `Loop.java`: where each thing is, how fast the car drives, and when an alert comes. All the rest is the work of the app: which things Radar shows, how they move and fade, the light around the car, the plates, and what the home screen does during an alert.
- The stills `still/web-*`, `home-car`, `home-map`, `road` and `road-*` are for the website.
- The frames are 15 a second and make one loop: the picture after the last one is the first one again. Begin and end in calm traffic.
- A moving picture runs twice and then stands still, because a README has no button to stop it.
- Show only what the app would do: people near the car bring an alert only in slow traffic.
- `moving.py` stops when something on the road is different in one frame only. That is a fault of the drawing tool, for example a vehicle whose figure was not ready and that is a plain grey block. Find the reason; do not only run it again.
- The same commands make the same frames again, point by point.
- Sizes and quality stand at the top of `moving.py`. A moving picture may have 3 MB at most; the command stops above that.
- In the README a moving picture stands in `<picture>` with a still one for people who ask their device for less motion.
- A picture keeps its name when it is made again, so no text has to change.

## make.py: pictures drawn from the code

It needs a debug build of `:launcher` before it, for example `testDebugUnitTest`:

```sh
python tools/pictures/make.py
```

It needs Python 3 with Pillow, a JDK from 17 to 23, `android.jar` of the SDK 35 (`ANDROID_HOME` or `--android`), Edge or Chrome, Arial or Liberation
Sans, and NexusRadar in the folder beside this one (or `--radar`). The pictures go to `docs/pictures` of both projects; these are `live-boxes`, `set-up` and `home-360-window`. The other drawings come only with `--svg`. All options: `--help`. With `--fonts`, a folder with `Roboto-Regular.ttf` and
`Roboto-Medium.ttf`, the home screens have the letters of Android.

The pictures of NexusDrive are its **real screens**, drawn by the real classes: `ReadmeShots` in `tools/screens`. The pages of Radar are drawings.

`scenes.py` says which drawings there are. Other ways to run it:
- `--recorder FOLDER` makes all pages for the set-up of another recorder (`recorder.py`), for looking at them during the work. Only one of them stands in a README.
- `--svg FOLDER` writes the drawings as SVG and the home screens as PNG there, and changes no picture. The website takes its screens from them.

## What is real and what is made up

| Real, taken from the code each time | Drawn here |
|---|---|
| the home screens with everything on them | the town of the map, the apps, all values, date and time (`tools/screens`) |
| words, icons and colours of the pages of Radar (`Skin`) | the look of these pages (`live.py`), after the classes named there |
| the road around the car, by `CarPainter` on the home screens and in the films, and by `CarDrawing` with `SvgPen` of the tests of Radar on the drawn pages | what Radar has "seen", as places in metres (`Loop.java`, `Examples.java`) |
| boxes and places of the names, by the classes of the live page | the road and everything on it (`LiveParts.java`) |
| cutting and scaling of the recorder's picture, by its real reader | |

No picture was taken on a player: there is no Android here. The home screens and the road are drawn by the app's own code on a PC. When the layout of a page of Radar changes, change `live.py` or `recorder.py` too.
A word, icon or class that is gone stops the command.

Give Radar only names that its present model can say: a three-wheeler or a van is a Vehicle. Places in metres are on in all pictures; a new user has to switch them on.

Never use a picture of a real camera, a real place, the date of a real drive or the name or sign of another app here. Say below each picture that the data shown is an example.
**Look at every picture before you commit it.**
