# Απολυτίκια

A free, open-source Android app that shows the **apolytikion of the day** (απολυτίκιο) of the
Orthodox Church in polytonic Greek, following the New (Revised Julian) calendar. Fully offline: no
account, no network access, no ads, no analytics.

## Features

- **Σήμερα** — the apolytikion of the current liturgical day, with any further hymns of the day one
  tap away. Swipe left/right for the next/previous day; «↺ Σήμερα» jumps back.
- **Ημερολόγιο** — a month calendar (Monday first). Sundays and the great feasts of the year,
  including movable ones such as Pascha, carry a small cross; feast days get a festal page.
  Tap a day to read its hymns; swipe between days and months.
- **Liturgical day** — by default the day changes at 18:00 (Vespers): from then on the next day's
  saint is shown. The time can be changed in the settings (e.g. 00:00 to follow the calendar).
- **Widget** — the day's apolytikion on the home screen (4×4, resizable, or a large 4×5 variant),
  updated at the day change, after a reboot and when the clock or time zone changes.
- **Settings** — five colour palettes, light/dark/system mode, day-change time.
- Carefully typeset text: polytonic Greek kept exactly, justified with Greek hyphenation, red
  initials and tone lines as in printed liturgical books.

## Install

Download the APK from the [Releases](../../releases) page and open it on your phone (allow
installing from this source when Android asks). Android 10 or newer.

**Xiaomi / MIUI:** for the widget to switch reliably at the day change, allow *Autostart*, set
*Battery saver* to *No restrictions*, allow *Alarms & reminders*, and lock the app in Recents.

## Build from source

Requirements: JDK 25 (Android Studio 2026.1 bundles one), Android SDK platform 36.

```bash
./gradlew assembleDebug testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

For a signed release build, create a keystore and a `keystore.properties` file next to
`settings.gradle.kts` (it is git-ignored):

```properties
storeFile=/path/to/apolytikia.jks
storePassword=…
keyAlias=apolytikia
keyPassword=…
```

then run `./gradlew assembleRelease` (output in `app/build/outputs/apk/release/`).

## Hymn data

The texts are in `data/<year>.json`, one file per year (2026 for now), built with the scraper in
`scraper/` (Python 3, standard library only; see `scraper/README.md`). Each year's file is bundled
automatically and the app's year range follows the bundled files. A new year can be added once the
source site has moved on to it:

```bash
python3 -I scraper/build.py --year 2027
./gradlew assembleRelease
```

The texts were collected from [saint.gr](https://www.saint.gr) for personal and liturgical use.
Most apolytikia are traditional texts of the Church; some are modern compositions whose rights
belong to their authors. If you are a rights holder and want a text removed, please open an issue.

## Credits

- App icon: fresco of Christ Pantocrator; lettering in GFS Artemisia (Greek Font Society, SIL Open
  Font License).
- Hymn text is rendered in the system serif font (Noto Serif).

## License

The source code is licensed under the [GNU General Public License v3.0](LICENSE).
