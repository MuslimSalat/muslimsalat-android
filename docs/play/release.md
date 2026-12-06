# Release steps

Not ready to run yet: the app has not been compiled or tested, and the icon, feature graphic and screenshots in `graphics/` are not made.

Everything involving keys, passwords, accounts or payments is the user's. Nothing is uploaded or submitted without their go-ahead.

## 1. Upload key (user)

```bash
mkdir -p ~/.muslimsalat-signing && keytool -genkeypair -v -keystore ~/.muslimsalat-signing/upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

Then create `~/.muslimsalat-signing/keystore.properties` with `storeFile` (full path), `storePassword`, `keyAlias=upload` and `keyPassword`. Keep a backup. Never commit either file.

## 2. Signed bundle

```bash
./gradlew :app:bundleRelease
```

Output: `app/build/outputs/bundle/release/app-release.aab`. Without the properties file the bundle is unsigned.

## 3. Play Console (user)

1. Create the app `com.muslimsalat.app`; use Play App Signing.
2. Publish the privacy policy and enter its address.
3. Listing from `listing.md`; App content from `data-safety.md` and `declarations.md`.
4. Set up the payments profile, then create the four one-time products listed in `../../README.md` (Support tips) and activate them.
5. Add license testers. Test tips with license testers only, never a real purchase.
6. Upload to internal testing first. Newer personal developer accounts must also run a closed test before production; check what the Console asks for.

## 4. After it is live

The server's `apps.json` (`v5/internal/api/static/apps.json`) holds `latest`, `minimum` and `store_url` for `android`. Raise `latest` when a new version is in the store. That file belongs to the server work, not this folder.

The Wear OS app shares the package and numbers its versions from 200000000; this app stays below.
