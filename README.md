# three-am-everywhere

An alarm that goes off at 3 am. Yes, in every timezone.

Version: 0.1.0

That is 35 times a day. The world currently uses 37 UTC offsets where people live,
but two pairs of them reach 3 AM at the same instant, a calendar day apart. The
longest you will wait for the next one is an hour.

## Using it

Turn on the switch and allow notifications. Each ring says where it is 3 AM, on the
alarm volume, for up to a minute. Swipe it away, or use a button:

- **Snooze until 3 AM**: the next one. It won't be long.
- **Until 7:00 AM**: quiet until that time on your phone's clock, then it resumes with
  the first 3 AM from that moment on.
- **Set time…**: pick a different time. It snoozes until then and remembers the time for
  the button above. You can also change it in the app.

The switch in the app really does turn it off.

## Installing

Android 8 or later. It is not in the Play Store. Get the APK from the
[latest release](https://github.com/shaptonstahl/three-am-everywhere/releases/latest),
then either open it on the phone and allow that app to install unknown apps, or run
`adb install` on it. A newer release installs over an older one and keeps your settings.

If a Samsung phone stops ringing after a few days, open the app's settings, then
Battery, and choose Unrestricted.

## Building

Needs JDK 17 or later and the Android SDK (platform 36).

```sh
./gradlew test lint assembleDebug
```

## Releasing

`VERSION` is the single source for the version. On a branch, with your changes committed:

```sh
scripts/bump-version.sh patch "What changed"   # or minor, major
```

That updates `VERSION`, this README and `CHANGELOG.md` together and commits them. When it
reaches `main`, CI builds and signs the APK, tags `v<version>`, and publishes a GitHub
release with that changelog entry as its notes. CI is the only tagger. It fails a change
to the app that has no version bump, since that change would never be released.

CI signs with two repository secrets: `KEYSTORE_BASE64`, the keystore file in base64, and
`KEYSTORE_PASSWORD`. To sign a build yourself, put `storeFile`, `storePassword`, `keyAlias`
and `keyPassword` in `keystore.properties`, which git ignores, and run
`./gradlew assembleRelease`. Keep the key: Android only accepts an update signed with the
same one.

The app asks for no network or location access. The cities are in
[Cities.kt](app/src/main/java/us/haptonstahl/threeam/Cities.kt), and a test checks that
they cover every 3 AM in the time zone database.
