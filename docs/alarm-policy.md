# Exact alarms, adhan playback and Play policy (checked 6 December 2026)

Re-check before submission.

## Exact alarms
- Play policy (support.google.com/googleplay/android-developer/answer/16558241): `USE_EXACT_ALARM` is only for apps whose core function is an alarm or timer, or a calendar with event notifications. Other cases should use `SCHEDULE_EXACT_ALARM`. Prayer apps are not named.
- Plan: declare `SCHEDULE_EXACT_ALARM`; check `canScheduleExactAlarms()`; ask in first run; reschedule on the permission-state broadcast.
- It is user-granted and, on Android 14+, off by default for most new installs.
- Denied: inexact `setAndAllowWhileIdle`; the notification plays a short takbir clip (channel sound); the UI says times may be late and the full adhan cannot start by itself.

## Full-screen intent (answer/16558241, answer/13392821)
- Auto-granted on Android 14+ only to alarm and calling apps. Others ask the user and must degrade gracefully.
- Plan: declare it, answer the Console declaration honestly, ask the user, fall back to a heads-up notification.

## Adhan playback
- Foreground service, type `mediaPlayback`, started from the exact alarm (an allowed background start).
- Never start it from `BOOT_COMPLETED` (blocked for mediaPlayback since Android 15).
- Android 17 background audio hardening: exempt with the exact alarm permission and `USAGE_ALARM` audio (developer.android.com/about/versions/17/changes/bg-audio). Test with `adb shell cmd audio set-enable-hardening enable`.
- Risk: the Console foreground-service declaration says media playback must be user-initiated. Show in the declaration video the user switching the adhan on, then it playing with Stop.
- `USAGE_ALARM` sounds even with the ringer silent, so the app must check ringer mode and the interruption filter itself unless "Play in silent and Do Not Disturb" is on.

## API observation
`imsak` equals `fajr` for countries without a local imsak practice (`ImsakMinutes` in `v5/internal/core/compute.go`; London does this). SPEC section 3 describes imsak as a few minutes before Fajr.
