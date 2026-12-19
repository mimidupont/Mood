# Nálada – progress brief for review agents

**As of Sat 19 Dec 2026.** Written for the `ceo`, `devops-lead` and `finance-director` agents (and any Claude session)
to review where v1.7 "launch prep" stands. This brief keeps facts (merged, tested) apart from plans.

**Read with:**
- `CLAUDE.md` (rules);
- `docs/IMPLEMENTATION_PLAN.md` (work queue);
- `README.md` § "v1.7 - launch prep" (one entry per ticket, with what was NOT done);
- `docs/RELEASE.md`.

The board decisions log (`docs/BOARD_DECISIONS.md`) and the tech status report (`docs/Nalada-Tech-Status.md`, which
holds tickets T14–T25) are **not committed yet**, so look for them in the founder's working copy.

## 1. At a glance

| Area | Status | One line |
|---|---|---|
| Code for the closed test | 🟢 | All closed-test tickets are merged except the placeholders (T16 values) and CI (T17). |
| Release build | 🟡 | The signing setup works; the founder's upload key and the GitHub secrets don't exist yet. |
| Compliance / privacy | 🟡 | Still no INTERNET permission. The privacy-policy URL and the feedback email are placeholders. |
| Device testing | 🟡 | Tested only on the founder's Huawei P smart 2019 (Android 10). There has been no run on Android 16 or 17 (API 36/37). |
| Schedule | 🟡 | Closed test with 12+ testers due **Tue 22 Dec** (Sun 27 Dec at the latest). Public launch by **Tue 20 Jan 2027**. |

## 2. Delivered (merged to `main`)

| Ticket | What | PR |
|---|---|---|
| T1–T10 | API 36 toolchain; Save only after the orb is touched; auto-save of notes and tags; onboarding reminder; Settings; icon and splash; smoke test; backup / restore / CSV export; delete a day and delete all data (with confirmation) | #9, #10 |
| T11–T13 | Fill in or edit the last 7 days; privacy wording (approved 17 Dec); dated crisis help, gentle "For you" highlight | #13 |
| T14 | Room migration safety net (Robolectric); backup round trip on a real phone with the R8 release build | #14 |
| T15 | Crisis and help links never crash (no dialer → show the number and copy it) | #16 |
| T16 | Release-config check. ⚠️ The URL and email are still **placeholders**, and the check for real values is `@Ignore`d | #16 |
| T18 | Signed release from `keystore.properties` or env; tag workflow with an INTERNET guard; versionCode 6 / 1.7.0 | #16 |
| T26 | Bottom bar with real icons; "Nastavení" becomes **Profil** | #17 |
| T27 | **English** as a third language (all 252 strings); the language picker is a drop-down; `LanguageTest` enforces key and placeholder parity | #17 |
| T28 | Page dots + a one-time peek, so people find "Chvilka pro tebe" on Dnes | #17 |

**In review (PR from `v1.7-compat`):**
- **T29:** Play would have shipped only the phone's language from the App Bundle, so the in-app switch to English or
  Slovak would have stayed in Czech. Fixed with `bundle.language.enableSplit = false`. Also verified that the APK meets
  Play's 16 KB page-size rule.

**Founder approvals on record:** the T12 privacy texts (17 Dec); `ob3_note` "v Profilu" and the English privacy texts
(18 Dec).

## 3. Verified, and how

**Unit tests:** 121 pass, 1 skipped (the T16 real-values check).
- Covered: migrations, backup parsing, edit window, helplines, external intents, release config, language parity and
  the peek rule.

**Release manifest:** the same 6 permissions as before, and no INTERNET:
- POST_NOTIFICATIONS
- WAKE_LOCK
- ACCESS_NETWORK_STATE (from WorkManager)
- RECEIVE_BOOT_COMPLETED
- FOREGROUND_SERVICE
- DYNAMIC_RECEIVER_NOT_EXPORTED

**Real device:** the release build (R8 on) on Huawei / Android 10.
- Smoke test.
- Backup → delete all → restore.
- Bottom bar insets with gesture navigation.
- All tabs in English; switching back to Czech.
- Page dots on both Dnes pages.

**Not verified:**
- The peek animation itself.
- Any Android 12+ behaviour: edge-to-edge enforcement, predictive back, the notification permission prompt,
  large-screen rules.
- A Play-delivered install, which needs the closed test.

## 4. Not done (open work, in plan order)

| Item | Owner | Due | Note |
|---|---|---|---|
| Real privacy-policy URL and feedback email (then un-ignore `theShippedValuesAreReal`) | Founder → Claude Code | Mon 21 Dec | **Blocks a public release**; a closed-test upload is possible without it |
| Upload key + GitHub secrets (`NALADA_KEYSTORE_B64` …), keystore backup | Founder | before the first upload | See `docs/RELEASE.md` |
| Play Console: account/verification, non-trader, Data safety, IARC, 13+, testers | Founder | Tue 22 Dec | Not tracked in the repo |
| Smoke test on an Android 16/17 emulator | Claude Code | when online | **Deferred by the founder** (system image download, 19 Dec) |
| T17 CI on every PR (tests + lint + INTERNET guard) | Claude Code | Tue 29 Dec | Only the tag workflow exists today |
| T19–T23 robustness, Dnes refresh, backup robustness, accessibility, back navigation | Claude Code | Fri 8 Jan | Ticket text in `Nalada-Tech-Status.md` §6 |
| Slovak and English proofread | Founder / native speakers | before the launch build | Marked `TODO: SK proofread` / `EN proofread` |
| Final icon, store screenshots | Founder | ~Tue 12 Jan | Zero-budget route (board decision D2) |
| T24 large screens; T25 target API 37 | Claude Code | Apr / Aug 2027 | |

## 5. Points for the reviewers

**CEO:**
- English (T27) and the Profil tab (T26) were added on the founder's request, outside the plan.
- Decide whether the Play listing and the privacy page also go out in English at launch. The board path lists CZ + SK
  only.

**DevOps:**
- Review PR T29.
- Do T17 next.
- Android lint (`lintRelease`) fails on 11 Compose findings (state and locale reads during composition). They are code
  quality, not crashes. Decide whether to fix them or baseline them before CI enforces lint.
- `targetSdk` 36 is fine for launch. T25 (API 37) is due by Aug 2027.

**Finance:**
- No new costs: everything above is €0.
- The only possible future cost is a test phone if the emulator gap persists, which contradicts board decision D2.
- Still no Play Billing, as board decision D4 requires.
