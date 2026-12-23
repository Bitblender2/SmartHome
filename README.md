# SmartHome

A small smart-home app for Android, built with Kotlin and Jetpack Compose (Material 3 Expressive).

## Features
- Home screen with a live weather card (temperature, condition, humidity, feels-like, air quality) from [Open-Meteo](https://open-meteo.com) — no API key needed. Uses your location if you allow it, with a default location otherwise. Shimmer skeleton while loading.
- Room and Devices views with working switches and live "devices on" counts.
- Smart Light screen with a draggable circular intensity dial, wattage chips, and modes.
- Notifications screen (sample data) with unread state.
- Floating, translucent bottom navigation where the active tab expands to show its label.
- Material 3 Expressive theme and motion, haptic feedback on controls, adaptive app icon, and a splash screen.

Device data and notifications are sample data; nothing controls real hardware.

## Build
Requires JDK 17+ and the Android SDK.

```sh
./gradlew :app:installDebug      # debug build onto a connected device/emulator
./gradlew :app:assembleRelease   # shrunk release APK
```

The release build is signed only if a `keystore.properties` file exists in the project root:

```properties
storeFile=release.keystore
storePassword=...
keyAlias=...
keyPassword=...
```

Without it, `assembleRelease` produces an unsigned APK. Keep your keystore out of version control (it is git-ignored here).
