# The pictures of the README files

One command makes all pictures of NexusDrive and NexusRadar again from the present code. No Android build is needed before it:

```sh
python tools/pictures/make.py
```

It needs Python 3 with Pillow, a JDK from version 17, `android.jar` of the SDK 35 (`ANDROID_HOME` or `--android`), Edge or Chrome, Arial or Liberation
Sans, and NexusRadar in the folder beside this one (or `--radar`). The pictures go to `docs/pictures` of both projects. All options: `--help`.

`--recorder FOLDER` makes the pages for the set-up of another recorder instead (`recorder.py`). They are for looking at them during the work, and stand in no README.

## What is real and what is made up

| Real, taken from the code each time | Drawn here |
|---|---|
| places of the cards (`HomePlan`), colours, words, icons | the look of each card and page (`home.py`, `live.py`), after the classes named there |
| the car from above, by `CarDrawing` itself | what Radar has "seen" (`CarParts.java`) |
| boxes and places of the names, by the classes of the live page | the road and everything on it (`LiveParts.java`) |
| cutting and scaling of the recorder's picture, by its real reader | all values, date and time (`home.py`) |

So these are drawings, not screenshots: there is no Android here that could show the real pages. When the layout of a page changes, change `home.py`, `live.py` or `recorder.py` too.
A word, icon or class that is gone stops the command.

Never use a picture of a real camera, a real place or the name or sign of another app here. Say below each picture that the data shown is an example.
**Look at every picture before you commit it.**
