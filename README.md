# FlipFocus

Flip clock and Pomodoro timer for Android 8.0+. No libraries, no internet permission.

## Get the APK
**Android Studio:** open this folder, then Run (or Build > Build APK).

**No computer setup:** upload the folder's contents (including `.github`) to a new GitHub
repository, open the Actions tab, run "Build APK", and download `FlipFocus-apk`.

## Controls
Swipe sideways: clock / timer. Tap: start or pause. Hold: reset (on the clock: settings).
Swipe down: skip phase. Swipe up: settings.

## Power saving
- True black background (saves most on OLED screens)
- Clock redraws once a minute; timer once a second, only while visible
- Timer uses one system alarm: no background service or wake lock
- Seconds do not animate; 60 Hz is requested
- Screen stays on only while charging (can be turned off)

## Screensaver
Phone Settings > search "Screen saver" > FlipFocus clock.
