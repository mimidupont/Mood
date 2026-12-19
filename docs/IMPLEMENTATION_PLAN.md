# Nálada – implementation plan for Claude Code (v1.7 "launch prep")

> **REVISED 17 Dec 2026 (board decisions, see `docs/BOARD_DECISIONS.md`). This order and these dates replace the
> calendar further down.**
>
> - Public launch by **Tue 20 Jan 2027** at the latest. The closed test must be live with 12+ testers by
>   **Tue 22 Dec** (Sun 27 Dec at the latest).
> - T1–T13 are done (PRs #9, #10, #13).
> - The detailed tickets **T14–T25 are in `docs/Nalada-Tech-Status.md`, section 6.** Use their text.
> - No paid features in 2027. Never add Play Billing or any library that brings network permissions.
>
> | Order | Ticket | Deadline |
> |---|---|---|
> | 1 | **T15** Crisis/help links never crash (Critical) | Mon 21 Dec |
> | 2 | **T16** No placeholders in a release (founder supplies the privacy URL and feedback email) | Mon 21 Dec |
> | 3 | **T18** Signed AAB and versioning (versionCode 6 for the first closed-test upload) | Mon 21 Dec |
> | 4 | Smoke test of the signed release on a real device + API 36 emulator → **upload to closed testing** | Tue 22 Dec |
> | 5 | **T14** Migration safety net + release-build backup round trip | Tue 29 Dec |
> | 6 | **T17** CI on GitHub Actions with the INTERNET-permission guard | Tue 29 Dec |
> | 7 | **T19–T23** robustness, Dnes refresh, backup file robustness, accessibility, back navigation | Fri 8 Jan |
> | 8 | Launch build (final icon, SK proofread applied) uploaded to production as soon as access is granted | ~Tue 12 Jan |
> | later | **T24** large screens (before the first update after April 2027), **T25** API 37 (before Aug 2027) | — |

Source: `docs/Nalada-Strategy-and-Roadmap.md` (sections 1, 1a, 3, 5, 8). Code references were checked against v1.6.
Rules for all tickets: see `CLAUDE.md` (no network, CS + SK strings, migrations + tests, README entry).

**Calendar (from the roadmap):**
- Phase 1 must be merged and a signed release AAB built by **Wed 30 Dec 2026**: the closed test opens Mon 4 Jan, and
  every upload, including the closed test, must target API 36.
- Phase 2 ships as closed-test updates by **Mon 1 Feb 2027**.
- Launch build submitted Mon 8 Feb, public launch Tue 16 Feb.

Version for this work: `versionName = "1.7"`, `versionCode = 5` (bump again for every uploaded build).

Not for Claude Code: Play Console forms, signing keys, the privacy-policy web page, trademark search, helpline
verification, and the icon artwork. These are founder tasks; see roadmap section 1a.

---

## Phase 1 – before the closed test (target: 30 Dec 2026)

### T1 – Target API 36 and toolchain refresh  *(M, blocker)*
**Why:** Google Play requires new apps and updates to target API 36 (Android 16) since 31 Aug 2026.
Today: `compileSdk = 35`, `targetSdk = 35`, AGP 8.5.2, Kotlin 2.0.20, KSP 2.0.20-1.0.25, Gradle 8.9,
Compose BOM 2024.09.00, Room 2.6.1, WorkManager 2.9.1.
**Do:**
- Set `compileSdk = 36` and `targetSdk = 36`. Upgrade AGP, Gradle wrapper, Kotlin, the Compose compiler plugin and KSP
  to the latest stable versions that support API 36 and are compatible with each other. Refresh the Compose BOM,
  activity, lifecycle, core-ktx, Room and WorkManager to current stable. Do not add any new libraries.
- Fix deprecations and warnings the upgrade causes.
- Check Android 16 behaviour changes that apply to this app:
  - Edge-to-edge can no longer be opted out of. Check every screen's insets: Dnes, the sheets, the dialogs, Obloha's
    dark bars, and onboarding.
  - Predictive back is on by default. Check that the sheets, dialogs and the Dnes pager close or go back correctly.
  - On large screens (≥ 600 dp), orientation and resizability locks are ignored. Make sure no layout breaks in landscape
    or on a tablet or foldable emulator.
  - Notification permission flow (`ReminderUi.kt`) still works.
- Bump the version to 1.7 / 5.
**Done when:** unit tests pass; debug and release builds succeed. The release APK installs and runs on an API 36
emulator and on an API 26–28 emulator: save a day, open every tab, and fire a reminder (use a near time).
The merged release manifest has no new permissions. List the versions you chose in the README entry.

### T2 – Save only after the orb has been touched  *(S)*
**Why:** `HomeScreen.kt` starts the draft at x=0.70, y=0.36, right next to Klid. Pressing Save without touching the orb
records a calm day that the user never chose.
**Do:** In `HomeScreen.kt`, disable the Save button when `!touched && savedEntry == null`. The `touched` state and the
`drag_hint` text already exist. Keep the button's height and position. Use a clearly disabled style that still meets
contrast rules. TalkBack must still be able to set a mood through the orb's custom actions; check that those actions
set `touched`.
**Done when:** on a new day Save is disabled until the first drag or TalkBack action. Re-saving today works as before.

### T3 – The savouring note must not get lost  *(S, bug)*
**Why:** In "Vychutnat si to", the "Přidat do dnešní poznámky" button (`onAddToNote` in `HomeScreen.kt`) only appends
to the in-memory draft `note`. If today is already saved, the user believes it was added, but it is only stored when
they press Save again. The draft is dropped on a new day or when the app process is killed.
**Do:** Add `MoodDao.updateDetails(date, note, triggers)` (an `@Query UPDATE`, no schema change) and
`MoodViewModel.updateTodayDetails(note, triggers)`. Both use `LocalDate.now()` at the moment of the call, like
`saveToday`. In `onAddToNote`, if today already has an entry, persist the note immediately. If not, keep it in the
draft and show it in the details count, as today.
**Done when:** add a moment on a saved day, kill the app, reopen, and the note contains the moment. Add a unit test for
the note-append helper (max length `NOTE_MAX`, newline handling) after extracting it as a pure function.

### T4 – Auto-save tags and note once today is saved  *(S)*
**Why:** After today is saved, editing tags or the note makes the button flip back to "Uložit dnešní orb". The edit is
lost unless the user notices.
**Do:** When `savedEntry != null`, persist tag and note changes via `updateTodayDetails` when the Details sheet is
dismissed. Only tags and note; an unsaved orb move still needs Save. The button keeps showing "Uloženo" if only details
changed.
**Done when:** on a saved day, change tags, close the sheet, kill the app, and the changes are there.

### T5 – Reminder opt-in during onboarding, with varied texts  *(S–M)*
**Why:** The reminder is off by default (`ReminderPrefs.enabled` → `false`, `Reminder.kt`) and only reachable in
Nastavení. It is the main daily trigger, so D7 retention depends on it.
**Do:**
- In `Onboarding.kt`, add a reminder page as the last page, after privacy (`PAGES` 4 → 5). Title: "Připomenout ti to
  večer?" / SK equivalent. It shows a time row (default 20:00, reuse the picker from `ReminderUi.kt`) and two buttons:
  "Ano, připomeň mi" and "Teď ne".
- "Ano" asks for `POST_NOTIFICATIONS` in context on Android 13+, then enables and schedules the reminder.
- If permission is denied, stay off and show the existing `notif_blocked` hint in Settings later. No nagging.
- Skip goes to this page, not past it.
- Rotate 6 notification texts per language: `notif_text_1`…`notif_text_6`. Pick by day of year, keep them neutral and
  never mention missed days. Keep the lock-screen public version neutral (`notif_public_text`).
- Existing installs do not see onboarding again; nothing changes for them.
**Done when:** a fresh install offers the reminder, permission is requested only on "Ano", and the reminder fires at
the chosen time. `ReminderTest`/`ReminderWindowTest` still pass; add a test for the text rotation.

### T6 – Settings: About, privacy, feedback, help  *(S)*
**Why:** Play review and user trust need a reachable privacy policy, a disclaimer and crisis lines outside Vzorce.
Today Nastavení has language, reminder, privacy switch and replay intro (`SettingsScreen` in `LanguageScreens.kt`).
**Do:** Add these sections:
- **Pomoc:** opens the existing `HelpDialog` (crisis lines).
- **O aplikaci:**
  - version name;
  - "Zásady ochrany soukromí" opens `PRIVACY_POLICY_URL` with `ACTION_VIEW`. Put the constant at the top of the file
    with a `TODO` placeholder URL; the founder supplies it.
  - "Licence open-source knihoven": a simple in-app list of the AndroidX, Kotlin and Compose libraries with
    Apache 2.0; no plugin needed.
  - "Napsat vývojáři": `ACTION_SENDTO` mailto with the version in the subject; address constant `TODO`.
  - The disclaimer: "Nálada není zdravotnický prostředek a nediagnostikuje, neléčí, nevyléčí ani nepředchází žádnému
    onemocnění. Pokud se dlouhodobě necítíš dobře, obrať se na odborníka." plus the SK version from
    `docs/Nalada-marketing-input.md`.
Opening a browser or mail app through an intent does **not** need the INTERNET permission; keep it that way.
**Done when:** all items work, both languages, TalkBack labels present.

### T7 – App icon, splash and launch theme  *(S; artwork comes from the designer)*
**Why:** The manifest has no `android:icon`, and the window theme `Theme.Material.Light.NoActionBar` flashes white
on launch.
**Do:**
- Add an adaptive launcher icon with foreground, background and **monochrome** layers (`mipmap-anydpi-v26`). Until the
  designer's files arrive, use a simple placeholder vector: a soft orb in the app's lavender/peach colours. Keep the
  file names stable so the artwork can be dropped in.
- Set `android:icon` and `android:roundIcon`.
- Add `androidx.core:core-splashscreen`. Create `res/values/themes.xml` with a splash theme: lavender background, the
  icon, post-splash theme = current. Install it in `MainActivity`.
- Optional, only if trivial: wire a bundled OFL font (e.g. Nunito) into the Compose theme. Check that
  ě š č ř ž ý á í é ů ú ľ ĺ ŕ ô ä ň ť ď render.
**Done when:** the launcher shows the icon (also as a themed icon on Android 13+), and there is no white flash.

### T8 – Phase 1 hardening  *(S)*
- Release-build smoke test on a real device: save, tags/note, calendar, Vzorce, Obloha, widget, share month, a tool,
  reminder.
- Add `@VisibleForTesting` pure helpers plus unit tests where Phase 1 added logic.
- README `## v1.7 - launch prep` entry covering T1–T7.

---

## Phase 2 – during the closed test (target: 1 Feb 2027)

### T9 – Export and import (user-initiated backup)  *(M, launch-critical)*
**Why:** Backup and device transfer are off on purpose. Without export, a new phone means losing every entry
(`ob3_note` already warns about it). This is the most likely cause of 1★ reviews.
**Do:**
- In Settings, add a **Záloha** section with "Uložit zálohu" and "Obnovit ze zálohy", using the Storage Access Framework
  (`ActivityResultContracts.CreateDocument("application/json")` / `OpenDocument`). No storage permissions.
- Put the format in a pure-Kotlin `Backup.kt` so it can be unit-tested. Use `org.json` from the platform; no new
  library.
  ```json
  {"app":"cz.nalada.app","format":1,"exportedAt":"2027-01-10T20:15:00+01:00",
   "companion":{"name":"Klíček","accessory":"SCARF"},
   "entries":[{"date":"2027-01-09","x":0.42,"y":0.61,"savedAt":1736450000000,"note":"…","triggers":"SLEEP,WORK"}]}
  ```
- File name: `nalada-zaloha-YYYY-MM-DD.json`.
- Also offer "Uložit jako tabulku (CSV)": a readable, export-only file with date, shade name, intensity, top mood,
  tags and note, in the current language, UTF-8 with BOM so Excel shows diacritics.
- Import:
  - Validate `app` and `format`. Clamp x/y to the orb and skip malformed rows.
  - Merge by date: when both exist, keep the one with the newer `savedAt`.
  - Show a summary first ("Načteno 142 dní, 3 už v telefonu jsou – ponechám novější"), then confirm.
  - Never delete entries that are not in the file.
  - Update the widget and companion after import.
- Unit tests: round trip, merge rules, malformed file, an empty file, a file from a future `format` (refused with a
  clear message).
**Done when:** export on device A, import on device B, and the calendar, sky, companion stage and Vzorce match. The
merged manifest is unchanged.

### T10 – Delete a day, delete everything  *(S)*
- `MoodDao.delete(date)` and `deleteAll()`.
- In the calendar day detail, "Smazat tento den" with a confirm dialog.
- In Settings, "Smazat všechna data": a confirm dialog that suggests saving a backup first, with a link to T9. It
  clears entries, companion name/accessory and reminder settings, cancels the reminder, and updates the widget.
**Done when:** both work, and the widget and companion reflect the change. Unit test the "what gets cleared" helper
if it is non-trivial.

### T11 – Fill in or edit past days (last 7 days)  *(M)*
**Why:** Today `saveToday` always uses today's date and `CalendarScreen.kt` is read-only, so a missed evening is lost
for good.
**Do:**
- In Kalendář, tapping an empty or saved day within the last 7 days, not the future, offers "Doplnit den" or
  "Upravit den". This opens an editor with the orb, readout, tags and note (reuse `OrbPicker`, `MoodReadout`,
  `DetailsSheet`), saved via a new `MoodViewModel.saveDay(date, …)`.
- Older days stay read-only, with a small hint. The 7-day window is a constant.
- Block the future months arrows beyond the current month.
- No streak or "missed" wording anywhere.
**Done when:** a day from 3 days ago can be added and then edited, and it appears in the sky, Vzorce and companion
count. Unit-test the editable-window rule.

### T12 – Privacy texts updated for export  *(S, needs founder approval of wording)*
Update `ob3_p1`, `ob3_note` and `privacy_promise` in both languages so they stay literally true with export. Suggested
Czech wording:
- `ob3_p1`: "Všechno zůstává jen v tomto telefonu – pokud si sám neuložíš zálohu."
- `ob3_note`: "Zálohu si můžeš kdykoli uložit v Nastavení. Bez ní záznamy zmizí při odinstalování aplikace nebo ztrátě
  telefonu."

Write the SK versions with `TODO: SK proofread`. List the old and new texts in the README entry so the founder can
update the store listing and Data safety form to match.

### T13 – Crisis help, reachable and dated  *(S)*
- Add `const val HELPLINES_VERIFIED = "2026-12"` in `Helplines.kt` and show "Ověřeno: 12/2026" in the help dialog.
- Add an optional "chat" link per line, opened by an `ACTION_VIEW` intent, only where the founder supplies a verified
  URL. Leave the list empty for now with a `TODO`.
- After saving a strong difficult shade (sad, anxious or angry family at strong intensity), the "Chvilka pro tebe"
  link gets a gentle one-line highlight for that day. No pop-up.
**Done when:** the help dialog is reachable from Dnes after save, Vzorce and Settings, and shows the verified date.

### T14 – Phase 2 hardening  *(S)*
- **Room safety net:** a JVM test (Robolectric is acceptable as a test-only dependency) or an instrumented test
  that opens a v1 database, migrates to v2 and checks the data. This protects every future migration.
- A release build with R8: check that export/import still works (no stripped `org.json` or reflection issues).
- README entry.

---

## Phase 3 – after launch (do not start without a go from the founder)
- Post-save "Chvilka pro tebe" card for difficult shades; first-week card; month-end local notification that opens
  the recap.
- Widget pin prompt on day 3 (`requestPinAppWidget`). The widget tap deep-links to Dnes.
- Rating prompt after the 7th saved day, only after a non-difficult shade, at most every 90 days, using a plain
  `market://` intent (no In-App Review library).
- Vzorce v2: shade vocabulary instead of 6 moods, intensity trend, 90-day view, progress-to-unlock empty states.
- Navigation: 4 tabs with real icons, settings as a gear icon; TalkBack actions for blends and intensities.
- App lock (BiometricPrompt / device credential), dark theme.
