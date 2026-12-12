# Stanza

Worship lyric display app for Android. Offline-first with optional Firebase sync for admin-published songs.

## Setup

### Android App
1. Clone this repo.
2. Copy `app/google-services.json.template` → `app/google-services.json` and fill in your Firebase project values (or skip — the app works fully offline without Firebase).
3. Open in Android Studio and run.

### Admin Web Tool (optional)
1. Copy `admin-web/firebase-config.js.template` → `admin-web/firebase-config.js` and fill in your Firebase values.
2. Open `admin-web/index.html` in a browser (or serve locally).

## Signing
Every release APK must be signed with the same keystore. Keep your `.jks` file and passwords backed up — losing the signing key means users must uninstall before installing a new version.

## Releases
APK releases are published on [GitHub Releases](../../releases). The app checks for updates automatically on launch.
