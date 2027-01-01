# The 360 window and the home screen

Can the floating window of the 360 app be a real part of our camera card? This file lists the ways on Android 9, what each one needs, what speaks
against it, and what nobody knows yet. It is about players with the 360 app that is known to NexusDrive. Screen sizes are for 1280x720.

**In short:** an ordinary app cannot take in the window of another app. So the home screen keeps a place of the right size free, and the owner moves the
window there once with a finger. A free camera can be shown inside the card for real, but what the free cameras show is not known yet.

## What is known
Seen on one player with Android 9, in pictures of its screen, not by trying things out:
- The 360 app is part of the player and cannot be removed. It may draw over other apps and holds rights that Android gives only to apps of the maker.
- It draws the window **itself**, above everything. The window is not a screen ("activity") of that app, and Android's window functions for activities do not apply to it.
- With the view from above it is always 364x486 pixels. It was seen at x 0, 907 and 916, y 0 and 60. Views of one camera are 608x456, at the right edge (x 672), seen at y 60 and at y 264.
- On one day it came back to the same place, x 916, y 60, after a view of one camera and after two shifts to reverse. After another shift to reverse it stood at x 0, y 60, and
  three seconds later at x 916 again; whether a finger moved it cannot be seen. That place is the right edge of the screen, so it may be the default of the app and not a remembered place.
- It has a button for the full screen at its top left corner and one that closes it at its top right corner. It can be moved with a finger.
- The player has two settings with the names `360_color_view_xpos` ("0") and `360_color_view_ypos` ("20"). They may be a stored place. They did not match a
  place that we have seen, so this is only a guess.

**Not known:** whether the window stays at a place that the owner has chosen in the middle of the screen, such as x 904, y 221: after a view of one camera, after reversing,
and after the next start of the player.

## What the home screen does now
In landscape, when this app is installed and the screen has room, the side tile is at least 364x486 real pixels. On 1280x720 it stands at x 904 to 1268,
y 208 to 712. A window that was parked at x 904, y 221 for an earlier version lies inside it, 13 pixels below its upper edge, and can stay there. The big tile with Radar and the map is 808 pixels wide, x 84 to 892.
The window covers no other tile then. This place stays the same when other cards are hidden.

**The open window takes the finger.** The side tile has two pages, the 360 view and the phone. The 360 app draws its window above everything and gets each touch there, so as long as the window is open the
pages cannot be swiped and the dots below them cannot be tapped. No ordinary app can change that. Therefore the menu has a key for the phone too; it is outside the window and always works. After a start of the player the 360 view is the first page, and a page that was chosen behind the window stays until then.

Behind the window stand the drawing that opens the 360 app and, on the first starts, a small sign with four arrows that says how to move the window. Settings, More, Camera and phone switches that sign off.
On a screen without that room the cards keep their usual widths. The wide views of one camera (608x456, from x 672) are wider than the side tile: as long as one is open it also lies over the right part of the big tile, x 672 to 892, about 30 in 100 of the width of Radar or the map. The own car of Radar and its left side stay free. No tile for it could be that wide without making Radar small.

![Drawing: the 360 window on the side tile](pictures/home-360-window.png)

*A drawing from the numbers of the layout, not a screenshot. All values and what Radar shows are an example, and the 360 window is a grey stand-in.*

The place needs the whole screen. When Android's bars stay visible (60 and 48 pixels), the room is missing, and the cards take their usual widths. So on such a screen the Google Maps
button of the map opens that app full screen, not in a window: a window would bring the bars. The camera card as a "window over the card" keeps the bars too, so it does not go together with this place.

It needs no permission and does nothing in the background. It cannot know whether the window is really there, and if the window forgets its place, the owner has to move it again.

## The ways

