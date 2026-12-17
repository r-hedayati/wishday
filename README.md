# Wishday

Wishday is a private birthday app for Android. It keeps your friends' birthdays on your phone, reminds you on the day, and shows who's next in a home-screen widget.

- **Friends from three places:** a Facebook Sync you watch and log in to yourself, your phone's contacts, and people you add by hand.
- **Upcoming list and calendar.** The calendar can be Gregorian or Solar Hijri (Shamsi, in Persian). Several people on the same day are shown together.
- **Reminders** on the day itself, at a time you choose, with a different time for anyone you like.
- **Scrolling widget** with photos and seven colour themes.
- **Backup File:** a plain ZIP you export and import yourself.

## Privacy

Everything stays on your phone. Wishday has no server, account, analytics or ads, and it turns off Android's cloud backup for its data. The only copy that leaves the phone is a Backup File you export yourself.

The Facebook Sync opens facebook.com inside the app. You log in there yourself, so Wishday never sees your password. It then reads the birthdays Facebook shows you on its Birthdays page. Profile photos are only downloaded from Facebook's own photo servers.

## Download

Wishday isn't on Google Play. Get the APK from the [latest release](https://github.com/r-hedayati/wishday/releases/latest), open it on your phone (Android 12 or later) and allow the install. Each release lists its file and signing-certificate fingerprints so you can check the download.

## Build it yourself

1. Install JDK 21 and the Android SDK (platform 37.2).
2. On your phone, turn on Developer options and USB or wireless debugging.
3. Build and install:

```sh
./gradlew assembleRelease
adb install app/build/outputs/apk/release/app-release.apk
```

The app needs Android 12 or later. It asks for permission to send notifications, and to read contacts only if you use Contacts Import.

### Your own signing key (recommended)

Without your own key, the release APK is signed with the Android debug key. It installs fine, but a debug key differs from computer to computer. If you later build on another machine, Android will only install the update after you uninstall Wishday, and uninstalling deletes its data.

To avoid that, create a key once and keep it safe:

```sh
keytool -genkeypair -keystore ~/wishday-release.jks -storetype PKCS12 \
  -alias wishday -keyalg RSA -keysize 4096 -validity 36500
```

Then add these lines to `~/.gradle/gradle.properties`, outside the project:

```properties
WISHDAY_STORE_FILE=/Users/you/wishday-release.jks
WISHDAY_STORE_PASSWORD=...
WISHDAY_KEY_ALIAS=wishday
WISHDAY_KEY_PASSWORD=...
```

Before switching between keys, export a Backup File in Settings, uninstall, install, and import it again.

## Facebook Sync

Run it from Settings → Facebook Sync. Log in if Facebook asks, then let the app scroll the Birthdays page without touching it. A Sync Preview shows who is new, changed or gone before anything is saved. Edits you made yourself always win over Facebook.

Facebook can change its pages at any time, and that can break the sync until the app is updated. Wishday is not affiliated with Meta. Use the sync only for your own account, and in line with Facebook's terms.

## Development

```sh
./gradlew test            # unit tests
./gradlew assembleDebug   # debug build
```

The code is Kotlin and Jetpack Compose, and the widget uses Glance. The rules most worth testing live in plain Kotlin with unit tests: birthday dates, reminder timing, reading the Facebook capture, planning a sync, the Backup File and Shamsi dates.

- [GLOSSARY.md](GLOSSARY.md) defines the words the code and the app use.
- [docs/adr/](docs/adr/) records why Facebook data comes from a sync you watch, and why Shamsi dates are display-only.

Keep real exports out of the repository: `data/` is git-ignored for that.

### Publishing a release

Raise `versionCode` and `versionName` in `app/build.gradle.kts`, write the notes in `docs/releases/v<version>.md`, commit, then run `scripts/release.sh`. It runs the tests, builds and checks the signed APK on your machine, tags the commit and uploads the APK to a GitHub Release. It refuses to run without your personal signing key, so every release installs as an update over the last.

## Licence

[MIT](LICENSE). The bundled Bricolage Grotesque font is under the [SIL Open Font License](app/src/main/assets/licenses/BricolageGrotesque-OFL.txt).
