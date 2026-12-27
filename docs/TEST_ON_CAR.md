# Test in the car

These steps are for anybody who wants to try NexusDrive in a car. Version 0.2.0 has not been tried in a car yet, so please report what you find.

Park the car safely, handbrake on. Steps 1 to 7 need no driving. Note what fails; step 9 saves a file that helps to find the cause.

## 1. Install
1. Copy the signed APK file to a USB stick and open it with the player's file manager.
2. Keep the factory home app. Do not remove or disable it.
3. Tap **Open** after the installation, or the **NexusDrive** icon among the factory apps. The home screen opens, not Car data.
4. Press the home key, or open Android settings, Apps, Default apps, Home app. Choose **NexusDrive**.
5. The welcome page opens once. A car name is optional. Allow the position. Choose the camera app of the player and how to show it.
   The map of your country can wait. Then go to the home screen. The page must not ask for access to notifications.

*Way back:* All apps, house icon (other home app), or choose the factory home app again in Android settings.

## 2. Home screen
1. Clock, dock and six cards appear: map, speed, car data, weather, camera, NexusRadar. Nothing is cut off or too small to read. On a small screen
   the cards are lower; all six should still be visible without scrolling. Note it if you have to scroll.
2. Android's bars are hidden here. Swipe from the edge of the screen: they appear for a moment and go away again.
   With the camera set to a floating window the bars stay on purpose.
3. Open **All apps**, search for an app and open it. Press the home key: the home screen comes back.
4. Hold an app: add it to the dock, then remove it again.
5. In landscape the dock stands on the left. For a right-hand drive car choose Settings, General, **Driver's side**, Right.
6. If the player can turn its screen, turn it: the layout changes and the widgets stay.

## 3. Refusals
1. In Android settings, take the position permission away from NexusDrive. Speed says what is missing. The map says it at the top; weather says it when it has no earlier report to show.
2. Tap **Allow** and allow it again. The widgets come back.

## 4. Speed
1. Under open sky wait for GPS, up to a few minutes the first time. Standing still, the speed is **0**.
2. In a garage or tunnel it must become a **dash**, never an old number.
3. If the card says that the player offers no GPS to apps, speed and weather cannot work on this player. Please report the model.

## 5. Internet and map
1. Share the internet of your phone: switch on its Wi-Fi hotspot and join it in the Wi-Fi settings of the player. Settings, **Internet from your phone**
   must say **Connected: Wi-Fi**. If the player offers it, try Bluetooth too. With wireless CarPlay the Wi-Fi may be taken; then Bluetooth or cable.
2. Within some seconds the map shows streets at the place of the car, without any download. The weather loads too.
3. Switch the hotspot off. Speed, car data, camera and Radar go on. The map keeps what it has shown before; at a new place it says that it loads later.
   Switch the hotspot on again and tap nothing: map and weather come back by themselves. Note how long it takes.
4. At night colours: are the names on the online map readable?
5. If Google Maps is installed: tap **Google Maps** on the map card. It opens at the present place, in a window over the card or full screen. Press the
   home key: the home screen comes back.
6. For a map without internet: Settings, Map, **Download the map of your country**, choose the region and then the map. Check that the size is shown first, then agree and stay in the settings.
   Or choose a `.map` file from a USB stick.
7. The map shows the right place and street names, with "Map data © OpenStreetMap contributors".
8. Move and pinch it. After about 15 seconds it returns to the car. Tap it for full screen.
   The credit line is smaller on the home screen; it must still be readable.
9. Leave the full screen map open at sunset: with automatic colours it turns dark by itself.
10. Switch the internet off: the downloaded map still works. The weather shows its last report with its age, after more than a day in grey.
11. Tap the credit at the bottom of the weather card: the weather settings open, with the links to Open-Meteo and the licence.

## 6. Camera
1. Settings, Camera: choose the camera app. Tap the card: the app opens.
2. If "How to show it" offers the window: choose it and go home. Wait about 10 seconds with your hands off. The camera app should open once over the card.
   - If it covers the whole screen: press the home key. After the next start of the player it may do so once more. Then the card must say that the window
     is off and wait for a tap, and nothing opens by itself any more. Note how many seconds the camera app needs to appear.
   - If it was CarPlay or another app that covered the home screen, and the card says that the window is off: Settings, Camera, **Try the window again**.
   - If it does not open although nothing covers home, tap the card. If the 360 window of the player is open from the start, a camera is in use,
     and then the app waits on purpose.
   - Open and close other apps: the camera window must not come again and again.
   - **Then shift to reverse with your foot on the brake, several times, also directly after the start.** The picture of the player must come at once
     and stay free. If not, switch off "Open the window by itself".
3. Optional: under "How to show it" choose "Show a camera directly", then a camera. If none is listed, this way does not work here.
   **Then shift to reverse with your foot on the brake, several times.** The factory reversing picture must come at once, every time.
   If not, go back to "Open the camera app full screen".
   If the picture stops, the card tries again by itself, after 10 seconds at first and later after up to 15 minutes. A tap tries at once.

### NexusRadar card (optional)
1. Without the app NexusRadar the card says that it is not installed yet and offers **Get NexusRadar**. Nothing else disturbs. You can switch the card off
   under Settings, Home screen.
2. Install Radar and go home: the card finds it by itself. Tap **Allow** in the card and approve NexusDrive in Radar's question. With Radar stopped the card says so. **Start Radar** starts it if "Start with the car" is on in Radar, else it opens Radar.
3. Start Radar there and go back: the card shows its picture. Tap it: Radar opens. Open **All apps** and close it: the picture comes back.
4. Stop Radar: the picture must go away, and Radar must stay stopped until you tap, also after you have opened and closed many other apps. An old picture must never stay.
   With "Start with the car" on in Radar, the card starts Radar by itself once after each start of the player. That is right. With it off, Radar must never start by itself.
5. A camera serves only one app. Do not use the same camera for the direct preview of the Camera card.
6. Repeat the reversing test above with Radar running. The panel is only an aid; never rely on it.

## 7. Car data
1. Plug in the ELM327 adapter, ignition on. Pair it in Android's Bluetooth settings (code often 1234 or 0000).
   For a Wi-Fi adapter join its Wi-Fi in Android's settings instead.
2. Open **Car data**, page **Adapter**, and choose it, or type the address of the Wi-Fi adapter. Wait until it says **Connected**.
   When the player leaves the adapter's Wi-Fi it must say **Join the adapter's Wi-Fi first**, also with mobile data on.
   A player that is itself the hotspot for the adapter does not work.
3. Compare engine speed and coolant temperature with the car. A dash means that the car does not report the value.
   A hybrid shows engine speed 0 while its engine is off. Electric cars often report little or nothing here.
4. Pull the adapter out for a minute and plug it in again: the values come back without a tap.
5. Look at **Fault codes** and **Car**. Nothing can be cleared or changed there. Screenshots of this screen are blocked on purpose.
6. If a warning lamp comes on or the car behaves differently, unplug the adapter and stop the test.
7. Unplug the adapter when you leave the car; it may drain the 12 V battery.

## 8. Restart and driving
1. Switch the ignition off and on. NexusDrive opens by itself.
2. On a quiet road a **passenger** compares the speed with the speedometer. The car usually shows a little more than GPS.
3. After about 30 minutes: is the player still quick, and does the map follow smoothly?

## 9. If something fails
Settings, About, **Diagnostics**, **Save as file**. The file holds no position, vehicle number or song names.
After several crashes the home screen starts in safe mode without widgets. **Start normally** switches them on again.
