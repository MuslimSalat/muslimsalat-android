# MuslimSalat for Android

Phones, tablets and Chromebooks. Package `com.muslimsalat.app`. Follows `../SPEC.md`.

**Status (6 December 2026): design approved, app being built.**

- Design canvas: https://claude.ai/artifact/JQAcnFeruasXTrHBdbW9Li
- Canvas sources: `design/` (`python3 design/gen.py` rebuilds the boards, `python3 design/export.py` renders `docs/design/`)
- Alarm and Play policy research: `docs/alarm-policy.md`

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
| Fajr adhan recording | Keep a slot. The user supplies a recording with "as-salatu khayrun min an-nawm" if the bundled one lacks it (**still open**) |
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

<a href="docs/design/Widgets.png"><img src="docs/design/Widgets.png" width="640" alt="Widgets"></a>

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
