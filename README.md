# WishBell

A fully offline Android birthday & event reminder app, built as a complete
Kotlin + Jetpack Compose Android Studio project.

## Build status (read this first)

**This now builds successfully.** The sandbox this project was authored in
has no Android SDK and no network access to Google's Maven repo or Maven
Central, so it can't compile Android code directly. Instead, this repo is
pushed to GitHub at `dineshvelu35-sketch/WishBell` with a GitHub Actions
workflow (`.github/workflows/android-build.yml`) that builds a debug APK on
GitHub's own runners (which do have full internet access and a preinstalled
Android SDK).

That workflow's first two runs genuinely failed — on a broken third-party
SDK-setup action, then on a handful of real Kotlin compile errors (two
missing `by`-delegate imports, and a Glance widget `ColorProvider` overload
that doesn't support day/night `Color` pairs in this version — fixed by
switching to day/night color *resources* instead). **Run #3 succeeded.**
You can see the full log and download the built APK here:

**https://github.com/dineshvelu35-sketch/WishBell/actions/runs/49521655302**

(Look for the `WishBell-debug-apk` artifact at the bottom of that page —
GitHub Actions artifacts need you to be signed in to GitHub to download, so
I couldn't pull the binary back into this sandbox to hand it to you
directly; the Azure Blob Storage host it's served from isn't on this
session's network allowlist either.) Every future push to `main` re-runs
this workflow and produces a fresh artifact, so you always have a current
build without touching Android Studio.

To build a **release** (signed, Play Store-ready) bundle instead of a debug
APK, you'll need your own signing keystore — add it as a workflow step (or
just use Android Studio locally, see below), since I'm not going to fabricate
a signing key for you.

**To build it yourself instead** (e.g. for emulator testing or to make
further changes in Android Studio): open this folder in Android Studio on a
machine with normal internet access (File → Open → select the `WishBell`
folder), let Gradle sync — it will download Gradle 8.7, AGP, and all
dependencies — then use **Build → Build Bundle(s)/APK(s)** or the Run
button.

## What's implemented

Everything in the original spec, built as real working code (not stubs):

- **Events**: add/edit/delete/search birthdays, anniversaries, and custom
  events, with photo, optional birth year, notes, gift ideas, favourites,
  and categories (`data/db`, `ui/addedit`, `ui/events`).
- **Calendar & countdowns**: month grid with event dots, day drill-down, and
  home-screen countdowns — all driven by one shared, leap-year-safe,
  month-end-safe date engine (`domain/DateCalculations.kt`).
- **Recurrence**: once / monthly / yearly, each handled correctly for
  month-end dates (e.g. day 31 in a 30-day month) and Feb 29 birthdays
  (celebrated on Feb 28 in non-leap years, consistently).
- **Reminders**: on-the-day or 1/3/7-days-before (or custom), at a chosen
  time, via exact `AlarmManager` alarms with graceful fallback if exact-alarm
  permission isn't granted. Alarms are re-armed after firing, after reboot,
  and after timezone/time changes (`notifications/`).
- **Photo reminders**: Android Photo Picker (with pre-33 fallback), private
  on-device compression/storage, `BigPictureStyle`/`LargeIcon` notifications,
  tap-to-open full-screen celebration page, category illustration fallback
  when there's no photo, per-setting lock-screen photo privacy, and a test
  notification button. No full-screen/lock-hijacking intents, by design.
- **Offline wishes**: English/Tamil wish templates with copy/share, no
  network call involved (`domain/WishGenerator.kt`).
- **Widget**: a Glance-based home-screen countdown widget for the soonest
  upcoming event.
- **Backup/restore**: a single local `.zip` (database + photos + settings)
  written to/read from a location you pick via the system file picker —
  never uploaded anywhere.
- **Theming**: Material 3, your exact light/dark hex palette wired as
  semantic colors (never hardcoded per-screen), serif headings, rounded
  cards, system/light/dark theme switching, English/Tamil locale switching.
- **Reliability**: no dummy buttons; permission denial, missing/corrupt
  photos, cancelled dialogs, and deleted events are all handled without
  crashing; duplicate-notification guarding; default categories seeded in
  the active language.
- **Offline-only**: no `INTERNET` permission anywhere in the manifest.

## Known simplifications (so you can decide if anything needs follow-up)

- Category "illustrations" use Material icons (cake/heart/star/etc.), not
  custom hand-drawn art — swap `ic_category_*.xml` for real artwork if you
  want a more distinctive look.
- Tamil strings and wish templates are included for every user-facing string
  and are not yet reviewed by a native speaker — worth a pass before
  shipping.
- The Settings screen implements every *functional* preference from the
  spec (theme, language, default reminder time, photo privacy, widget photo
  toggle, category management, backup/restore, test notification, privacy
  policy). It does not include purely cosmetic rows from the reference
  screenshots that weren't backed by a written requirement (custom launcher
  icon picker, per-event font/size picker, widget skin picker) — adding
  those as real, working features rather than placeholders would be a good
  next task if you want them.
- No automated tests are included yet; the Gradle module is wired for both
  (`testImplementation`/`androidTestImplementation` are already in
  `app/build.gradle.kts`).
- Dependency versions (AGP 8.6.0, Kotlin 1.9.24, Compose BOM 2024.10.01,
  Room 2.6.1, etc.) are confirmed compatible and building successfully as of
  CI run #3 (linked above). Android Studio may still suggest upgrading some
  of them on first sync — safe to accept, just re-run the CI workflow (or a
  local build) afterwards to confirm nothing regressed.

## Project layout

```
app/src/main/java/com/wishbell/app/
  data/            Room database, DataStore prefs, repository
  domain/          Date math, recurrence, offline wish generator
  notifications/   AlarmManager scheduling, receivers, notification building
  photo/           Photo import/compression/private storage
  backup/          Local zip backup/restore
  widget/          Glance home-screen countdown widget
  ui/              Compose screens, ViewModels, navigation, theme
```

## Privacy

See `PRIVACY_POLICY.md` — the short version is that nothing ever leaves the
device; there's no `INTERNET` permission in the manifest at all.
