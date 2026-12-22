# Nálada – native prototype (Kotlin + Jetpack Compose)

What it does: a private daily mood check-in. On "Dnes" you drag a multicolour orb to your shade of the day (named
shade, intensity and top-3 mood mix update live, with a light haptic tick on every change) and save it; once saved,
a swipe left opens "Chvilka pro tebe" (a 60-second tool and crisis lines). The companion Klíček grows with every saved
day. Kalendář, Vzorce (patterns), Obloha (a planetarium of your days) and a home-screen widget complete it.
Everything stays on the phone; the app has no internet access. Czech, Slovak and English: a Czech or Slovak phone
starts in its own language, any other phone in English, and Profil switches between the three at any time.

## Run on your phone
1. Open this folder in Android Studio (Ladybug or newer). Accept the Gradle sync / wrapper download prompt.
2. On the phone: Settings > About phone > tap Build number 7x > Developer options > enable USB debugging
   (or Wireless debugging).
3. Connect the phone, pick it in the device dropdown, press Run.

## Where to tune the feel
- `MoodBlend.kt`: mood anchor positions (`ax`, `ay`), `SPREAD` (smaller = sharper regions).
- `OrbPicker.kt`: gradient reach (`reach`), knob size, glow size (`ORB_GLOW`).
- `HomeScreen.kt`: the orb's size cap on Dnes (`minOf(360.dp, ...)`).
- `MoodBlend.kt`: intensity thresholds (`MODERATE_FROM`, `STRONG_FROM`) and shade slices (`PURE_HALF_DEG`, `MIXED_BELOW`).
- `Companion.kt`: growth stages (`Growth.fromDays`) and accessory unlocks (`Accessory.unlockDays`).
- `Tools.kt`: the 60-second tools' steps and seconds, and which tool fits which shade (`Tool.forShade`).
- `Mascot.kt`: how the companion moves per mood (`Motion`).

## v0.2
- Room database: one orb per day (`MoodEntry`: date, x, y). Saving again on the same day replaces it.
- Bottom navigation: Dnes / Kalendář. The calendar draws each saved day as a small orb; tap one for its mood mix.
- Reopening the app restores today's saved orb.

## v0.3
- **Vzorce** tab: this week as stacked mood-mix bars, last-30-days insight (most frequent mood) and a weekday pattern
  (only shown when a weekday clearly differs from the overall mood). Needs at least 7 recorded days.
- Crisis help dialog (112 + CZ and SK helplines) with a call button that opens the dialer.
  Numbers verified Dec 2026 - re-verify before each release (`Helplines.kt`).
- Debug builds only: "Debug: generate sample data" at the bottom of Vzorce fills the last 29 days.

## v0.4
- In-app language (Czech / Slovak), independent of the phone's language: chosen on first launch
  (suggests Slovak only if the phone is Slovak) and changeable in the new Nastavení tab.
  It drives all strings AND month/weekday names. Implemented in `MainActivity.attachBaseContext`.
- To re-test the first-launch screen: clear the app's storage (Settings > Apps > Nálada > Storage).

## v0.5
- Each day can carry trigger tags (sleep, work/school, people, exercise, family, health, money, weather) and a note
  (max 500 chars). Open it with "Poznámka a souvislosti" on the Dnes screen; it is saved with the orb.
- The Calendar shows tags and note for a tapped day. Vzorce adds a "Souvislost" line (a tag that clearly goes with one mood).
- Database v2 with a migration: entries from v0.2-v0.4 are kept. Notes stay on the device (backup is disabled).

## v0.6
- Daily reminder (Nastavení tab): on/off and a time (default 20:00). Notification text follows the in-app language.
  No notification if today's orb is already saved. Asks for the notification permission on Android 13+.
- Built on WorkManager (survives reboot/update, may be a few minutes late under battery optimisation).
  `ReminderWorker` re-schedules itself for the next day as its last step.

## v0.7 - softness
- Mascot (`Mascot.kt`): a round creature with a sprout whose color and face follow the dominant mood
  (happy, content, sleepy, sad, worried, grumpy). It sits next to the greeting and in empty states.
- Orb: breathing halo in the current mood color, soft gloss and rim. Pastel mood colors.
- Soft cards with tinted shadows, lavender-to-peach background, a short supportive phrase per mood after you drag.
- Tip: a rounded typeface (e.g. Nunito) would add more softness. Download the .ttf files, put them in `res/font/`
  and tell me; I will wire them into the theme.

## v0.8 - review fixes
- A save after midnight can no longer overwrite the previous day; Dnes starts a fresh draft on a new day.
- Debug sample data never overwrites existing entries (and is blocked outside debug builds).
- Reminders: a failed run no longer ends the chain; reminders more than 3 h late are skipped; time zone / clock change
  re-schedules; lock screen shows a neutral line only.
- Status/navigation bar icons stay dark in the phone's dark mode.
- Privacy switch (Nastavení): hides content in screenshots/recent apps (FLAG_SECURE). Default ON in release, OFF in debug.
- TalkBack: the orb exposes the current mood and one action per mood; weekday bars use full names. "0 %" pills are hidden.
- Release build: R8 + resource shrinking enabled (test a release build before shipping), Room schema export on.
- NOT done: database encryption and an app lock (needs a tested migration of existing data).

## v0.9 - living face
- The mascot now follows the orb's exact position instead of the dominant mood: every face feature (eye shape,
  brows, mouth curve/width, cheeks, sprout droop, tear / sweat drop / zzz) is a number blended over all six moods,
  so a few percent of change moves the face a little. Body color is blended too, and a spring smooths fast drags.
- Tuning: `FACE_SHARPNESS` in `Mascot.kt` (1 = same mix as the pills, 1.5-2 = more distinct faces).

## v1.0 - onboarding
- First launch: language -> 3 short pages (welcome, live orb demo with the mascot, privacy promise) -> app.
  Existing installs see the intro once on the next launch. Settings has "Zobrazit úvod" to replay it.
- The privacy text is true for this build: no INTERNET permission, no analytics/ads/network libraries, backup off.
  **If you ever add sync, analytics, crash reporting or any network access, these texts (ob3_*, privacy_promise,
  both languages) and the Play Store data-safety form must change first.**

## v1.1 - night sky (Obloha tab)
- Every saved orb is a star in a night-sky window: x = time, y = a stable wave plus per-date jitter. Drag to move,
  pinch to zoom, tap a star for date / mood mix / tags / note, arrows step to the previous/next star ("Dnes" jumps to the newest).
