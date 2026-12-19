# Nálada — Board report, 17 December 2026

**From:** CEO · **To:** Chairman of the board · **Date:** Thu 17 Dec 2026
**Based on:** DevOps tech status (17 Dec), Finance report (17 Dec), PM strategy and roadmap (16 Dec), marketing input, implementation plan, README v1.7, and PRs #9–#13 on GitHub.
**Labels:** **Done** = merged on `main`. **Planned** = not started or not finished. **Unknown** = nobody has told us; you need to confirm.

---

## 1. Status at a glance: AMBER

The product is nearly launch-ready: all 13 launch-prep tickets (T1–T13) merged on 16–17 Dec, and the merged manifest still has no INTERNET permission (Tech status). Three things stand between us and the closed test on Mon 4 Jan: **one Critical crash** in the crisis-help dialog on devices with no dialer (I confirmed it myself); **a release build that has never run on a phone**, with no CI and no signing; and **placeholders** (privacy URL, feedback email, icon). DevOps rates the closed test a **conditional GO**: about 4 dev days plus half a day of your testing before **Wed 30 Dec**, all of it landing on you over the holidays. That is the real risk. Money is not a problem, but **spending to date is unknown**. Launch: **Tue 16 Feb 2027** if the gates are met, fallback **Tue 2 Mar**.

---

## 2. What has been delivered

**Product history** (finished before December 2026; the README does not date these versions):
- **v0.2–v0.6:** daily orb, Kalendář, Vzorce (patterns), crisis help, CZ/SK, tags and note, reminder.
- **v0.7–v1.0:** living mascot, onboarding with the privacy promise.
- **v1.1–v1.2:** Obloha planetarium; data excluded from cloud backup and device transfer.
- **v1.3–v1.4:** 12 named shades plus 3 intensities.
- **v1.5:** Klíček companion (no streaks), widget, month card, 60-second tools.
- **v1.6:** calmer Dnes.

**v1.7 "launch prep"** (versionCode 5):

| Date | Delivered |
|---|---|
| Wed 16 Dec | PM strategy and roadmap, marketing input and implementation plan agreed |
| Wed 16 Dec | **PR #9, T1–T8:** target API 36 and toolchain refresh; Save waits for the orb to be touched; savouring note no longer lost; tags and note save themselves; reminder offer in onboarding with 6 rotating texts; Nastavení › Pomoc and O aplikaci; adaptive icon (placeholder art) and splash; 73 unit tests |
| Wed 16 Dec | **PR #10, T9–T10:** backup export/import (JSON) and CSV export, with no new permissions; delete one day or delete everything |
| Wed 16 Dec | **PR #12:** strategy, plan and agent docs in the repo |
| Thu 17 Dec | **PR #13, T11–T13:** fill in or edit the last 7 days; privacy texts updated for backups (you approved the wording); crisis lines marked "Ověřeno: 12/2026" (verified Dec 2026) |
| Thu 17 Dec | DevOps code review (1 Critical, 3 High, 9 Medium, 12 Low; tickets T14–T25) and Finance report |

Now about 104 unit tests. 249 string keys in both CZ and SK; 9 SK blocks (about 60 strings) still await a native proofread.

**Not done:** T14 (migration test and release smoke test), any device test of v1.7, CI, signing, final icon, Nunito font, chat links for the helplines.

---

## 3. Status by area

| Area | RAG | Reason |
|---|---|---|
| Product | 🟢 | Launch scope is built (T1–T13), including export, the top trust fix (PM). Remaining: final icon art and the SK proofread. |
| Technology | 🟡 | Clean code and the promise holds. But there is 1 Critical crash, the release build has never run on a device, and there is no CI, no signing config and no migration test (Tech status). |
| Launch / compliance | 🟡 | Feasible but not started on our side: privacy-policy page, Console forms (Health apps, Data safety, IARC, 13+), developer verification, the **1 Feb trader declaration**, and the legal review of the disclaimer (PM, Finance). |
| Marketing | 🟡 | The plan is strong (tagline "Najdi odstín svého dne"). Execution depends on recruiting 25–30 testers this week and on icon and screenshots by 25 Jan. Install targets are optimistic (Finance). |
| Finance | 🟡 | A lean, well-gated plan, but **no spending records exist**, and we don't know your AI plan (Pro vs Max). |
| People / capacity | 🔴 | One human. Keys, Console forms, the policy page, testing and every dev session run through you, and most of it falls between 18 and 30 Dec. |
| Risk | 🟡 | The known risks are mitigated on paper. The single point of failure (you plus the signing key) and the holiday crunch are the live ones. |

