# Privacy Policy — GB Car Launcher

**Last updated:** December 29, 2026

GB Car Launcher is built for privacy and speed. Here is everything the app does with your data, in plain English:

- **Zero Ads, Zero Analytics, Zero Accounts:** GB Car Launcher does not contain any advertising SDKs, crash-reporting trackers, telemetry, or user accounts. Nothing is uploaded to us.
- **Location (GPS):** Your GPS coordinates, speed, and bearing are processed **locally on your device** to power the analog speedometer, compass direction, trip distance, and fuel range subtraction. Coordinates are only sent over HTTPS to [Open-Meteo](https://open-meteo.com/) when fetching your local weather (cached for 30 minutes).
- **Notification Access:** Notification Access is used **only locally on your device** via Android's `MediaSessionManager` to read the currently playing song title, artist, album art, and playback progress from your music apps, and to send Play/Pause/Next/Previous commands. No notifications are logged, stored, or transmitted anywhere.
- **Local Storage Only:** All launcher settings, speed limits, fuel/odometer logs, dock shortcuts, hidden apps, and PUC/service expiry dates are stored **strictly on your device** in local Android `SharedPreferences`. Uninstalling the app deletes all stored data.
