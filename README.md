# AirGrid · Pitlane

Native Android home-screen widgets built with Kotlin, Jetpack Compose, Material 3 and Jetpack Glance.

## Included widgets

- **AQI · Delhi NCR:** Delhi, Gurugram and Faridabad, adapting between compact city rows and wider city tiles.
- **AQI · Source comparison:** a larger view of provider and pollutant readings.
- **F1 · Next race:** race countdown, venue and available weekend sessions.
- **F1 · Season calendar:** upcoming rounds, venues and race-weekend dates.

## Shape and responsive layout

The launcher-owned widget outline uses the system widget radius on Android 12+ and a fallback radius on older versions. Shape variation is applied to nested content: rounded tiles for information groups, pills and ovals for values and dates, and circles for small indicators. Compact layouts favour a list or compact countdown; wider and taller sizes expose city tiles, comparison details and session pills.

Each Glance widget uses `SizeMode.Exact` and reads `LocalSize` to adapt to the actual launcher size. Provider metadata XML sets the permitted resize range; it does not define the visual layout.

## Architecture

- `widget/WidgetTokens.kt`: shared colours, surfaces and shape modifiers.
- `widget/WidgetCatalog.kt`: the single catalogue used by the app screen to show each widget and its supported size/layout permutations.
- `widget/WidgetRegistry.kt`: central update registry for installed Glance widgets.
- `widget/Widgets.kt`: AQI and F1 widget layouts and shared Glance primitives.
- `data/`: AQI and F1 retrieval and local caching.
- `security/SecretStore.kt`: AES/GCM encryption using a key held by Android Keystore.
- `worker/RefreshWorker.kt`: periodic and user-triggered data refresh.

### Adding another widget

1. Add its data model/repository under `data/` if needed.
2. Add a `GlanceAppWidget` implementation using the shared tokens and `LocalSize` breakpoints.
3. Add a `WidgetDefinition` to `WidgetCatalog.definitions`.
4. Add its receiver and AppWidgetProvider metadata XML, then register the receiver in `AndroidManifest.xml`.
5. Register the widget in `WidgetRegistry.updateAll()` and add any data refresh work to `RefreshWorker`.

## Data sources

The setup screen accepts user-owned IQAir, WAQI and OpenAQ credentials. Open-Meteo supplies a separate model-based US AQI value without an API key for non-commercial use. Credentials are encrypted on-device; no API tokens are committed.

- IQAir `aqius` is displayed as US AQI.
- Open-Meteo `us_aqi` is a separate model-based US AQI value.
- WAQI's published `aqi` is displayed with provider attribution.
- OpenAQ PM2.5 is displayed as concentration in µg/m³, not as an AQI score.

The app does not call official government AQI portals. Third-party providers may still relay readings originating from government-operated monitoring stations.

## Formula 1 schedule

Race and session dates are fetched from the community-maintained Jolpica F1 API and converted to the device's local timezone. Live timing and classification are not included.

## Build

The GitHub Actions workflow builds a debug APK on every push to `main` and on manual workflow dispatch. It uses JDK 17, Android SDK 36 and Gradle 8.13. The generated APK is published as the `airgrid-pitlane-debug` workflow artifact.

For local development, open the repository root in Android Studio with JDK 17 and Android SDK 36, or run:

```sh
gradle :app:assembleDebug
```

Minimum supported Android version: Android 8.0 (API 26).

## Verification notes

Provider availability depends on coverage, account access and the latest station measurements. Missing data remains unavailable rather than being replaced by a guessed value. OpenAQ readings are PM2.5 concentrations and may have different timestamps from AQI readings.
