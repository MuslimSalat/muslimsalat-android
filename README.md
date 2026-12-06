# MuslimSalat for Android

Phones, tablets and Chromebooks. Follows `../SPEC.md`.

**Status (6 December 2026): design (now including SPEC section 7, updates) waiting for approval. No app code yet.**

- Design canvas: https://claude.ai/artifact/JQAcnFeruasXTrHBdbW9Li
- Canvas sources: `design/` (`python3 design/gen.py` rebuilds `design/project/`)
- Alarm and Play policy research: `docs/alarm-policy.md`

## Waiting for the user

1. Approve the design.
2. Confirm package name `com.muslimsalat.app` (shared with the Wear OS app).
3. Exact alarms: `SCHEDULE_EXACT_ALARM` (recommended) or `USE_EXACT_ALARM`.
4. Imsak equal to Fajr (e.g. UK): no separate Imsak alert (proposed; SPEC would need a line).
5. A Fajr adhan recording with "as-salatu khayrun min an-nawm", if the bundled one lacks it.
6. Following a traveller when the app is not opened: optional background location (artboard LocationTravel; Play declaration needed), or check only on opening the app (recommended for 1.0).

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

## When the design is approved (SPEC sections 6 and 8)
- Add an "## Approved design" section here: date, canvas link, approved feature list, each decision with the user's answer, and the mockups exported as checked PNGs in `docs/design/`, shown in this README. Add a dated entry for any later re-approval.
- (The earlier "Donate off" note is replaced by Support tips, below.)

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
