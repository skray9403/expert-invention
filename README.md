# Widgets · AirGrid + Pitlane

Native Android home-screen widgets built with Kotlin, Jetpack Compose, Material 3 and Jetpack Glance.

## Widget families

- AQI for Delhi, Gurugram and Faridabad.
- AQI source comparison.
- Formula 1 next-race countdown.
- Formula 1 season calendar.

See the application source and setup instructions in this repository. API credentials are entered on-device and encrypted using Android Keystore; no provider keys are committed.

## Build

GitHub Actions builds a debug APK on pushes to `main`. The APK is uploaded as a workflow artifact.

For local development, use JDK 17, Android SDK 36 and Gradle 8.13:

```sh
gradle assembleDebug
```

The Android launcher widget provider declarations live in `app/src/main/res/xml`. Visual widget layouts are implemented in Kotlin using Jetpack Glance, not XML layout files.
