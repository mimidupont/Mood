# Nálada – Board decisions log

## Board decisions, Thu 17 Dec 2026 (chairman)

| # | Decision | Effect |
|---|---|---|
| D1 | **12-month goal approved:** impact, not income (CEO board report, section 4). | The 2027 goals and KPIs in the board report stand. |
| D2 | **Zero budget for at least 3 months after launch.** The only costs are the Claude Team plan (already paid) and the Google Play developer registration fee. | No icon designer, domain, trademark filing, test phone, paid ads or legal fees. Use the free alternatives listed below. |
| D3 | **Budget review 3 months after launch** (around **Tue 20 Apr 2027**), based on downloads and usage. The board may then add a promotion budget. | The Finance director prepares the review pack: installs, store conversion, retained installers, rating, reviews and crash-free rate. Finance's earlier paid-marketing gates are kept as the proposal for that review. |
| D4 | **No paid features in 2027.** No in-app purchases, tips or subscriptions. | No Play Billing library. The "no internet" promise and Data safety form stay as they are. |
| D5 | **Declare non-trader** on Google Play. | Do it in Play Console now (deadline 1 Feb 2027). It is consistent with D4. Ask an accountant if in doubt. |
| D6 | **No company.** If possible, release under the founder's own name (personal developer account). | Revisit the company form (e.g. a z.s. for grants) at the Q3 2027 board, as before. |
| D7 | **Ages 13+.** No recruiting of under-18s through schools. | Play target audience 13+; marketing targets adults only (universities, privacy-minded young adults). |
| D8 | **Public launch by Tue 20 Jan 2027 at the latest.** | Replaces 16 Feb / 2 Mar. Brings the closed test forward to **before Christmas**; see the revised critical path. |

Earlier proposals these decisions replace: the CEO's 16 Feb launch with a 2 Mar fallback; the Finance director's Lean
75,000 CZK envelope (now zero for 3 months); paid marketing from 22 Mar (now not before the April review).

---

## Revised critical path to a launch by 20 Jan

The binding rule is Google Play's testing requirement for **personal accounts created after 13 Nov 2023**: a closed test
with at least 12 testers opted in continuously for 14 days. After that, a production-access review that "usually takes
seven days or less, but can occasionally take longer"
([Play Help](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)). Production access is
followed by the normal review of the production release.

Working back from 20 Jan, **12 testers must be opted in by Tue 22 Dec (target), Sun 27 Dec at the very latest.**

| Date | Milestone | Owner |
|---|---|---|
| Thu 17 – Fri 18 Dec | Play developer account exists and identity verification is done or started; non-trader declared. Tester list of 20+ adults started (friends, family, colleagues), using a Google Group or an email list in Console. | Founder |
| Fri 18 – Mon 21 Dec | **Release candidate 1:** T15 (crisis-link crash), T16 (real privacy-policy URL and feedback email), T18 (signed AAB, versionCode 6), then a smoke test of the signed release on your phone and an API 36 emulator. | DevOps via Claude Code + founder |
| Fri 18 – Mon 21 Dec | Free privacy-policy page published (CZ/SK/EN). Play Console app content: privacy policy URL, Health apps declaration (Stress management), Data safety ("no data collected or shared"), IARC rating, target audience 13+, countries CZ + SK. | Founder |
| **Tue 22 Dec** | **Closed test live, ≥ 12 testers opted in.** Aim for 20+ so drop-outs don't restart the 14-day clock. Testers stay opted in over the holidays; they only need to keep the app. | Founder |
| 22 Dec – 8 Jan | Hardening shipped as closed-test updates: T14 (migration test, release-build backup round trip), T17 (CI with an INTERNET-permission guard), T19–T23 (import/delete robustness, Dnes refresh, backup file robustness, accessibility, back navigation). Slovak proofread. Final icon (self-made) and store screenshots. | DevOps via Claude Code; founder |
| **Tue 5 Jan** | 14 days complete. **Apply for production access** the same day, with tester feedback for the questionnaire. | Founder |
| by ~Tue 12 Jan | Production access granted (the usual worst case is 7 days). | Google |
| same day | Upload the **launch build** to production with managed publishing; store listing in CZ + SK (tagline "Najdi odstín svého dne"). | Founder |
| **by Tue 19 Jan** | Production review done → **publish. Public launch, CZ + SK.** 20 Jan is the last acceptable day. | Founder |
| ~26 Jan onwards | Only if crash-free ≥ 99.5% and no Critical/High issues: community and press push (Reddit, tech press, university counselling resource lists). All €0. | Marketing |
| by 1 Feb | Trader status declared (should already be done in December). | Founder |
| **~Tue 20 Apr** | **3-month review** with the Finance director's pack; decide whether to add a promotion budget. | Board |
| before Apr / Aug 2027 | T24 large-screen requirements (April), T25 target API 37 (August). | DevOps |

**What breaks the date:**
- **The account doesn't exist yet, or verification is slow.** Do this first; nothing can be uploaded without it.
- **Fewer than 12 testers stay opted in for 14 days.** The clock restarts, and each day lost moves the launch by a day.
- **The production-access or production review takes longer than 7 days.** Google says this happens occasionally.
- **The release candidate isn't ready by 26 Dec.** In that case, upload whatever is stable: the test only needs a working
  build, and fixes ship as updates.

If the Play account was created **before 13 Nov 2023**, the closed-test rule does not apply. A 20 Jan launch is then
comfortable, and the closed test can still run for quality.

**Gate for publishing on 19–20 Jan:** no open Critical or High issue; the signed release smoke-tested on a real device;
crash-free in the closed test; privacy URL and email are real; the merged manifest has no INTERNET permission. The
CEO's longer stability gates now apply to the press push (~26 Jan), not to the launch itself.

---

## Zero-budget substitutions (D2)

| Need | Paid option dropped | Free option |
|---|---|---|
| Privacy policy page | Domain + hosting | GitHub Pages (needs a public repo or a separate public repo just for the page) or Google Sites |
| Feedback email | Custom-domain mailbox | A free dedicated mailbox, e.g. nalada.app.feedback@… |
| App icon + feature graphic | Designer (~10,000 CZK est.) | Improve the placeholder vector ourselves (Claude can help); a 512 px PNG export from the same vector |
| Store screenshots | Agency | Real screens from the app (turn the privacy switch off for capture), captions from the marketing plan |
| Trademark | ÚPV/EUIPO filing | Free search in the ÚPV and EUIPO databases by the founder; residual risk accepted |
| Test devices | Low-end phone | Founder's phone + Android emulators (API 26–28 and API 36); testers' phones |
| Legal/accountant review | Paid review | Use Play's own disclaimer wording; ask an accountant later if trader status questions come up |
| Marketing | Creators, ads, posters | ASO, store listing, Reddit, tech/privacy press, university resource lists (adults), organic short videos |