- Days in a row are joined into constellations (the line blends the two stars' colours); bigger stars = days with a note or tags.
- Month ticks along the bottom, slow twinkle (off when the phone's animations are off), drifting background stars.
- Debug build: "generate sample data" on Vzorce gives you 29 days of stars to fly through.

## v1.2 - planetarium (Obloha tab)
- The night sky is now a planetarium dome: a half-circle dome in a darkened hall, a landscape silhouette with a soft
  horizon glow, a Milky Way band, a faint star-chart grid and a vignette where the dome falls off into the dark.
- The flat timeline is wrapped around a celestial pole below the horizon (`DomeProjection` in `SkyModel.kt`), so stars
  rise on the left, culminate in the middle and set behind the hills on the right; dragging turns the sky like a
  planetarium projector. Each month start is a faint meridian line with its name along the horizon (year on the first
  label and on every January).
- Opening the tab dims the "house lights" (the dome fades from lit to night) and the stars come up; an occasional meteor
  crosses the sky. All of this, and the twinkle, is off when the phone's animations are off.
- The selected star gets the green presenter's pointer arrow and its date; long notes scroll inside the star card.
- The status bar and the bottom navigation turn dark while the planetarium is open.
- Tuning: `DomeProjection.POLE_BELOW` (smaller = stronger dome curve), `GroundHeight`, colours at the top of `SkyScreen.kt`.

## v1.2 - review fixes
- Android 12+: `allowBackup="false"` does not stop device-to-device transfer, which broke the "everything stays on this
  phone" promise. `res/xml/data_extraction_rules.xml` now excludes all data from cloud backup and device transfer.
- Build outputs (`app/build`, `.gradle`), `local.properties` and per-user `.idea` files are no longer in git (`.gitignore`
  added). Android Studio regenerates them; `local.properties` is re-created on the next sync.
- The sky's frame clock no longer runs when animations are off (it used to redraw 60x per second for nothing).
- versionName 1.2 / versionCode 2 (it still said 0.8).

## v1.3 - mascot moves with the mood
- The mascot's body movement now follows the orb, blended over all six moods like the face: joy hops with squash and
  stretch, calm breathes slowly, tiredness sways and sinks, sadness rests low, worry trembles softly, anger puffs up and
  holds still. Round eyes blink (slow, long blinks when tired; quick ones when worried); the sprout leaves flutter.
- Smoothness: the rhythm is an accumulated phase, so a mood change speeds the motion up or slows it down without a jump;
  all motion values ease toward the new mood (`MOTION_EASE_S` in `Mascot.kt`, default 0.6 s), and the face follows the orb
  on a softer spring. Per-mood tuning is in `motionOf(Mood)`.
- With the phone's animations off, the mascot holds still (the face still follows the orb).

## v1.4 - more granularity on the orb (gradient unchanged)
- **Intensity** from the distance to the centre: centre = mild, a mood's own spot = moderate, rim = strong
  (`Intensity` in `MoodBlend.kt`, thresholds `MODERATE_FROM` / `STRONG_FROM`). Shown as 1-3 dots under the name.
  Faint rings at the thresholds fade in on the orb only while your finger is on it.
- **Named shades**: the orb is read as 12 equal 30-degree slices around the centre (each mood, then the blend with its
  neighbour: Spokojenost, Uvolnění, Sklíčenost, Bezradnost, Napětí, Zápal) plus "Smíšené pocity" in the middle
  (`Shade`, tuning `PURE_HALF_DEG`, `MIXED_BELOW`). Names live in `strings.xml` (shade_*) - adjust the wording freely.
- One readout (`MoodReadout`: name, intensity, pills) on Dnes, Kalendář, the star card and the onboarding demo.
  TalkBack reads the name and intensity too. A light haptic tick on every change of shade or intensity.
- The mascot moves less near the centre and more at the rim (a mood's own spot moves exactly as before).
- No database change: both values come from the x/y every entry already has, so past days get them too.

## v1.5 - companion, widget, month card, 60-second tools
- **Klíček / Klíčok, a growing companion** (instead of a pet): the sprout on the mascot's head grows with the TOTAL number
  of saved days - 2 leaves, 3 leaves, a bud (14), a flower (30), two flowers (60). No streaks, it never wilts, a missed
  day costs nothing. Accessories unlock at 3/7/12/18/25/35 days and stay unlocked. Tap the mascot on Dnes to rename it,
  see the next stage and pick an accessory (`Companion.kt`, `CompanionSheet.kt`; drawing in `Mascot.kt`).
- **Home-screen widget** (2x2, resizable): the companion with today's face, its name and "Jak se dnes máš?" or
  "Dnešek je zaznamenaný". No mood name, notes or tags on the home screen. Tap opens the app (`MoodWidget.kt`).
- **Share the month** (Kalendář → Sdílet měsíc): a 1080x1920 night-sky card - the month's constellation (one star per
  saved day), the companion with the face of the most frequent shade, number of days, top 3 shades. Notes, tags and
  single dates are never on it. Shared through the system share sheet (FileProvider); the app still has no internet.
- **60 s pro tebe** on Dnes: a guided minute picked by the current shade - Pomalý dech (anxious, mixed), Vytřepat to
  (angry), 5-4-3-2-1 (sad), Protáhnout se (tired, calm), Vychutnat si to (joy; can add the moment to today's note).
  The orb paces the steps, a soft haptic tick marks each new step, the screen stays on. Other tools one tap away (`Tools.kt`).
- Onboarding has a 4th page (before privacy): meet the companion, name it, tap it to preview how it grows, and
  where to find and dress it later.
- Fixes: tab labels shrink to fit on one line ("Nastavení"/"Nastavenia" wrapped on narrow phones, `FitText`);
  the orb on Dnes sizes itself to the free space so its glow no longer runs over the text (`ORB_GLOW`).
- No database schema change (only a COUNT query).

## v1.6 - calmer Dnes (versionName 1.6)
- The orb is the centre of Dnes again: it takes all the free space. Removed the "Nálada dnes" label; under the readout
  there is only one row of links and the save button.
- **Chvilka pro tebe**, a second page of Dnes (no new tab), reached by swiping left - but only once today is saved.
  It holds the 60-second tool suggested for today's shade (others as chips) and "Potřebuješ s někým mluvit?" with the
  crisis lines. After saving, a quiet "Pro tebe ›" link with page dots appears next to "Poznámka a souvislosti"
  (also the way in for TalkBack, which reads it as "Chvilka pro tebe"). Dragging on the orb never turns the page
  (`ForYouPage.kt`, `HomeScreen.kt`). The "60 s pro tebe" button from v1.5 moved here.
- Crisis lines stay available on Vzorce at any time, saved or not.
- Bigger orb: the header is one line (24 sp title, 64 dp mascot), the readout pills are compact (one row on most
  phones), and "Poznámka a souvislosti" shares a row with "Pro tebe ›". The orb box spans the full screen width so
  only its soft glow reaches the edges, and its size cap is 360 dp. On a 392 x 740 dp screen the orb grew from about
  220 to 306 dp.
- The orb no longer changes size while dragging: everything under it has a fixed height (the phrase is one line that
  shrinks to fit, the pills are always one row of three equal slots, `FitText` picks its size in one pass and keeps
  its height). Before, 2 vs 3 pills or a wrapped phrase changed the leftover height and the orb jumped.

## v1.7 - launch prep
- **Target API 36** (T1, versionName 1.7 / versionCode 5). `compileSdk = 36`, `targetSdk = 36`, minSdk stays 26.
  Toolchain: AGP 9.5.3, Gradle 9.9.4 (the Gradle wrapper, `gradlew` / `gradlew.bat`, is now in the repo), Kotlin 2.5.0
  (AGP 9 compiles Kotlin itself, so the `kotlin-android` plugin is no longer applied in `app/`), Compose compiler plugin
  2.5.0, KSP 2.3.15. Libraries: Compose BOM 2026.06.01 (UI 1.11.4, Material3 1.4.0), activity-compose 1.13.0,
  core-ktx 1.18.0, lifecycle 2.10.0, Room 2.8.5, WorkManager 2.12.0. These are the newest stable versions that still
  compile against API 36: Compose 1.12+, core 1.19+ and lifecycle-runtime-compose 2.11+ require `compileSdk = 37`.
  Moving to 37 later changes nothing at runtime (the target stays 36), it only unlocks those updates.
- Android 16 checks: the app was already edge-to-edge (`enableEdgeToEdge`, Scaffold insets, `safeDrawingPadding` in the
  full-screen dialogs and onboarding). Predictive back is on by default: on "Chvilka pro tebe" back now returns to the
  orb instead of leaving the app (`BackHandler` in `HomeScreen.kt`); sheets and dialogs close on back as before.
  No orientation or resizability locks exist in the manifest, so large screens are unaffected by the new rule.
- Merged release manifest: same permissions as v1.6 (POST_NOTIFICATIONS; WorkManager's WAKE_LOCK, ACCESS_NETWORK_STATE,
  RECEIVE_BOOT_COMPLETED, FOREGROUND_SERVICE; core's DYNAMIC_RECEIVER_NOT_EXPORTED). Still no INTERNET.
- Deprecations fixed: `quadraticBezierTo` -> `quadraticTo` (`Mascot.kt`, same curve), an unused `runCatching` result
  (`Recap.kt`).
- NOT done: running the release APK on API 36 and API 26-28 emulators (no emulator images on the build machine), so
  the insets, predictive back, landscape/tablet layouts and the reminder have only been checked in code. Known in
  landscape: Obloha pads only the status bar, so a side navigation bar can cover its edge (scope freeze, not changed).
- **Save waits for the orb** (T2): on a day that is not saved yet, "Uložit dnešní orb" is disabled until the first drag
  or TalkBack mood action (both set `orbTouched` in `HomeScreen.kt`; adding tags or a note alone does not). Before, an
  untouched Save recorded the starting point next to Klid. Same height and place; disabled colour `SAVE_DISABLED_BG` with Muted text (about 5.2:1). Re-saving a
  saved day works as before.
- **The savouring note is stored at once** (T3): in "Vychutnat si to", "Přidat do dnešní poznámky" now writes the
  moment straight into today's saved entry (`MoodDao.updateDetails`, an UPDATE of note and tags only, no schema change;
  `MoodViewModel.updateTodayDetails`, which reads the date at the moment of the call). Before, it only went into the
  in-memory draft and was lost on a new day or when the app was closed. The append rule (new line, trailing blank
  lines dropped, capped at `NOTE_MAX`) is `appendToNote` in `DetailsSheet.kt`, tested in `NoteTest`.
  `updateDetails` also refreshes `updatedAt`, so a later backup merge (T9) sees the edit as newer.
- **Tags and note save themselves once today is saved** (T4): closing "Poznámka a souvislosti" (Hotovo, back or a
  swipe down) stores changed tags and note via `updateTodayDetails` (`detailsChanged` in `DetailsSheet.kt` skips the
  write when nothing changed). The button now compares only the orb, so it keeps saying "Uloženo" after a details-only
  change; an orb move still needs Save, as before. Before the first save of the day, details wait in the draft.
  NOT covered: if the app is killed while the sheet is still open, those edits stay in the draft only.
- **Reminder offer in onboarding** (T5): a 5th, last page "Připomenout ti to večer?" with a time row (default 20:00,
  the same system picker as Nastavení: `showReminderTimePicker` in `ReminderUi.kt`) and "Ano, připomeň mi" / "Teď ne".
  "Ano" asks for the notification permission only then (Android 13+), and turns the reminder on and schedules it
  (`enableReminder` in `Reminder.kt`). A refusal keeps it off without asking again and is remembered
  (`ReminderPrefs.notifDenied`), so Nastavení shows the existing `notif_blocked` hint later. "Teď ne" changes nothing
  (on a replay of the intro an existing reminder stays as it is). Skip still jumps to the privacy page first (the page
  everybody should see), and from there to the reminder page; neither is skipped. Existing installs do not see
  onboarding again.
- Six reminder texts per language (`notif_text_1`..`notif_text_6`, replacing `notif_text`), picked by day of year
  (`notifTextIndex`, tested in `NotifTextTest`; consecutive days never repeat). The lock-screen line stays the neutral
  `notif_public_text`. To add or drop texts, edit `NOTIF_TEXTS` in `Reminder.kt` and both strings.xml files.
  The new Slovak texts are marked `TODO: SK proofread`.
- **Nastavení: Pomoc and O aplikaci** (T6, `AboutUi.kt`). "Pomoc" opens the existing crisis-lines dialog
  (`HelpDialog`), now reachable from Nastavení as well as Vzorce. "O aplikaci" shows the version name, "Zásady ochrany
  soukromí" (opens `PRIVACY_POLICY_URL` in the browser), "Licence open-source knihoven" (an in-app list,
  `OPEN_SOURCE_LIBRARIES`, all Apache 2.0, with a link to the licence text), "Napsat vývojáři" (a mail app with the
  version in the subject, address `FEEDBACK_EMAIL`) and the disclaimer ("Nálada není zdravotnický prostředek…").
  Opening a browser or mail app goes through the system; the app still has no INTERNET permission. If no app can open
  the link, a short toast says so.
- **Founder to supply:** `PRIVACY_POLICY_URL` and `FEEDBACK_EMAIL` at the top of `AboutUi.kt` are placeholders on
  example.com (marked `TODO(founder)`). Replace both before the closed test.
- The disclaimer uses the plan's two sentences in both languages (the store text in `docs/Nalada-marketing-input.md`
  also has "Při ohrožení života volej 112", which the help dialog already covers). New Slovak strings are marked
  `TODO: SK proofread`.
- **Launcher icon, splash, no white flash** (T7). The manifest now has `android:icon` / `android:roundIcon`: an adaptive
  icon (`mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`) with background, foreground and **monochrome**
  layers, so Android 13+ can show it as a themed icon. The artwork is a **placeholder** (a soft lavender-to-peach orb
  with a gloss, vectors in `drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml`,
  `ic_launcher_monochrome.xml`); the designer's files can replace them under the same names (keep the foreground inside
  the 66 dp safe zone).
- Splash: `androidx.core:core-splashscreen:1.2.0` (the only new library; no permissions). `res/values/themes.xml` has
  `Theme.Nalada.Splash` (lavender `launch_background` from `colors.xml`, the orb icon) and `Theme.Nalada`, the previous
  `Theme.Material.Light.NoActionBar` with a lavender window background, as the post-splash theme. `MainActivity` calls
  `installSplashScreen()` before `super.onCreate`. The merged release manifest has the same permissions as in T1.
- NOT done: the optional rounded font (Nunito) — it needs the font files downloaded into `res/font/` first. Not checked
  on a device: the icon in the launcher, the themed icon, and the splash (no emulator on the build machine).
