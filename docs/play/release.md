# Release steps

Not ready to run yet: the app has not been compiled or tested, and the icon, feature graphic and screenshots in `graphics/` are not made.

Everything involving keys, passwords, accounts or payments is the user's. Nothing is uploaded or submitted without their go-ahead.

## 1. Upload key (the user's existing one)

This app uses the same upload key as the Global Quran apps: `~/.globalquran-signing/android-upload.jks`, described by `~/.globalquran-signing/keystore.properties` (`storeFile` as a full path, `storePassword`, `keyAlias`, `keyPassword`). The build reads `~/.muslimsalat-signing/keystore.properties` first if it exists, then that file. Nothing is created and nothing secret is in the repository.

Play App Signing allows one upload key for several apps; Google keeps the real app signing key. The Wear OS app in the same listing must be uploaded with the same key.

## 2. Signed bundle

```bash
./gradlew :app:bundleRelease
```

Output: `app/build/outputs/bundle/release/app-release.aab`. Without a properties file the bundle is unsigned. Check the signature with `keytool -printcert -jarfile app-release.aab`.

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