---

## 4. Goals for the next 12 months (2027)

**Mission:** a mood check-in that Czechs and Slovaks can trust, because nothing leaves the phone.

**Install targets.** Marketing's 90-day targets (1,500 / 4,000 / 10,000 for €0 / €1k / €5k) are optimistic, as Finance says. We are an unknown, generic name in a 16M market, with no paid money before 22 Mar, no outreach capacity beyond you, and Daylio as the default. I commit to defensible numbers and keep marketing's €0 figure as the stretch.

| # | Goal | Measurable targets (commit / stretch) |
|---|---|---|
| G1 | **Launch safely and keep trust** | Live in CZ+SK by 2 Mar at the latest. Crash-free users ≥ 99.5% every month. **Zero** releases with INTERNET or any unapproved permission (enforced by CI). Rating ≥ 4.5 with ≥ 50 reviews by 30 Jun and ≥ 100 by 31 Dec. Helplines re-verified every release. |
| G2 | **Prove that people keep using it** | D30 retained installers ≥ 30% for the Feb–Apr cohorts. This counts people who still have the app installed, not daily use; the floor is Finance's, and we recalibrate it on the Feb cohort. In the opt-in pulse: ≥ 40% of respondents say they used it on ≥ 5 of the last 7 days, and ≥ 30 pulse replies a quarter. |
| G3 | **Grow carefully** | 1,000 installs by 16 May (stretch 1,500). **5,000 by 31 Dec** (stretch 8,000, which is Finance's base case). Store conversion ≥ 30% in CZ/SK. ≥ 5 university or NGO resource listings by 30 Sep. |
| G4 | **Live within our means** | 2027 spend ≤ 75,000 CZK. No paid euro before the gates are met. Spending sheet up to date monthly. Your hours logged. |
| G5 | **Be ready to be sustainable in 2028** | Decide on a z.s. by 30 Jun. ≥ 2 grant or partner applications filed by 31 Dec. Ukrainian language shipped in Q3. A 2028 monetisation decision in Q4, based on data. |

**Monthly KPI pack for the board** (one page, first working day of the month). No in-app analytics: everything comes from Play Console, reviews, voluntary user pulses and our own spending sheet.

| Block | KPIs | Source |
|---|---|---|
| Reach | Store visitors, conversion %, installs (organic / UTM per channel / paid), uninstalls | Play Console statistics and acquisition reports |
| Retention | D30 retained installers by monthly cohort | Play Console |
| Quality | Crash-free %, ANR %, rating, new reviews, % answered within 24 h | Android vitals, reviews |
| Value | Pulse replies; "used ≥ 5 of 7 days"; "what Nálada gives you" themes | Opt-in email/form pulse at day 7 and 30; interviews |
| Trust and delivery | Permissions vs allow-list; helpline verification date; milestones hit/missed; open Critical/High bugs | CI, DevOps |
| Money | Spent this month and year to date vs envelope; paid gate status; grant pipeline; up to 3 decisions | Finance sheet, CEO |

---

## 5. Roadmap

### 5.1 To launch

| Date | Milestone | Owner | Gate / note |
|---|---|---|---|
| Fri 18 Dec | Play account type confirmed; developer verification started | Founder | Needed before any upload |
| Tue 22 Dec | Privacy-policy page live (CS/SK/EN); upload key created with 2 backups | Founder | Unblocks T16 and T18 |
| Wed 23 Dec | T15 (crash fix), T16 (no placeholders), T14 (migration test), T17 (CI) merged | DevOps via Claude Code | |
| Tue 29 Dec | T18 (signing, versioning); Console forms green (Health apps: Stress Mgmt; Data safety "no data collected"; IARC; 13+; CZ+SK only) | DevOps / Founder | |
| **Wed 30 Dec** | **Signed AAB** (`v1.7.0-ct1`, versionCode 6 if 5 was uploaded) passes a device check on API 36 and API 26–28; uploaded to internal testing | Founder + DevOps | If missed, the closed test slips. If it opens after ~11 Jan, we launch on 2 Mar |
| **Mon 4 Jan** | **Closed test opens**; 25–30 testers opted in by 5 Jan | Marketing | Play needs ≥ 12 testers opted in for 14 days in a row ([Play Help 14151465](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)) |
| Fri 15 Jan | RC-2 update; trademark search and IP opinion done | DevOps / Founder | |
| **Tue 19 Jan** | **Apply for production access** | Founder | Review usually takes 7 days or less |
| ~Tue 26 Jan | Production access granted; pre-registration on; partner UTM links sent | Founder / Marketing | If access comes after 2 Feb, launch moves to 2 Mar |
| **Mon 1 Feb** | **Trader/non-trader declaration filed** ([Play Help 17594752](https://support.google.com/googleplay/android-developer/answer/17594752?hl=en)). **Phase 2 updates** (T19–T23) shipped to testers; SK proofread merged; final icon in | Founder / DevOps | Hard deadline. Aim to file by 22 Jan |
| **Mon 8 Feb** | **Launch build** (1.8.0) submitted with managed publishing | DevOps / Founder | |
| **Fri 12 Feb** | **Go/no-go** | CEO, with your sign-off | Export works, crash-free ≥ 99.5% among testers, no Critical/High bugs open, all forms approved, real policy URL |
| **Tue 16 Feb** | **Quiet go-live in CZ+SK** (fallback **Tue 2 Mar**) | All | 100% rollout at go-live; staged rollouts for every update after |
| **Tue 23 Feb** | **Press embargo lifts** | Marketing | Only if 7-day vitals are clean and ≥ 20 reviews average ≥ 4.5; otherwise move it one week |
| Mon 22 Mar | Earliest date for any paid spend (€300 test) | Finance | Gates in section 6 |

### 5.2 Quarterly, 2027

| | Product | Tech | Marketing | Finance / funding |
|---|---|---|---|---|
| **Q1** | Launch. Then: "Ohodnotit" (rate us) link at day 7, month-end recap notification, widget pin prompt | T19–T23; CI green on every release; daily vitals; **T24 large-screen "Adaptive ready" before our first update after 1 Apr**, which Play requires from April 2027 ([TechRepublic](https://www.techrepublic.com/article/news-google-play-foldable-app-requirements-april-2027/)) | Closed test, pre-registration, campus and university channels, Reddit, press 23 Feb, first listing experiment (icon) | Lean envelope opened; non-trader filed; accountant consultation; trademark decision; check the paid gate on 22 Mar |
| **Q2** | Post-save "Chvilka" card for difficult shades; first-week card; Vzorce v2 (shades, 90 days); 4 tabs with real icons; TalkBack for shades | **T25 to API 37 by 30 Jun**, ahead of the August 2027 deadline ([TechRepublic](https://www.techrepublic.com/article/news-google-play-foldable-app-requirements-april-2027/)). App lock if capacity allows | €1k tranche only if gates pass; NGO and university listings; therapy-segment outreach; 5 interviews a month | First D30 cohorts; **z.s. decision by 30 Jun**; Growth envelope only with outside money |
| **Q3** | **Ukrainian** (for users in CZ/SK); custom tags (DB v3, with migration test); printable month summary for therapists | Billing permission spike on a throwaway branch, no merge, zero cost | Autumn campaign prep: Týdny pro duševní zdraví (10 Sep – 10 Oct), Dni nezábudiek (Oct, SK) | Set up the z.s. if approved; Vodafone Laboratoř and partner-NGO grant applications |
| **Q4** | Companion content after day 60; year-in-stars poster; dark theme | Yearly toolchain refresh; keystore and recovery drill | Autumn campaign results; year-end share moment; Polish groundwork (crisis lines, vocabulary) | **2028 monetisation decision**; 2028 budget; willingness-to-pay pulse results |

**We will NOT do in 2027:** accounts or cloud sync; AI chat or "AI insights"; streaks; a social feed; ads, analytics or attribution SDKs; any paid tier, tips or subscription; iOS, Wear OS or Health Connect; recruiting under-18s through schools; new countries beyond CZ+SK; an s.r.o.

### 5.3 Next 14 days (17–31 Dec)

| By | Action | Owner |
|---|---|---|
| Fri 18 Dec | Confirm the Play account (personal?) and start developer verification | Founder |
| Fri 18 Dec | **T15**: crisis dialog never crashes (dial helper plus a "Kopírovat číslo" (copy number) fallback; ban `LocalUriHandler`) | DevOps via Claude Code |
| Mon 21 Dec | Publish the privacy-policy page; choose the feedback email; brief or chase the icon designer | Founder |
| Tue 22 Dec | **T16** with the real values; generate the upload key and make 2 backups (password manager plus encrypted USB) | DevOps via Claude Code / Founder |
| Tue 22 Dec | Re-verify helplines; add chat URLs only if verified | Founder |
| Wed 23 Dec | **T14** (migration and DAO tests) and **T17** (CI with the permission allow-list, strings parity check, grep guards) | DevOps via Claude Code |
| Wed 23 Dec | 30 testers recruited (Google Group); Gmail list to the founder | Marketing |
| Wed 23 Dec | Spending to date, plus your AI plan, sent to Finance; spending sheet set up | Founder / Finance |
| Tue 29 Dec | **T18** signing and versioning; Console forms completed; tester welcome note ready; store copy updated to the T12 wording | DevOps / Founder / Marketing |
| Wed 30 Dec | Device check of the signed AAB (API 36 and API 26–28, README T8 checklist); upload to internal testing | Founder |
| Thu 31 Dec | Book an accountant (trader status, z.s. basics) and an IP opinion for January; native SK proofreader lined up | Finance / Marketing |

---

## 6. Budget and money

| | Amount | Note |
|---|---|---|
| **Spent to date** | **Unknown: please confirm by 23 Dec** | Likely items: Play account US$25 (~540 CZK), your Claude subscription (430 CZK a month on Pro, 2,150+ on Max), anything else (Finance) |
| **Committed** | None that we know of | |
| **Proposed 2027 envelope** | **75,000 CZK (≈ €3,000), "Lean"** | ≈ 40,000 CZK for launch and compliance (icon ~10k, legal review of disclaimer and policy ~8k, IP opinion plus CZ trademark ~9k, accountant ~3k, test phone ~3k, domain, AI Pro); €1,000 gated marketing; 10% reserve that only you can release (Finance) |
| Cash peak | ≈ 27,000 CZK in Dec–Feb, then ≈ 430 CZK a month | |

**The AI plan caveat:** Lean assumes Claude Pro. If you are on Max, add about 20,600 CZK for the year. Either stay on Max with your explicit approval (I'd accept it during the launch crunch, Dec–Feb only) or move to Pro after launch.

**Approval policy** (Finance's, endorsed): ≤ 2,500 CZK within a budget line, you alone (logged in 7 days); 2,500–12,500 CZK or off-budget, you plus Finance in writing; > 12,500 CZK, any recurring cost > 1,000 CZK a month, contracts > 3 months or the reserve, the chairman in writing with a kill criterion. **Any SDK or service touching the app is blocked unless DevOps confirms no new permissions.** Never: ads, data sales, analytics SDKs, paid or incentivised reviews.

**Paid marketing:** nothing before Mon 22 Mar. A €300 test only if conversion ≥ 30%, rating ≥ 4.5 with ≥ 20 reviews, crash-free ≥ 99.5% and D30 measured; €700 more only if cost per install ≤ €0.60; automatic stop if it goes over €1.00 or paid-user retention falls below 60% of organic. The €5k tier needs outside money.

**Monetisation stance:** free, with no IAP, no tips and no subscription in 2027. No "zdarma" (free) claims in our copy, so we keep options open.

**PM vs Finance on the Nálada+ test: I side with Finance.** No Nálada+ experiment in 2027, not even in Q4; the 2028 decision comes at the Q4 2027 board. The PM made the test conditional on "goal = income", and I recommend impact (section 8). Expected Q4 revenue is a few hundred CZK. Against that, the Play Billing library likely adds network permissions, which threatens the core promise. Taking money also probably makes you a "trader", which puts your home address and phone number on the store listing. In 2027 we gather evidence at zero cost instead: the Q3 billing spike, a willingness-to-pay question in the day-30 pulse, a check of the "paid key app" alternative, and 3 counselling-centre conversations about a B2B kit.

---

## 7. Top risks

| # | Risk | Owner | Mitigation |
|---|---|---|---|
| 1 | **Crash in the crisis dialog** hits a distressed user (no dialer: tablets, Chromebooks, work profiles) | DevOps | T15 by 18 Dec; emulator test with the dialer disabled; CI ban on `LocalUriHandler` |
| 2 | **Release build untested on devices.** R8 shrinking, export/import, reminders or the widget could fail only in release | DevOps / Founder | T14 smoke checklist on the signed AAB, API 36 and API 26–28, before 30 Dec; internal track pre-launch report |
| 3 | **Holiday crunch and a one-person team.** 30 Dec slips → closed test slips → launch moves to 2 Mar | Founder / CEO | 14-day table above; 2 Mar fallback accepted in advance; nothing new added to scope |
| 4 | **Privacy promise broken** by a dependency (billing, review library, crash tool) | DevOps | CI permission allow-list (T17); no SDK without your approval; texts and Data safety form updated first |
| 5 | **Compliance miss:** trader declaration (1 Feb), privacy URL, Health apps declaration, disclaimer wording, large-screen (Apr) and API 37 (Aug) rules | Founder / Finance | Dates in the roadmap; accountant check before filing non-trader; T24 and T25 scheduled |
| 6 | **Data-integrity edge cases:** untested migration; an import overwritten by a stale Dnes draft; delete-all leaving the share image | DevOps | T14 now; T19–T21 before 1 Feb |
| 7 | **Safety with sensitive users:** wrong helpline numbers, teens without safeguards | PM / Founder | Re-verify each release; CZ+SK only; 13+ with no teen targeting; NGO review of crisis copy |
| 8 | **Low adoption and a weak name:** generic "Nálada", possible trademark conflict, Daylio as the default | Marketing | Universities plus the "check the permissions yourself" angle; trademark opinion by 15 Jan; Klíček as a second brand asset |

---

## 8. Decisions requested from the chairman

| # | Decision | Options | My recommendation |
|---|---|---|---|
| D1 | **12-month goal** | (a) Impact: a trusted, retained user base; (b) Portfolio: a showcase app; (c) Income | **(a) Impact plus 2028 readiness.** Goals G1–G5. Income is unrealistic in CZ/SK in 2027 and would push us towards choices that break trust. |
| D2 | **2027 budget and approval thresholds** | Minimum ~6,500 CZK / **Lean 75,000 CZK** / Growth ~212,000 CZK | **Lean, 75,000 CZK**, with a monthly cap of 6,250 CZK and a 30,000 CZK launch allowance (Dec–Feb). Thresholds as in section 6. Growth only with grant or sponsor money. |
| D3 | **Monetisation in 2027** | (a) Free all year, decide in Q4 for 2028; (b) Nálada+ test in Q4 2027; (c) Tips | **(a).** No billing code in 2027. Gather the zero-cost evidence listed in section 6. |
| D4 | **Trader vs non-trader** (Play, due 1 Feb) | Trader (address and phone public from 1 Mar 2027) / Non-trader | **Non-trader**, after a 30-minute accountant check, filed by 22 Jan. Re-declare **before** any income, ideally once an entity address exists. |
| D5 | **Company form timing** | Now / mid-2027 z.s. / s.r.o. / none | **None before launch.** Board decision on a **z.s. by 30 Jun 2027**; it needs co-founders (minimum number to be confirmed by the accountant). An s.r.o. only if a B2B buyer appears. Avoid OSVČ (self-employment) as your main activity. |
| D6 | **Target audience and teens** | 13+ / 16+ / 18+ declared | **13+ declared** (accurate, given that Linka bezpečí is listed). No paid or school targeting of under-18s in 2027; ads 18+ only; revisit in Q1 2028 with NGO input. |
| D7 | **Launch date** | Tue 16 Feb (gated) / Tue 2 Mar / later | **Confirm 16 Feb with the gates in section 5.1 and 2 Mar as the pre-agreed fallback.** The trigger for the fallback: the closed test opens after 11 Jan, or production access arrives after 2 Feb. I make the go/no-go call on 12 Feb and you confirm it. |

**Information I need from you** (not decisions):
1. Spending to date and your AI plan, by 23 Dec.
2. Your availability for dev and testing between 18 and 30 Dec.
3. Whether your time should be costed in these reports. I suggest logging hours, not cash.
4. The values for the privacy URL and feedback email.

*— CEO*
