# Play Console declarations

Checked against `../alarm-policy.md` (6 December 2026). Re-read the Console's wording at submission; the user submits.

## Foreground service permission: media playback

`FOREGROUND_SERVICE_MEDIA_PLAYBACK`, used by one service (`AdhanService`).

Description to paste:

> The user chooses "Adhan" for a prayer in the app. At that prayer time an exact alarm set by that choice starts a foreground service that plays the full adhan (about three and a half minutes of audio). The notification has a Stop button; any touch in the app or a volume key also stops it. The service ends as soon as the audio finishes. It is never started at boot or without the user's chosen alert.

Task if asked to pick one: background media continuation.

Demonstration video (record on an emulator or phone, upload as an unlisted link):

1. Open the app → Settings → Alerts → set the next prayer to "Adhan".
2. Settings → Alerts → Alert health → "Test the adhan".
3. Press Home. Show the adhan starting with its notification.
4. Press **Stop** on the notification and show that the sound and the notification end.

## Full-screen intent

`USE_FULL_SCREEN_INTENT`: shows the "adhan playing" screen over the lock screen, only if the user switches it on.

Recommended answer: do **not** claim that the app qualifies for the automatic grant given to alarm clocks and calling apps. The app already asks the user and falls back to a heads-up notification (approved design), so nothing is lost, and a rejected claim would delay review. The user decides.

## Exact alarms

The app declares `SCHEDULE_EXACT_ALARM`, which the user grants in system settings. It does not declare `USE_EXACT_ALARM`, so there is no exact-alarm declaration to fill in.

## Location

Coarse, foreground only. No background location, so no background location declaration.

## Other App content pages

| Page | Answer |
|---|---|
| Ads | No ads |
| App access | All features available without sign-in |
| Content rating (IARC) | Reference / utility app. No violence, sexual content, bad language, drugs, gambling or user-to-user communication. Digital purchases: yes (optional tips). Location shared with other users: no |
| Target audience | 13 and over (the app is not aimed at children, which would bring in the Families rules). User's decision |
| News app | No |
| Government app | No |
| Financial features | None |
| Health features | None |
| Advertising ID | Not used |
