<div align="center">

# 🔇 MuteMap

**Silence where it matters.**

A smart location-based sound controller for Android — your phone goes silent at the mosque, vibrates at the office, and rings again when you leave. Automatically.

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![Version](https://img.shields.io/badge/version-1.0-blue)
![Signing](https://img.shields.io/badge/APK-release--signed-success)

</div>

---

## 📥 Download

Get the latest APK from the [Releases page](../../releases/latest) and install it on your Android phone (Android 8.0+).

Every release is **release-signed with the same key** and carries a higher `versionCode`, so a new version installs cleanly **over** the previous one — no uninstall, no lost places or settings.

## ✨ Features

| Feature | What it does |
|---|---|
| 📍 **Geofenced places** | Save places with a radius (50–1000 m) on an OpenStreetMap picker; Android geofencing detects entry/exit in the background |
| 🔕 **Sound profiles** | Each place applies **Silent**, **Vibrate**, or **Normal** — with priority resolution when zones overlap |
| 🕌 **Smart categories** | Mosque, School, College, University, Office, Hospital, Library, Cinema, Meeting Room, Custom — each with a suggested sound mode |
| ↩️ **Auto-restore** | Leaving a zone restores your previous ringer mode; state survives reboot and app updates |
| 📊 **Dashboard** | Live status, active zone, GPS/DND readiness, quick actions, and recent sound activity history |
| 🔐 **Permission guide** | Step-by-step setup for background location, Do Not Disturb access, notifications, and battery optimization |
| 🌙 **Themes** | System, dark, and light themes with Space Grotesk / Plus Jakarta Sans / JetBrains Mono typography |
| 🔔 **Entry/exit notifications** | Optional alerts whenever a profile is applied or restored |

## 🧭 How it works

1. Add a place on the map and choose its radius and sound mode.
2. Grant background location + Do Not Disturb access (the app guides you).
3. Walk in — MuteMap applies the profile. Walk out — your previous mode comes back.

Geofences are re-registered automatically after reboot (`BootCompletedReceiver`) and after app updates, and an engine with mutex-guarded state handling resolves overlapping zones by priority (Silent > Vibrate > Normal).

## 🛠 Tech stack

- **Kotlin** + **Jetpack Compose** (Material 3), Navigation Compose
- **Room** for places, active zones, and sound-event history; **DataStore** for settings
- **Google Play Services Location** geofencing + fused location
- **osmdroid** (OpenStreetMap) map picker — no Google Maps API key needed
- Coroutines, ViewModel, Robolectric + JUnit tests (including geofence engine tests)

## 🔨 Build from source

Requirements: JDK 17, Android SDK 36.1 / build-tools 36.0.0.

```bash
./gradlew :app:assembleRelease
```

Release signing reads these environment variables:

| Variable | Meaning |
|---|---|
| `KEYSTORE_PATH` | Path to the upload keystore (`.jks`) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password (alias: `upload`) |
| `VERSION_CODE` | Optional; defaults to `1`. CI sets it to `run_number + 100` |

CI (GitHub Actions) builds a release-signed APK on every push to `main`, uploads it as an artifact, and publishes a GitHub Release. The keystore is supplied through the `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` repository secrets — it is never committed to the repo.

## 🔏 Signing & install notes

- APKs are **release-signed** (not debug), always with the same key, so updates install over previous versions.
- Keep the keystore and its password backed up: if they are lost, future builds cannot update an installed copy and users would have to uninstall first.
- Installing any APK from outside the Play Store can still trigger an Android sideload / Play Protect prompt — that is an Android platform behavior for non-Play installs and cannot be removed by signing alone. Release signing does remove the "debug build" class of warnings and guarantees update compatibility.

## 🔑 Permissions

| Permission | Why |
|---|---|
| Fine/coarse + background location | Geofence entry/exit detection |
| Do Not Disturb access (`ACCESS_NOTIFICATION_POLICY`) | Switching ringer modes |
| Notifications | Entry/exit alerts (Android 13+) |
| Boot completed | Re-registering geofences after reboot |
| Internet | OpenStreetMap tiles |

---

<div align="center">

Made with Kotlin + Jetpack Compose · Android 8.0+ · `com.aistudio.mutemap.q7k9xp`

</div>
