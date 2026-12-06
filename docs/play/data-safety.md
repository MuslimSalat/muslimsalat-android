# Data safety answers

Proposed answers for Play Console → App content → Data safety, checked on 6 December 2026 against https://support.google.com/googleplay/android-developer/answer/10787469. The user confirms and submits them. If the Wear OS app ships in the same listing, the answers must cover both.

## What leaves the device

| Request | Contains |
|---|---|
| `muslimsalat.com/{place}/…json` | The city the user chose, or the approximate location to 4 decimals; method and Asr if chosen; the app's API key (identifies the app, not the user) |
| `muslimsalat.com/api/apps.json`, `/api/methods.json` | Nothing about the user |
| Google Play (billing, in-app updates) | Handled by Google Play |

Like any web request these carry the device's IP address. There is no account, analytics, advertising or crash-reporting library, and no device identifier.

## Overview questions

| Question | Answer |
|---|---|
| Does the app collect or share any of the required user data types? | Yes |
| Is all collected data encrypted in transit? | Yes (HTTPS only; plain HTTP is blocked in release builds) |
| Account creation | The app does not let users create an account |
| Can users request that data is deleted? | **User's choice.** "No" unless a contact address for deletion requests is published in the privacy policy |

## Data types

| Data type | Collected | Shared | Processed ephemerally | Required or optional | Purpose |
|---|---|---|---|---|---|
| Location → Approximate location | Yes | No | No (the server keeps request logs) | Optional: a city can be typed instead | App functionality |
| App activity → In-app search history (city searches) | Yes | No | No | Optional: location can be used instead | App functionality |
| Financial info → Purchase history ("In-app purchases") | Yes | No | No | Optional (only if the user gives a tip) | App functionality |

Everything else: not collected.

Notes:
- The app asks only for coarse location (`ACCESS_COARSE_LOCATION`), only while it is open.
- Hosting and network providers that handle requests for muslimsalat.com act as service providers, which Play does not count as sharing.
- Purchase history: SPEC section 8 says to declare in-app purchases. The app itself sends no purchase data to MuslimSalat's servers (Google Play handles the payment and the app only confirms the purchase on the device), so declaring it errs on the side of saying more.
