# Screens of the app on a PC

Draws the real activities and views of the last debug build, without a player and without an emulator:

```sh
python tools/screens/screens.py build/shots --samples SAMPLES --fonts FONTS --only "1-home|home-.*"
```

It needs a debug build of `:launcher` (for example `testDebugUnitTest`), a JDK from 17 to 23 (`JAVA_HOME` or `--jdk`), `android.jar` of the SDK 35 (`ANDROID_HOME` or `--android`), and Pillow for `--samples`.
`--fonts` is a folder with `Roboto-Regular.ttf` and `Roboto-Medium.ttf`; without it the letters are those of the PC. For each picture with a sample of the same name it writes `beside-NAME.png`
(sample, picture, and below the sample the difference four times as strong) and says how far they are apart.

## Add a picture

Each part of the app has a class whose name ends in `Shots`, in the package of what it draws, below `java/`. `s.add(name, () -> Stage.picture(Stage.start(SomeActivity.class, null)))` is one picture;
each begins on a player that has just been started. `Players.with(theme)` gives one with a 360 app. `Stage.view(context -> view)` draws one view alone; `Stage.dialogs` are drawn above.
To see a pressed key, call `setPressed(true)`.
`s.film(name, count, ...)` makes many pictures of one player, one after the other, into a folder of that name; `LoopShots` does this for the README files, see [tools/pictures](../pictures/README.md).

## How it works, and what it cannot show

`Fill` makes an Android from `android.jar` in which every method does nothing. The classes in `shim/` take the place of those that measure, place and draw; `Canvas` uses Java2D. When something is not drawn, look there first:
a method that a shim lacks does nothing and says nothing.
- There are no services: no GPS, no internet, no Bluetooth. Give a view its values by hand.
- Radar runs in another process. `RadarScene` lets its real painter draw one of the made-up streets of `tools/pictures` (`Examples.java`, or the moving `Loop.java`) into the place of the surface; without it the card says that Radar does not answer.
- Views are measured and placed by the rules of Android 9: one that waits for nothing and keeps its size is skipped with all its children. `home-turned` and `home-first-swipe` also check the home screen and fail when a card is not ready.
- Lists show their beginning, movements are at their end at once, spans of a text are not drawn, and the edges of a clip are not smooth.
- Time stands still while something is drawn, and work in the background is waited for. It says nothing about speed or memory of the real player.