- **Phase 1 hardening** (T8): the logic Phase 1 added sits in small pure helpers with JVM tests: `appendToNote` and
  `detailsChanged` (`NoteTest`), `notifTextIndex` (`NotifTextTest`) and `onboardingSkipTarget` (`OnboardingTest`: Skip
  never passes the privacy page or the reminder offer). 73 unit tests pass (59 before v1.7); a clean debug and release
  build (R8 + resource shrinking) succeed without compiler warnings. CS and SK strings have the same 203 keys.
- **Still to do by hand before the closed test** (no device or emulator was available to Claude Code): install the
  release build on a real phone and on API 36 and API 26-28 emulators, then check save, tags/note (T3/T4: add a moment
  or change tags on a saved day, kill the app, reopen), the disabled Save on a new day (T2, also with TalkBack),
  calendar, Vzorce, Obloha, widget, share month, a 60-second tool, onboarding on a fresh install with the reminder
  (allow and deny), a reminder at a near time, Nastavení links, the launcher and themed icon, the splash, predictive
  back on "Chvilka pro tebe", and landscape / a tablet.
- Build machine note: if Gradle cannot download dependencies behind an antivirus that scans HTTPS (PKIX errors), give
  Gradle a truststore that includes the antivirus root certificate (`-Djavax.net.ssl.trustStore=...`); nothing about
  this is stored in the repo.
- **Záloha: export and import** (T9, Phase 2). Nastavení has a new "Záloha" card with "Uložit zálohu", "Obnovit ze
  zálohy" and "Uložit jako tabulku (CSV)". Files go only where the user picks them in the system file picker (Storage
  Access Framework): no storage permission, no network; the merged manifest is unchanged.
  - Format (`Backup.kt`, pure Kotlin + the platform's org.json): `{"app":"cz.nalada.app","format":1,"exportedAt":…,
    "companion":{"name":…,"accessory":…},"entries":[{date,x,y,savedAt,note,triggers}]}`, file name
    `nalada-zaloha-YYYY-MM-DD.json`. `companion.name` is left out while the companion has its default name, so the
    default stays language-dependent on the new phone.
  - Import checks `app` and `format` (a newer format is refused with "Tahle záloha je z novější verze…"), clamps x/y to
    the orb, normalises tags, caps notes at `NOTE_MAX` and skips malformed rows. Files over `BACKUP_MAX_BYTES` (10 MB)
    are refused. A summary comes first ("Načteno 142 dní. 3 už v telefonu jsou – ponechám tu novější verzi."), then
    "Obnovit". Merge by date: the newer `savedAt` wins, a tie keeps the phone's version, and days that are only on the
    phone are never touched. Afterwards the widget and companion are refreshed (the day count comes from the database).
  - Companion (founder's decision): the file's name and accessory fill in only what is still default on this phone
    (never renamed, no accessory chosen); a companion customised here is kept (`companionToApply`).
  - CSV: date, shade, intensity, top mood, tags, note in the current language; UTF-8 with BOM, semicolon-separated
    (Czech and Slovak Excel use `;` as the list separator), file name `nalada-tabulka-YYYY-MM-DD.csv`. Export only.
  - Tests: `BackupTest` (20 tests: round trip, merge rules, malformed rows, empty and non-JSON files, a future
    format, companion rule, CSV quoting). `org.json:json` is a **test-only** dependency, because android.jar's org.json
    is a stub on the JVM; the app ships nothing new.
  - New Slovak strings are marked `TODO: SK proofread`. NOT done: the device A -> device B check (export, import,
    compare calendar, Obloha, companion stage, Vzorce) and a release-build export/import on a device; the privacy texts
    (`ob3_p1`, `ob3_note`, `privacy_promise`) still say nothing about backups until T12.
- **Delete a day, delete everything** (T10). Kalendář: under a tapped day's detail, "Smazat tento den" asks first
  ("Smazat tento den?", the date, "Vrátit to nejde.") and then removes that one entry (`MoodDao.delete`). Nastavení: a
  separate "Smazat data" card with "Smazat všechna data" in a warning red (`DANGER` in `BackupUi.kt`). Its dialog lists
  what goes, offers "Nejdřív uložit zálohu" (the T9 save) and only then "Smazat vše". It deletes every entry
  (`deleteAll`), the companion's name and accessory and the reminder settings, cancels the scheduled reminder and
  updates the widget and companion. The language, the finished onboarding and the privacy switch stay
  (`DELETE_ALL_PREF_KEYS` in `DataReset.kt`, tested in `DataResetTest`; a new prefs object with personal data must
  add its keys there). The companion and reminder prefs keys are now named constants (`CompanionPrefs.KEYS`,
  `ReminderPrefs.KEYS`).
- If today is deleted, Dnes starts a fresh draft, so a later Save can't bring the deleted note or tags back.
- New Slovak strings are marked `TODO: SK proofread`. NOT checked on a device: both deletions with the widget on the
  home screen, and the companion stage dropping back after "Smazat všechna data".
- **Fill in or edit the last 7 days** (T11). In Kalendář, an empty day from yesterday back to 7 days ago can be tapped
  ("Doplnit den"), and a saved day in that window gets "Upravit den" next to "Smazat tento den". Both open
  `DayEditorDialog` (`DayEditor.kt`): the same orb, readout, tags and note sheet as Dnes, saved with
  `MoodViewModel.saveDay(date, …)`. A new day's Save waits for the orb to be touched, as on Dnes; closing without
  saving changes nothing. The day then counts everywhere (Obloha, Vzorce, the companion's day count, the widget).
- The window is `EDIT_WINDOW_DAYS = 7` in `CalendarModel.kt`, with `isEditableDay` and `canShowNextMonth` tested in
  `EditWindowTest`. **Today is not in the window**: it is edited on Dnes, so two drafts of the same day never compete.
  Older saved days stay read-only with a calm hint ("Doplnit nebo upravit jde jen posledních 7 dní."); older empty
  days are plain numbers. The "›" arrow stops at the current month. No "missed" wording anywhere.
- `saveDay` also refuses a future date, whatever the UI offers. New Slovak strings are marked `TODO: SK proofread`.
  NOT checked on a device: the tags/note sheet opening on top of the editor, and TalkBack on the empty-day cells.
- **Privacy texts updated for backups** (T12, wording approved by the founder on 2026-12-17). With T9 the entries can leave the
  phone, but only as a file the user saves; the texts now say so. Old -> new, for the store listing and the Play Data
  safety form:
  - `ob3_p1` CS: "Všechno zůstává jen v tomto telefonu." -> "Všechno zůstává jen v tomto telefonu – pokud si neuložíš
    zálohu." SK: "Všetko ostáva len v tomto telefóne." -> "Všetko ostáva len v tomto telefóne – ak si neuložíš zálohu."
    (The plan suggested "pokud si sám neuložíš"; "sám" is masculine, so it was left out to address everyone.)
  - `ob3_note` CS: "Pozor: bez zálohy záznamy zmizí při odinstalování aplikace nebo ztrátě telefonu." -> "Zálohu si
    můžeš kdykoli uložit v Nastavení. Bez ní záznamy zmizí při odinstalování aplikace nebo ztrátě telefonu."
    SK: "Pozor: bez zálohy záznamy zmiznú pri odinštalovaní aplikácie alebo strate telefónu." -> "Zálohu si môžeš
    kedykoľvek uložiť v Nastaveniach. Bez nej záznamy zmiznú pri odinštalovaní aplikácie alebo strate telefónu."
  - `privacy_promise` CS: "Tvoje záznamy zůstávají jen v tomto telefonu. Aplikace nemá…" -> "Tvoje záznamy zůstávají
    jen v tomto telefonu, pokud si je neuložíš do zálohy nebo tabulky. Aplikace nemá…" (rest unchanged).
    SK: "Tvoje záznamy ostávajú len v tomto telefóne. Aplikácia nemá…" -> "Tvoje záznamy ostávajú len v tomto
    telefóne, ak si ich neuložíš do zálohy alebo tabuľky. Aplikácia nemá…" (rest unchanged).
  - Still true and unchanged: `ob3_p2` (no server, no account, no internet), `ob3_p3` (nothing sold or shared).
  - **Founder to update to match:** the store descriptions in `docs/Nalada-marketing-input.md` ("Záznamy zůstávají
    jen v tomto telefonu a nezálohují se do cloudu…") and the Data safety answers (still: no data collected or shared;
    the backup is a user-initiated file export). Slovak texts are marked `TODO: SK proofread`.
- **Crisis help, reachable and dated** (T13). The help dialog ends with "Ověřeno: 12/2026", from
  `HELPLINES_VERIFIED = "2026-12"` in `Helplines.kt` (update it only with the founder's re-verification). Each helpline
  can carry an optional `chatUrl` that shows a "Chat" button opening the service's web chat in the browser; **none is
  set** (`TODO(founder)`), so every line stays phone-only until a verified URL is supplied. No number was changed.
  The dialog is reachable from Dnes after saving ("Chvilka pro tebe"), Vzorce and Nastavení › Pomoc.
- After saving a strong difficult shade (the sad, anxious and angry family at strong intensity: `DIFFICULT_SHADES`
  and `isStrongDifficult` in `MoodBlend.kt`; "Zápal" is not in it), the "Pro tebe ›" link on Dnes gets a soft lavender
  tint for that day (`FOR_YOU_HIGHLIGHT` in `HomeScreen.kt`). No pop-up, no extra line, same size, so the orb does not
  move. Tests: `HelpTest`. NOT checked on a device: how the tint looks next to "Poznámka a souvislosti".
- **Room safety net** (T14). `MigrationTest` (Robolectric, JVM only) creates a database exactly as v1 left it, opens
  it with the app's own migrations and checks every entry survives unchanged and takes notes/tags afterwards. Room
  also validates the upgraded schema against the entity. It also checks that the migration chain has no gaps up to
  `DB_VERSION` and that the current schema is exported. `NaladaDb` and the test share `ALL_MIGRATIONS` in `Db.kt`,
  so the test always runs the real chain. For a v3: add `MIGRATION_2_3` to that list, keep this test, add one
  starting from v2.
- New test-only dependencies: `org.robolectric:robolectric` 4.18.1 and `androidx.test:core` 1.7.0. Nothing changes
  in the APK: the merged release manifest still has the same 6 permissions and no INTERNET. The first test run
  downloads Robolectric's Android runtime jar from Maven Central (once, cached by Gradle).
- **R8 check of export/import.** `org.json` comes from Android itself, so it is not packaged in the APK and R8 cannot
  strip it; `Backup.kt` uses no reflection. Confirmed on a real phone (Huawei P smart 2019, Android 10) with the
  release build: export, then "Smazat všechna data", then import, then export again gave identical files, and the
  phone's original 28 entries matched its database copy taken before the test, field for field.
- **Release smoke test (T8 list) on that phone**, all passed with no crash in the log: save with tags and note,
  Kalendář (incl. T11 fill-in, the stopped "›" arrow and the 7-day hint), Vzorce, Obloha, share month (system share
  sheet opens), a full 60-second tool, crisis help with "Ověřeno: 12/2026", reminder (WorkManager's `ReminderWorker`
  starts in the release build and reschedules for 20:00), licences, delete all (reminder job cancelled, Dnes reset).
  Nothing behaved differently from the debug build.
- NOT checked: anything visual (the app's "Skrýt obsah na snímcích obrazovky" switch was on, so no screenshots), the
  widget on the home screen, a reminder notification actually appearing, TalkBack itself (the empty day cells may
  read the day number twice: "14., bez záznamu, 14"). Real release signing is still the founder's upload key;
  the test APK was signed with the debug key.

- **No intensity rings on the orb.** The faint white circles that faded in at the mild/moderate/strong thresholds while
  dragging broke up the smooth gradient, so they are no longer drawn (`OrbPicker.kt`). The mechanism is unchanged:
  intensity is still read from the distance to the centre (`Intensity.of`, thresholds `MODERATE_FROM` /
  `STRONG_FROM` in `MoodBlend.kt`), shown under the orb with its dots, felt as a haptic tick when it changes, and read
  out by TalkBack. NOT done: no other cue replaces the rings while dragging.
- **Crisis and help links never crash** (T15, Critical C1). Every intent that leaves the app now goes through
  `ExternalIntents.kt`: `openDial` (ACTION_DIAL, no permission), `openWeb`, `openMail`, `openNotificationSettings`
  (falls back to the app-info page), `openShareSheet` and `copyToClipboard`. Each catches `ActivityNotFoundException`
  and `SecurityException` and returns false instead of throwing. `LocalUriHandler` is gone from the app (it turned a
  missing app into a crash); T17 adds the CI grep that keeps it out.
- In the crisis dialog, when a call cannot start (Wi-Fi tablet, Chromebook, some work profiles), a second dialog shows
  the line's name, the number in large text and "Kopírovat číslo" (clipboard, no permission; a short "Číslo
  zkopírováno" toast). A missing browser for a chat link, privacy page or licence, a missing mail app, or no
  notification settings screen now shows the existing "no app to open" toast. Pure helpers `dialString` and
  `numberToShow` are tested in `ExternalIntentsTest`. New strings `help_no_dialer`, `copy_number`, `number_copied`
  (SK marked `TODO: SK proofread`).
- NOT checked on a device without a dialer: no emulator is available here, and disabling the Phone app on the
  founder's phone is a system change. It is on the phone smoke-test checklist (optional step).
- **Release-config check, placeholders kept for now** (T16, High H1). `releaseConfigProblems(url, email)` in
  `ReleaseConfig.kt` reports `example.com`, `TODO` (any case), spaces, a privacy URL that is not `https://`, and an
  email without exactly one `@` and a domain. `ReleaseConfigTest` tests the rule and checks that today's placeholders
  are caught. **Founder decision (17 Dec): keep the placeholders until the privacy page and mailbox exist**, so the
  test of the real values, `theShippedValuesAreReal`, is `@Ignore`d with a TODO.
