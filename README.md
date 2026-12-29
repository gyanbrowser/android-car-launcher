<p align="center">
  <img src="app_icon.png" alt="GB Car Launcher Icon" width="110" />
</p>

<h1 align="center">GB Car Launcher</h1>

<p align="center">
  Ultra-lightweight, native Android Car Launcher built in pure Java + XML for 1280×720 landscape Android headunits.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-12%2B%20(API%2026%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 12+" />
  <img src="https://img.shields.io/badge/Stack-Pure%20Java%20%2B%20XML-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Pure Java + XML" />
  <img src="https://img.shields.io/badge/APK%20Size-%3C500%20KB-22D3EE?style=for-the-badge" alt="APK Size <500 KB" />
  <img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="MIT License" />
</p>

<p align="center">
  <a href="https://github.com/gyanbrowser/android-car-launcher/releases/latest">
    <img src="https://img.shields.io/badge/Download%20Latest%20APK-GitHub%20Releases-E5252A?style=for-the-badge&logo=github&logoColor=white" alt="Download Latest APK" />
  </a>
</p>

---

## Screenshots

<table>
  <tr>
    <td><img src="screenshots/screenshot_4.jpg" alt="GB Car Launcher Dark Mode" width="100%" /></td>
    <td><img src="screenshots/screenshot_3.jpg" alt="GB Car Launcher Light Mode" width="100%" /></td>
  </tr>
  <tr>
    <td><img src="screenshots/screenshot_2.jpg" alt="GB Car Launcher Kids Lock Mode" width="100%" /></td>
    <td><img src="screenshots/screenshot_1.jpg" alt="GB Car Launcher Settings" width="100%" /></td>
  </tr>
</table>

---

## Key Features

- **GPS Analog Speedometer & Overspeed Alert**: Custom hardware-accelerated `Canvas` speedometer (`0–180 km/h`) with glowing red neon arc, digital speed readout, configurable speed limit (`LIMIT 80` pill + glow), and auto-pausing trip distance/duration timer.
- **Vertical Now Playing with Album Art**: Powered by `NotificationListenerService` + `MediaSessionManager` to display song title, artist, full-height rounded album artwork, live progress, and large Previous / Play-Pause / Next controls for any music app.
- **Fuel & Mileage Tracker**: Live remaining range (`km left`) that auto-subtracts GPS trip distance, `+ Fuel` quick-add popup (litres + odometer), and calculated `km/L` average.
- **PUC & Service Reminders**: Configurable expiry dates with automatic green/amber/red status badges within 15 days of expiry.
- **Top Status Bar**: Live 12-hour clock, date, Open-Meteo GPS weather (with 30-minute cache & manual fallback coordinates), GPS compass bearing, and car battery voltage (with automatic fallback to Brightness %, Trip km, or Free RAM MB on headunits).
- **Auto-Hide System Bar (Immersive Sticky Mode)**: Full-screen sticky immersive mode across all screens, plus a **Compact Top Bar** option for headunits with persistent MCU bars.
- **Light / Dark / Auto Theme**: Instant theme switching with sunset-aware Auto mode and high-contrast Light Mode for daytime glare.
- **Kids Lock Mode**: 1-tap lock overlay with an interactive Canvas-drawn smiling mini car mascot, touch-blocking protection, and a child-proof 3-second hold-to-unlock ring.
- **Hardware Volume & Mute Support**: Configurable Volume Control Mode (`Auto`, `Standard Android Audio`, or `Hardware Volume Keys`) for Chinese Android headunits.

---

## Installation & Permissions

1. Download the latest APK from [GitHub Releases](https://github.com/gyanbrowser/android-car-launcher/releases/latest) and install it on your Android car stereo.
2. **Location Permission**: Grant `Allow all the time` or `While using the app` for GPS speed, compass direction, trip tracking, and local weather.
3. **Notification Access**: Open **Settings → Notification Access** inside the launcher and enable **GB Car Launcher** so the Now Playing card can read media metadata and control playback.
4. **Default Home Launcher**: Open **Settings → Set as Default Home Launcher** and select **GB Car Launcher** as your Home app.

---

## Build Locally

```bash
./gradlew assembleDebug
```

The debug APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
