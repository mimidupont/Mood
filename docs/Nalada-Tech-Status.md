# Nálada – Tech status report (v1.7, versionCode 5)

**Author:** IT / DevOps lead · **Date:** Thu 17 Dec 2026 · **Basis:** static review of the repo snapshot (main after PRs #9, #10, #13). I could not build or run anything here (no Android SDK, no emulator), so everything below comes from reading the code. Anything marked *[device]* needs a real phone or emulator to confirm.

---

## 1. Health summary and closed-test readiness

| Area | RAG | Comment |
|---|---|---|
| Feature completeness (T1–T13) | 🟢 | All 13 tickets are implemented, with tidy code, comments that explain *why*, and pure helpers that have tests. |
| Data safety (DB, backup, delete) | 🟡 | The merge logic is correct and well tested. The gaps are in the edges: work that stops when the screen goes away, ordering, a stale UI after delete-all, and no migration safety net yet (T14). |
| Crash risk | 🔴 → 🟡 | One crash in the crisis-help dialog on devices with no dialer or browser (C1). It's a one-file fix. |
| Privacy promise (no INTERNET) | 🟢 | The manifest and dependencies are clean. The only new library (core-splashscreen) adds no permission. Nothing in CI enforces this yet. |
| Release engineering | 🔴 | The release build has **never run on a device or emulator**. There is no CI and no signing config in the repo. The privacy URL and feedback email are placeholders. |
| Localisation | 🟡 | CS and SK have the same 249 resources, matching format arguments, and every plural has one/few/many/other. 9 SK blocks (about 60 strings) are still marked `TODO: SK proofread`. |
| Accessibility | 🟡 | Good on the whole (48 dp targets, headings, custom orb actions). The help dialog has a row of identical "Zavolat" buttons. |

**Overall: AMBER.**

**Closed-test verdict (open Mon 4 Jan, signed AAB due Wed 30 Dec): conditional GO.** The build can be ready by 30 Dec if these four things are done first:
1. **T15**: the crisis-dialog crash fix.
2. **T16**: the real privacy-policy URL and feedback email, plus a guard so placeholders can never ship again. The founder supplies the values.
3. **T14 (refined)**: a migration test and a release-build smoke test of export and import.
4. **One manual pass of the release AAB** on an API 36 emulator or phone and on an API 26–28 emulator, using the checklist in README T8.

That is about 3–4 dev days plus half a day of founder testing. Nothing from Phase 2 blocks the closed test. Everything else below can ship as closed-test updates before 1 Feb.

---

## 2. Code review findings (ranked)

Severity scale from my role: **Critical** = data loss, crash, privacy or policy breach. **High** = launch or release blocker or serious risk. **Medium** = real bug or UX/privacy gap with a narrow trigger. **Low** = polish or hardening.

**Count: 1 Critical, 3 High, 9 Medium, 12 Low.**

### Critical

| # | Where | What fails | Fix |
|---|---|---|---|
| C1 | `InsightsScreen.kt:164,172–176` (`HelpDialog`, used from Dnes "Pro tebe", Vzorce and Nastavení › Pomoc) | "Zavolat" and "Chat" use `LocalUriHandler.current.openUri("tel:…")`. When no app can handle the intent, Compose's `AndroidUriHandler` turns `ActivityNotFoundException` into `IllegalArgumentException("Can't open …")` and **the app crashes**. This is a confirmed pattern in the field: [RevenueCat crash report](https://community.revenuecat.com/sdks-51/android-sdk-crash-after-clicking-a-paywall-link-5303). It happens on Wi-Fi tablets and Chromebooks with no dialer, in some work profiles, and anywhere a browser is disabled (the chat links, once added). The crash would hit a user who is in distress, which is the worst possible moment. | Route every external intent through one helper, like `openExternal` in `AboutUi.kt`, but stronger: `ACTION_DIAL` for numbers, catch `ActivityNotFoundException` and `SecurityException`, and when nothing can open it, show the number large with a "Kopírovat číslo" button (clipboard, no permission needed). Ban `LocalUriHandler` in the app (a lint check or a grep in CI). → **T15** |

### High

| # | Where | What fails | Fix |
|---|---|---|---|
| H1 | `AboutUi.kt:35,38` | `PRIVACY_POLICY_URL = "https://example.com/nalada/privacy-TODO"` and `FEEDBACK_EMAIL = "TODO@example.com"`. Play requires a working privacy policy link, and the in-app link should match the one in the store listing. Testers who tap "Napsat vývojáři" would email nowhere. | The founder supplies both values. Add a unit test that fails when either still contains `example.com` or `TODO`, so a release with placeholders cannot pass CI. → **T16** |
| H2 | Whole app; README "Still to do by hand" | **No v1.7 code path has run on a device.** That covers R8 plus resource shrinking at runtime, the splash and themed icon, edge-to-edge and predictive back on API 36, the reminder chain with WorkManager 2.12, SAF export and import, the widget, the day editor's sheet on top of a dialog, and onboarding permission allow/deny. All of it was checked only in code. | Run the T8 checklist on the **signed release AAB** (installed with bundletool or through the internal testing track), on API 36 and API 26–28. Log the results in the README. → part of **T14** and **T18** |
| H3 | `Db.kt:84–105`, missing test | Nothing tests the Room v1 → v2 migration. Any future schema change (for example an app-lock flag or encryption) could ship a migration that wipes or crashes the DB for every existing user. CLAUDE.md rule 5 requires a test. Also check that `app/schemas/cz.nalada.app.NaladaDb/1.json` exists. If export was only switched on at v2, the test has to create the v1 table by hand. | **T14 (refined)** |

### Medium

| # | Where | What fails | Fix |
|---|---|---|---|
| M1 | `MoodViewModel.kt:175–192` (`confirmImport`), `208–218` (`deleteAllData`) | Both run in `viewModelScope`. If the process is killed, or the task is swiped away, during the `upsertAll` transaction, the import rolls back. That part is atomic, which is good. But the user sees no toast and may believe the restore worked. In `deleteAllData`, a cancellation after `dao.deleteAll()` returns but before prefs are cleared leaves the reminder scheduled and the companion name in place. | Wrap both bodies in `withContext(NonCancellable)`. In `deleteAllData`, cancel the reminder and clear prefs **first** (synchronous, cheap), then delete the entries, then update the widget. Write a "last import result" pref so Nastavení can show "Obnova nebyla dokončena" on the next launch. → **T19** |
| M2 | `Recap.kt:170` and `DataReset.kt` | "Smazat všechna data" leaves `cache/share/nalada-month.png`, a picture of a month of moods. The delete dialog promises that everything goes. | Delete `cacheDir/share` in `deleteAllData`, and add it to the "what gets cleared" helper and its test. → **T19** |
| M3 | `ReminderUi.kt:55–60` (`ReminderCard` state uses `remember`) | After "Smazat všechna data" on the **same** Nastavení screen, the switch still shows the reminder as on and at the old time. The real state is off. The next tap on the switch does the opposite of what the user expects. | Expose reminder state as a `StateFlow` (or a re-read key bumped by `BackupNotice.DataDeleted`) and read it in `ReminderCard`. → **T19** |
| M4 | `HomeScreen.kt:77–87`, `223–228` | An import that replaces **today** (because the file is newer) does not update a Dnes draft that is already `touched`. Closing the details sheet then runs `detailsChanged(saved, staleNote, …)`, which is true, and the stale draft **overwrites the imported note and tags**. Pressing Save overwrites the imported orb. The same happens if today's row changes through any other path. | Keep a "last synced `updatedAt`" in the draft. When `savedEntry.updatedAt` changes and it was not this screen's own save, reload the draft. Pass the date explicitly to `updateTodayDetails(date, …)` (see L1). → **T20** |
| M5 | `MoodViewModel.kt:118` | `openOutputStream(uri, "w")` does not truncate on some providers (a known SAF issue; DuckDuckGo had to [fix the same thing](https://www.github.com/duckduckgo/Android/pull/4371)). If a user overwrites an older, longer backup or CSV, old bytes stay at the end. JSON import still works because the tokenizer stops after the root object, but the CSV gets junk rows, and the file is not what we wrote. | Use mode `"wt"` and fall back to `"w"` on `IllegalArgumentException`. Move `encodeBackup` to `Dispatchers.Default` while you are there (see L9). → **T21** |
| M6 | `InsightsScreen.kt:188–206` (`CallRow`) | TalkBack hears five buttons all called "Zavolat", with the line's name in a separate node. In the crisis flow that is confusing. | `semantics { contentDescription = "Zavolat: Linka bezpečí, 116 111" }` on each button (a new string with arguments, in CS and SK). Do the same for "Chat". → **T22** |
| M7 | `values-sk/strings.xml` (9 `TODO: SK proofread` blocks: notif texts, ob3, ob_rem, About/Help, backup, delete, day editor, helplines) | Roughly 60 Slovak strings have not been reviewed by a native speaker, including the privacy texts the founder approved (T12) and the Data safety wording. Grammar is mostly fine, but some plural agreement reads oddly (`backup_overlap`: "1 už v telefóne je"). The CS version has the same issue. | A native proofread before **production**. It is fine for the closed test. Not a code ticket, but add a CI check that lists the TODO count. |
| M8 | Layouts, all screens | **Google Play requires "Adaptive ready" (large-screen Tier 3) for new apps and updates from April 2027** ([TechRepublic](https://www.techrepublic.com/article/news-google-play-foldable-app-requirements-april-2027/)). It also requires three foldable screenshots. On a tablet in landscape, Kalendář cells grow to about 170 dp and Nastavení stretches to full width. Obloha pads only the status bar (known; under scope freeze). | Centre content at most 600 dp wide on wide windows, check fold/unfold state (rememberSaveable is already used well), and test multi-window. → **T24** (after launch, before the first April update) |
| M9 | `mipmap-anydpi-v26/ic_launcher.xml`, `drawable/ic_launcher_*` | The placeholder icon. It is fine for the closed test, but it is a store-conversion issue for production. | Founder/designer drop-in; the file names are already stable. |

### Low

| # | Where | What fails | Fix |
|---|---|---|---|
| L1 | `MoodViewModel.kt:99–103`, `HomeScreen.kt:227,251` | `updateTodayDetails` reads `LocalDate.now()` at write time. If the sheet is opened at 23:59 and closed at 00:01, the edit targets the new day (0 rows), so it is lost silently. | Pass `savedEntry.date`. (T20) |
| L2 | `DayEditor.kt:72,83` | Back or predictive back, and "Zavřít", throw away a filled-in past day with no prompt. | If anything changed, ask "Zahodit změny?". (T23) |
| L3 | `MainActivity.kt:~99–133` | Back from Kalendář, Vzorce, Obloha or Nastavení leaves the app instead of going to Dnes. | `BackHandler(tab != 0) { tab = 0 }`. (T23) |
| L4 | `Backup.kt:184` (`csvField`) | A note that starts with `=`, `+`, `-` or `@` is read as a formula in Excel (shows `#NAME?`; CSV injection). | Put a `'` in front of such cells. (T21) |
| L5 | `Backup.kt:123–134` | Import accepts entries dated in the future, and `savedAt` values in the future that then win every later merge. | Skip future dates (count them as skipped) and clamp `savedAt` to now. (T21) |
| L6 | `ReminderUi.kt:48–50` | The platform `TimePickerDialog` is not lifecycle-aware: rotating dismisses it and leaks its window (shows up in logs). | Accept for now, or use the M3 `TimePicker` in a Compose dialog. |
| L7 | `ReminderUi.kt:127–129` | `ACTION_APP_NOTIFICATION_SETTINGS` is launched without a guard. | Use the T15 helper. |
| L8 | `AboutUi.kt:66–67` | `getPackageInfo(String, Int)` is deprecated on API 33+. | Use the `PackageInfoFlags` overload on 33+. |
| L9 | `MoodViewModel.kt:141–146` | `encodeBackup` runs on Main. Fine today, but it will cause jank with years of notes. | Use `Dispatchers.Default`. (T21) |
| L10 | `CalendarScreen.kt:~219–223` | Saved cells read "17: Klid" with no month and no hint that they can be edited. Empty editable cells are fine. | Use the full date in the label, and an `onClickLabel` of "Upravit den" or "Zobrazit". (T22) |
| L11 | `DayEditor.kt:72–73` | `Dialog(usePlatformDefaultWidth=false)` keeps `decorFitsSystemWindows=true`, so the gradient may not reach under the bars on API 35+, and `safeDrawingPadding` there is mostly a no-op. Cosmetic. *[device]* | Check on a device; set `decorFitsSystemWindows = false` if it looks wrong. |
| L12 | Docs | CLAUDE.md says "13 test files" (there are now 20+). README T8 says "203 keys" (now 249). Neither matters on its own, but Claude Code reads these files. | Update both in the T17 PR. |

**Checked and OK:**
- The merge rules: newer wins, a tie keeps the phone's version, nothing is ever deleted, and the merge is re-planned inside the transaction.
- Parsing and validation: BOM stripped, strict types, clamped values, a 10 MB cap enforced while reading, future formats refused.
- A transaction that rolls back atomically if the process dies.
- Widget and companion refresh after import, delete and save.
- The prefs keys cleared on delete-all, the language/onboarding/privacy keys kept, and the test for both.
- Midnight handling: `todayDate` is driven by the clock plus `onResume`, and the delay is computed with `ZonedDateTime`, which is DST-safe.
- `isEditableDay` excludes today, so the 7-day editor and Dnes never edit the same day.
- `saveDay` refuses future dates.
- Deleting today resets the Dnes draft.
- The reminder chain survives failures, and late runs are suppressed.
- Notification text rotation never repeats on consecutive days, including across the year end.
- The lock-screen public version is neutral.
- Onboarding asks for the permission only on "Ano", remembers a denial, and Skip never passes the privacy or reminder pages.
- The splash theme comes before `super.onCreate`, and the window background is lavender, so there is no white flash.
- About intents are caught (`openExternal`).
- Predictive back on the "Pro tebe" pager.
- Data extraction rules exclude both cloud backup and device transfer.

**Inconsistencies between files:** none found in the snapshot. `CalendarModel.kt`, `Db.kt` and `MoodViewModel.kt` match the T9–T13 README entries.

---

## 3. Test coverage

About 104 JVM unit tests: 73 at T8, plus BackupTest 20, DataResetTest 2, EditWindowTest 4, HelpTest 5.

| Covered well | Missing |
|---|---|
| Backup format, round trip, merge, malformed and future files, BOM, companion rule, CSV quoting (`BackupTest`) | **Room migration v1 → v2** (T14) |
| Edit window, month paging across year ends (`EditWindowTest`) | **DAO behaviour**: `updateDetails` returns 0 when there is no row, `upsertAll` inside a transaction, `delete` (Robolectric with an in-memory DB) |
| Note append, `detailsChanged`, notif rotation, onboarding Skip, reminder timing and DST (`NoteTest`, `NotifTextTest`, `OnboardingTest`, `ReminderTest`, `ReminderWindowTest`) | **ViewModel flows**: `confirmImport` and `deleteAllData` ordering and cancellation (`kotlinx-coroutines-test`, test-only) |
| Delete-all key list (`DataResetTest`), difficult shades and help label (`HelpTest`), companion growth | **Strings parity as a test**: same keys, same format args, plurals complete, no `LocalUriHandler` in the app |
| Older models (calendar, insights, sky, blend, weights, tools, triggers) | **No UI or instrumented tests at all.** Acceptable for this size; device smoke tests cover it for now. |
| | **Merged-manifest permission guard** (CI) |

---

## 4. Toolchain and dependency risk

| Component | Version (from README / gradle) | Risk |
|---|---|---|
| compileSdk / targetSdk / minSdk | 36 / 36 / 26 | Meets the current Play rule: new apps and updates must target API 36 since 31 Aug 2026 ([Android Developers](https://developer.android.com/google/play/requirements/target-sdk?hl=en)). **Next rule: target API 37 for new apps and updates from August 2027** ([TechRepublic](https://www.techrepublic.com/article/news-google-play-foldable-app-requirements-april-2027/), [ecorpit](https://ecorpit.com/google-play-target-api-37-deadline-august-2027/)). Plan that work for Q2 2027 (T25). |
| AGP / Gradle / Kotlin / KSP | 9.5.3 / 9.9.4 / 2.5.0 / 2.3.15 | These versions are newer than I can check independently. The README says T8 built cleanly with them on the founder's machine. AGP 9's built-in Kotlin is new: a KSP or Compose plugin upgrade must move together with Kotlin. Pin them, and let a bot propose updates only with CI green. The wrapper has a SHA-256, which is good. |
| Compose BOM 2026.06.01, core 1.18, lifecycle 2.10 | Capped by compileSdk 36 | Bug fixes in Compose 1.12+ are blocked until compileSdk 37. Low runtime risk. |
| Room 2.8.5 | | Room ships its own consumer R8 rules, and the app uses no reflection on entities, so no keep rules are needed. Schema export is on. |
| org.json | Platform (runtime); `org.json:json` only in tests | It is a framework class, so **R8 never processes or strips it**. The T14 R8 concern is really about our own code and enums. The desktop and Android versions differ in how they coerce values; the strict `str()`/`num()` readers already handle that. Keep the test-only dependency out of `implementation`. |
| R8 full mode + resource shrinking | | Risky spots to smoke-test: `Tool.valueOf` (rememberSaveable restore), `Accessory.parse`, trigger enum names stored in the DB. These are fine in principle (R8 keeps `name()` strings), but must be verified on a release build. |
| WorkManager 2.12 | | Adds WAKE_LOCK, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED and FOREGROUND_SERVICE, **not INTERNET**. Declare these honestly in the Data safety form. |
| **Monetisation heads-up (for Finance)** | – | **Play Billing Library v6+ adds INTERNET and ACCESS_NETWORK_STATE to the merged manifest without saying so** ([r/androiddev PSA](https://axebps-redlib.hf.space/r/androiddev/comments/1e4ctxd/psa_play_billing_library_v6_silently_adds_the)). Billing itself goes through the Play Store app. Any paid tier would need `tools:node="remove"` on those permissions, a test on a device that purchases still work, and the CI guard below. It would also need a fresh look at the "no internet" promise, the Data safety form and `ob3_p2`. Estimate L, and it needs a product decision first. |

---

## 5. CI and release plan

**CI (T17).** GitHub Actions on every PR and every push to `main`, on `ubuntu-latest` with JDK 17 and the Gradle cache:
1. `./gradlew testDebugUnitTest lintRelease assembleRelease bundleRelease`
2. **INTERNET guard.** Find the merged release manifest (`find app/build/intermediates -path '*release*' -name AndroidManifest.xml`), or better, run `apkanalyzer manifest permissions` on the release APK. Compare the result with an allow-list committed to the repo (`ci/allowed-permissions.txt`: POST_NOTIFICATIONS, WAKE_LOCK, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED, FOREGROUND_SERVICE, `cz.nalada.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`). **Fail on any difference, and always fail on `android.permission.INTERNET`.**
3. Upload test reports, the lint HTML and the unsigned AAB as artifacts.
4. Fail if the app sources contain `LocalUriHandler` (after T15) or `example.com` in `AboutUi.kt` (backs up T16).

**Signing.**
- Use Play App Signing; Google keeps the app signing key.
- The founder generates one **upload key** (`nalada-upload.jks`, RSA 4096, 25+ years). Keep two backups: a password manager entry (keystore as base64 plus both passwords) and an encrypted offline USB stick. Never put it in the repo: add `*.jks`, `*.keystore` and `keystore.properties` to `.gitignore`.
- `app/build.gradle.kts` reads the signing config from `keystore.properties` or environment variables, if present. CI signs only on `v*` tags, using GitHub encrypted secrets, and stays unsigned on PRs.
- If the upload key is ever lost, Play can reset it through support. Document that path.

**Versioning.**
- `versionCode` is a single integer that only goes up, **+1 for every upload to any track**. If 5 was already uploaded (even to internal testing), the closed-test AAB is **6**.
- `versionName` is `1.7.0`, then `1.7.1`, and so on, for closed-test updates. Use `1.8.0` for the launch build.
- Tag `v1.7.0-ct1` and so on. Keep a one-line changelog per upload in the README version section.

**Release flow.**
1. Build the AAB from the tag.
2. Upload to **internal testing** first. Check the pre-launch report: crashes, accessibility, and screenshots on API 36.
3. Promote the same build to the **closed test** (Mon 4 Jan).
4. Watch Android vitals (crash rate and ANR rate) every day of the test.
5. For production on 16 Feb, use a staged rollout: 20% → 50% → 100% over about 5 days, with a halt if crash-free users fall below 99.5%.

---

## 6. Next engineering tickets (priority order, ready to paste into `docs/IMPLEMENTATION_PLAN.md`)

**By Wed 30 Dec (closed-test blockers): T15, T16, T14, T17, T18.**
**By Mon 1 Feb (closed-test updates): T19–T23.**
**Later: T24, T25.**

### T14 – Phase 2 hardening, refined  *(M, blocker for 30 Dec)*
**Why:** Room v1 → v2 is not tested, and no release build has run on a device.
**Do:**
- Add test-only `androidx.room:room-testing:2.8.5` and `org.robolectric:robolectric` (test-only, so the shipped app is unchanged). Write `MigrationTest` with `MigrationTestHelper`. If `app/schemas/cz.nalada.app.NaladaDb/1.json` is missing, create the v1 table with raw SQL that matches v1.6 (`date TEXT PK, x REAL, y REAL, updatedAt INTEGER`). Insert 3 rows, run `MIGRATION_1_2`, and check the rows are kept, `note`/`triggers` default to `""`, and `validateDroppedTables` passes.
- Add `DaoTest` (Robolectric, in-memory): `updateDetails` returns 0 and creates nothing when there is no row; `upsertAll` replaces; `delete` returns 0 or 1.
- Release smoke test, by hand, on the **release AAB** on an API 36 emulator and an API 26–28 emulator:
  - export a backup, import it on a wiped install, and compare the calendar, Obloha, companion stage and Vzorce;
  - export CSV and open it in Excel;
  - check that `Tool`/`Accessory` state survives rotation;
  - widget, reminder at a near time, splash, themed icon.
  - Record the results in the README.
**Done when:** the new tests pass in CI, the smoke checklist is all ticked in the README, and the merged manifest is unchanged.

### T15 – Crisis and help links never crash  *(S, Critical C1)*
**Why:** `HelpDialog` uses `LocalUriHandler.openUri("tel:…")`, which throws `IllegalArgumentException` when no dialer or browser exists (tablets, Chromebooks, work profiles).
**Do:**
- Add `ExternalIntents.kt` with `Context.openDial(number)` (`ACTION_DIAL`), `openWeb(url)` and `openMail(...)`. Each catches `ActivityNotFoundException` and `SecurityException` and returns `false`.
- In `HelpDialog`, when the dial fails, show the number in large text with a "Kopírovat číslo" button (`ClipboardManager`, no permission needed). Add new strings `help_no_dialer` and `copy_number`, in CS and SK.
- Use the same helpers in `AboutUi.kt` (replace `openExternal`) and `ReminderUi.kt` (notification settings).
- Remove every use of `LocalUriHandler`, and add a CI grep (T17).
**Done when:** on an emulator with the Phone app disabled, tapping "Zavolat 112" shows the number and Copy, and nothing crashes. A unit test covers the pure "label/number to show" helper.

### T16 – No placeholders in a release  *(S, High H1; founder supplies values)*
**Do:**
- Put the founder's `PRIVACY_POLICY_URL` and `FEEDBACK_EMAIL` into `AboutUi.kt`.
- Add `ReleaseConfigTest`: it fails if either constant contains `example.com` or `TODO`, if the URL is not `https://`, or if the email has no `@`.
**Done when:** the test passes with the real values and fails if a placeholder is put back.

### T17 – CI on GitHub Actions  *(M)*
**Do:**
- Add `.github/workflows/android.yml` as described in section 5 (unit tests, `lintRelease`, `assembleRelease`, `bundleRelease`, artifacts).
- Add `ci/allowed-permissions.txt` and a script that compares it with the merged release manifest. It fails on any new permission and always on INTERNET.
- Add `StringsParityTest` (JVM; parses both `strings.xml` files): the same names, the same `%n$s/d` arguments, every `<plurals>` has one/few/many/other, and no value is empty. Print the SK `TODO` count as a warning.
- Add a grep step for `LocalUriHandler`.
- Update the CLAUDE.md test count.
**Done when:** a PR that adds `<uses-permission android:name="android.permission.INTERNET"/>` fails CI, and `main` is green.

### T18 – Signed AAB and versioning  *(S; the keystore is the founder's job)*
**Do:**
- `signingConfigs.release` reads `keystore.properties` or the environment variables `NALADA_KEYSTORE`, `NALADA_KEY_ALIAS`, `NALADA_STORE_PW`, `NALADA_KEY_PW`. If none are present, the build stays unsigned.
- Update `.gitignore`.
- Add a `release.yml` workflow triggered on `v*` tags that builds a signed `bundleRelease` from GitHub secrets.
- Bump `versionCode` (6 if 5 was uploaded) and set `versionName = "1.7.0"`.
- Write the keystore backup and upload-key reset procedure in `docs/RELEASE.md`.
**Done when:** tag `v1.7.0-ct1` produces a signed AAB that Play internal testing accepts.

### T19 – Import and delete-all finish even if the screen goes away  *(S–M; M1, M2, M3)*
**Do:**
- Wrap the bodies of `confirmImport` and `deleteAllData` in `withContext(NonCancellable)`.
- In `deleteAllData`, use this order: cancel the reminder, clear prefs, delete `cacheDir/share`, `deleteAll()`, reload the companion, update the widget.
- Expose `reminderState: StateFlow` from the VM, or re-read it on `DataDeleted`, so `ReminderCard` shows "off" at once.
- Add a test with `kotlinx-coroutines-test` (test-only) and a fake DAO: cancelling the scope during the import still writes everything or nothing, and prefs are cleared before entries.
**Done when:** after "Smazat všechna data", the reminder switch shows off without leaving the screen, and the share PNG is gone.

### T20 – Dnes follows changes made elsewhere  *(S; M4, L1)*
**Do:**
- Keep `syncedUpdatedAt` (rememberSaveable) in `HomeScreen`. When `savedEntry.updatedAt` differs and the change did not come from this screen's save or details update, reload x, y, note and tags and clear `touched`.
- `updateTodayDetails(date, …)` takes `savedEntry.date` instead of `LocalDate.now()`.
**Done when:** after importing a backup whose today is newer, Dnes shows the imported orb, note and tags, and closing the details sheet does not overwrite them.

### T21 – Backup file robustness  *(S; M5, L4, L5, L9)*
**Do:**
- Use `openOutputStream(uri, "wt")`, falling back to `"w"`.
- Run `encodeBackup` and `encodeCsv` on `Dispatchers.Default`.
- In the CSV, put a `'` in front of cells that start with `= + - @`.
- In import, skip entries dated after today (count them as skipped) and clamp `savedAt` to now.
- Add BackupTest cases for both rules.
**Done when:** the tests pass, and overwriting an older, larger CSV gives a clean file *[device]*.

### T22 – Accessibility pass on v1.7 controls  *(S; M6, L10)*
**Do:**
- Help dialog: call and chat buttons say which line they reach (`help_call_cd` "Zavolat: %1$s, %2$s", CS and SK).
- Calendar: saved cells read the full date and the shade, with an `onClickLabel` ("Upravit den" in the window, "Zobrazit den" otherwise).
- Check with TalkBack: Save disabled/enabled, the day editor, the delete dialogs, the import summary.
**Done when:** a TalkBack walkthrough is recorded in the README.

### T23 – Back navigation and unsaved past-day edits  *(S; L2, L3)*
**Do:**
- In `MainActivity`, add `BackHandler(tab != 0) { tab = 0 }`.
- In `DayEditorDialog`, when there are changes, ask on back or "Zavřít": "Zahodit změny?" with "Zahodit" / "Pokračovat" (CS and SK).
- Check that predictive back on API 36 animates and still works.
**Done when:** back from any tab goes to Dnes, and an edited past day is never dropped without asking.

### T24 – Large screens: "Adaptive ready" before the first update after April 2027  *(M)*
**Do:**
- Cap content at 600 dp wide and centre it on Dnes, Kalendář, Vzorce, Nastavení, onboarding and the dialogs.
- Calendar cells get a maximum size.
- Test unfold/fold and multi-window: the draft, the open sheets and the editor survive.
- Produce the 3 foldable screenshots for the founder.
- Obloha insets need a ticket-level exception to the scope freeze.
**Done when:** it looks correct on the Pixel Fold and tablet emulators in both orientations.

### T25 – compileSdk/targetSdk 37  *(M; due before August 2027)*
**Do:**
- Move compileSdk to 37 and then targetSdk to 37. Bump Compose (1.12+), core and lifecycle.
- Go through the Android 17 behaviour changes.
- Run the full smoke test on the release build.
**Done when:** CI is green and the release AAB runs on an API 37 emulator.

**Effort summary:**

| Phase | Tickets | Estimate |
|---|---|---|
| By 30 Dec | T14 (M), T15 (S), T16 (S), T17 (M), T18 (S) | ≈ 4 dev days + founder testing |
| By 1 Feb | T19–T23, all S | ≈ 4 dev days |
| Later | T24 (M), T25 (M) | – |

---

*Sources consulted for dates and platform behaviour: [Android target-SDK requirements](https://developer.android.com/google/play/requirements/target-sdk?hl=en); [TechRepublic, April 2027 foldable requirement and August 2027 API 37](https://www.techrepublic.com/article/news-google-play-foldable-app-requirements-april-2027/); [ecorpit, API 37 checklist](https://ecorpit.com/google-play-target-api-37-deadline-august-2027/); [RevenueCat, AndroidUriHandler crash trace](https://community.revenuecat.com/sdks-51/android-sdk-crash-after-clicking-a-paywall-link-5303); [DuckDuckGo PR, truncating SAF files](https://www.github.com/duckduckgo/Android/pull/4371); [r/androiddev, Billing adds network permissions](https://axebps-redlib.hf.space/r/androiddev/comments/1e4ctxd/psa_play_billing_library_v6_silently_adds_the).*
