# Sujud: Google Play listing

Copy these into Play Console. The character counts are within Google's limits.

## Main store listing

| Field | Value |
|---|---|
| App name (30 max) | Sujud: Prayer Times & Qibla |
| Short description (80 max) | Prayer times for wherever you are. Offline, private, and nothing extra. |
| App icon | `Graphics/icon-512.png` (512 × 512) |
| Feature graphic | `Graphics/feature-graphic.png` (1024 × 500) |

**Full description**

> Prayer times for where you are, and nothing else.
>
> Sujud shows today's six times (Fajr, Sunrise, Dhuhr, Asr, Maghrib and Isha) with a countdown to the next prayer.
>
> • Use your current location, or choose any place on the map.
> • Every time is calculated on your device, even offline.
> • No accounts, ads, or tracking. Your location stays on your devices.
> • A notification at each prayer time, with each prayer on its own channel so you choose which ones alert you.
> • Home screen widgets with a live countdown, in sizes from small to large.
> • Tap a prayer to follow its countdown in the status bar and on the lock screen.
> • Qibla compass on devices with a compass.
> • A Wear OS app with a tile and watch face complications.
> • Material You colours and the latest Material design, on Android 7.0 and later.
> • Follows your device's language and 12- or 24-hour time.
>
> To choose a calculation method, open Settings in Sujud. Muslim World League is the default. ISNA, Egypt, Makkah (Umm al-Qura), Karachi, Tehran, Jafari, France, Russia and Singapore are also available, each with Standard or Hanafi Asr.

## Store settings

| Field | Value |
|---|---|
| App or game | App |
| Category | Lifestyle |
| Tags | Lifestyle, Reference |
| Email | omar@omarconsultancy.com |
| Website | https://github.com/Microzello/sujud-android |

## App content

| Section | Answer |
|---|---|
| Privacy policy | https://github.com/Microzello/sujud-android/blob/master/PlayStore/PrivacyPolicy.md |
| App access | All functionality is available without special access |
| Ads | No, the app does not contain ads |
| Content rating | Category "All other app types". Answer "No" to every question. The result is Everyone / PEGI 3 |
| Target audience | 13–15, 16–17 and 18+. Including under-13s puts the app under the Families policy, which the Maps SDK isn't certified for |
| News app | No |
| Government app | No |
| Financial features | My app doesn't provide any financial features |
| Health | My app does not have any health features |

## Data safety

Sujud itself collects nothing. The only data that leaves the device is what the Google Maps SDK collects while the map is open ([Google's disclosure](https://developers.google.com/maps/documentation/android-sdk/play-data-disclosure)).

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | Yes |
| Is all of the user data collected by your app encrypted in transit? | Yes |
| Do you provide a way for users to request that their data is deleted? | No |

Declare these data types as **collected, not shared, processed not ephemerally, required, for Analytics**:

- App activity › App interactions
- App info and performance › Crash logs
- App info and performance › Diagnostics
- Device or other IDs

Location isn't declared. It's used on the device and synced only to the user's own watch, and neither counts as collection.

## Release

1. Create an upload key once and keep it safe. Play App Signing holds the app signing key.

   ```
   keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
   ```

2. Put `upload.jks` in the project root and create `keystore.properties` next to it (both are ignored by git):

   ```
   storeFile=upload.jks
   storePassword=...
   keyAlias=upload
   keyPassword=...
   ```

3. Raise `sujud.versionCode` (and `sujud.versionName`) in `gradle.properties` for every release. The watch's version code is the phone's plus 1,000,000, so the two bundles never collide.

4. Build both bundles:

   ```
   ./gradlew :app:bundleRelease :wear:bundleRelease
   ```

5. Upload `app/build/outputs/bundle/release/app-release.aab` to the phone track. In **Test and release › Advanced settings › Form factors**, add **Wear OS**, then upload `wear/build/outputs/bundle/release/wear-release.aab` to the Wear OS track. Wear OS releases are reviewed separately and need the Wear screenshots below.

6. After the first upload, copy the **App signing key certificate** SHA-1 from **Test and release › App integrity**, and add it with `com.omarahmed.sujud` to the Maps API key's Android app restrictions in Google Cloud, or the map stays blank in Play installs.

## Screenshots

These are in `Screenshots/`, as RGB PNGs at sizes Play accepts:

- Phone (1344 × 2688, 2:1, the most Play allows): `Phone - 1 Dark`, `Phone - 2 Light`, `Phone - 3 Qibla`, `Phone - 4 Map`, `Phone - 5 Widgets`, `Phone - 6 Settings`
- Wear OS (480 × 480): `Watch - 1 Prayer Times`, `Watch - 2 Qibla`, `Watch - 3 Tile`

`Phone - 5 Widgets` shows the Next Prayer and Prayer Times widgets, with a Maghrib countdown running as a Live Update in the status bar.
