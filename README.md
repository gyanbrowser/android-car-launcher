<div align="center">
  <img src="app_icon.png" alt="GB Car Launcher" width="96" />
  <h1>GB Car Launcher</h1>
  <p><strong>A 279 KB native home screen for slow aftermarket Android car stereos (v1.5). Free. No ads, no accounts.</strong></p>

  <p>
    <a href="https://github.com/gyanbrowser/android-car-launcher/releases/latest">
      <img src="https://img.shields.io/badge/Download%20Latest%20APK-E5252A?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" />
    </a>
    &nbsp;
    <a href="#install">
      <img src="https://img.shields.io/badge/Install%20Guide-1E293B?style=for-the-badge" alt="Install Guide" />
    </a>
  </p>

  <p>
    <img src="https://img.shields.io/github/v/release/gyanbrowser/android-car-launcher?style=flat-square" alt="Latest Release" />
    <img src="https://img.shields.io/github/downloads/gyanbrowser/android-car-launcher/total?style=flat-square" alt="Total Downloads" />
    <img src="https://img.shields.io/badge/APK%20Size-279%20KB-22D3EE?style=flat-square" alt="APK Size 279 KB" />
    <img src="https://img.shields.io/badge/Pure%20Java%20%2B%20XML-Zero%20Libraries-ED8B00?style=flat-square" alt="Pure Java + XML" />
    <img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="MIT License" />
  </p>

  <img src="screenshots/screenshot_4.jpg" alt="GB Car Launcher Dark Mode" width="92%" />
</div>

<br />

Most aftermarket Android car stereos come with cluttered, laggy home screens and bloated widgets that eat RAM. **GB Car Launcher** is written in pure Java and XML with zero external libraries—keeping the APK under **300 KB** and memory usage ultra-low so it feels instant on 1280×720 headunits. And if you ever want your old home screen back, simply uninstalling it restores your original launcher.

<p align="center">
  <strong>On this page:</strong>
  <a href="#features">Features</a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#install">Install</a> ·
  <a href="#if-something-doesnt-work">If something doesn't work</a> ·
  <a href="#privacy">Privacy</a> ·
  <a href="#build-it-yourself">Build it yourself</a> ·
  <a href="#support">Support</a>
</p>

---

## Screenshots

<table>
  <tr>
    <td width="50%" align="center">
      <img src="screenshots/screenshot_4.jpg" alt="Dark Mode" width="100%" />
      <sub><strong>Dark Mode</strong> — Deep charcoal UI with glowing red speedometer arc</sub>
    </td>
    <td width="50%" align="center">
      <img src="screenshots/screenshot_3.jpg" alt="Light Mode" width="100%" />
      <sub><strong>High-Contrast Light Mode</strong> — Built for daytime windshield glare</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="screenshots/screenshot_2.jpg" alt="Kids Lock Mode" width="100%" />
      <sub><strong>Kids Lock Mode</strong> — Interactive mascot &amp; 3s hold-to-unlock</sub>
    </td>
    <td width="50%" align="center">
      <img src="screenshots/screenshot_1.jpg" alt="Headunit Settings" width="100%" />
      <sub><strong>Settings</strong> — Speed limit, fuel, dock shortcuts &amp; MCU volume mode</sub>
    </td>
  </tr>
</table>

---

## Features

| Feature | What it does |
| --- | --- |
| **Speedometer & Overspeed** | Custom `Canvas` `0–180 km/h` GPS dial with trailing neon arc, digital readout, `LIMIT 80` alert, and auto-pausing trip timer (`Xh Ym`). |
| **Smart Hybrid Map Panel (Optional)** | Swappable Left or Right panel (lazy-loaded so default mode uses zero extra RAM). Free keyless OpenStreetMap tiles (with Esri fallback), Dark/Light auto theme sync, fast GPS + Network + Passive location lock, live Google Maps Turn-by-Turn navigation banner, Recenter, and Google Maps shortcut. |
| **Now Playing** | Vertical album-art card with bottom gradient, progress bar, and large Previous / Play-Pause / Next buttons for Spotify, YouTube Music, Auxio, Metrolist, and BT audio. |
| **Chinese Headunit Volume Fix** | Dedicated `-`, large red `MUTE`, and `+` row with selectable **Auto**, **Standard Android Audio**, or **Hardware Volume Keys** mode + volume-restore on unmute. |
| **Day / Night Auto Theme** | 1-tap Dark, High-Contrast Light, and sunset-aware Auto mode synced across Home, Settings, and All Apps. |
| **Kids Lock** | 1-tap full-screen touch-blocking overlay with an interactive Canvas-drawn mini car mascot and a child-proof **Hold 3s to Unlock** ring. |
| **Auto-Hide System Bar** | Sticky immersive mode across all screens, plus a **Compact Top Bar** toggle for headunits with persistent MCU bars. |
| **Fuel & Mileage** | Tracks remaining range (`km left`), auto-subtracts GPS trip distance, logs refuels (`+ Fuel`), and calculates `km/L` average. |
| **PUC & Service** | Configurable expiry dates with automatic green, amber (within 15 days), and red (due/expired) status badges. |
| **Top Status Pill** | Live 12h clock, Open-Meteo GPS weather (30-min cache + manual lat/lon fallback), GPS compass, and car voltage (or Brightness % / Trip km / Free RAM). |

