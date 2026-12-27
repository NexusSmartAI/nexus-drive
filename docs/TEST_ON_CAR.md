# Test in the car

These steps are for anybody who wants to try NexusDrive in a car. Version 0.1.1 has not been tried in a car yet, so please report what you find.

Park the car safely, handbrake on. Steps 1 to 7 need no driving. Note what fails; step 9 saves a file that helps to find the cause.

## 1. Install
1. Copy the signed APK file to a USB stick and open it with the player's file manager.
2. Keep the factory home app. Do not remove or disable it.
3. Tap **Open** after the installation, or the **NexusDrive** icon among the factory apps. The home screen opens, not Car data.
4. Press the home key, or open Android settings, Apps, Default apps, Home app. Choose **NexusDrive**.
5. The welcome page opens once. A car name is optional. Allow the position, then go to the home screen.

*Way back:* All apps, house icon (other home app), or choose the factory home app again in Android settings.

## 2. Home screen
1. Clock, dock and all widgets appear. Nothing is cut off or too small to read. On a small screen the cards are lower; five small ones
   should still be visible without scrolling. Note it if you have to scroll.
2. Android's bars are hidden here. Swipe from the edge of the screen: they appear for a moment and go away again.
   With the camera set to a floating window the bars stay on purpose.
3. Open **All apps**, search for an app and open it. Press the home key: the home screen comes back.
4. Hold an app: add it to the dock, then remove it again.
5. In landscape the dock stands on the left. For a right-hand drive car choose Settings, General, **Driver's side**, Right.
6. If the player can turn its screen, turn it: the layout changes and the widgets stay.

## 3. Refusals
1. In Android settings, take the position permission away from NexusDrive. Speed says what is missing. The map says it once a map file is loaded; weather says it when it has no earlier report to show.
2. Tap **Allow** and allow it again. The widgets come back.

## 4. Speed
1. Under open sky wait for GPS, up to a few minutes the first time. Standing still, the speed is **0**.
2. In a garage or tunnel it must become a **dash**, never an old number.
3. If the card says that the player offers no GPS to apps, speed and weather cannot work on this player. Please report the model.

## 5. Map
1. Without a file the map card shows **Set up**. Tap it.
2. With Wi-Fi: **Download a map**, choose the region and then the map. Check that the size is shown first, then agree and stay in the settings.
   Or choose a `.map` file from a USB stick.
3. The map shows the right place and street names, with "Map data © OpenStreetMap contributors".
4. Move and pinch it. After about 15 seconds it returns to the car. Tap it for full screen.
   The credit line is smaller on the home screen; it must still be readable.
5. Leave the full screen map open at sunset: with automatic colours it turns dark by itself.
6. Switch Wi-Fi off: the map still works. The weather shows its last report with its age.
7. Tap the credit at the bottom of the weather card: the weather settings open, with the links to Open-Meteo and the licence.

## 6. Camera
1. Settings, Camera: choose the camera app. Tap the card: the app opens.
2. Optional: under "How to show it" choose "Show a camera directly", then a camera. If none is listed, this way does not work here.
   **Then shift to reverse with your foot on the brake, several times.** The factory reversing picture must come at once, every time.
   If not, go back to "Open the camera app full screen".

### Nexus Radar card (optional)
1. Settings, Home screen: switch on **Nexus Radar**. Without the app Nexus Radar the card says that it is not installed.
2. With Radar installed, tap **Allow** in the card and approve NexusDrive in Radar's question. With Radar stopped the card says so; a tap opens Radar.
3. Start Radar there and go back: the card shows its picture. Tap it: Radar opens. Open **All apps** and close it: the picture comes back.
4. Stop Radar: the picture must go away. An old picture must never stay.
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
4. Look at **Fault codes** and **Car**. Nothing can be cleared or changed there. Screenshots of this screen are blocked on purpose.
5. If a warning lamp comes on or the car behaves differently, unplug the adapter and stop the test.
6. Unplug the adapter when you leave the car; it may drain the 12 V battery.

## 8. Restart and driving
1. Switch the ignition off and on. NexusDrive opens by itself.
2. On a quiet road a **passenger** compares the speed with the speedometer. The car usually shows a little more than GPS.
3. After about 30 minutes: is the player still quick, and does the map follow smoothly?

## 9. If something fails
Settings, About, **Diagnostics**, **Save as file**. The file holds no position, vehicle number or song names.
After several crashes the home screen starts in safe mode without widgets. **Start normally** switches them on again.
