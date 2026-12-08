# MuslimSalat for Android

Phones, tablets and Chromebooks. Package `com.muslimsalat.app`. Follows `../SPEC.md`.

**Status (6 December 2026): design approved; app built and tested on phone and tablet emulators; Play package drafted, nothing submitted.**

- Design canvas: https://claude.ai/artifact/JQAcnFeruasXTrHBdbW9Li
- Canvas sources: `design/` (`python3 design/gen.py` rebuilds the boards, `python3 design/export.py` renders `docs/design/`)
- Alarm and Play policy research: `docs/alarm-policy.md`
- Play listing, Data safety answers, declarations, privacy policy draft and release steps: `docs/play/`
- Build and tests: see "Build and test" below

## Build and test

Kotlin 2.2, Jetpack Compose, Material 3 themed to the spec's palette. minSdk 26, targetSdk 36, package `com.muslimsalat.app`.

```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew :app:testDebugUnitTest            # 42 unit tests
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.muslimsalat.app.test/androidx.test.runner.AndroidJUnitRunner   # 15 UI and device tests
```

Against a local server: `-PapiBase=http://10.0.2.2:8080`. A signed release uses the user's existing upload key through `~/.globalquran-signing/keystore.properties` (see `docs/play/release.md`); without it the release build is unsigned.

### Checked on 6 December 2026
- Unit tests (parsing, time zones, scheduling, Ramadan detection, Iftar = Maghrib de-duplication, updates, Qibla, alert decisions): all pass.
- Instrumented tests on an Android 15 phone emulator: all 15 pass (screens, first run, Ramadan, support shown or hidden, no-compass bearing, adhan service and Stop, alarm clock, number keys).
- Run by hand on phone and 10-inch tablet emulators against the live API: first run, Today, Qibla (119 degrees for London), Settings, Alerts; with "Alarms & reminders" allowed the next adhan was registered as an exact alarm.
- Release build (shrunk with R8, signed with a local debug key for the test): lint passes; it starts and loads the live method list on the phone emulator with no crash.
- **Not yet checked:** a real device (compass, sound, battery saving, Doze), Play Billing and In-App Updates (need Play), the resizable window and a long Ramadan run.

