# MuslimSalat for Android

Phones, tablets and Chromebooks. Follows `../SPEC.md`.

**Status (6 December 2026): design waiting for approval. No app code yet.**

- Design canvas: https://claude.ai/artifact/JQAcnFeruasXTrHBdbW9Li
- Canvas sources: `design/` (`python3 design/gen.py` rebuilds `design/project/`)
- Alarm and Play policy research: `docs/alarm-policy.md`

## Waiting for the user

1. Approve the design.
2. Confirm package name `com.muslimsalat.app` (shared with the Wear OS app).
3. Exact alarms: `SCHEDULE_EXACT_ALARM` (recommended) or `USE_EXACT_ALARM`.
4. Imsak equal to Fajr (e.g. UK): no separate Imsak alert (proposed; SPEC would need a line).
5. A Fajr adhan recording with "as-salatu khayrun min an-nawm", if the bundled one lacks it.
