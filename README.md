# Widgets: AirGrid + Pitlane

Native Android home-screen widgets written in Kotlin with Jetpack Glance and a Material 3-inspired visual system.

## Widget families

- **Air quality:** Delhi, Gurugram and Faridabad, with provider and model readings clearly attributed.
- **F1:** next-race countdown and season calendar.

Widget content is implemented in Kotlin using Jetpack Glance. Android XML resources are used only for required AppWidgetProvider metadata, not for visual layouts.

## Build

A push to `main` or a manual workflow dispatch builds a debug APK using JDK 17, Android SDK 36 and Gradle 8.13. The APK is published as a GitHub Actions artifact named `airgrid-pitlane-debug`.

The complete Android project is stored in `AirGridPitlane-source.tar.gz`. Extract it, then run:

```sh
cd AirGridPitlane
gradle assembleDebug
```

## Data and privacy

Provider credentials are configured on-device and should never be committed. AQI provider values retain their provider attribution; OpenAQ PM2.5 concentration is not mislabeled as an AQI score.