- **Still to do before any Play upload:** put the real `PRIVACY_POLICY_URL` and `FEEDBACK_EMAIL` into `AboutUi.kt`
  and remove that `@Ignore` in the same commit. The release-candidate build made today still opens
  `example.com` from "Zásady ochrany soukromí" and writes to `TODO@example.com` from "Napsat vývojáři".
- **Signed release builds and versioning** (T18). `app/build.gradle.kts` signs release builds when it finds the upload
  key in `keystore.properties` (repo root, gitignored) or in the environment variables `NALADA_KEYSTORE`,
  `NALADA_STORE_PW`, `NALADA_KEY_ALIAS`, `NALADA_KEY_PW`; without them the release stays unsigned, as before.
  `.gitignore` now blocks `keystore.properties`, `*.jks` and `*.keystore`. Version is **1.7.0 / versionCode 6**, the
  first closed-test upload.
- `.github/workflows/release.yml` runs on `v*` tags: unit tests, a signed `bundleRelease` from four GitHub secrets
  (`NALADA_KEYSTORE_B64` plus the three passwords/alias), an INTERNET check on the release manifest, a signature
  check, and the `.aab` as an artifact. `gradlew` is now executable in git so Linux runners can start it.
- `docs/RELEASE.md`: creating and backing up the upload key, `keystore.properties`, the GitHub secrets, versioning,
  the release flow, and resetting a lost upload key through Play.
