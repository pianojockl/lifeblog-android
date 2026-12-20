# Lifeblog Android

Read-only Android client for the Lifeblog archive server (Kotlin + Jetpack
Compose, Catppuccin theme). The server runs on the home machine and speaks
the JSON API described in the server repository (`README.md` / `ROADMAP.md`,
Phase 2).

## Features

- **Verlauf (Timeline):** all archive entries across SMS, MMS, WhatsApp,
  Skype, calendar, media and Nokia PC Suite; channel filter chips, full-text
  search, cursor pagination.
- **Personen (Contacts):** server-side search across current names, aliases,
  nicknames and phone/e-mail identifiers. Person detail shows:
  - **Namen im Lauf der Zeit** – every display name / nickname / given /
    family / WhatsApp / Skype name with first/last observation and count
  - **Kontaktdaten** – phone numbers, e-mail addresses, Skype handles, JIDs
    grouped by type, each with first/last seen and observation count
  - **Aktivität** – entry counts per channel, threads/groups and a shortcut
    to all entries of that person
  - **Beobachtete Änderungen** – provenance-timestamped observations
- **Eintrag (Entry detail):** full text, participants, attachments metadata,
  GPS/cell/calendar location info, calendar details/occurrences, keywords and
  full provenance (which source file / record / archive path an item came
  from).
- **Einstellungen:** server URL (default `http://192.168.5.100:8765`),
  optional API bearer token, connection test, theme (System / Latte / Mocha).
- **Offline cache:** the last successfully loaded API responses (timeline,
  contacts, details) are cached as JSON files and used when the server is
  unreachable.

## Build & install

There is no Android SDK on the FreeBSD workstation; builds/tests/lint run on
GitHub Actions (`.github/workflows/android.yml`). The workflow uploads a
versioned debug APK artifact on every push to `main` and creates a release
for `v*` tags.

```bash
# locally, on a machine with Android SDK:
./gradlew assembleDebug testDebugUnitTest lintDebug

# install on device:
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Configure the server URL in the app (defaults to the LAN address). For
access outside the LAN/VPN or if the server is started with
`--token`/`LIFEBLOG_API_TOKEN`, enter the same token in settings.

## Tech stack

- Kotlin 2.2.10, AGP 9.5.3, Compose BOM 2026.12.00, Material 3
- `minSdk = 29`, `targetSdk = 37`, compile SDK 37.2
- DataStore Preferences for settings, `HttpURLConnection` + `org.json` for
  the API (no extra networking dependency), file-based JSON cache
- Catppuccin Latte / Mocha palette

## Package layout

```
app/src/main/java/org/pianojockl/lifeblog/
  MainActivity.kt, LifeblogApp.kt   (AppContainer: settings, cache, API factory)
  data/
    SettingsRepository.kt           (DataStore: server URL, token, theme)
    ApiModels.kt                    (JSON → Kotlin models)
    LifeblogApi.kt                  (HTTP client + caching fallback)
    CacheStore.kt                   (JSON file cache)
  ui/
    Format.kt                       (dates, labels, sizes)
    LifeblogNavHost.kt              (Navigation Compose graph)
    timeline/                       (Timeline + ViewModel)
    contacts/                       (Persons list/detail + ViewModels)
    detail/                         (Entry detail + ViewModel)
    settings/                       (Settings + ViewModel)
    theme/Theme.kt                  (Catppuccin theme)
```