### Differences from the approved design (small, for the record)
- An "alerts can't appear" banner when notifications are off (not drawn).
- Saved places are removed by long-press.
- The adhan option says "3 min 23 s" (the recording's leading silence is trimmed; the design said 3:33).
- First run ends with "Your next prayer is ...".
- Only the strings shared with the website are translated (about 50 of 340); the other screens read in English until translated.

### Added after the first release (7 December 2026, user request)
- **Astrolabe widgets, always dark.** The user asked for the widgets to look like the Vision Pro astrolabe clock, in the dark brand theme, with no empty areas. This replaces the widget design approved on 6 December. Widgets are night navy whatever the phone's theme. Each leads with the 24-hour astrolabe (`widget/AstrolabeArt.kt`, artwork from `apps/vision-pro`), and a resized widget changes shape instead of stretching: clock only (down to one cell), clock beside the five times, clock above them, or a one-line bar. They are plain `RemoteViews` (Glance was removed: its layouts could not hold this). The countdown ticks by itself; the sun on the dial moves at each prayer and about every 30 minutes.
- **Real widget-picker previews.** Each widget declares `android:previewLayout` (Android 12 and later) with sample data (London, Maghrib, 1:13:48), so the picker shows the widget itself, not the app icon. Android 8 to 11 get a picture of each widget (`android:previewImage`).
- **Month view.** A calendar icon in the Today header opens the days from today (current month plus the next, as cached): Fajr, Dhuhr, Asr, Maghrib, Isha (and Sunrise on wide screens), today highlighted, Ramadan day numbers shown. Previous/next month arrows.
- **Share.** A share icon in the Today header and in the Month title bar. It sends a short text plus the website's own link for the user's place, so WhatsApp and others build the preview: `https://muslimsalat.com/{place}?d=YYYY-MM-DD` for a day, `...&view=calendar#month` for a month, `/{place}/ramadan?d=...` when the month has Ramadan days. `method` and `asr` are added only when the user chose them. See `core/Share.kt`.

## Approved design

### 6 December 2026 (first approval)

Approved by the user in the Android session with the words "Approve as recommended". Canvas: https://claude.ai/artifact/JQAcnFeruasXTrHBdbW9Li (version `1796521271-d4c5`).

#### Decisions

| Question | Answer |
|---|---|
| Package name | `com.muslimsalat.app`, shared with the Wear OS app |
| Exact alarms | `SCHEDULE_EXACT_ALARM` (the user switches "Alarms & reminders" on). If refused: notification with a short takbir, possibly late |
| Full screen on the lock screen | Ask the user; fall back to a heads-up notification |
| Imsak equal to Fajr (e.g. London) | One row and one alert (Fajr); no separate Imsak alert. SPEC section 3 does not say this yet |
| Fajr adhan recording | Done 6 Dec 2026: `res/raw/adhan_fajr.mp3` (copied from `apps/shared/audio/adhan-fajr.mp3`, 242 s, plays in full for Fajr only; every other prayer keeps `adhan.mp3`). Provenance and permission are recorded in `apps/shared/audio/README.md`; keep them out of app and store text |
| Following a traveller while the app is closed | Not in 1.0: no background location. The place is checked when the app is used. Board `LocationTravel` shows the option that was left out |
| Support | In-app purchase tips through Google Play (user's decision, SPEC section 8) |
| Local mosque matching, updates | As SPEC sections 2, 4 and 7 |

#### Feature list as approved

**Every day**
- Today's times, Hijri date, next prayer with a live countdown
- Current prayer in gold, past prayers dimmed, "Jumu'ah" on Friday
- Place from the device or city search; saved places
- Your local mosque's timetable by default, shown as "Times: ..."; method and Asr replace it only if you choose
- A move of about 5 km or into another city brings that place's mosque
- Works offline: month cached, next month and Ramadan fetched ahead
- System, light and dark; 12 or 24-hour; follows the system language, right-to-left included

**Qibla**
- The website's astrolabe dial, live from the rotation sensor, corrected to true north
- Turn left or right guidance, glow and short vibration when facing
- Low-accuracy warning; bearing and distance on devices with no compass

**Alerts**
- Per prayer: Adhan, Chime, Vibrate, Silent or Off; set all at once
- Optional reminder 5 to 30 minutes before
- Full adhan keeps playing with the app closed; Stop on the notification, any tap, or a volume key
- Optional full screen over the lock screen
- Silent mode and Do Not Disturb honoured unless you allow break-through
- Separate Android categories for each alert type
- Rescheduled after restart, time or time-zone change and app update; fires in battery saving

**Ramadan**
- Turns on by itself from the Hijri date; adjustment of 2 days either way
- Suhoor reminder and Imsak are never an adhan
- Iftar is the Maghrib adhan, relabelled, sounded once
- Where Imsak equals Fajr, no second alert

**Android extras**
- Home screen widgets in four layouts with a live countdown
- Optional ongoing countdown notification
- Tablets and Chromebooks: side rail, two panes, resizable windows, keyboard and mouse
- Android 8.0 and newer
- No account, ads or analytics

**Updates**
- Checks on launch and daily; silent when offline
- New methods and timetables arrive without an app update: times are refetched and alerts rescheduled
- Newer version: a banner you can dismiss, once per version; Google Play updates in the background
- Too old: "Please update" on every launch, never blocking times or alerts
- Server notices shown once

**Support**
- Settings > About > Support MuslimSalat: four optional tips through Google Play, in your currency
- They unlock nothing; nothing else in the app asks for money
- Section hidden if Google Play offers no products; nothing on the watch

**Honest limits**
- Without "Alarms & reminders" the full adhan cannot start by itself: short takbir, possibly late
- Android 14+ may not allow the lock-screen view until you switch it on
- Android 14+ lets you swipe away the ongoing countdown
- After travel, open the app once to update an automatic place
- Some phone makers stop background apps; Alert health links to the fix

#### Screens

Rendered from the canvas sources and checked by eye on 6 December 2026. They are mockups: sample times for London and Dubai, with some placeholder values. On `Settings` the last row ("About and privacy") falls below the frame; the real screen scrolls. Click an image for full size.

##### First run

<a href="docs/design/First1Welcome.png"><img src="docs/design/First1Welcome.png" width="200" alt="First1Welcome"></a>
<a href="docs/design/First2Location.png"><img src="docs/design/First2Location.png" width="200" alt="First2Location"></a>
<a href="docs/design/First3Alerts.png"><img src="docs/design/First3Alerts.png" width="200" alt="First3Alerts"></a>
<a href="docs/design/First4Done.png"><img src="docs/design/First4Done.png" width="200" alt="First4Done"></a>

##### Today, Ramadan and adhan

<a href="docs/design/Main.png"><img src="docs/design/Main.png" width="200" alt="Main"></a>
<a href="docs/design/TodayLight.png"><img src="docs/design/TodayLight.png" width="200" alt="TodayLight"></a>
<a href="docs/design/Ramadan.png"><img src="docs/design/Ramadan.png" width="200" alt="Ramadan"></a>
<a href="docs/design/AdhanFull.png"><img src="docs/design/AdhanFull.png" width="200" alt="AdhanFull"></a>
<a href="docs/design/AdhanIftar.png"><img src="docs/design/AdhanIftar.png" width="200" alt="AdhanIftar"></a>

##### Notifications

<a href="docs/design/Notifications.png"><img src="docs/design/Notifications.png" width="200" alt="Notifications"></a>
<a href="docs/design/NotificationsRamadan.png"><img src="docs/design/NotificationsRamadan.png" width="200" alt="NotificationsRamadan"></a>

##### Qibla and location

<a href="docs/design/Qibla.png"><img src="docs/design/Qibla.png" width="200" alt="Qibla"></a>
<a href="docs/design/QiblaFacing.png"><img src="docs/design/QiblaFacing.png" width="200" alt="QiblaFacing"></a>
<a href="docs/design/QiblaCalibrate.png"><img src="docs/design/QiblaCalibrate.png" width="200" alt="QiblaCalibrate"></a>
<a href="docs/design/Search.png"><img src="docs/design/Search.png" width="200" alt="Search"></a>
<a href="docs/design/SearchNotFound.png"><img src="docs/design/SearchNotFound.png" width="200" alt="SearchNotFound"></a>

##### Settings

<a href="docs/design/Settings.png"><img src="docs/design/Settings.png" width="200" alt="Settings"></a>
<a href="docs/design/Method.png"><img src="docs/design/Method.png" width="200" alt="Method"></a>
<a href="docs/design/MethodChosen.png"><img src="docs/design/MethodChosen.png" width="200" alt="MethodChosen"></a>
<a href="docs/design/Alerts.png"><img src="docs/design/Alerts.png" width="200" alt="Alerts"></a>
<a href="docs/design/AlertSheet.png"><img src="docs/design/AlertSheet.png" width="200" alt="AlertSheet"></a>
<a href="docs/design/RamadanSettings.png"><img src="docs/design/RamadanSettings.png" width="200" alt="RamadanSettings"></a>
<a href="docs/design/DisplaySettings.png"><img src="docs/design/DisplaySettings.png" width="200" alt="DisplaySettings"></a>
<a href="docs/design/LocationTravel.png"><img src="docs/design/LocationTravel.png" width="200" alt="LocationTravel"></a>

##### Offline, errors and permissions

<a href="docs/design/StateOffline.png"><img src="docs/design/StateOffline.png" width="200" alt="StateOffline"></a>
<a href="docs/design/StatePermissions.png"><img src="docs/design/StatePermissions.png" width="200" alt="StatePermissions"></a>
<a href="docs/design/StateError.png"><img src="docs/design/StateError.png" width="200" alt="StateError"></a>
<a href="docs/design/StateLoading.png"><img src="docs/design/StateLoading.png" width="200" alt="StateLoading"></a>

##### Updates and notices

<a href="docs/design/UpdateAvailable.png"><img src="docs/design/UpdateAvailable.png" width="200" alt="UpdateAvailable"></a>
<a href="docs/design/UpdateFlexible.png"><img src="docs/design/UpdateFlexible.png" width="200" alt="UpdateFlexible"></a>
<a href="docs/design/UpdateDownloading.png"><img src="docs/design/UpdateDownloading.png" width="200" alt="UpdateDownloading"></a>
<a href="docs/design/UpdateReady.png"><img src="docs/design/UpdateReady.png" width="200" alt="UpdateReady"></a>
<a href="docs/design/UpdateRequired.png"><img src="docs/design/UpdateRequired.png" width="200" alt="UpdateRequired"></a>
<a href="docs/design/UpdateImmediate.png"><img src="docs/design/UpdateImmediate.png" width="200" alt="UpdateImmediate"></a>
<a href="docs/design/Notice.png"><img src="docs/design/Notice.png" width="200" alt="Notice"></a>
<a href="docs/design/TabletUpdate.png"><img src="docs/design/TabletUpdate.png" width="200" alt="TabletUpdate"></a>

##### About and support

<a href="docs/design/About.png"><img src="docs/design/About.png" width="200" alt="About"></a>
<a href="docs/design/Support.png"><img src="docs/design/Support.png" width="200" alt="Support"></a>
<a href="docs/design/SupportThanks.png"><img src="docs/design/SupportThanks.png" width="200" alt="SupportThanks"></a>
<a href="docs/design/SupportPending.png"><img src="docs/design/SupportPending.png" width="200" alt="SupportPending"></a>

##### Widgets

Replaced on 7 December 2026 by the astrolabe widgets (pictured first); the original drawing is kept below it.

<a href="docs/design/WidgetsAstrolabe.png"><img src="docs/design/WidgetsAstrolabe.png" width="640" alt="Astrolabe widgets"></a>

<a href="docs/design/Widgets.png"><img src="docs/design/Widgets.png" width="640" alt="Widgets, first design"></a>

##### Tablet and Chromebook

<a href="docs/design/TabletToday.png"><img src="docs/design/TabletToday.png" width="420" alt="TabletToday"></a>
<a href="docs/design/TabletSettings.png"><img src="docs/design/TabletSettings.png" width="420" alt="TabletSettings"></a>
<a href="docs/design/Chromebook.png"><img src="docs/design/Chromebook.png" width="420" alt="Chromebook"></a>
<a href="docs/design/ChromebookQibla.png"><img src="docs/design/ChromebookQibla.png" width="420" alt="ChromebookQibla"></a>

##### Resized windows

<a href="docs/design/WindowMedium.png"><img src="docs/design/WindowMedium.png" width="240" alt="WindowMedium"></a>
<a href="docs/design/WindowSmall.png"><img src="docs/design/WindowSmall.png" width="240" alt="WindowSmall"></a>

##### Feature board

<a href="docs/design/Features.png"><img src="docs/design/Features.png" width="840" alt="Features"></a>

## Updates (SPEC section 7), as designed
- One banner at a time, highest first: alarm permission, please update, notice, update available, offline.
- Google Play In-App Updates: flexible for `latest`; immediate below `minimum`, once per launch, never from an alert or during an adhan. `completeUpdate()` only on the user's tap, never during an adhan.
- A dismissed "Update available" stays as a quiet row in Settings.
- `/api/apps.json` was not deployed when designed: build against a local v5 or a fixture.

## Local mosque matching (SPEC sections 2 and 4)
- Send no `method` and no `asr` unless the user chose one in Settings. Never store `prayer_method_id` and send it back.
- Method and Asr default to "Automatic". Home and Settings show "Times: <prayer_method_name>".
- Automatic location: GPS `lat,lng` to 4 decimals; refetch after about 5 km or a new city.
- Without background location, Android can only notice a move while the app is in use (decision 6).

## Support tips (SPEC section 8, decided by the user on 6 December 2026)
- Settings > About > Support MuslimSalat; consumable Play Billing products; they unlock nothing; one flag, `SUPPORT_ENABLED`; section hidden if no product loads.
- Consume and acknowledge every purchase; handle pending and failed ones. Declare "In-app purchases" in Data safety and the privacy policy.
- The payments profile and creating the products in Play Console are the user's. Test with license testers only.

| Product id | Name | Description | Price tier (USD) |
|---|---|---|---|
| `com.muslimsalat.app.tip3` | Support MuslimSalat (small tip) | An optional tip. Unlocks nothing; every feature stays free. | 2.99 |
| `com.muslimsalat.app.tip10` | Support MuslimSalat (medium tip) | An optional tip. Unlocks nothing; every feature stays free. | 9.99 |
| `com.muslimsalat.app.tip25` | Support MuslimSalat (large tip) | An optional tip. Unlocks nothing; every feature stays free. | 24.99 |
| `com.muslimsalat.app.tip50` | Support MuslimSalat (generous tip) | An optional tip. Unlocks nothing; every feature stays free. | 49.99 |

## Meta glasses testers' build (8 December 2026)

Off unless asked for: `./gradlew -Pglasses=developer :app:assembleDebug` (or `release-channel`). It adds the module in `../meta-glasses`, a Settings > Glasses screen and minSdk 29. Without `-Pglasses` the app compiles the empty `app/src/noglasses` version of `GlassesHook`. A bundle for Play is made by `../meta-glasses/android/play-bundle.sh <unused code>`; version code 5 is taken by the first one (internal testing, 8 December). Details: `../meta-glasses/docs/submission/README.md`. Never release a `-Pglasses` build publicly.
