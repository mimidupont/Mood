# Nálada – notes for Claude Code

Nálada is a private, offline daily mood check-in for Android (Kotlin, Jetpack Compose, Room; the daily reminder uses an inexact
AlarmManager alarm, no WorkManager since v1.8).
Czech is the default language; Slovak and English are full second and third languages. Package / namespace: `cz.nalada.app`.

- Product context and history: `README.md` (one section per version; read it before changing behaviour).
- Strategy and roadmap: `docs/Nalada-Strategy-and-Roadmap.md`.
- **The work queue is `docs/Nalada-v1.9-ClaudeCode-tasks.md`** (v1.9, T38–T46; earlier tickets are in
  `docs/IMPLEMENTATION_PLAN.md`). Do tickets in order unless told otherwise.

## Layout
- All source: `app/src/main/java/cz/nalada/app/` (flat package; one file per screen or model).
- Strings: `app/src/main/res/values/strings.xml` (Czech), `values-sk/strings.xml` (Slovak) and `values-en/strings.xml` (English).
- Unit tests (JUnit 4, JVM only): `app/src/test/java/cz/nalada/app/`. 44 test files exist; keep them green.
- Room schemas are exported to `app/schemas/` (DB is version 4; see `Db.kt`, `ALL_MIGRATIONS`).

## Build and test (Windows, run from the repo root)
- Unit tests: `.\gradlew.bat testDebugUnitTest`
- Debug build: `.\gradlew.bat assembleDebug`
- Release build (R8 + resource shrinking are on, always check it still builds and runs): `.\gradlew.bat assembleRelease`
- CI checks (permissions allow-list, no logging, no LocalUriHandler, at most one `@Ignore`), after a release build,
  in Git Bash: `bash ci/check.sh`. GitHub Actions runs the same on every PR (`.github/workflows/android.yml`).
- Merged manifest after a release build: `app\build\intermediates\merged_manifests\release\...\AndroidManifest.xml`

## Hard rules (do not break these)
1. **No network.** The app must never get the `INTERNET` permission or any analytics, crash-reporting, ads or
   network library. After any dependency change, check the merged release manifest for new permissions and report them,
   and regenerate `app/release-dependencies.txt` (command at its top) so `LicencesTest` checks the licence list in Profil.
   The privacy texts (`ob3_*`, `privacy_promise`, all languages) and the Play Data safety form depend on this.
2. **All three languages, always.** Every new or changed user-facing string goes into `values/strings.xml`,
   `values-sk/strings.xml` AND `values-en/strings.xml` with the same key (`LanguageTest` fails otherwise). Use
   Czech/Slovak plurals (`one`/`few`/`many`/`other`) and English `one`/`other` where counts appear. If unsure of the
   Slovak or English wording, write your best version and mark it `<!-- TODO: SK proofread -->` / `EN proofread`.
3. **No streaks, no guilt.** Never add copy or mechanics that punish missed days. The companion never wilts.
4. **No medical claims** in UI text ("helps with anxiety", "therapy", "treats"). Wellbeing language only.
5. **Data safety.** Any change to the database needs a Room migration with the schema exported, plus a test.
   Never drop or overwrite a user's entries silently. Destructive actions need a confirmation dialog.
6. **Crisis lines** live in `Helplines.kt`. Do not change numbers yourself; the founder verifies them.
7. **Accessibility.** Touch targets ≥ 48 dp, TalkBack labels on new controls, respect "remove animations".
8. **Colours come from `Theme.kt`.** Screens use `Ink`, `Muted`, `Indigo` or a `LocalNaladaColors` role, never
   `Color.White` or a hex value (`ci/check.sh` fails). A new role needs a light and a dark value and a pair in
   `ThemeContrastTest`.
9. **Scope freeze:** do not add features or polish to Obloha (`SkyScreen.kt`, `SkyModel.kt`) or companion cosmetics
   (`Mascot.kt` drawing, accessories) unless a ticket says so.

## Working conventions
- One ticket = one focused commit (message: `T<n>: <summary>`). Work on a branch, not directly on `main`.
- After each ticket: run unit tests, build debug, and for tickets that touch the manifest, Gradle or R8, the release build.
- Add a short entry to `README.md` under the current version heading (`## v1.9 - trust, habit, value`), in the README's style:
  what changed, where to tune it, what was NOT done.
- Keep the code style already used: small composables, comments that explain *why*, constants in UPPER_SNAKE_CASE
  near the top of the file for anything tunable.
- If a ticket turns out bigger than described, or needs a product decision, stop and ask instead of guessing.