---

## Install

1. **Download the APK** from the [Latest Release](https://github.com/gyanbrowser/android-car-launcher/releases/latest) page.
2. **Install** the APK on your Android car stereo (allow installing unknown apps from your file manager or browser if prompted).
3. **Grant Permissions:**
   - **Location:** Allow for GPS speed, compass, trip tracking, and local weather.
   - **Notification Access:** Open **Settings → Notification Access** inside the launcher and enable **GB Car Launcher** so Now Playing can read song info and control playback.
   - **Default Home Launcher:** Open **Settings → Set as Default Home Launcher** and choose **GB Car Launcher**.

---

## If something doesn't work

### Android 13+ "Restricted settings" blocks Notification Access
On Android 13 and newer, sideloaded APKs show *"Restricted setting"* when you try to enable Notification Access:
1. Open Android **Settings → Apps → GB Car Launcher**.
2. Tap the **⋮** menu in the top-right corner and select **Allow restricted settings**.
3. Return to **Notification Access** and enable **GB Car Launcher**.

### Stubborn Chinese headunits (ADB fallback)
Some aftermarket headunit ROMs hide the Default Home or Notification Listener toggles. Connect via ADB (`adb connect <headunit-ip>:5555`) and run:

```bash
# Grant Notification Access for Now Playing
adb shell cmd notification allow_listener com.gyanbrowser.carlauncher/com.gyanbrowser.carlauncher.MediaNotificationListener

# Set GB Car Launcher as the default Home app
adb shell cmd package set-home-activity com.gyanbrowser.carlauncher/.MainActivity
```

### Volume / Mute buttons don't change headunit volume
Open **Settings → Volume Control Mode** inside GB Car Launcher and switch between:
- **Auto (Standard + Hardware Key)** *(default)*
- **Standard Android Audio**
- **Hardware Volume Keys**

> **Note:** On some Chinese headunits, built-in **FM Radio** and **AUX** apps route audio directly through the MCU chip and bypass Android's `STREAM_MUSIC` mixer.

### How to revert to your original launcher
Simply uninstall **GB Car Launcher** from Android **Settings → Apps**—your stock car launcher will immediately take over again.

---

## Privacy

GB Car Launcher has **zero ads, zero analytics, zero accounts, and zero background tracking**. GPS and Notification Access are processed locally on your device, and coordinates are only sent to [Open-Meteo](https://open-meteo.com/) when fetching weather. Read the full plain-English [PRIVACY.md](PRIVACY.md).

---

## Build it yourself

**Requirements:**
- JDK 17+
- Android SDK (`compileSdk 36`, `minSdk 26`, `targetSdk 34`)

```bash
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk

./gradlew assembleRelease
# Output: app/build/outputs/apk/release/app-release-unsigned.apk
```

---

## Credits & Disclaimer

- Weather data powered by [Open-Meteo.com](https://open-meteo.com/).
- Map tiles powered by OpenStreetMap contributors (with Esri World Street Map fallback).
- **Safety Disclaimer:** GPS speed and mileage estimates are for informational convenience only and may lag or vary depending on satellite reception. Always obey local traffic laws and keep your eyes on the road.

---

## Support

<p>
  <a href="https://kulhad.co/gyanbrowser">
    <img src="https://img.shields.io/badge/Support%20on-Kulhad-F59E0B?style=for-the-badge&logo=buymeacoffee&logoColor=white" alt="Support on Kulhad" />
  </a>
</p>

- **YouTube:** Subscribe to [Gyan Browser (@gyanbrowseryt)](https://youtube.com/@gyanbrowseryt) for setup walkthroughs, headunit tests, and updates.
- **Feedback & Bugs:** Found a bug or quirk on your headunit? Star the repo and [open an Issue](https://github.com/gyanbrowser/android-car-launcher/issues) with your **headunit model** and **Android version**.
