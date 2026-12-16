# Wishday

A personal Android app for friends' birthdays: Facebook friends (through a sync you watch and log in to yourself), phone contacts, and people you add by hand. It shows upcoming birthdays with photos and a Gregorian or Shamsi calendar, reminds you on the day, and has a scrolling home-screen widget.

It is built for one phone and installed by hand, not from Google Play. Friends' data never leaves the phone: no server, no analytics, and no cloud backup. The only copy you can take away is a Backup File you export yourself.

## Build and install

Requires JDK 21 and the Android SDK (platform 37.2).

```sh
./gradlew test               # unit tests
./gradlew assembleRelease    # app/build/outputs/apk/release/app-release.apk
adb install -r app/build/outputs/apk/release/app-release.apk
```

Release signing reads `WISHDAY_STORE_FILE`, `WISHDAY_STORE_PASSWORD`, `WISHDAY_KEY_ALIAS` and `WISHDAY_KEY_PASSWORD` from `~/.gradle/gradle.properties`. The keystore is not in this repository. Every update has to be signed with the same key, or Android will only install it after uninstalling the app, which deletes its data.

## Docs

- [GLOSSARY.md](GLOSSARY.md): the words the code and the app use
- [docs/adr/](docs/adr/): why Facebook data comes from a sync you watch, and why Shamsi is display-only

`data/` (real exports) is git-ignored and must never be committed.
