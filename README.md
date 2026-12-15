# WishBell

A fully offline Android birthday & event reminder app, built as a complete
Kotlin + Jetpack Compose Android Studio project.

## Build status (read this first)

**The source code below is complete, but it has not been compiled, tested,
or packaged into an APK/AAB in this session.** The sandbox this was built in
has:

- Java 21 and Gradle 8.14.3 installed, but **no Android SDK** (no
  `platform-tools`, no `build-tools`, no Android platform jars).
- **No outbound network access** to Google's Maven repo or Maven Central —
  only a small allowlist of package-manager hosts is reachable, and neither
  is on it. `pip`/`npm`-style installs work here; Gradle/Android dependency
  resolution does not.

I confirmed this isn't a project-file problem: running `gradle tasks
--offline` parses `settings.gradle.kts` and `build.gradle.kts` successfully
and fails only when it tries to *download* the Android Gradle Plugin —
i.e. Gradle itself is happy with the project, it just has nowhere to fetch
AGP, Kotlin, AndroidX, Compose, or Room from.

**What this means practically:** I cannot hand you a built APK/AAB or
report real test/emulator results from here, because none of that ran. Every
source file below was written carefully and reviewed by re-reading it, but
until a real compiler runs over it, I can't promise there's zero typo or API
mismatch anywhere — Android Studio's first sync/build will surface anything
like that immediately and such fixes are normally quick.

**To actually build it:** open this folder in Android Studio on a machine
with normal internet access (File → Open → select the `WishBell` folder),
let Gradle sync — it will download Gradle 8.7, AGP, and all dependencies —
then use **Build → Build Bundle(s)/APK(s)** or the Run button. If your
Claude network settings can be opened up to include Google's Maven repo and
Maven Central (an organization owner can do this under Capabilities), I can
attempt a real build/test pass directly in a future session.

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
  Room 2.6.1, etc.) are pinned to specific releases I'm confident exist and
  are mutually compatible; I have no live way to check for newer releases
  from this sandbox, so Android Studio may suggest upgrades on first sync —
  safe to accept them.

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
