# Call Notes Android app

A small Android app that detects the end of a phone call, posts a notification, and lets the user save a personal text note. Notes are exported as plain `.txt` files to `Downloads/CallNotes` using Android MediaStore. The app also provides a Saved Notes list.

## Build
1. Upload the contents of this folder to the root of a GitHub repository (keep `.github/workflows/blank.yml`).
2. Open GitHub Actions and run **Build Call Notes APK**.
3. Download the `CallNotes-debug-apk` artifact and install `app-debug.apk`.
4. Launch the app once and grant Phone, Call logs, Microphone and Notifications permissions when requested.

## Notes and limitations
- The app records your own typed notes. It does not record phone-call audio or the other caller.
- Android and some phone manufacturers may delay or suppress background call-state broadcasts. The notification is the supported fallback; Android may block automatically opening an activity after a call.
- Call-log details are shown only if Android grants the relevant permission and the device exposes the data.
- On Android 13+, notification permission must be granted for the after-call notification to appear.
- This is a sideload/debug APK project. Distribution through Google Play has additional restrictions for call-log permissions.
