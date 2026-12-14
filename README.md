# Sujud for Android

Prayer times for where you are, and nothing else. For Android phones and Wear OS. Every time is calculated on the device, offline, with a Kotlin port of [praytime.js](https://praytimes.org/docs/calculation).

## Modules

- `core`: the prayer time engine, Qibla, formatting, preferences, location and compass, shared by both apps
- `app`: the phone app, widgets, prayer alerts and the countdown Live Update (Android 7.0 and later)
- `wear`: the Wear OS app, tile and complications (Wear OS 3 and later)

## Setup

The location map uses the Google Maps SDK. Add a Maps SDK for Android key to `local.properties`:

```
MAPS_API_KEY=your-key
```

Without it the map has no tiles, but the current location button still works.

## Commands

```
./gradlew :app:installDebug
./gradlew :wear:installDebug
./gradlew :core:testDebugUnitTest
./gradlew lintDebug
./gradlew :app:bundleRelease :wear:bundleRelease
```

Release builds are signed with the upload key named in `keystore.properties`. [PlayStore/Listing.md](PlayStore/Listing.md) has the setup, the listing text and the release steps.

The phone and watch apps share the application ID `com.omarahmed.sujud`, which the Wearable Data Layer needs to sync settings and location from the phone to the watch.

## Dependencies

Android Studio with JDK 25, Android SDK 37.1, Jetpack Compose with Material 3 Expressive, Glance, Compose for Wear OS, Wear Tiles, Google Play services (location, wearable) and Maps Compose.

## License

MIT, see [LICENSE](LICENSE). The prayer time calculations are ported from praytime.js, also MIT, see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
