# The pictures of the README files

One command makes all pictures of NexusDrive and NexusRadar again from the present code. No Android build is needed before it:

```sh
python tools/pictures/make.py
```

It needs Python 3 with Pillow, a JDK from version 17, `android.jar` of the SDK 35 (`ANDROID_HOME` or `--android`), Edge or Chrome, Arial or Liberation
Sans, and NexusRadar in the folder beside this one (or `--radar`). The pictures go to `docs/pictures` of both projects. All options: `--help`.

The screens of NexusDrive by themselves, drawn by the real classes: see `tools/screens`.

`scenes.py` says which pictures there are. Other ways to run it:
- `--recorder FOLDER` makes all pages for the set-up of another recorder (`recorder.py`), for looking at them during the work. Only one of them stands in a README.
- `--svg FOLDER` writes the drawings of the README pictures as SVG and changes no picture. The website takes its screens from them.

## What is real and what is made up

| Real, taken from the code each time | Drawn here |
|---|---|
| places of the cards (`HomePlan`), colours, also those of the map (`MapColors`), words, icons | the look of each card and page (`home.py`, `live.py`), after the classes named there |
| the road from above with its lanes, by `CarDrawing`, `Stage` and `Placed` themselves | what Radar has "seen", as places in metres (`CarParts.java`) |
| boxes and places of the names, by the classes of the live page | the road and everything on it (`LiveParts.java`) |
| cutting and scaling of the recorder's picture, by its real reader | the map, all values, date and time (`home.py`) |

So these are drawings, not screenshots: there is no Android here that could show the real pages. When the layout of a page changes, change `home.py`, `live.py` or `recorder.py` too.
A word, icon or class that is gone stops the command.

Give Radar only names that its present model can say: a three-wheeler or a van is a Vehicle.

Never use a picture of a real camera, a real place, the date of a real drive or the name or sign of another app here. Say below each picture that the data shown is an example.
**Look at every picture before you commit it.**