- Checked here: the release build stays unsigned without signing values; with values (the debug key, for a local test
  only) both `app-release.apk` and `app-release.aab` come out signed and verify. NOT done: the founder's upload key does
  not exist yet, so no Play-uploadable bundle was built and the tag workflow has not run ("Done when: tag
  `v1.7.0-ct1` produces a signed AAB that Play internal testing accepts" is still open).
- **Bottom bar with real icons; "Nastavení" becomes "Profil"** (T26, founder decision of 18 Dec; a new ticket number,
  not yet in the plan). Each of the five tabs now has its own outline icon instead of an 8 dp dot: a sun (Dnes), a
  calendar sheet (Kalendář), rising bars (Vzorce), stars (Obloha) and head-and-shoulders (Profil). The icons are our
  own vector drawables (`res/drawable/ic_tab_*.xml`), so no icon library was added. The last tab is now called
  "Profil" (CS and SK); it holds the same things as before: language, reminder, privacy, backup, deleting data, help
  and "O aplikaci". "Profil" fits its slot at full size, where "Nastavení"/"Nastavenia" had to shrink.
- Texts that named the tab now say "v Profilu" (SK "v Profile"): `ob_rem_body` and the T12 privacy text `ob3_note`
  (**founder to re-approve**: only the place name changed). The string key `tab_settings` is now `tab_profile`.
- NOT done: no device or screenshot check of the icons (the phone was not connected); no terms-and-conditions page
  (none exists; Play does not require one, the privacy policy link stays). "Profil" is about you and your data on
  this phone; there is still no account.
- **T27: English as a third language; language picker is a drop-down.** All 252 strings now also live in
  `res/values-en/strings.xml` (my translation, marked "TODO: EN proofread"; English plurals use one/other only).
  Profil › Jazyk shows one row with the current language and opens a short menu (Čeština, Slovenčina, English, each named
  in itself) instead of a radio list. The first-start screen keeps one big button per language (now three) and reads
  "Zvol jazyk · Zvoľ jazyk · Choose language". A phone in Czech or Slovak still gets that language suggested; any other
  phone language now gets English (it used to get Czech): `LanguagePrefs.suggestedFor`. An unknown stored language falls
  back to the suggestion. New `LanguageTest` fails if a key is missing in any language or a translation changes the
  placeholders, so CLAUDE.md rule 2 now says "all three languages". NOT done: the English privacy texts (`ob3_*`,
  `privacy_promise`) need the founder's approval like the Czech ones did under T12; the Play listing is still CS/SK only;
  helpline names stay in Czech/Slovak because they are the services' own names; Obloha's star dates keep the "d. M."
  pattern (scope freeze), which reads fine in English as "18. 12.".
- **T28: Dnes shows that "Chvilka pro tebe" is one swipe away.** Once today is saved, two page dots sit under the Save
  button (in the page's bottom padding, so the orb does not move) on both pages; TalkBack reads them as "Strana 1 z 2".
  The dots that used to sit inside the "Pro tebe ›" link moved there, so the link is just text now. Once per install,
  0.7 s after the first save (or on the first visit to an already saved day after updating), the second page slides in
  about a quarter of the screen and back. With "remove animations" there is no slide, only the dots. Tune in
  `ForYouHint.kt` (`PEEK_FRACTION`, `PEEK_MS`, `PEEK_DELAY_MS`); the "already shown" flag `for_you_peek_done` survives
  "Smazat všechna data" because it is not personal data. NOT done: the page still only exists after saving (product
  decision: check in first); no new strings were needed.
- **T29: Play delivers every language; checks for the newest Android.** The app picks its language itself, but from an
  App Bundle Play installs only the strings for the phone's language, so a Czech phone switched to English or Slovak
  would have stayed Czech (debug and sideloaded APKs hid this). `bundle { language { enableSplit = false } }` in
  `app/build.gradle.kts` now ships all three; checked in the bundle's `BundleConfig.pb`. Also: the byte-order marks in
  `Backup.kt` are written as `\uFEFF` instead of invisible characters (lint error, same behaviour). Checked for Android
  17 without an emulator: the release APK passes `zipalign -c -P 16` and its only native library
  (`libandroidx.graphics.path.so`) has 16 KB-aligned segments, so it meets Play's 16 KB page-size rule. NOT done: no run
  on an Android 17 (API 37) emulator yet (needs a system image download); `targetSdk` stays 36, which Play accepts for
  the January launch; the remaining Compose lint findings (locale read in composition and similar) are code quality,
  not crashes, and are left for later.

## v1.8 - complete, private, bug-free

Work queue: `docs/Nalada-v1.8-ClaudeCode-tasks.md` (order at the top of the file).

- **T30: The daily reminder uses AlarmManager; WorkManager is gone.** WorkManager was the only library that added
  permissions the app does not need (ACCESS_NETWORK_STATE, WAKE_LOCK, FOREGROUND_SERVICE) plus its own services,
  receivers and start-up code. `ReminderScheduler` keeps its API (`sync`, `schedule`, `cancel`), so no caller changed;
  it now sets one **inexact** `setAndAllowWhileIdle(RTC_WAKEUP, …)` alarm (fires in Doze, may be a few minutes late, no
  exact-alarm permission). The new `ReminderReceiver` (not exported, reached only by our immutable explicit
  PendingIntent) runs the old worker logic off the main thread with `goAsync()`: post only if the reminder is on, the
  alarm is not over 3 hours late and today is not saved, and always set the next day's alarm while the reminder is on
  (`reminderOutcome`, tested in `ReminderFireTest`). `TimeChangeReceiver` now also handles `BOOT_COMPLETED` and
  `MY_PACKAGE_REPLACED`, because alarms do not survive a reboot or update; `RECEIVE_BOOT_COMPLETED` is declared by the
  app itself now. Users updating from 1.7 need nothing: `MainActivity` already calls `sync()` on start, and the old
  WorkManager job disappears with the library. WorkManager is also gone from the licence list.
  **Merged release manifest, `uses-permission` (exactly these 3):** `android.permission.POST_NOTIFICATIONS`,
  `android.permission.RECEIVE_BOOT_COMPLETED`, `cz.nalada.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`
  (androidx.core, signature-level, internal to the app). No INTERNET, ACCESS_NETWORK_STATE, WAKE_LOCK,
  FOREGROUND_SERVICE or `*_EXACT_ALARM`; no `<queries>`. Components left: MainActivity (launcher), the widget,
  FileProvider, ReminderReceiver, TimeChangeReceiver (all not exported), androidx.startup and Room's unused
  invalidation service (not exported), ProfileInstallReceiver (exported but guarded by `android.permission.DUMP`).
  NOT done yet: the device checks (reminder 2 minutes ahead with and without the app open, after a reboot, quiet after
  saving, cancelled when switched off and by "Smazat všechna data") and the Doze check on an Android 14+ emulator
  (`dumpsys deviceidle force-idle`, `dumpsys alarm`); WorkManager's leftover internal database file
  (`androidx.work.workdb`, no user data) stays in app storage until uninstall.
- **T31: The Dnes draft survives tab switches, process death and changes made elsewhere.** Four bugs from the
  19 Dec review (R1, R2, M4, L1). (1) A quick look at Kalendář threw away an unsaved orb, tags and note: `MainActivity`
  now wraps the tabs in `rememberSaveableStateHolder().SaveableStateProvider(tab)`, so each tab keeps its saved state.
  (2) After process death, "not loaded yet" looked like "today was deleted" and reset the draft: `vm.today` is now a
  `TodayState` (`Loading` / `Loaded(date, entry)`, `DraftSync.kt`). (3) A draft could overwrite a newer today brought
  in by an import: Dnes remembers (saveable) the `updatedAt` it last loaded or wrote, and the ViewModel remembers its
  own write timestamps (`isOwnWrite`), so its own save coming back is only synced, while a change made elsewhere
  reloads the saved values. (4) Closing the details sheet after midnight updated the new day: `updateTodayDetails` now
  takes the date of the entry being edited. The decision is the pure `draftAction` (KEEP / SYNC / LOAD / RESET), tested
  in `DraftSyncTest`. A change made elsewhere wins over an unsaved orb move (the import is the newer, deliberate act).
  NOT done: the device checks (draft survives Dnes → Kalendář → Dnes; with "Don't keep activities" an open details
  sheet comes back with its text; an import with a newer today shows on Dnes and closing the sheet keeps it).
- **T32: Reminder and widget taps resume the app; the reminder goes away once today is saved.** Both used
  `NEW_TASK | CLEAR_TOP` without `SINGLE_TOP`, which finished the running screen and started a new one, so a tap while a
  draft or the 7-day editor was open threw it away (R3). Both now use `openAppPendingIntent` (`AppIntents.kt`): the
  launcher's own intent with `NEW_TASK | RESET_TASK_IF_NEEDED`, immutable, one request code each, so a running app comes
  to the front as it was (`AppIntentsTest` guards the flags). The reminder notification has a fixed id and is removed by
  `Notifier.clear` after saving today (Dnes, or the editor when the day is today) and after "Smazat všechna data" (R8).
  NOT done: the device check (Kalendář with the 7-day editor half-filled, tap the widget or the reminder → the same
  editor; after Save the notification is gone); a restore that brings in today does not clear the notification.
- **T19: Restore and "Smazat všechna data" finish even if the screen goes away; nothing is left behind.** Both now run
  inside `withContext(NonCancellable)`, so leaving Profil or closing the app halfway can no longer leave a restore
  without its companion and notice, or a delete with the reminder still set (M1). "Smazat všechna data" runs a fixed
  order (`runDeleteAll` in `DataReset.kt`): cancel the reminder and its notification, clear the settings, delete the
  shared month card in `cache/share`, delete the entries, reload the companion, update the widget. The shared card
  used to stay in the cache after the delete (M2); leftovers older than an hour (`SHARE_MAX_AGE_MS`) are also removed at
  every app start. The reminder switch in Profil now reads its settings again after the delete (`vm.dataResets` keys
  `ReminderCard`), so it shows "off" at once instead of the old time (M3). Tested in `DeleteAllTest` (order, finishing
  after the caller is cancelled, cache clean-up) with plain `runBlocking`, so `kotlinx-coroutines-test` was not added.
  NOT done: the device check (after the delete, the switch shows off without leaving Profil; `cache/share` is empty).
- **T21: Backup files are written cleanly, read safely and named in the user's language.** Saving now opens the
  picked file with mode `"wt"` (truncate) and falls back to `"w"` for providers that don't know it: with `"w"` some
  providers kept old bytes after the end when a longer file was overwritten, so a CSV got junk rows (M5). The backup
  JSON is built on `Dispatchers.Default` like the CSV already was (L9). CSV cells starting with `=`, `+`, `-` or `@`
  get a leading `'`, so Excel and LibreOffice show them as text instead of running them as formulas (L4,
  `csvField`). A restore leaves out days after today (counted as skipped) and caps `savedAt` at now, so a file with a
  future time can't win every later merge against the user's real edits (L5; `parseBackup(text, today, nowMillis)`).
  The suggested file names follow the in-app language (founder OK, 19 Dec): CS and SK `nalada-zaloha-…json` /
  `nalada-tabulka-…csv`, EN `nalada-backup-…json` / `nalada-table-…csv` (`backup_file_prefix`, `csv_file_prefix`);
  import never looks at the name. New BackupTest cases cover all of it. NOT done: the device check (overwrite an
  older, larger CSV and get a clean file).
- **T33: Language follows the app everywhere Compose draws it; `lintRelease` has 0 errors, with no baseline.** The 11
  lint errors are fixed, not hidden: the 7 `Locale.getDefault()` reads in composables (Dnes, Kalendář, the day editor,
  Vzorce, Obloha's date labels and star card, Profil's language row) now use `appLocale()` (`AppLocale.kt`, from the
  Activity's configuration, which Compose observes); the 3 toasts read their text with `stringResource` in composition;
  onboarding collects the companion as state instead of reading `StateFlow.value`; the 60-second tool's step counter
  uses `mutableIntStateOf`. Percentages come from the new `percent_value` string (CS/SK "42 %", EN "42%") on the mood
  pills and in the orb's TalkBack state. Changing the language in Profil also renames the reminder channel, so system
  settings show it in the new language at once (`Notifier.renameChannel`; nothing happens if no reminder was ever
  posted). `LanguageTest` now fails when an English string contains Czech or Slovak letters, except the names Nálada and
  Klíček. Lint still reports 37 warnings (dependency versions, KTX suggestions and similar); they don't fail the build.
  NOT done: Android's per-app language setting (`localeConfig`, founder decided against it on 19 Dec), the widget
  picker's description in the phone's language, and the device check CS → SK → EN (every tab, dialogs, widget, CSV
  header, channel name in system settings).
- **T22: TalkBack hears what each control does.** The help dialog's buttons used to be five identical "Zavolat"
  (M6); each now says whom it reaches, "Zavolat: Linka bezpečí, 116 111" or "Zavolat: 112", and the chat button
  "Chat: …" (`help_call_cd`, `help_chat_cd`). Saved calendar days read the full date and the shade
  ("17. prosince 2026: Spokojenost") instead of "17: Klid", with the action "Zobrazit den" (`day_show`; a tap opens
  the day's detail, where editing is a button, so this is the label inside the 7-day window too, not "Upravit den" as
  the ticket suggested) (L10). Empty days that can be filled in read once instead of "14., bez záznamu, 14" (R14). The
  companion on Dnes and in onboarding is read by its name instead of "unlabelled button" (R14). The orb's breathing
  halo now stops when "remove animations" is on, like every other animation (R15). NOT done: the TalkBack walkthrough
  on a device (Save disabled/enabled, the day editor, the delete dialogs, the import summary) that the ticket wants
  recorded here.
- **T23: Back goes to Dnes, and an edited day is never thrown away without asking.** Back from Kalendář, Vzorce,
  Obloha or Profil now returns to Dnes; back on Dnes leaves the app as before (L3; `BackHandler(tab != 0)` in
  `MainActivity`, which also works with the system's predictive back). In the day editor, back and "Zavřít" ask
  "Zahodit změny?" ("Zahodit" / "Pokračovat"; EN "Discard changes?" / "Keep editing") when something changed (L2,
  `dayEditChanged` in `DayEditor.kt`). A new day counts as changed once the orb moved or a note or trigger was added; a
  saved day once anything differs from what is stored, with triggers compared as a set. Opening and closing without
  changes never asks. Checked on the Huawei (Android 10, release build, EN): back from Calendar lands on Dnes and the
  app stays open; an unchanged editor closes at once; after moving the orb, back and Close both ask, "Keep editing"
  stays, "Discard" closes and 18 Dec still reads "Ease". New `DayEditChangedTest`. NOT done: the predictive-back
  animation on Android 15/16, which needs a newer phone or the deferred emulator.
- **Device check, 20 Dec (Huawei P smart 2019, Android 10, release build of T23).** Passed: T30 reminder fires at the
  set minute with the app process dead, stays quiet when today is saved and moves to the next day; with no entry it
  posts (id 1, `daily_reminder`, private on the lock screen). T31 unsaved orb survives a tab switch, a language switch
  and process death; the note sheet comes back with its text. T32 the widget/reminder open intent resumes the existing
  task on the same tab, also after process death; the notification disappears as soon as today is saved. T19 after
  "Delete everything" the reminder switch is off and no alarm is left; screenshot protection stays on. T33 CS/SK/EN
  dates, months and "76 %"/"76%"; the channel is renamed in system settings at once ("Daily reminder" → "Denní
  připomenutí"). T21 CSV saves clean (33 rows, EN header, `nalada-table-…`); backup → delete all → restore gives back
  all 32 days and the companion. T22 crisis buttons read "Call: Linka bezpečí, 116 111" etc. **Open: after a reboot
  the reminder is not rescheduled on this Huawei** until the app is opened (then it is). No Nálada process starts
  for BOOT_COMPLETED or MY_PACKAGE_REPLACED, so EMUI's launch management most likely blocks the app; stock Android
  should deliver both. NOT checked: tapping the notification itself (EMUI won't open the shade over adb; the same
  intent passed), the CSV overwrite bug (the system picker won't overwrite), the widget tap (no widget placed),
  predictive back (Android 13+).
- **T34: Small privacy hardening.** "Copy number" in the crisis dialog now labels the clip just "Nálada" instead of
  the helpline's name, and marks it sensitive (`ClipDescription.EXTRA_IS_SENSITIVE` on 33+, the
  `android.content.extra.IS_SENSITIVE` key below), so Android 13's copy preview and keyboard clipboard histories hide
  it (R5, `copyToClipboard` in `ExternalIntents.kt`). The note, the savour line and the companion's name (Dnes sheet,
  60-second tool, companion sheet, onboarding) ask the keyboard not to learn from what is typed: `NoKeyboardLearning`
  in `PrivateInput.kt` adds `IME_FLAG_NO_PERSONALIZED_LEARNING` through Compose's experimental
  `InterceptPlatformTextInput`, so it works with Compose 1.11 (R7). Checked on the Huawei: the note field reaches the
  keyboard with `imeOptions=0x43000000`, flag included. New switch in Profil > Privacy, "Klidná tvář na widgetu" /
  "Pokojná tvár na widgete" / "Calm face on the widget": the home-screen widget then always shows a calm face instead
  of today's (R6, `widgetFace` in `MoodWidget.kt`; founder 20 Dec: off by default, so the widget keeps today's face).
  It stays on "Delete everything", like the screenshot switch. The widget's code comment no longer claims it never
  shows a mood. NOT done: the "••••" copy preview, which needs Android 13+; the widget with the switch on, since no
  widget is placed on the test phone. `<!-- TODO: SK proofread -->` is not needed; the SK texts follow the existing
  privacy wording.
- **T35: A new day reaches every screen and the widget.** `MoodWidget.update` never throws any more (R9): a full disk
  or a launcher error used to crash the app, in the background when Android asked for a refresh. Just after local
  midnight (00:01, `WIDGET_REFRESH_MINUTE`) an inexact alarm redraws the widget, so "saved today" turns into "how do
  you feel?" within minutes of the phone waking instead of after Android's own refresh, 30 minutes or more later
  (R10, `WidgetMidnight` in `MoodWidget.kt`). It exists only while a widget is placed (`onEnabled` / `onDisabled`,
  plus `sync` at app start for widgets placed before this version) and, like the reminder, is set again after reboot,
  update and clock changes; no new permission. While the app is on screen, a clock, time-zone or date change reaches
  Dnes and the widget at once instead of at the next `onResume` (R16; a `NOT_EXPORTED` receiver registered in
  `onStart`, removed in `onStop`). `TimeChangeReceiver` also redraws the widget. Checked on the Huawei: the receiver
  is registered with the three actions while Nálada is on screen and gone after Home; with no widget placed there is
  no midnight alarm. New `WidgetMidnightTest`. NOT done: the midnight switch on a placed widget and a real time-zone
  change in the foreground (both need the founder's test phone set up for it).
- **T36: Lifecycle polish.** The reminder time is picked in a Material 3 `TimePicker` dialog (`ReminderTimeDialog`
  in `ReminderUi.kt`, used by Profil and onboarding) instead of the platform `TimePickerDialog`, which closed on
  rotation and leaked its window (L6); the half-picked time survives rotation and process death. The app version in
  "O aplikaci" uses the `PackageInfoFlags` overload on API 33+ (L8). A running 60-second tool keeps its place after
  rotation or process death instead of starting again at 0:60 (R17; `elapsed` / `shownStep` are `rememberSaveable`).
  The day editor's full-screen dialog has `decorFitsSystemWindows = false`, so the gradient reaches under the system
  bars and `safeDrawingPadding` does the spacing on every Android version (L11). Checked on the Huawei: the picker
  came back after process death with 21 still selected, then Cancel kept 20:00; the Stretch tool went 0:45 → 0:38
  across a process kill; the editor's content now starts right under the status bar (it used to get the status-bar
  inset twice, 81 px lower) and Save keeps its margin above the bottom edge. NOT done: the editor on Android 15+,
  where edge-to-edge is forced (needs a newer phone or the deferred emulator).
- **T37: Docs and licences.** "Open-source licences" in Profil now names everything the release build ships, not
  only the direct dependencies (R18): 11 entries covering 42 Maven groups (AndroidX support libraries such as Startup,
  ProfileInstaller, Emoji2, SQLite and Collection, Guava ListenableFuture, JSpecify, Kotlin Serialization, JetBrains
  Annotations; all Apache 2.0). `app/release-dependencies.txt` is the checked-in list from
  `:app:dependencies --configuration releaseRuntimeClasspath` (the command is at its top), and the new `LicencesTest`
  fails when a shipped group is missing from `OPEN_SOURCE_LIBRARIES` in `AboutUi.kt`, or a listed one is gone.
  WorkManager left the list in T30. CLAUDE.md: the stack line names the AlarmManager reminder instead of WorkManager,
  the test-file count is 33, and rule 1 asks to regenerate the dependency list after a dependency change (rule 2
  already covered all three languages). The README intro says Czech, Slovak and English (R19, L12). Today the string
  files have 264 keys; the "203 keys" in the T8 entry is left as it was then. Checked on the Huawei: the licence
  dialog lists all 11 entries with their authors.
- **T17: CI on every pull request.** `.github/workflows/android.yml` runs on every PR and every push to `main`:
  `testDebugUnitTest lintRelease assembleRelease bundleRelease` (lint has no baseline; 0 errors since T33), then
  `ci/check.sh`, and uploads the test reports, the lint report and the unsigned AAB. `ci/check.sh` (also runs locally
  in Git Bash after a release build) fails when the merged release manifest asks for anything not in
  `ci/allowed-permissions.txt` (exactly the 3 after T30) or declares `<queries>` not in `ci/allowed-queries.txt`
  (none), always on INTERNET; on `android.util.Log` or `println` in `app/src/main`; on Compose's `LocalUriHandler`;
  and on more than one `@Ignore` (`MAX_IGNORED`, the ReleaseConfigTest placeholder until T16b). It prints the
  `TODO: SK proofread` (10) and `EN proofread` (1) counts as warnings. `LanguageTest` now checks every `<plurals>`
  has one/few/many/other in CS and SK and one/other in EN. Checked locally: the full CI command passes (161 tests),
  and the checks fail as they should when INTERNET or another permission is added to the manifest, or `Log.d`,
  `println` or `LocalUriHandler.current` to a source file. NOT done: a real run on GitHub, which happens with the v1.8
  PR; `example.com` in `AboutUi.kt` is not a failure yet, because T16b is waiting for the founder's values.
- **Version 1.8.0 / versionCode 7** (`app/build.gradle.kts`). The version code only goes up, one step per Play upload;
  7 is the first code above 1.7.0's 6. Tag the signed build `v1.8.0` (or `v1.8.0-ct1` for a closed-test upload) to run
  `release.yml`.

## v1.9 - trust, habit, value

Work queue: `docs/Nalada-v1.9-ClaudeCode-tasks.md`. Phase A (T38–T42, branch `v1.9-trust-habit`): app lock, one calm
suggestion card, first week, month end, widget suggestion.

- **Version 1.9.0 / versionCode 8** (`app/build.gradle.kts`). 8 assumes nothing above 7 (1.8.0) was uploaded to Play;
  if it was, use the next free number before uploading.
- **T38: App lock with the phone's own screen lock.** New switch "Zamykat Náladu" in Profil's privacy card, off by
  default. When on, Nálada asks for the phone's PIN, pattern, password, fingerprint or face
  (`KeyguardManager.createConfirmDeviceCredentialIntent`, deprecated since API 29 but working on 26–36; no
  `androidx.biometric`, so no new permissions) on a cold start and after `LOCK_GRACE_MS` (1 minute, `AppLock.kt`) in the
  background, measured with `elapsedRealtime` so changing the clock can't skip it. Rotation and a language change never
  count as leaving. Nálada stores no secret: whoever knows the phone's PIN can open it too, and the description says so.
  - While locked, none of the app is composed (sheets and dialogs are windows and would sit on top of an overlay);
    everything after language setup sits in a `SaveableStateProvider("app")`, so an unsaved orb, an open note and a
    pending file-picker result come back after unlocking.
  - The lock screen shows only the default calm companion, the app name, "Odemknout" and "Potřebuji pomoc" (the crisis
    dialog, no personal data). It asks once by itself while resumed; after a cancel it waits for the button. Back leaves.
  - Turning the switch on or off needs a successful unlock first; cancelling leaves it unchanged. Turning it on also
    turns on "Hide content in screenshots", visibly. Without a screen lock on the phone the switch is disabled with a
    hint, and if the phone's lock is removed later Nálada simply opens. A missing or failing system screen counts as
    "no screen lock", never as a crash.
  - `app_lock` survives "Smazat všechna data", like the screenshot switch (`DataResetTest`). New `AppLockTest`.
  - The lock also covers onboarding opened again from Profil (it shows the companion's name); the task file said
    "after onboarding".
  - NOT checked on a device yet (the phone was not connected): see the phase A device checks below.
- **T39: One calm suggestion card, and a backup reminder.** New `Suggestions.kt`: `Suggestion { MONTH, BACKUP, WIDGET }`
  and a pure `nextSuggestion(SuggestionState)` that returns at most one, in that order; only `BACKUP` exists so far.
  Nothing is suggested on a day saved with a shade in `DIFFICULT_SHADES`.
  - The card sits at the top of Kalendář, above the month: one sentence, "Uložit zálohu", and quiet "Teď ne" and
    "Už nepřipomínat"; every button is at least 48 dp. The backup card shows with at least `BACKUP_MIN_DAYS` (14) saved
    days, no backup in the last `BACKUP_EVERY_DAYS` (30) days or ever, something changed since the last backup, and no
    snooze. "Teď ne" waits `BACKUP_SNOOZE_DAYS` (30).
  - While a suggestion waits that Kalendář has not shown yet, its tab has a small Indigo dot, and TalkBack reads
    "Kalendář, nový tip" (`tab_has_tip`). Opening the tab clears the dot; the card stays until used or dismissed. The
    dot (`TabTips`, `TabIcon` in MainActivity) is built so Vzorce can use it in T40.
  - "Uložit zálohu" on the card and in Profil share one picker (`rememberSaveBackup`). The last backup time
    (`BackupPrefs`) is written only after the file was really written: a cancel, a failed write or a CSV never counts.
    The result toast or dialog (`BackupNotices`) shows on the page that started it and is cleared there.
  - Profil's Záloha card shows "Poslední záloha: 12. prosince 2026" or "Zatím bez zálohy", and a new switch
    "Připomínat zálohu v Kalendáři" (`backup_remind_label`) that turns the card back on. The task file asked for a
    switch but gave no text, so the Czech wording is mine too: please approve it. No notification for backups.
  - "Smazat všechna data" forgets the last backup date, the snooze, the off switch and the seen tips
    (`DELETE_ALL_PREF_KEYS`, exact set in `DataResetTest`). New `SuggestionsTest`.
  - NOT tested automatically: that a cancelled or failed save does not count. It is two lines in
    `MoodViewModel.exportBackup`, which unit tests can't reach. NOT checked on a device yet: see the phase A device
    checks below.
- **T40: "Your first week" card on Vzorce.** Pure `firstWeek(entries)` in `InsightsModel.kt` takes the first 7 saved
  days by date (gaps allowed): their orbs, the most frequent `Shade` with its count (none on a tie: "Každý den trochu
  jiný") and the most used tag if it appears at least twice. On a tie between tags, the first in `Trigger` order is
  named; the task file did not say. `firstWeekVisible`: the card shows while there are `FIRST_WEEK_DAYS` (7–13) saved
  days in total and it was not closed, so people who already have more never see it. It reads all entries, not the
  30-day range.
  - The card has the title, seven `MoodThumb`s in date order (TalkBack reads each as "4. ledna 2027: Klid"), one
    sentence on the shade, one on the tag, the companion in its current growth stage with a calm face, and a close
    button (48 dp).
  - The Vzorce tab shows the T39 dot from the 7th saved day until Vzorce is opened. "Seen" (`tip_seen_insights`) and
    "closed" (`first_week_closed`) are in `DELETE_ALL_PREF_KEYS`. New `FirstWeekTest`.
  - NOT in this ticket: sharing the week as a picture. NOT checked on a device yet: see the phase A device checks below.
- **T41: Month-end card and notification.** New `MonthSky.kt`.
  - **Card (works without notifications):** `Suggestion.MONTH`, first in the order, in the first `MONTH_CARD_DAYS` (7)
    days of a month when last month has at least `MONTH_MIN_DAYS` (5) saved days and its card was not opened or
    dismissed (`month_seen`, the `yyyy-MM`). "Ukázat" switches Kalendář to that month and opens the existing
    `RecapDialog`; "Teď ne" dismisses it. Either counts as seen.
  - **Notification:** one inexact alarm on the 1st at `MONTH_NOTIF_HOUR` (10:00), built like `WidgetMidnight` and
    `ReminderScheduler`: non-exported `MonthSkyReceiver`, `goAsync()`, request code 7003, notification id 2, and the
    next month always scheduled in `finally`. Pure `nextMonthStart(now, hour)` and `monthOutcome(enabled, savedDays,
    now)`: it posts only on the 1st between 10:00 and `MONTH_NOTIF_LAST_HOUR` (20:00) with at least 5 saved days last
    month. If the phone was off all day, nothing posts and the card is still there. The alarm is set again in
    `TimeChangeReceiver` and at app start.
  - **Switch:** `ReminderCard` has a second switch, "Měsíc na obloze". It follows the daily reminder (on only while the
    reminder is on, founder default) until the user touches it (`month_notif`, in `ReminderPrefs.KEYS`). It uses the
    existing permission flow, which now remembers which switch asked, and never asks by itself.
  - **Channel and tap:** its own channel `monthly_sky`; `Notifier.renameChannel` renames both channels. The lock
    screen shows only `notif_public_text`. A tap resumes the app with `openAppPendingIntent(OPEN_APP_FROM_MONTH = 2)`:
    no extras and no deep link (T32). The Kalendář dot and the card show the way.
  - **Delete all:** "Smazat všechna data" also cancels this alarm, clears notification 2 and forgets `month_seen`.
  - New `MonthSkyTest`. `ReminderFireTest` is unchanged and passes. Permissions unchanged.
  - NOT checked on a device yet: an alarm on a real 1st of the month, the notification and its channel name, and the
    card's "Ukázat". See the phase A device checks below.
- **T42: Widget suggestion.** `Suggestion.WIDGET`, last in the order: at least `WIDGET_MIN_DAYS` (3) saved days, no
  Nálada widget placed (`MoodWidget.placed`), the launcher can pin one (`MoodWidget.pinSupported`), and the card was
  never answered. It is offered once: "Přidat widget na plochu" and "Teď ne" both end it for good
  (`widget_offer_done`, in `DELETE_ALL_PREF_KEYS`).
  - The card names the companion (nominative, as the user named it), says the widget shows today's face, and points
    to the calm face in Profil.
  - "Přidat" calls `MoodWidget.requestPin`, wrapped because some launchers return false or throw. In that case a short
    dialog explains how to add it by hand (`widget_add_manual`). That dialog lives on the Kalendář screen, not in the
    card, so it survives the card going away.
  - Profil's privacy card has a permanent "Přidat widget na plochu" row under the calm-face switch, hidden when
    pinning is not supported.
  - The suggestions are read again on every resume, so a widget added from the home screen ends the offer at once.
  - Tests cover the rule and the order MONTH, BACKUP, WIDGET (`SuggestionsTest`).
  - NOT checked on a device yet: the system dialog, the widget's face and the midnight refresh after pinning
    (`onEnabled`). See the phase A device checks below.
- **End of phase A (T38–T42).** The full CI command passes on a clean build: `testDebugUnitTest lintRelease
  assembleRelease bundleRelease` (194 tests, 1 skipped as before; lint 0 errors), and `ci/check.sh` passes with the
  same 3 permissions. 37 test files (`CLAUDE.md` updated). Proofreading marks: 33 Slovak and 24 English strings.
  - **Phase A device checks: NOT done.** The test phone was not connected while phase A was built. Still to do on a
    device:
    - the smoke test: update from 1.8.0 over existing data, save a day, lock and unlock, back up, restore, delete
      everything;
    - every T38 check: cold start locks; 2 minutes away with an open note sheet locks, shows nothing personal, and the
      text is back after unlocking; rotation, a language change and a short file-picker trip don't lock; a restore
      after more than a minute in the file picker works; cancelling doesn't loop; help works while locked; the diary
      doesn't flash before the lock screen;
    - T39–T42 on screen: the cards, the tab dots and TalkBack's "nový tip", the first-week card with TalkBack, the
      month notification and its "Ukázat", and pinning the widget.
- **T43: Vzorce v2: shades, intensity, 90 days.** A "30 dní / 90 dní" selector (`INSIGHT_RANGES`, kept with
  `rememberSaveable`) applies to everything below "Tento týden". Ninety days are read once; the 30-day view and
  "Tento týden" are slices of it. Everything is computed once per change of data, range or day (`remember`), not on
  every recomposition. All logic is pure, in `InsightsModel.kt`.
  - **Most frequent shades:** the top 3 (`TOP_SHADES`) with "x z y dní". The counting is one function,
    `shadeCounts`, which `monthRecap` now uses too, so the two never disagree (`RecapModelTest` unchanged and passing).
    It replaces the old "Za posledních 30 dní se nejčastěji objevuje…" sentence; `top_mood_insight` is removed.
  - **Intensity:** three plain bars (mírná, střední, silná) with day counts. No average, no arrow, no trend.
  - **Weeks:** one column per calendar week, each the average of `MoodBlend.weights` over that week's saved days. A
    week with no entries is an empty track. The task file says 5 or 13 columns; in the code a range touches every
    calendar week it overlaps, so 30 days give 5 or 6 columns and 90 days 13 or 14. Month starts are labelled. A
    legend names the six colours, so the columns never rely on colour alone. TalkBack reads each week as one sentence
    ("Týden od 16. listopadu: Klid 27 %, Úzkost 25 %, Radost 18 %").
  - **Unchanged:** `weekdayPattern` and `triggerPattern` stay on the 6 moods and use the selected range; thresholds
    are not lowered. The 7-day minimum (`INSIGHTS_MIN_DAYS`) and the crisis card stay. Under 7 days in the range, the
    empty state adds "Ještě %d dní do prvních vzorců" as a plural.
  - **New texts** (the task file gave none; Czech for approval, SK/EN marked for proofreading): "Nejčastější odstíny",
    "%1$d z %2$d dní" (plural), "Intenzita", "Po týdnech", "Týden od %1$s: %2$s", "Týden od %1$s: bez záznamu",
    "%d dní" (plural, the range buttons and intensity counts), "Ještě %d dní do prvních vzorců." (plural). None
    compares periods or judges them.
  - New `InsightsV2Test`: range edges (day 30, day 90), ties, MIXED, empty weeks, a year change, all entries in one
    week, and `monthRecap` sharing the count.
  - **Checked on the Huawei** (release build, real data): both ranges, shade counts ("13 of 27 days", "15 of 33
    days"), the three intensity bars including "0 days", 14 week columns for 90 days with TalkBack sentences. NOT
    checked: TalkBack itself reading them aloud.
- **T44: A line to yourself (database v3).** New entity `SelfNote(id, text, createdAt)` in table `self_notes` (id = a
  random UUID); `DB_VERSION = 3`, `MIGRATION_2_3` only creates the table (schema `app/schemas/.../3.json`).
  `SELF_NOTE_MAX` = 200 characters and `SELF_NOTES_MAX` = 20 lines (`SelfNotes.kt`).
  - **Writing:** on "Chvilka pro tebe", on a JOY, CALM or JOY_CALM day (`SELF_NOTE_WRITE_SHADES`), a card "Napiš si
    větu pro těžší den." opens a small dialog with one field inside `NoKeyboardLearning`. It is hidden once 20 lines
    exist.
  - **Reading:** on a day in `DIFFICULT_SHADES` with at least one line, "Máš tu vzkaz od sebe." The text shows only
    after "Přečíst", with the date it was written; then "Jiný vzkaz" (if there is more than one) and "Smazat" with a
    confirmation. Pure `pickSelfNote(notes, date, skip)` gives the same line all day and another one the next day.
  - **Placement:** both cards sit **below** the crisis card, on good days too, so the crisis card never moves down
    because of them. The task file put the writing card "below the 60-second tool"; it still is, just further down.
  - **Managing:** Profil › "Vzkazy pro sebe" lists every line with its date; tap to edit, "Smazat" with a confirmation.
  - **Nowhere else:** lines never appear on the widget, in a notification, on the shared month picture or in the CSV.
    The app never writes, suggests or changes one.
  - **Backup:** an optional `selfNotes` array; `BACKUP_FORMAT` stays 1. Import adds only unknown ids, never deletes or
    overwrites, keeps to 200 characters and 20 lines, skips malformed lines and caps `createdAt` at now. It runs in
    the same transaction as the days. Files without the array restore as before.
  - **Delete all:** "Smazat všechna data" deletes days and lines in one transaction (`NaladaDb.deleteUserData`).
  - **Texts to approve** (old → new; SK and EN changed the same way):
    - `backup_desc`: "Záloha je soubor se všemi tvými dny, poznámkami a štítky. …" → "Záloha je soubor se všemi tvými
      dny, poznámkami, štítky a vzkazy pro sebe. …" (the rest unchanged)
    - `delete_all_body`: "Smažou se všechny dny s poznámkami a štítky, jméno a doplněk společníka a nastavení
      připomenutí. Vrátit to nejde." → "Smažou se všechny dny s poznámkami a štítky, vzkazy pro sebe, jméno a doplněk
      společníka a nastavení připomenutí. Vrátit to nejde."
    - `privacy_promise` unchanged: "Tvoje záznamy zůstávají jen v tomto telefonu…" already covers the lines.
    - New texts not in the task file: "Tvoje věta" (field), "Uložit", "Upravit", "Smazat", "Smazat tento vzkaz?",
      "Vzkaz zmizí z tohoto telefonu. Vrátit to nejde.", "Zatím tu žádný vzkaz není. V dobrý den si ho můžeš napsat v
      Chvilce pro tebe."
  - **Tests:** `MigrationTest` keeps the v1 test and adds v2 → v3 (entries, notes and tags unchanged; the new table
    works) and delete-all of both tables. `SelfNotesTest` covers `pickSelfNote` with 0, 1 and 3 lines, a backup round
    trip, an old file, malformed lines, importing the same file twice, never overwriting, and the 20-line limit.
  - **Checked on the Huawei** (release build): the update from the phase A build migrated the database with all 33
    days. On a "Contentment" day the write card shows below the crisis card; a line was written (counter 21 / 200),
    listed in Profil with its date, then deleted through the confirmation. NOT checked: the reading card on a hard
    day, "Jiný vzkaz", editing, a backup round trip on the phone, and the app lock with these screens.
- **T45: Your own tags (database v4).** New table `custom_tags(id, label, hidden, createdAt)`; the id is 8 random
  lowercase letters or digits (`isTagId`). New column `mood_entries.customTags` with sorted ids. It is kept apart from
  `triggers`, because `parseTriggers` would drop unknown names on the next save. `MIGRATION_3_4`, schema
  `app/schemas/.../4.json`. `CUSTOM_TAGS_MAX` = 12 visible tags (hidden ones do not count) and `TAG_LABEL_MAX` = 24, in
  `CustomTags.kt`.
  - **Every save path carries the field explicitly:** `saveToday`, `saveDay`, `updateTodayDetails` and
    `MoodDao.updateDetails`; Dnes (draft, LOAD, RESET, details count, "add to note"); `DayEditorDialog`, its `onSave`,
    `dayEditChanged` and `detailsChanged`; `encodeBackup`, `parseEntry`, the CSV and the debug sample data. Whole-day
    saves go through `NaladaDb.saveEntry` and detail saves through `NaladaDb.saveDetails`. Both drop ids of tags that
    were deleted meanwhile; a tag created a moment ago is kept even if its insert is not committed yet.
  - **Details sheet:** built-in chips, then your own, then "+ Vlastní" while there is room. A new tag is created and
    selected at once. Blanks are refused. Duplicates are refused with "Takový štítek už máš.", ignoring case, against
    your own tags (hidden too) and the built-in labels in the current language. The sheet only adds tags. A hidden tag
    shows only on a day that already has it.
  - **Profil › "Vlastní štítky":** rename (tap the name), hide or show, delete. Show is disabled while 12 are visible,
    with a line saying so. Delete asks first and says on how many days the tag is used. One transaction
    (`NaladaDb.deleteCustomTag`) removes the tag and its id from those days and gives them a new `updatedAt`, so an
    older backup does not put it back.
  - **Shown wherever built-in tags are:** Kalendář, the CSV (after the built-in ones; labels go through the
    formula guard) and Vzorce. `triggerPattern` and `firstWeek` take both kinds with the same thresholds; on a tie the
    built-in tag wins, then own tags by id (`DAY_TAG_ORDER`). On Obloha only the star card's tag line changed (the
    allowed exception). The shared month picture still has no tags.
  - **Backup:** an optional top-level `customTags` list, and an optional `customTags` field per entry (written only when
    not empty). `BACKUP_FORMAT` stays 1. Import (`NaladaDb.importBackup`, one transaction with days and lines) accepts
    only ids of the exact format. A known id keeps the phone's label. A new id whose label already exists here maps to
    the tag here. Ids that are not known are dropped from days. Tags above the limit come in hidden.
  - **Delete all** clears the table too. `backup_desc` and `delete_all_body` already say "štítky", so they were not
    changed.
  - **Texts to approve** (mine, beyond the task file's table): "Nový štítek", "Přidat", "Přejmenovat", "Zobrazit",
    "skrytý", "Zatím žádné. Přidáš je v Dnes přes „+ Vlastní“ u štítků.", "Zobrazit jich jde nejvýš 12. Jiný nejdřív
    skryj.", "Smazat štítek „…“?", "Je u %d dne / dnů. Z nich zmizí." (plural), "Zatím není u žádného dne." SK and
    EN are marked for proofreading.
  - **Tests:** `MigrationTest` now goes from v1, v2 and v3 to v4. `CustomTagsDbTest` (Robolectric, in-memory) covers
    whole-day and detail saves keeping own tags and dropping deleted ones; rename; hide; delete across several days
    with a later import of an older backup; and importing twice with label mapping. `CustomTagsTest` covers parsing
    and fixed order, label checks, the hidden rule, the editors' change checks, the backup round trip, an old file, bad
    ids, the mapping and the limit, the CSV with `;` and a leading `=`, and Vzorce with own tags.
  - **Checked on the Huawei** (release build, update from T44): a tag was added on Dnes from "+ Your own"
    (selected at once), and "WORK" was refused as a duplicate. The day was stored ("Note and context (1)"). The tag
    was then added to 20 December through the Kalendář editor and saved. After a force-stop and restart, both days
    still had it ("Exercise · Family · work"). In Profil: hide, show, and delete with "It's on 2 days." Both days lost
    the tag. NOT checked: rename on the device, the 12-tag limit, Vzorce and Obloha with own tags, the CSV and a backup
    round trip on the phone.
  - **Not done:** the import preview still counts only days, not tags.
- **T46: Dark theme.** Every screen colour is now a named role in `Theme.kt` (`NaladaColors`: ink, muted, accent, card,
  chip, track, danger, gradient and so on), with a light and a dark set. `Ink`, `Muted`, `Indigo`, `DANGER` and
  `AppGradient` read the current set, so call sites did not change. `NaladaTheme` also gives Material a dark scheme for
  dialogs, menus, the time picker and text fields. To tune the dark look, change `DarkNaladaColors`.
  - **Profil › "Vzhled":** Podle telefonu (default), Světlý, Tmavý (`ThemePrefs`, key `theme_mode`). It stays on
    "Smazat všechna data".
  - **Unchanged on purpose:** mood colours, the companion's drawing, the orb, Obloha and the shared month picture.
  - **System bars:** light icons when the theme is dark or Obloha is open.
  - **Splash and window background:** `values-night/colors.xml`. On Android 12+ the choice in Profil is also passed to
    the system, so the splash follows it. Below that the splash follows the phone, so it can briefly differ.
  - **Widget:** its colours are resources with night versions. It is meant to follow the phone; the choice in Profil
    is for the app. On Android 12+ the system may apply that choice to the widget's colours as well (NOT checked).
  - **`ci/check.sh`** fails on `Color.White` or `Color(0x` outside `Theme.kt` and the drawing files. A line that must
    keep a fixed colour says `fixed colour` in a comment.
  - **Found on the phone and fixed before the commit:** the first version rebuilt the whole screen on a theme switch
    and lost an unsaved orb. `ThemeSwitchTest` now guards this.
  - **Tests:** `ThemeContrastTest` checks the text pairs at 4.5:1 and controls at 3:1 in both sets. Decorative colours
    (`outline`, `track`, `hairline`) are not checked.
  - **Light theme unchanged:** 26 renders of screens, dialogs and the widget were compared with the T45 commit. 24 are
    byte-identical; Profil differs by the new card, and the widget's night version is new.
  - **Looked at in both themes, as renders on the computer** (Robolectric, not the phone, because the app blocks
    screenshots): language setup, the first onboarding page, Dnes with a disabled Save and after saving, "Chvilka pro
    tebe" on a good and a hard day, a tool's intro, Kalendář, the day editor, Vzorce, Obloha, Profil, the details,
    companion and month-picture screens, the line, tag-name, delete-line, help and time dialogs, the lock screen, and
    the widget's text and background. The orb's glow and the companion are clearly visible on the dark background.
  - **Checked on the Huawei** (Android 10): switching Tmavý and Světlý in Profil keeps an unsaved orb; a screen
    restart (rotation) keeps the orb and an open sheet.
  - **NOT checked:** the dark theme by eye on a real screen; following the phone's own dark mode (the test phone refuses the
    adb command); Android 12+ (splash, widget); onboarding pages 2–5; a running tool; and in dark, the delete-all,
    import, delete-tag, discard, licences and no-dialler dialogs, which use the same roles as the ones above.
- **End of phase B (T43–T46).** The database is version 4.
  - **Update and restore test with the real old code:** 1.8.0 (`4188be6`) and the phase A build (`5723d1f`) each wrote
    a database and a backup with 51 made-up days, with notes and tags. This version opened both databases and restored
    both backups; every day, note and tag was identical. The 1.8.0 pair stays as `UpdateFrom180Test`
    (`app/src/test/resources/nalada-1.8.0.*`).
  - **On the Huawei:** updates over the phase A build kept the 33 recorded days (counted after T44). Notes and tags were not
    compared one by one there, and a direct update from 1.8.0 was not repeated, because going back to 1.8.0 would
    erase the phone's data. A backup was not restored on the phone.
  - **Still to do on a device, also from phase A:** the app lock (needs a phone with a screen lock), the suggestion
    cards and tab dots, the month notification, and adding the widget. See "NOT checked" under each ticket.

## Next steps
- Founder: approve the new texts (T39, T43, T44, T45), have the Slovak and English proofread, verify the helplines, update the
  store texts, and check the Data safety answers once more.
- The device checks listed as "NOT checked" under v1.9.
- The privacy policy address and contact e-mail (T16b).
- Database encryption, the final icon artwork.
