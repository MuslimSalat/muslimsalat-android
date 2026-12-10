# MuslimSalat for Android

Prayer times, adhan alerts and Qibla for Android phones, tablets and Chromebooks. It uses your local mosque's timetable by default, keeps times offline and plays the full adhan even when the app is closed.

Part of [MuslimSalat](https://muslimsalat.com). Built with Kotlin, Jetpack Compose and Material 3.

**[Get it on Google Play](https://play.google.com/store/apps/details?id=com.muslimsalat.app)**

| | | | |
|:-:|:-:|:-:|:-:|
| <img src="docs/play/graphics/phone/1-today.png" width="190" alt="Today"> | <img src="docs/play/graphics/phone/2-qibla.png" width="190" alt="Qibla"> | <img src="docs/play/graphics/phone/4-alerts.png" width="190" alt="Alerts"> | <img src="docs/play/graphics/phone/3-settings.png" width="190" alt="Settings"> |

| | |
|:-:|:-:|
| <img src="docs/play/graphics/tablet/1-today.png" width="400" alt="Tablet"> | <img src="docs/play/graphics/chromebook/1-today.png" width="400" alt="Chromebook"> |

## Features

- **Today** with a live countdown to the next prayer, Hijri date, Jumu'ah on Fridays and a month view
- **Alerts** for each prayer: adhan, chime, vibrate, silent or off, plus an optional reminder 5 to 30 minutes before. A separate Fajr adhan, optional full screen over the lock screen, and Do Not Disturb respected unless you allow it
- **Ramadan mode** that switches on by itself from the Hijri date: Suhoor, Imsak and Iftar
- **Local mosque times** by default, or any calculation method you choose
- **Qibla** on an astrolabe dial, with turn guidance and a short vibration when you face the Kaaba
- **Home screen widgets** with the astrolabe clock that change shape as you resize them
- **Share** a day or a month as a link to the MuslimSalat website
- **Tablets and Chromebooks**: side rail, two panes, resizable windows, keyboard and mouse
- **Works offline**, on Android 8.0 and newer, with no account, ads or analytics, in 39 languages (right-to-left included)

## Getting started

### Requirements

- Android Studio (recent version) with Android SDK 36
- JDK 17 or newer
- An emulator or device with Android 8.0 or newer (API 26)

### Build and run

```bash
git clone https://github.com/MuslimSalat/muslimsalat-android.git
cd muslimsalat-android
./gradlew :app:installDebug
```

Or open the folder in Android Studio and run the `app` configuration.

To test against a local server from the emulator, add `-PapiBase=http://10.0.2.2:8080`. Debug builds allow plain HTTP to that address only.

### Run the tests

```bash
./gradlew :app:testDebugUnitTest
```

The instrumented tests (screens, first run, adhan service, alarm clock) need an emulator or device:

```bash
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.muslimsalat.app.test/androidx.test.runner.AndroidJUnitRunner
```

Release builds are signed by the maintainers. Without a signing key the release build is simply unsigned, so you never need one to build or contribute.

## Project structure

```
app/src/main/java/com/muslimsalat/app/
  core/      Plain Kotlin: API parsing, scheduling, alert rules, Ramadan, Qibla, updates, share links
  data/      HTTP, repository and the month cache
  alarm/     Exact alarms, adhan service, notifications, refresh worker
  ui/        Compose screens
  widget/    Home screen widgets (RemoteViews)
  store/     Google Play tips and in-app updates
  device/    Location and compass
app/src/test/         Unit tests, with saved API answers in resources/
app/src/androidTest/  Instrumented tests
design/    Sources for the design boards in docs/design
docs/      Alarm and Play policy notes, Play listing material and screenshots, font licenses
tools/     translations.py, which copies the website's translations into the app
```

## How it works

Prayer times come from the [MuslimSalat](https://muslimsalat.com) API. The app caches the current month, fetches the next one ahead, and schedules exact alarms from the cache. Alarms are set again after a restart, a time or time zone change and an app update, so alerts keep working offline.

A few rules worth knowing before you change anything:

- **Local mosque first.** Don't send a `method` or `asr` value unless the user picked one, and never store `prayer_method_id` and send it back. Without them, the API uses the local mosque's own timetable, and the app shows its name ("Times: Regent's Park Mosque").
- **Times are local to the place**, not the phone's time zone. Automatic location sends `lat,lng` to 4 decimals. There is no background location, so a move is noticed when the app is used.
- **Exact alarms.** The full adhan needs "Alarms & reminders" (`SCHEDULE_EXACT_ALARM`). Without it the app falls back to an inexact notification with a short takbir. The adhan plays from a `mediaPlayback` foreground service started by the alarm, never from `BOOT_COMPLETED`. See [`docs/alarm-policy.md`](docs/alarm-policy.md).
- **Imsak can equal Fajr** (London, for example). Then there is one row and one alert. In Ramadan, Iftar is the Maghrib adhan, sounded once.
- **Updates and notices** come from `/api/apps.json`: one banner at a time, "update available" once per version, "please update" below the minimum version (never blocking times or alerts), and server notices shown once. Google Play In-App Updates installs only when the user taps, never during an adhan.
- **Support tips** are optional Google Play purchases in Settings > About. They unlock nothing, and the section hides itself if Play offers no products. `SUPPORT_ENABLED` in `app/build.gradle.kts` turns them off.
- **The API key** in `app/src/main/java/com/muslimsalat/app/Config.kt` identifies this app. It isn't a secret. If you publish your own build, please ask for your own key at info@muslimsalat.com.
- **API quirks** (handled in `core/ApiParser.kt`): dates come unpadded (`2026-12-6`), times look like `6:05 am`, and an unknown place returns HTTP 200 with `status_valid: 0`.

There is also a testers-only build flag, `-Pglasses`, for the Meta glasses companion. It needs the [Meta glasses](https://github.com/MuslimSalat/muslimsalat-meta-glasses) project checked out as a sibling folder named `meta-glasses`. Normal builds compile the empty stub in `app/src/noglasses` instead.

## Contributing

Contributions are welcome: bug reports, fixes, translations and new features.

1. Open an issue first for anything bigger than a small fix, so we can agree on the approach.
2. Keep pull requests focused on one change.
3. Run `./gradlew :app:testDebugUnitTest` before you push, and check the change on a phone and on a tablet or resized window.

Translations reuse the website's words where they fit. Strings without a translation fall back to English.

## Design

The original design boards are in [`docs/design`](docs/design). They are mockups with sample times, and the shipped app differs in small ways. To regenerate them, run `python3 design/gen.py` and then `python3 design/export.py` (needs Google Chrome).

<details>
<summary>Show the design boards</summary>

**First run**<br>
<img src="docs/design/First1Welcome.png" width="190" alt="Welcome"> <img src="docs/design/First2Location.png" width="190" alt="Location"> <img src="docs/design/First3Alerts.png" width="190" alt="Alerts"> <img src="docs/design/First4Done.png" width="190" alt="Done">

**Today, Ramadan and adhan**<br>
<img src="docs/design/Main.png" width="190" alt="Today"> <img src="docs/design/TodayLight.png" width="190" alt="Today, light"> <img src="docs/design/Ramadan.png" width="190" alt="Ramadan"> <img src="docs/design/AdhanFull.png" width="190" alt="Adhan"> <img src="docs/design/AdhanIftar.png" width="190" alt="Iftar adhan">

**Notifications**<br>
<img src="docs/design/Notifications.png" width="190" alt="Notifications"> <img src="docs/design/NotificationsRamadan.png" width="190" alt="Ramadan notifications">

**Qibla and location**<br>
<img src="docs/design/Qibla.png" width="190" alt="Qibla"> <img src="docs/design/QiblaFacing.png" width="190" alt="Facing the Qibla"> <img src="docs/design/QiblaCalibrate.png" width="190" alt="Calibrate"> <img src="docs/design/Search.png" width="190" alt="Search"> <img src="docs/design/SearchNotFound.png" width="190" alt="Place not found">

**Settings** (the last board shows a travel option that wasn't built)<br>
<img src="docs/design/Settings.png" width="190" alt="Settings"> <img src="docs/design/Method.png" width="190" alt="Method"> <img src="docs/design/MethodChosen.png" width="190" alt="Method chosen"> <img src="docs/design/Alerts.png" width="190" alt="Alerts"> <img src="docs/design/AlertSheet.png" width="190" alt="Alert sheet"> <img src="docs/design/RamadanSettings.png" width="190" alt="Ramadan settings"> <img src="docs/design/DisplaySettings.png" width="190" alt="Display settings"> <img src="docs/design/LocationTravel.png" width="190" alt="Travel option">

**Offline, errors and permissions**<br>
<img src="docs/design/StateOffline.png" width="190" alt="Offline"> <img src="docs/design/StatePermissions.png" width="190" alt="Permissions"> <img src="docs/design/StateError.png" width="190" alt="Error"> <img src="docs/design/StateLoading.png" width="190" alt="Loading">

**Updates and notices**<br>
<img src="docs/design/UpdateAvailable.png" width="190" alt="Update available"> <img src="docs/design/UpdateFlexible.png" width="190" alt="Flexible update"> <img src="docs/design/UpdateDownloading.png" width="190" alt="Downloading"> <img src="docs/design/UpdateReady.png" width="190" alt="Update ready"> <img src="docs/design/UpdateRequired.png" width="190" alt="Update required"> <img src="docs/design/UpdateImmediate.png" width="190" alt="Immediate update"> <img src="docs/design/Notice.png" width="190" alt="Notice"> <img src="docs/design/TabletUpdate.png" width="190" alt="Update on a tablet">

**About and support**<br>
<img src="docs/design/About.png" width="190" alt="About"> <img src="docs/design/Support.png" width="190" alt="Support"> <img src="docs/design/SupportThanks.png" width="190" alt="Thanks"> <img src="docs/design/SupportPending.png" width="190" alt="Pending">

**Widgets** (the astrolabe widgets, then the first design they replaced)<br>
<img src="docs/design/WidgetsAstrolabe.png" width="640" alt="Astrolabe widgets"><br>
<img src="docs/design/Widgets.png" width="640" alt="Widgets, first design">

**Tablet, Chromebook and resized windows**<br>
<img src="docs/design/TabletToday.png" width="400" alt="Tablet today"> <img src="docs/design/TabletSettings.png" width="400" alt="Tablet settings"> <img src="docs/design/Chromebook.png" width="400" alt="Chromebook"> <img src="docs/design/ChromebookQibla.png" width="400" alt="Chromebook Qibla"> <img src="docs/design/WindowMedium.png" width="240" alt="Medium window"> <img src="docs/design/WindowSmall.png" width="240" alt="Small window">

**Feature board**<br>
<img src="docs/design/Features.png" width="820" alt="Features">

</details>

## MuslimSalat apps

**Android** · [iPhone and iPad](https://github.com/MuslimSalat/muslimsalat-ios) · [Apple Watch](https://github.com/MuslimSalat/muslimsalat-apple-watch) · [Wear OS](https://github.com/MuslimSalat/muslimsalat-wear-os) · [Mac](https://github.com/MuslimSalat/muslimsalat-macos) · [Windows](https://github.com/MuslimSalat/muslimsalat-windows) · [ChromeOS](https://github.com/MuslimSalat/muslimsalat-chromeos) · [Vision Pro](https://github.com/MuslimSalat/muslimsalat-vision-pro) · [Meta Quest](https://github.com/MuslimSalat/muslimsalat-quest) · [Meta glasses](https://github.com/MuslimSalat/muslimsalat-meta-glasses) · [WordPress](https://github.com/MuslimSalat/muslimsalat-wordpress)

## License

The code is licensed under [Apache 2.0](LICENSE). The fonts (Amiri, Fraunces, Inter) are under the SIL Open Font License, see [`docs/licenses/`](docs/licenses). The adhan recordings aren't covered by the Apache license.

The MuslimSalat name and logo aren't covered by the license either. Please use a different name for your own builds.