| Way | What it needs | What speaks against it | Not known |
|---|---|---|---|
| **1. Embed the app** (`ActivityView`, a virtual display) | A hidden class of Android; the right `ACTIVITY_EMBEDDING`, which only apps of the maker get; or that the 360 app allows it | Android refuses it for an ordinary app. It would hold the full screen page of the 360 app, not its floating window. Touch would need one more right of the maker | Nothing that would help |
| **2. Free window of Android** ("freeform") | The device feature, or the developer option "Enable freeform windows" and a restart. Then our app may ask for bounds over the card | It opens the full page of the 360 app small, with a title bar, and the floating window stays as it is. Android's bars stay visible, so everything gets lower. A page made for the full screen may ignore the size | This player does not declare the feature, but the developer option is set. Whether a window opens, and whether the app keeps drawing in it |
| **3. Move the window for the owner** with an accessibility service | A service that the owner switches on by hand in Android's settings. It reads the bounds of all windows (`getWindows`) and draws a finger movement (`dispatchGesture`) from the window to the card | Such a service may see and touch everything on the player, much more than a home screen should be allowed. The movement is a real touch: when the window changes in this moment, it hits something else. It must never happen while driving or reversing. Some players switch such services off again | Whether the window is in the list with its true bounds, whether it follows a drawn finger, and how often it would be needed |
| **4. Change its stored place** (`360_color_view_xpos`) | The right to write settings of other apps, only for apps of the maker. An ordinary app can write only the settings that Android itself has named | Not possible for us. A wrong value could disturb the reversing view | Whether these values are the place at all |
| **5. Copy the screen** into the card | Android's question before each start, or its "Don't show again" | The copy needs the window visible somewhere else, so it is on the screen twice, and it is late. It costs much of a weak processor all the time. Android 9 allows one copy at a time, and Radar may need it | Whether it would be smooth |
| **6. Show a free camera in the card** (Camera2) | The camera permission and a camera that no other app holds | One plain camera, not the view from above with the drawn car. An open camera may disturb the reversing view, so it has to be tested while parked | What the free cameras show, see below |

Newer ways do not exist on Android 9: `SurfaceControlViewHost` (Android 11) and embedding across apps (Android 13) also need the other app to take part.
With changed firmware, root or a signature of the maker much more is possible. NexusDrive is an ordinary app and will not ask for that.

## Way 6: the camera in the card
This is the only way that puts a live picture **into** the card. It is built in: Settings, More, Camera and phone, "How to show it", "Show a camera directly". It is off by default, and it is not offered when the player has a 360 app of its maker: opening its cameras beside that app has crashed the camera service of a player, once while reversing.
- The player offers the cameras 2, 3, 8, 9, 10, 11 and 12. The 360 app held 12; the others were free. Android calls all of them "back", which says nothing. They may show
  one side of the car each, all four sides in one picture, the same picture several times, or nothing. Only a test of each one while parked would answer this.
- The picture keeps its shape in the high, narrow card, with empty areas above and below.
- **Never while reversing.** The player tells in the properties `sys.xy.backcar.status`, `runtime.backcar.status` and `runtime.backcar.type` whether the car drives backwards.
  Any other value than the known idle ones counts as reversing. The card looks right before it opens a camera and each 0.3 seconds after that. It closes the camera at once and
  goes on some seconds after the end. On a player without these properties it cannot know; then only the old rule helps: a camera that another app wants is given back.
- Radar and this card can run side by side **with different cameras**: the card tells Radar which camera it is about to open, so Radar does not take it for another app. They cannot use the same one.
  Whether this player can have both open at the same time is not known. If it cannot, one of the two loses its picture and says so; then use only one.

## What we suggest
1. Move the window onto the tile and drive for some days. If it stays there after a restart and after reversing, everything is solved.
2. If it does not stay: look at the free cameras one after the other while parked, with "Show a camera directly". If one of the free cameras shows a useful view, use way 6.
3. Way 3 only if both fail and the owner explicitly wants it, as a separate app or edition, so that the home screen itself never holds such a right. It is **not** built in.
4. The best solution would be in the 360 app: a fixed place or a remembered one. Only its maker can add that.
