# Nálada – Product Strategy & Roadmap (final, v1.0)

**Owner:** Senior PM, Android. **Inputs:** a full read of the v1.6 code (all 31 Kotlin files, both `strings.xml`, the manifest, `build.gradle.kts`, the README changelog), the senior mobile marketing lead's report, and web research done on 16 Dec 2026.
**Today:** Wed 16 Dec 2026. **Target public launch:** Tue 16 Feb 2027, subject to go/no-go gates. Fallback: Tue 2 Mar 2027.
**Labels:**
- **[Code]** verified in the source.
- **[Inferred]** my judgement.
- **[Research]** needs user research or post-launch data.

Where marketing and product disagreed, the decision and the reason are in section 6.1.

---

## 1. Executive summary: the 5 decisions that matter

1. **Launch on Tue 16 Feb 2027, but only if the gates are met. The first build must target API 36.**
   - The app sets `targetSdk = 35` (`app/build.gradle.kts`) [Code].
   - Since 31 Aug 2026, new apps and updates must target Android 16 (API 36). The extension ran only to 1 Nov 2026 ([target-sdk](https://developer.android.com/google/play/requirements/target-sdk)). So even the closed-test upload needs the API bump.
   - The critical path is the closed test: at least 12 testers opted in for 14 consecutive days, then a production-access application that "usually takes seven days or less" ([Play Help](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)).
   - Plan: the closed test opens Mon 4 Jan, we apply Tue 19 Jan, pre-registration opens about 26 Jan, the launch build is submitted Mon 8 Feb with managed publishing, go/no-go is Fri 12 Feb, and the app goes live Tue 16 Feb.

2. **Export/import ships in the launch build.** Marketing had it as a post-launch decision; I'm overruling that.
   - Backup is off and device transfer is excluded [Code: manifest, README v1.2]. The app itself warns that entries vanish (`ob3_note`).
   - "I lost 6 months" is the 1★ review most likely to sink a journaling app.
   - A user-initiated file export and import (Storage Access Framework) keeps the no-INTERNET promise. The privacy texts and store copy change to "…unless you save a backup yourself".

3. **Fix the daily loop before adding features.** Each fix is S or M effort:
   - Reminder opt-in during onboarding. Today it is off by default and only in Nastavení [Code: `Reminder.kt`, `Onboarding.kt`].
   - Back-fill, edit and delete past days. Today none of these exist [Code: `Db.kt`, `CalendarScreen.kt`].
   - Save stays disabled until the orb is touched. The default position sits next to Klid, so an untouched Save records a calm day [Code: `HomeScreen.kt` 0.70/0.36 vs CALM 0.76/0.35].
   - Fix the savouring-note data-loss bug [Code: `onAddToNote` only edits the draft].

4. **Position Nálada as a private wellbeing tool, not a mental-health service, and declare it that way.**
   - Health apps declaration: "Stress Management, Relaxation, Mental Acuity", not Medical. Play requires Medical health apps to come from organization accounts ([10788890](https://support.google.com/googleplay/android-developer/answer/10788890?hl=en)).
   - Use Play's required disclaimer wording ([16679511](https://support.google.com/googleplay/android-developer/answer/16679511?hl=en)).
   - Target audience in Play: **13+**.
   - **Distribute in CZ and SK only.** The crisis lines are only valid there.
   - **No recruitment of under-18s through schools in 2027.**

5. **Go to market as "Najdi odstín svého dne."**
   - Lead segments: university students and privacy-minded young adults.
   - Order: €0 channels first, quiet go-live on 16 Feb, press embargo lifts on 23 Feb once stability gates are met.
   - Free with no IAP through 2027. No "zdarma" (free) claims in copy until the business model is decided.
   - Expansion order: Ukrainian (inside CZ/SK) → Polish → German → English.

**Do not build:** accounts or cloud sync, AI chat or "AI insights", streaks, a social feed, SQLCipher, Health Connect, Wear OS, or an iOS app before Android proves D30 retention. Obloha and companion cosmetics are scope-frozen until after launch.

---

## 1a. First 14 days: action checklist for the founder (Wed 16 Dec – Tue 29 Dec 2026)

| Day(s) | Action | Owner | Done when |
|---|---|---|---|
| Wed 16 | Confirm the Play developer account exists and its type (personal vs organization), and start identity / developer verification ([16561738](https://support.google.com/android-developer-console/answer/16561738)) | Founder | Console shows verified identity |
| Wed 16 | Decide the 12-month goal (impact / portfolio / income) and confirm "free, no IAP in 2027" | Founder | Written in README |
| Thu 17 | Start a trademark search for "Nálada" at ÚPV (CZ) and EUIPO; note risky classes 9/42/44 | Founder | Result filed; fallback name noted if conflict |
| Thu 17 | Brief the icon designer: adaptive icon + monochrome layer + 512 px store icon + feature graphic 1024×500 (orb rising over the planetarium horizon, Klíček on the hill) | Founder / marketing | Brief sent; delivery by Tue 29 Dec |
| Thu 17–Fri 18 | Recruit 30 closed testers (Google Group): friends, 2–3 student groups, r/czech, r/Slovakia. Collect Gmail addresses | Marketing | 30 confirmed names |
| Fri 18–Wed 23 | **API 36 bump:** compile/target 36, AGP/Kotlin/Compose BOM refresh; test edge-to-edge, predictive back, large screens; release build with R8 | Dev | Release AAB runs on Android 16 and on a low-end phone |
| Fri 18–Wed 23 | Quick fixes: Save disabled until touched; savouring note saved immediately; reminder page in onboarding (default 20:00, varied texts); auto-save tags and notes once today exists | Dev | Merged, tested on device |
| Mon 21 | Publish the privacy policy page (CS/SK/EN, static HTML, not a PDF) | Founder | Public URL live |
| Mon 21–Tue 22 | Settings → About: version, privacy policy link, OSS licences, feedback e-mail, disclaimer, crisis lines | Dev | In build |
| Tue 22 | Re-verify every helpline in `Helplines.kt` (numbers, hours, chat) and record the date in code | Founder | Verified date committed |
| Tue 22 | Generate the upload key, enrol in Play App Signing, back the keystore up in 2 offline places | Founder | Two backups confirmed |
| Sun 27–Tue 29 | Play Console App content: Health apps declaration (Stress Mgmt), Data safety ("no data collected/shared"), IARC questionnaire, target audience 13+, countries CZ+SK only | Founder | All forms green |
| Tue 29 | Start export/import (SAF, JSON + CSV, merge by date) and delete-entry / delete-all; update `ob3_*` and `privacy_promise` in CS and SK | Dev | Branch open; text drafts ready |
| Tue 29 | Draft the tester welcome note: what to test, how to send feedback (e-mail), dates of the 2 interviews | Marketing | Ready to send 4 Jan |

**Holiday buffer:** 24–26 Dec and 1 Jan are assumed off. If the API 36 bump is not done by Wed 30 Dec, the closed test starts later and launch moves to the fallback date, Tue 2 Mar.

---

## 2. Concept review

**Target user [Inferred, Research].** Czech and Slovak young adults (19–35), led by university students, who want a gentle daily check-in and distrust cloud diaries. The need is real: a NÚDZ study of about 19,000 students found 44% with signs of moderate to severe depression ([ČT24](https://ct24.ceskatelevize.cz/clanek/domaci/univerzity-resi-dusevni-zdravi-studentu-377798)). Android is the right first platform, with a 68.5% mobile OS share in CZ ([StatCounter](https://gs.statcounter.com/os-market-share/mobile/czech-republic)).

**Job to be done.** "Once a day, in under a minute, help me notice how I feel without judging me. Over weeks, show me something about myself. On a bad day, give me one small thing to do or someone to call."

**Positioning (marketing's wording, accepted).** For young Czechs and Slovaks who want to notice how they feel without being judged, nagged or tracked, Nálada is a private daily mood check-in: one drag of a colour orb and a gentle companion that grows with you. It is native Czech and Slovak, with **no internet access at all**, which anyone can check in Android's app permissions.

**Three pillars:**
- *Feel it, don't rate it.* The orb, its 12 named shades plus "Smíšené pocity" (mixed feelings), and three intensity levels replace a 1–5 scale.
- *Gentle by design.* No streaks; Klíček never wilts.
- *Private by architecture.* No INTERNET permission, so the privacy claim can be verified, not just promised.

**Differentiators, verified in code:**

| Differentiator | Evidence | Assessment |
|---|---|---|
| Orb: continuous 2D picker, 6 moods, 12 named shades + "Smíšené pocity", 3 intensities, haptics | `OrbPicker.kt`, `MoodBlend.kt` | More expressive than a 5-face scale. Hard to read in a still screenshot, so it needs video |
| Klíček: growth counts total saved days, never wilts; accessories at 3/7/12/18/25/35 days | `Companion.kt`, `CompanionSheet.kt` | Ethical, proven mechanic (Finch 10M+, 4.9★, [Play](https://play.google.com/store/apps/details?id=com.finch.finch)). Content ends at day 60 |
| Living mascot: face and motion blended over moods | `Mascot.kt` | A charm multiplier. Watch battery use on low-end phones |
| Obloha planetarium | `SkyScreen.kt`, `SkyModel.kt` | Unique and strong after about 3 weeks; empty on day 1 |
| Offline privacy: no INTERNET permission, backup and transfer excluded, FLAG_SECURE, neutral lock-screen text | Manifest, `Privacy.kt`, `Reminder.kt` | A verifiable claim, which is rare in the category |
| Native CZ/SK, chosen in the app | `LanguagePrefs.kt`; SK and CS key sets match (diff) | How We Feel is English/Spanish only ([App Store CZ](https://apps.apple.com/cz/app/how-we-feel/id1562706384)) |

**Competitive frame (merged):**
- **Daylio** (10M+, 4.7★) is the incumbent and already uses "soukromý deník" (private diary) in CZ ([CZ](https://play.google.com/store/apps/details?id=net.daylio&hl=cs&gl=CZ), [SK](https://play.google.com/store/apps/details?id=net.daylio&hl=sk&gl=SK)). It has PIN lock, Drive backup and PDF/CSV export, and its listing shows "Contains ads" ([Play](https://play.google.com/store/apps/details?id=net.daylio)).
- **How We Feel** is a free nonprofit app built with Yale's emotional-intelligence centre ([Yale](https://medicine.yale.edu/news-article/the-how-we-feel-app-helping-emotions-work-for-us-not-against-us/); [Play](https://play.google.com/store/apps/details?id=org.howwefeel.moodmeter)).
- **Finch** (pet plus IAP) is listed partly in Czech ([CZ](https://play.google.com/store/apps/details?id=com.finch.finch&hl=cs&gl=CZ)).
- **Bearable** is symptom correlation with server-side data ([Play](https://play.google.com/store/apps/details?id=com.bearable)).
- **Local apps:** Nepanikař (crisis support; 500K+, open source; [Play](https://play.google.com/store/apps/details?id=org.dontpanic&hl=cs&gl=CZ)), Sanity (SK youth psychoeducation, [TASR](https://www.teraz.sk/zdravie/vyskumnici-pripravili-aplikaciu-na-po/712250-clanok.html)) and VOS.health (AI therapist, [CzechCrunch](https://cc.cz/ceska-aplikace-pomaha-s-peci-o-mentalni-zdravi-jiz-35-milionu-lidi-ted-pridala-ai-terapeuta/)).
- **The position to own:** no one else combines native CZ/SK, zero network access and a no-streak companion. Treat Nepanikař as a partner, not a rival.

**Weaknesses:**
1. **Data fragility.** Fixed at launch.
2. **Thin payoff between days 7 and 30.** Vzorce gives one sentence at 7 entries; the weekday pattern needs about 3 weeks [Code: `InsightsModel.kt`].
3. **Vocabulary mismatch.** Dnes speaks in shades, while Vzorce and Kalendář summarise by 6 dominant moods [Code: `dominantMood()`].
4. **Unfinished look.** No icon (no `android:icon`), no font, default theme, white launch window, dot-only nav "icons" [Code].
5. **Small home market** (about 16M) and a generic name.
6. **Solo-developer risk:** keystore, yearly target-API bumps, crisis-line upkeep.

---

## 3. Feature audit

Effect on activation (A) or retention (R): ++ strong, + positive, 0 neutral, − negative.

| # | Feature (files) | What it does [Code] | UX issues | A/R | Verdict |
|---|---|---|---|---|---|
| 1 | Language setup (`LanguageScreens.kt`, `LanguagePrefs.kt`) | Bilingual first screen; suggests SK if the phone is Slovak | A full screen before any value; auto-detect already works | A − | **Simplify:** auto-pick + toggle on the welcome page |
| 2 | Onboarding, 4 pages (`Onboarding.kt`) | Welcome → orb demo → companion naming → privacy | No reminder opt-in; the orb demo duplicates first use | A 0 / R − | **Improve (Now):** add a reminder page |
| 3 | Orb + shades + intensity + haptics (`OrbPicker.kt`, `MoodBlend.kt`) | Live name, intensity dots, top-3 pills, haptic on change | Untouched Save records Klid; TalkBack actions cover only the 6 pure moods | A ++ | **Keep:** Save disabled until touched (Now); TalkBack shades and intensity (Next) |
| 4 | Readout pills with % (`MoodWidgets.kt`) | "Klid 62 %" ×3 | False precision; dense [Research] | A 0 | **Simplify (test)** |
| 5 | Supportive phrase (`phrase_*`) | One line per dominant mood | Good tone | A + | **Keep** |
| 6 | One entry per day (`Db.kt`, `MoodViewModel.saveToday`) | Upsert by date; midnight-safe | No back-fill, edit or delete; no "delete all" | R − − | **Improve (Now)** |
| 7 | Tags + note (`DetailsSheet.kt`, `Triggers.kt`) | 8 fixed tags, 500-char note | Edits stay a draft until Save is pressed again | R + | **Improve (Now):** auto-save once saved; custom tags (Later) |
| 8 | Living mascot (`Mascot.kt`) | Face and motion blended; still when system animations are off | Frame loop always running on Dnes | A ++ | **Keep;** profile on a low-end phone |
| 9 | Companion growth + accessories (`Companion.kt`, `CompanionSheet.kt`) | Stages 3/7/14/30/60; accessories to day 35 | Nothing new after day 60 | R + | **Keep;** content extension (Later) |
| 10 | Chvilka pro tebe (`ForYouPage.kt`) | Second page of Dnes after save: tool + crisis card | Hidden behind a swipe or a small link | R + | **Improve (Next):** post-save card for difficult shades |
| 11 | 60-second tools (`Tools.kt`, `ToolDialog.kt`) | 5 tools mapped to shades; paced orb; haptics | Savouring "add to note" is never saved (bug) | R + | **Keep; fix (Now)** |
| 12 | Crisis help (`Helplines.kt`, `HelpDialog`) | 112 + 2 CZ + 3 SK lines; opens the dialer | No hours or chat links; not in Settings | Safety | **Keep:** re-verify; add Settings entry and chat links (Now) |
| 13 | Kalendář (`CalendarScreen.kt`) | Month grid; tap to see details | Read-only; scrolls into future months | R + | **Improve (Now):** back-fill, edit, delete |
| 14 | Month share card (`Recap.kt`, `RecapModel.kt`) | 1080×1920 sky card; no notes, tags or dates | Only reachable from Kalendář; no month-end prompt | Growth ++ | **Keep;** month-end notification (Next) |
| 15 | Vzorce (`InsightsScreen.kt`, `InsightsModel.kt`) | Week bars, 30-day top mood, weekday and tag patterns | Thin at day 7; mood, not shade; 30-day window only | R + | **Improve (Next)** |
| 16 | Obloha (`SkyScreen.kt`, `SkyModel.kt`) | Planetarium, constellations, star card | Empty on day 1 | R + after day 21 | **Keep; scope frozen** |
| 17 | Widget (`MoodWidget.kt`) | Companion face, name, status line | No pin prompt; opens the last-used tab | R ++ potential | **Improve (Next):** pin prompt on day 3, deep link to Dnes |
| 18 | Reminder (`Reminder.kt`, `ReminderUi.kt`) | WorkManager chain; skipped if already saved or >3 h late; neutral lock-screen text | Off by default, buried in Settings; one fixed text | R − − | **Improve (Now)** |
| 19 | FLAG_SECURE (`Privacy.kt`) | On by default in release | Blocks screenshots, including store captures | Trust + | **Keep ON;** turn off on the capture device |
| 20 | No network / no backup | True offline | Data loss | Trust ++ / R − | **Keep;** export/import (Now) |
| 21 | Nastavení (`SettingsScreen`) | Language, reminder, privacy, replay intro | No About, policy link, export, delete or crisis lines | — | **Improve (Now)** |
| 22 | 5-tab bottom nav (`MainActivity.kt`) | Dot "icons", `FitText` shrinks labels to 9 sp | Too many tabs for a 1-minute app | A − | **Simplify (Next):** 4 tabs, settings behind a gear |
| 23 | Debug sample data | Debug builds only | Useful for store screenshots | — | **Keep** |

---

## 4. UX recommendations

**First run to first save.**
- Today: language screen → 4 onboarding pages → drag → Save. That is at least 7 taps, roughly 45–70 s [Inferred; measure in the closed test].
- Target: under 40 s.
- Changes:
  - Auto-pick the language.
  - New order: welcome → companion naming → privacy → reminder opt-in.
  - Show the orb hint on the first visit to Dnes.
  - Keep Save disabled until the orb is touched.

**Daily loop:** reminder or widget → Dnes → drag → Save → one gentle next step.
- After a difficult shade, show an inline "Chvilka pro tebe ›" card.
- Tags and notes auto-save once the day exists.

**Reminders:**
- Opt-in in onboarding, default 20:00, with the `POST_NOTIFICATIONS` request shown in context.
- Rotate 5–7 neutral texts.
- Keep the existing "don't nag if saved" and 3-hour lateness rules.
- Add one month-end notification ("Tvůj měsíc na obloze je hotový").
- Never use streak or guilt copy.

**Accessibility:**
- TalkBack custom actions for the 6 blends and 3 intensities.
- Real nav icons.
- `FitText` minimum of 11 sp; test at 200% font scale.
- Dark theme (Next). `Muted` text on white is about 6.6:1 [Inferred].

**Information architecture.**
- Nastavení moves behind a gear icon, leaving Dnes / Kalendář / Vzorce / Obloha.
- Test a merged "Přehled" tab (calendar + patterns) with 5 testers [Research].

**Empty states.** Show progress toward unlocks ("Ještě 4 dny do prvních vzorců"). This uses the same mechanism as the companion and doesn't punish anyone.

**Perceived value over time:**

| Day | User gets | Gap | Fix |
|---|---|---|---|
| 1 | Orb, mascot, phrase, a 60 s tool | Three tabs are empty | Soft-lock empty tabs with progress text |
| 7 | Leafy stage + glasses + first Vzorce sentence | One generic sentence | "Tvůj první týden" card (shareable) |
| 30 | Bloom stage + month card + a month of stars | No prompt to open the recap | Month-end notification; Vzorce 90-day view, shade-level |
| 60+ | Final growth stage | Nothing new | Seasonal accessories, year-in-stars poster (Later) |

---

## 5. Launch readiness gap list (merged product + marketing)

| # | Item | Status | Action | Effort | Due |
|---|---|---|---|---|---|
| 1 | **Target API 36** | `targetSdk = 35` [Code] | Bump + dependency refresh + retest | M | 23 Dec |
| 2 | **App icon** | None in the manifest [Code] | Adaptive icon + monochrome layer + 512 px store icon | S + design | 29 Dec |
| 3 | Splash / theme / font | `Theme.Material.Light` white flash [Code] | core-splashscreen; M3 colour scheme; Nunito (check ě ř ů ľ ĺ ŕ ô ä) | S | 15 Jan |
| 4 | **Release signing** | No `signingConfig` [Code] | Play App Signing; 2 offline keystore backups | S | 22 Dec |
| 5 | **Export/import** | None [Code] | SAF JSON + CSV, merge by date; update privacy texts and store copy | M | 25 Jan |
| 6 | Delete entry / delete all | None [Code] | Long-press delete; "Smazat všechna data" | S | 25 Jan |
| 7 | Back-fill / edit last 7 days | None [Code] | Tap a past day in Kalendář | M | 25 Jan |
| 8 | **Privacy policy URL** | None | Public, non-PDF web page in CS/SK/EN. Required even when no data is collected ([10787469](https://support.google.com/googleplay/android-developer/answer/10787469); [16679511](https://support.google.com/googleplay/android-developer/answer/16679511?hl=en)) | S | 21 Dec |
| 9 | **Disclaimer wording** | None | Play wording in the listing and About: "not a medical device and does not diagnose, treat, cure, or prevent any medical condition" + "consult a professional" ([16679511](https://support.google.com/googleplay/android-developer/answer/16679511?hl=en)). Czech/Slovak translation legally reviewed; English sentence kept too | S | 29 Dec |
| 10 | **Health apps declaration** | — | Stress Mgmt / Relaxation; required for all apps including testing tracks ([14738291](https://support.google.com/googleplay/android-developer/answer/14738291)) | S | 29 Dec |
| 11 | **Data safety** | — | "No data collected / shared". **Every new library:** check the merged manifest for INTERNET first | S | 29 Dec |
| 12 | IARC + target audience | — | **13+**; outside Families scope; CZ+SK only | S | 29 Dec |
| 13 | Medical-claim hygiene | One string says the long out-breath "says the body is safe" (`tool_breathe_intro`) | Keep in the app (it is coaching, not a claim); no "helps with anxiety/depression" in ASO or ads | S | 29 Dec |
| 14 | **Crisis lines** | Verified Dec 2026 per README | Re-verify each release; add hours and chat links; record the verification date in code | S | 22 Dec + each release |
| 15 | Data-integrity fixes | Default-orb bias, savouring note, draft edits [Code] | As in section 1 | S | 23 Dec |
| 16 | Reminder in onboarding | Missing [Code] | New page | S | 23 Dec |
| 17 | About / Settings | Missing [Code] | Version, policy, licences, feedback, disclaimer, crisis lines | S | 22 Dec |
| 18 | **FLAG_SECURE vs screenshots** | On by default in release [Code] | Turn it off on the capture device; use the debug sample-data generator for Obloha/Vzorce; invented, non-distressing data | S | 25 Jan |
| 19 | **Trademark check "Nálada"** | Unknown | ÚPV + EUIPO search before any spend on brand; keep "Klíček" as a secondary brand asset | S | 18 Dec start |
| 20 | Crash visibility | No SDK (correct) | Android vitals + optional user-sent local crash log (e-mail intent) | S | 25 Jan |
| 21 | Tests | Stub only [Code] | Unit tests for blend/shade/intensity, reminders, recap, export round-trip; Room migration test; release smoke test | M | 25 Jan |
| 22 | **Closed test 12×14** | — | 25–30 testers, open 4 Jan | Calendar | 4–19 Jan |
| 23 | Developer verification | — | Complete in Console ([16561738](https://support.google.com/android-developer-console/answer/16561738)) | S | 18 Dec |
| 24 | Store listing assets | — | Icon, feature graphic, 8 screenshots × 2 locales, copy (Appendix) | M (marketing) | 25 Jan |
| 25 | Store metadata compliance | — | Title ≤ 30 characters, no emoji, ALL CAPS, "#1" or testimonials ([9898842](https://support.google.com/googleplay/android-developer/answer/9898842?hl=en)) | S | 25 Jan |
| 26 | Low-end performance | Continuous animation [Code] | Test on a 2–3 GB phone; check pre-launch report frames | S | 25 Jan |

**Not launch blockers:** app lock (Next); database encryption (Later at the earliest).

---

## 6. Go-to-market strategy (integrated)

### 6.1 Disagreements resolved

| Topic | Marketing | Product (draft) | **Decision** | Why |
|---|---|---|---|---|
| Target audience | 13+ | 16+ | **13+ in Play Console; no active acquisition of under-18s** | I wrongly framed 16+ as needed to avoid Families. 13+ already sits outside Families (that is for under-13s). Declaring 16+ while listing Linka bezpečí (for children and young people) would be an inaccurate declaration. The ethics come from how we acquire users, not from the age field. |
| Teens via schools in 2027 | Only via trusted intermediaries | Undecided | **No school (primary/secondary) recruitment in 2027.** University channels only. Revisit Q1 2028 | Teen outreach needs an NGO review of the crisis copy, a safeguarding policy, probably a legal entity, and data from adult users first. Teens who find the app themselves are welcome. |
| Launch date | Tue 16 Feb 2027 | "About week 5–6" after the test | **Tue 16 Feb 2027, gated; fallback Tue 2 Mar** | Feasible if the API 36 bump is done before 4 Jan. Export lands during the test, not before it. Go/no-go Fri 12 Feb on: export shipped, crash-free ≥ 99.5% across testers, no P1 bugs, all forms approved. |
| Soft launch vs press embargo | Embargo lifts launch Tuesday | Soft launch, no PR until stable | **Quiet go-live Tue 16 Feb (organic, partners, pre-registration, campus); press embargo lifts Tue 23 Feb** if 7-day vitals are clean (crash-free ≥ 99.5%, ANR below Play's threshold) and there are ≥ 20 reviews averaging ≥ 4.5. Otherwise the embargo moves by a week | Pre-registration auto-installs give us real-device vitals within days. Press traffic is a one-shot. Spend it on a proven build. |
| Rollout | — | 20→50→100% staged | **100% at go-live in CZ+SK; staged rollouts for every update after** [Inferred] | Pre-registered users expect the app on day 1. Staged rollouts protect updates, where an existing version can serve as fallback. |
| Expansion | Ukrainian → Polish → German → English | Polish / Hungarian | **Ukrainian (in CZ/SK) → Polish → German → English. Hungarian dropped** | Ukrainian reuses the same countries, crisis lines and channels, so it is the cheapest gain. Hungarian is non-Slavic, so shade naming is costlier, and the market is smaller than Polish. English stays a store-listing fallback only until per-country crisis lines exist. |
| Export timing | Decide in weeks 9–12 | Launch blocker | **Ships in the launch build** | This is the top trust risk. Shipping it also lets us market to the therapy segment sooner. |
| In-app review | Warns the library may add INTERNET | Next, with a manifest check | **Use a plain "Ohodnotit v Obchodě Play" intent** (market:// link, no library). Add the In-App Review API only if the merged manifest stays clean | It keeps the promise at zero risk. |
| Retention data | "D1/7/30 retention from Play vitals" | — | **Correction:** Play gives retained installers (still installed), not activity retention, and vitals is crash/ANR only. Activity comes from opt-in pulses and interviews | Avoids false precision in reporting. |
| Price wording | Avoid "zdarma" | Free, no IAP | **Free, no IAP through 2027; no "zdarma" in copy** (Play shows "Free" anyway) | Keeps the option of a one-time unlock open without breaking a promise. |

### 6.2 Positioning and tagline

- **Master tagline:**
  - CZ: **"Najdi odstín svého dne."**
  - SK: **"Nájdi odtieň svojho dňa."**
  - EN: "Find the shade of your day."
  - Why this one: it reuses the in-app "Najdi svůj odstín", shows the mechanic, and makes no claims.
- **Support lines:**
  - "Pocity se mísí. Tvoje nálada taky." (product story)
  - "Tvoje dny. Tvoje nebe. Jen v tvém telefonu." (privacy/Obloha; use only after export copy is updated to stay true)
- **Proof line everywhere:** "Bez internetu. Bez účtu. Bez sérií." The verification angle: *Nastavení → Aplikace → Nálada → Oprávnění: see for yourself.*

### 6.3 Segments, ranked

| Rank | Segment | Why | Where | Start |
|---|---|---|---|---|
| 1 | University students 19–26, CZ+SK | 44% report depression signs ([ČT24](https://ct24.ceskatelevize.cz/clanek/domaci/univerzity-resi-dusevni-zdravi-studentu-377798)); semester start on 16 Feb | Counselling-centre resource lists (UK Carolina, MUNI, UHK Point, Pardubice, UP Olomouc; Comenius in SK), student unions, faculty Instagram, posters with UTM-tagged QR codes | Launch |
| 2 | Privacy-minded 22–35 | Dislike ads, accounts and streaks; Android-heavy market | Svět Androida, Lupa.cz, Živě.cz, Androidportal.sk; Reddit; privacy communities | Launch (press 23 Feb) |
| 3 | Adults in therapy or coaching | Therapists suggest mood logging; export now exists | Therapist newsletters, printable month summary (Later) | Next (Apr 2027) |
| 4 | Older teens 16–18 | High need ([NÚDZ](https://www.nudz.cz/fileadmin/user_upload/Tiskove_zpravy/TZ-Narodni_monitoring_dusevniho_zdravi_deti-_40___vykazuje_znamky_stredni_az_tezke_deprese__30___uzkosti._Odbornici_pripravuji_preventivni_opatreni.pdf); [BIK](https://better-internet-for-kids.europa.eu/en/news/czech-helpline-sees-rise-challenging-cases)) | Organic only in 2027; no paid or school targeting | 2028 review |
| 5 | Employer wellbeing (B2B2C) | 84% would join employer programmes ([Ipsos x AXA 2026](https://www.ipsos.com/sites/default/files/ct/news/documents/2026-07/Ipsos%20x%20AXA_Tla%C4%8Dov%C3%A1%20spr%C3%A1va_%20Glob%C3%A1lny%20prieskum%20o%20du%C5%A1evnom%20zdrav%C3%AD%202026_0.pdf)) | Later, needs a legal entity | Late 2027+ |

### 6.4 ASO package (summary; full CZ/SK copy in the Appendix)

**Titles:**
- CZ: `Nálada: deník nálad a pocitů` (28)
- SK: `Nálada: denník nálad a pocitov` (30)
- EN fallback: `Nálada – private mood check-in` (30)
- Experiment B (CZ): `Nálada: soukromý deník nálad`

**Short descriptions:**
- CZ: `Najdi odstín svého dne. Soukromý deník nálad bez internetu, účtu a sérií.` (73)
- SK: `Nájdi odtieň svojho dňa. Súkromný denník nálad bez internetu, účtu a sérií.` (75)
- EN: `Find the shade of your day. A private mood diary: no internet, no account.` (74)

**Keyword map.** Play has no keyword field; it indexes the title and descriptions. Use each term 2–4 times, naturally. Priorities are marketing's judgement [Research]: real CZ/SK volumes were not available.

| Priority | CZ | SK | Placement |
|---|---|---|---|
| A | deník nálad, nálada | denník nálad, nálada | Title, short, long |
| A | soukromý deník | súkromný denník | Short, long |
| B | pocity, emoce | pocity, emócie | Title (CZ), long |
| B | mood tracker | mood tracker | Long, once |
| B | duševní zdraví | duševné zdravie | Long, once, descriptive only |
| C | úzkost, stres, vztek, smutek | úzkosť, stres, hnev, smútok | Long, as shade names only. Never "pomáhá na…" (helps with…) |
| C | dechové cvičení, 5-4-3-2-1 | dychové cvičenie | Long |
| C | bez internetu, offline, bez účtu | bez internetu, offline | Short, long |
| C | deníček, diář | denníček, diár | Experiments only |

After launch, check queries typed without diacritics ("denik nalad") in the Play Console acquisition report.

**Screenshot storyboard** (8 portrait frames at 1080×1920, caption on top, app gradient background):

| # | Screen | CZ caption | SK caption |
|---|---|---|---|
| 1 | Dnes: orb mid-drag, Klíček reacting | Najdi odstín svého dne | Nájdi odtieň svojho dňa |
| 2 | Readout "Napětí", 2 intensity dots | 12 odstínů. Protože pocity se mísí. | 12 odtieňov. Lebo pocity sa miešajú. |
| 3 | Klíček growth + accessory | Roste s tebou. Nikdy neuvadne. | Rastie s tebou. Nikdy nezvädne. |
| 4 | Obloha with constellation and star card | Každý den hvězdou na tvé obloze | Každý deň hviezdou na tvojej oblohe |
| 5 | Vzorce: week bars + "Souvislost" | Všimni si, co tvé dny spojuje | Všimni si, čo tvoje dni spája |
| 6 | Chvilka pro tebe: Pomalý dech | Minuta pro tebe – podle toho, jak se máš | Minúta pre teba – podľa toho, ako sa máš |
| 7 | Privacy page + no-wifi glyph | Bez internetu. Bez účtu. Jen tvůj telefon. | Bez internetu. Bez účtu. Len tvoj telefón. |
| 8 | Widget + month card | Klíček na ploše, měsíc jako souhvězdí | Klíčok na ploche, mesiac ako súhvezdie |

**Other assets:**
- Feature graphic: orb rising over the planetarium horizon.
- Optional 20–30 s video: drag → face changes → save → star lights up → Klíček grows → "Bez internetu". The orb needs motion to make sense, so the video matters more than usual.

### 6.5 Launch timeline (anchored on today, Wed 16 Dec 2026)

| Date | Milestone | Gate / note |
|---|---|---|
| 16–29 Dec | Founder checklist (§1a): API 36, icon, privacy policy, forms, testers | API 36 done by 30 Dec or fall back to the 2 Mar launch |
| **Mon 4 Jan** | Closed test opens (RC-1); 25–30 testers opted in by Tue 5 Jan | Fewer than 12 opted in for 14 days in a row restarts the clock |
| 7–8 Jan | 5 day-3 tester interviews (orb comprehension, belief in the privacy claim) | |
| ~15 Jan | RC-2: theme, font, back-fill/edit, About | Ships as a closed-test update |
| 18–19 Jan | 5 day-14 interviews; end-of-test form | Feeds the production questionnaire |
| **Tue 19 Jan** | Apply for production access | Review ≤ 7 days typical |
| ~25 Jan | RC-3: export/import, delete, tests, final copy | Store listing complete |
| **~26 Jan** | Production access granted → pre-registration on (3 weeks); UTM-tagged links to partners | If access arrives after 2 Feb → fallback date |
| 25 Jan – 12 Feb | Partner outreach; press kit under embargo; 10 seeded orb videos | |
| **Mon 8 Feb** | Submit launch build to production with managed publishing | |
| **Fri 12 Feb** | Go/no-go | Gates in §6.1 |
| **Tue 16 Feb** | Quiet go-live in CZ+SK; Reddit posts; campus posters; testers asked for honest reviews (no incentives) | Reply to every review within 24 h |
| **Tue 23 Feb** | Press embargo lifts | If vitals and review gates are met |
| 1–7 Mar | First constellation push (February cards) | No pressure to share |
| Mar – mid-May | Listing experiments (icon → screenshot order → short description); custom store listings for "students" and "privacy" | |
| 10 Sep – 10 Oct 2027 | Týdny pro duševní zdraví ([NÚDZ](https://www.nudz.cz/fileadmin/user_upload/Tiskove_zpravy/tz-v-cr-vrcholi-30-rocnik-tdz.pdf)); October: Dni nezábudiek in SK ([TASR](https://www.teraz.sk/zdravie/celoslovenska-zbierka-dni-nezabudiek-o/911686-clanok.html)) | Autumn anchor. Never use "Blue Monday" |

Pre-registration with auto-install: Google recommends 3–6 weeks of lead time ([Play](https://google.play/business/pre-registration/)). Pre-registration is locked until production access is granted ([14151465](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)), so we get about 3 weeks at best.

### 6.6 Channel plan and budget tiers

| Rank | Channel | Impact / effort | Notes |
|---|---|---|---|
| 1 | ASO + listing experiments | High / low | Compounds over time |
| 2 | University counselling centres, student unions | High / medium | Ask to be **listed** as a resource, not endorsed |
| 3 | Tech and privacy press | High / low | "Czech mood app with no internet permission", a claim readers can check |
| 4 | Organic short video | Medium–high / medium | Orb, Klíček, sky; monthly share card |
| 5 | NGOs (see 6.7) | Medium, slow | Ask them to review our crisis copy |
| 6 | Nepanikař cross-link | Medium / low | Daily check-in plus crisis app |
| 7 | Reddit, Discord | Low–medium / low | Disclose that you are the developer |
| 8 | Paid (Google App campaigns, Meta/TikTok) | Medium / medium | Adults only; UTM-tagged links; no SDK |

| Tier | Content | When to release the money |
|---|---|---|
| **€0** | Ranks 1–7, all done by the team | From now |
| **€1k** | + about €500 for 4–5 adult micro-creators (€100 each, labelled as ads), about €300 Google App campaign test (CZ+SK, 18+), about €200 for posters and QR codes | From week 5 after launch (~22 Mar), **only if** store conversion ≥ 30% and rating ≥ 4.5 |
| **€5k** | + about €2,000 for 2 mid-tier creators, about €1,200 for a professional video and feature graphic, about €1,500 to scale App campaigns, about €300 donation to IPčko or Linka bezpečí (no "download = donation" mechanic) | Only with grant or sponsor money, and only after D30 retained-installer data exists (from about May 2027) |

**Creator rules:**
- Real personal use only.
- No diagnosis, therapy or cure claims.
- No self-harm or crisis content.
- Always show the permissions-screen proof.
- Adults with adult audiences.

**90-day install targets** (marketing's assumptions, not benchmarks): €0 = 1,500 · €1k = 4,000 · €5k = 10,000. Rating ≥ 4.5; CZ/SK store conversion ≥ 30%.

### 6.7 Partnerships

- **CZ:** Nevypusť duši, NÚDZ / Na rovinu, FOKUS, Linka bezpečí.
- **SK:** IPčko, Liga za duševné zdravie.
- **Universities:** the counselling centres named in 6.3.
- **Nepanikař:** propose mutual mention.
- **The ask:** (1) review our crisis copy and helpline list; (2) list Nálada among self-care resources.
- **Rule:** never imply endorsement without written consent. Youth statistics belong in partner decks only, never in ads.

### 6.8 Expansion order

| Order | Locale | Earliest | Precondition |
|---|---|---|---|
| 1 | Ukrainian (users in CZ/SK) | Q3 2027 | Native review of shade names; `LanguagePrefs` gains a third language; check whether CZ/SK lines offer Ukrainian-language support [Research] |
| 2 | Polish (PL store) | Q1 2028 | Verified PL crisis lines; native shade vocabulary; PL listing |
| 3 | German (DACH) | 2028 | Higher creative and PR budget; DE/AT/CH crisis lines |
| 4 | English (in-app) | After 3 | Per-country crisis lines, or a 112-only fallback limited to verified countries |

**Rule:** no new country without verified local crisis lines and a native review of the emotion names. Play country availability stays CZ+SK until then.

---

## 7. Business model options

| Model | Fit with the privacy promise | CZ/SK potential | Verdict |
|---|---|---|---|
| **Free, no IAP** | Perfect | 0 | **2027 default** |
| One-time unlock "Nálada+" (149–199 Kč; cosmetics, themes, year poster) | Good if the Billing library adds no INTERNET permission (verify the merged manifest) | Low–moderate | Experiment in Q4 2027 at the earliest. Never paywall logging, export, crisis lines or core tools |
| Subscription | Poor fit; invites dark patterns | — | **No** |
| Ads | Breaks the promise | — | **Never** |
| Tips | Must go through Play Billing [verify policy] | Very low | Optional |
| **Grants / edu / NGO / employer** | Excellent: offline app plus a facilitator kit | Best realistic route | Explore from Q3 2027; needs a legal entity |

**Honest call.** With about 16M people and no data, consumer revenue in CZ/SK will be small. Income realistically means grants and B2B2C, or more languages.

---

## 8. Roadmap (calendar-anchored)

**RICE, contested items** (R = % of actives per quarter; I = 0.25–3; E = person-weeks):

| Item | R | I | C | E | Score |
|---|---|---|---|---|---|
| Save disabled until touched | 100 | 0.5 | 90% | 0.1 | 450 |
| Reminder opt-in in onboarding | 100 | 2 | 80% | 0.5 | 320 |
| Export/import | 100 | 2 | 80% | 1.5 | 107 |
| Month-end recap notification | 50 | 1 | 60% | 0.3 | 100 |
| Widget pin prompt | 100 | 0.5 | 50% | 0.3 | 83 |
| Back-fill/edit/delete | 60 | 1.5 | 80% | 1.5 | 48 |
| "Tvůj první týden" card | 70 | 1 | 60% | 1 | 42 |
| App lock | 30 | 1 | 60% | 1 | 18 |
| Dark theme | 40 | 0.5 | 70% | 1.5 | 9 |
| More accessories / SQLCipher | — | — | — | — | 4 each |

### Now: 16 Dec 2026 – 23 Feb 2027 (to launch and press)

| Item | Goal | Metric | Effort | Owner | Dependency | Date |
|---|---|---|---|---|---|---|
| API 36 + dependency refresh | Allowed to publish | AAB accepted | M | Dev | — | 23 Dec |
| Developer verification, signing, Console forms | Compliance | All App content green | S | Founder | Privacy URL | 29 Dec |
| Icon, feature graphic, splash, theme, font | Finished look | Tester rating; later experiment | M | Design / dev | Brief 17 Dec | 29 Dec / 15 Jan |
| Data-integrity fixes + onboarding reminder | Habit, clean data | Reminder opt-in ≥ 50% of testers | S | Dev | — | 23 Dec |
| Closed test 25–30 testers + 10 interviews | Production access | ≥ 12 × 14 days | — | Marketing | RC-1 | 4–19 Jan |
| Export/import, delete, back-fill | Trust | 0 data-loss reports | M | Dev | — | 25 Jan |
| Tests + migration test | Stability | Crash-free ≥ 99.5% | M | Dev | — | 25 Jan |
| Store listing CS/SK/EN + 8 screenshots | Conversion | ≥ 30% CZ/SK | M | Marketing | Icon, FLAG_SECURE off | 25 Jan |
| Trademark search | Avoid rebrand | Clear / fallback | S | Founder | — | 15 Jan |
| Pre-registration + partner UTM links | Day-1 installs | Pre-registrations | S | Marketing | Production access | ~26 Jan |
| Press kit (embargo), 10 orb videos | Launch reach | Coverage pieces | M | Marketing | Assets | 12 Feb |
| Go-live / press | Launch | Gates in §6.1 | — | All | — | 16 / 23 Feb |

### Next: 24 Feb – 31 May 2027 (launch + 3 months)

| Item | Goal | Metric | Effort | Dependency | Target |
|---|---|---|---|---|---|
| Listing experiments: icon → screenshot order → short description; custom listings | Conversion | +10% relative | S | Traffic | Mar–May |
| "Ohodnotit" intent at the 7th saved day (non-difficult shade, once per 90 days) | Ratings | ≥ 4.6★ at 100 reviews | S | — | Mar |
| Month-end notification + "Tvůj první týden" card | Day-7/30 payoff, sharing | Shares; D30 retained installers | M | — | Mar |
| Widget pin prompt + Dnes deep link | Daily trigger | Opt-in pulse | S | — | Mar |
| Post-save Chvilka card for difficult shades | Coping use | Tool starts | S | — | Apr |
| Vzorce v2 (shades, intensity trend, 90 days) | Insight | "Learned something" ≥ 40% in pulse | M | — | Apr–May |
| 4-tab IA, nav icons, TalkBack shades and intensity, dark theme | Clarity, accessibility | 5 task tests | M | Research | May |
| App lock (biometric/PIN) | Daylio parity | Opt-in % | M | — | May |
| €1k tier (if gates met), creators, campus print | Reach | 4,000 installs by mid-May | — | Conversion ≥ 30% | From 22 Mar |
| NGO and university listings; Nepanikař cross-link | Trust, reach | Listings secured | M | Crisis copy reviewed | Mar–May |
| Therapy segment outreach | Segment 3 | Exports per month (opt-in pulse) | S | Export | Apr |
| Review analysis + 5 interviews | Learning | Themes report | S | — | May |

### Later: Jun – Dec 2027

| Item | Goal | Metric | Effort | Dependency | Target |
|---|---|---|---|---|---|
| Target API 37 (expected Aug 2027 [Inferred]) | Keep publishing | — | M | Google announcement | Jul |
| Ukrainian localisation | Reach inside CZ/SK | UK-locale installs | M | Native review | Q3 |
| Autumn campaign: Týdny pro duševní zdraví / Dni nezábudiek | Reach | Installs during campaign | M | Partners | Sep–Oct |
| Companion content after day 60; year-in-stars poster | Long-term retention | D90 retained installers | M | — | Q4 |
| Custom tags (DB v3) | Relevance | Use % | M | Migration test | Q3 |
| Printable month summary for therapists | Segment 3 | Exports | M | Export | Q3 |
| Legal entity decision + grant applications; edu/employer kit scoping | Sustainability | Applications filed | L | Founder | Q3–Q4 |
| Nálada+ one-time unlock experiment (if goal = income) | Willingness to pay | ≥ 2% of D30 actives | M | Manifest check | Q4 |
| Polish preparation (crisis lines, vocabulary) | Expansion | Ready by Q1 2028 | M | UK learnings | Q4 |

---

## 9. Metrics plan that keeps the no-internet promise

**Benchmarks.** Health and fitness medians are D1 25% / D7 10% / D30 5%; strong performers reach D1 35–45% / D7 15–22% / D30 8–12% ([UXCam, from AppsFlyer/Adjust/Sensor Tower 2026](https://uxcam.com/blog/mobile-app-retention-benchmarks/)). These measure *activity*. We cannot measure activity directly, so we do not compare against them as if like for like.

**Data sources:**

| Source | What it gives | Use |
|---|---|---|
| Play Console statistics | Installs, uninstalls, **retained installers** by cohort, store conversion by country and source, UTM channels, search terms | North-star proxy: D30 retained installers. Set the baseline from the Feb cohort |
| Android vitals + pre-launch report | Crashes, ANRs, slow frames | Launch gate; every release |
| Store listing experiments | Icon, screenshot and copy lifts | Monthly from March |
| Reviews (CZ/SK) | Sentiment and requests | Tag by theme; reply within 24 h |
| Opt-in in-app pulse (days 7 and 30) | "Co ti Nálada dává?" plus a 1–5 score, plus "used ≥ 5 of the last 7 days?" | Sent only by the user, by e-mail intent or browser form; disclosed in the privacy texts |
| Local usage summary (beta, then optional) | Saved days, tools started, reminder on, widget placed | User copies and pastes it; never sent automatically |
| Interviews | Comprehension, trust | 10 in the closed test, then 5 per month |

**Launch targets [Inferred]:**
- ≥ 50% reminder opt-in among testers.
- ≥ 40% of testers using it 5 of 7 days at day 14.
- Crash-free ≥ 99.5%.
- ≥ 4.5★ (marketing) rising to ≥ 4.6★ at 100 reviews (product).
- 90-day installs per budget tier (§6.6).

---

## 10. Risks and open questions (merged, deduplicated)

**Risks:**

| # | Risk | Likelihood / impact | Mitigation |
|---|---|---|---|
| 1 | Data loss → 1★ reviews | High / high | Export at launch; honest copy |
| 2 | Closed test resets (testers drop below 12) or production access is late → date slips | Medium / medium | 25–30 testers; fallback 2 Mar |
| 3 | Policy rejection: missing declaration, policy or disclaimer; medical claims; metadata rules | Medium / high | §5 items 8–13, 25; no "helps with anxiety" |
| 4 | Health category misread as Medical → organization account needed | Low–medium / high | Stress Mgmt category; wellbeing language; check Console definitions |
| 5 | **Privacy promise broken by a future SDK** (review library, crash reporter, ads attribution) | Medium / critical | Merged-manifest check on every dependency; texts and Data safety change first (README v1.0 rule) |
| 6 | Crisis content: wrong or outdated numbers; a user in acute crisis; lines in the wrong country | Low / critical | Re-verify each release; CZ+SK distribution only; 112 first; safe-messaging rules |
| 7 | Minors: teen users without safeguards | Medium / high | 13+ declared; no teen targeting; NGO review before any youth work |
| 8 | Name: generic word, possible trademark conflict, hard to own in search | Medium / medium | ÚPV/EUIPO search now; Klíček as a secondary brand asset |
| 9 | Creators tie the app to crisis content; undisclosed ads | Low / medium | Brief rules; mandatory ad labels |
| 10 | Social pressure through the share card | Low / medium | User-initiated only; no "share your mood" campaigns |
| 11 | Small market, low search volume; Daylio is the default | High / medium | Universities + verifiable privacy + Ukrainian/Polish expansion |
| 12 | Solo maintenance: keystore, API 37, verification | Medium / high | Two keystore backups; calendar reminders |
| 13 | Low-end battery and jank → poor vitals | Medium / medium | Profile; pause animation when idle |

**Open questions for the founder:**
1. 12-month goal: impact, portfolio or income? This drives §7 and the €5k tier.
2. Does the Play account exist, and is it personal or organization? Will you form a z.s. or s.r.o. in 2027?
3. Can you commit dev time over 18–30 Dec for the API 36 bump? Without it, launch moves to 2 Mar.
4. Do you accept the new privacy wording ("…unless you save a backup yourself")?
5. Sync ever? If never, say so publicly; it is a positioning asset.
6. If "Nálada" has a trademark conflict, which fallback name do you prefer?
7. Who proofreads the SK copy natively, and who legally reviews the CZ/SK disclaimer?
8. Is a €1k budget available from March if the gates are met?

---

## Appendix A: Store long descriptions (launch build, includes export)

*Publish only if export/import ships. Otherwise use marketing's original privacy paragraph, which says data is lost on uninstall. Native SK proofread and a legal review of the disclaimer are required.*

**CZ**

> Jak se dnes máš? Nálada je soukromý deník nálad na chvilku denně. Místo stupnice od 1 do 5 táhneš prstem po barevném orbu, dokud nenajdeš odstín, který sedí. Pocity se většinou mísí – a orb taky.
>
> NAJDI SVŮJ ODSTÍN
> • 12 pojmenovaných odstínů – třeba Spokojenost, Uvolnění, Napětí nebo Smíšené pocity – a tři úrovně intenzity
> • Ke dni můžeš přidat souvislosti (spánek, práce/škola, lidé, pohyb, rodina, zdraví, peníze, počasí) a krátkou poznámku
>
> KLÍČEK ROSTE S TEBOU
> • Malý kamarád, kterému s každým zaznamenaným dnem roste výhonek – až po poupě a květ
> • Žádné série. Nikdy neuvadne. Vynechaný den ti nic nevezme.
>
> TVOJE OBLOHA
> • Každý uložený den se rozsvítí jako hvězda v planetáriu, dny po sobě tvoří souhvězdí
> • Kalendář a Vzorce: jaké emoce se u tebe opakují a co s nimi jde ruku v ruce (od 7 zaznamenaných dnů)
>
> CHVILKA PRO TEBE
> • Minutové cvičení podle dnešního odstínu: Pomalý dech, Vytřepat to, 5-4-3-2-1, Protáhnout se, Vychutnat si to
> • Krizové linky v Česku i na Slovensku na jedno klepnutí
>
> A DÁL
> • Widget na plochu s Klíčkem – bez názvu nálady a bez poznámek
> • Sdílej svůj měsíc jako obrázek souhvězdí – bez poznámek, souvislostí a jednotlivých dat
> • Denní připomenutí v čase, který si vybereš
> • Záloha do souboru a obnovení – kdykoli, jen když chceš ty
> • Čeština a slovenština
>
> SOUKROMÍ, KTERÉ SI MŮŽEŠ OVĚŘIT
> Nálada nemá oprávnění k internetu. Žádný účet, žádná analytika, žádné reklamy. Záznamy zůstávají v tomto telefonu a nezálohují se do cloudu. Zálohu si můžeš kdykoli uložit sám jako soubor – bez ní při odinstalování aplikace nebo ztrátě telefonu zmizí.
>
> Nálada není zdravotnický prostředek a nediagnostikuje, neléčí, nevyléčí ani nepředchází žádnému onemocnění. Pokud se dlouhodobě necítíš dobře, obrať se na odborníka. Při ohrožení života volej 112.

**SK**

> Ako sa dnes máš? Nálada je súkromný denník nálad na chvíľku denne. Namiesto stupnice od 1 do 5 ťaháš prstom po farebnom orbe, kým nenájdeš odtieň, ktorý sedí. Pocity sa väčšinou miešajú – a orb tiež.
>
> NÁJDI SVOJ ODTIEŇ
> • 12 pomenovaných odtieňov – napríklad Spokojnosť, Uvoľnenie, Napätie alebo Zmiešané pocity – a tri úrovne intenzity
> • K dňu môžeš pridať súvislosti (spánok, práca/škola, ľudia, pohyb, rodina, zdravie, peniaze, počasie) a krátku poznámku
>
> KLÍČOK RASTIE S TEBOU
> • Malý kamarát, ktorému s každým zaznamenaným dňom rastie výhonok – až po púčik a kvet
> • Žiadne série. Nikdy nezvädne. Vynechaný deň ti nič nevezme.
>
> TVOJA OBLOHA
> • Každý uložený deň sa rozsvieti ako hviezda v planetáriu, dni po sebe tvoria súhvezdia
> • Kalendár a Vzorce: aké emócie sa u teba opakujú a čo s nimi ide ruka v ruke (od 7 zaznamenaných dní)
>
> CHVÍĽKA PRE TEBA
> • Minútové cvičenie podľa dnešného odtieňa: Pomalý dych, Vytriasť to, 5-4-3-2-1, Ponaťahovať sa, Vychutnať si to
> • Krízové linky na Slovensku aj v Česku na jedno ťuknutie
>
> A ĎALEJ
> • Widget na plochu s Klíčkom – bez názvu nálady a bez poznámok
> • Zdieľaj svoj mesiac ako obrázok súhvezdia – bez poznámok, súvislostí a jednotlivých dátumov
> • Denné pripomenutie v čase, ktorý si vyberieš
> • Záloha do súboru a obnovenie – kedykoľvek, len keď chceš ty
> • Slovenčina a čeština
>
> SÚKROMIE, KTORÉ SI MÔŽEŠ OVERIŤ
> Nálada nemá povolenie na prístup na internet. Žiadny účet, žiadna analytika, žiadne reklamy. Záznamy ostávajú v tomto telefóne a nezálohujú sa do cloudu. Zálohu si môžeš kedykoľvek uložiť sám ako súbor – bez nej pri odinštalovaní aplikácie alebo strate telefónu zmiznú.
>
> Nálada nie je zdravotnícka pomôcka a nediagnostikuje, nelieči, nevylieči ani nepredchádza žiadnemu ochoreniu. Ak sa dlhodobo necítiš dobre, obráť sa na odborníka. Pri ohrození života volaj 112.

---

## Sources

**Google Play / Android policy:**
- Target API: https://developer.android.com/google/play/requirements/target-sdk
- Testing requirements for new personal accounts: https://support.google.com/googleplay/android-developer/answer/14151465?hl=en
- Health apps declaration: https://support.google.com/googleplay/android-developer/answer/14738291
- Health Content & Services (privacy policy, disclaimer): https://support.google.com/googleplay/android-developer/answer/16679511?hl=en
- Organization-account categories: https://support.google.com/googleplay/android-developer/answer/10788890?hl=en
- Data safety (no-data apps still declare + policy): https://support.google.com/googleplay/android-developer/answer/10787469
- Metadata policy: https://support.google.com/googleplay/android-developer/answer/9898842?hl=en
- Developer verification: https://support.google.com/android-developer-console/answer/16561738
- Pre-registration: https://google.play/business/pre-registration/

**Competitors:**
- Daylio: https://play.google.com/store/apps/details?id=net.daylio (CZ `&hl=cs&gl=CZ`, SK `&hl=sk&gl=SK`)
- How We Feel: https://play.google.com/store/apps/details?id=org.howwefeel.moodmeter · https://apps.apple.com/cz/app/how-we-feel/id1562706384 · https://medicine.yale.edu/news-article/the-how-we-feel-app-helping-emotions-work-for-us-not-against-us/
- Finch: https://play.google.com/store/apps/details?id=com.finch.finch (CZ `&hl=cs&gl=CZ`)
- Bearable: https://play.google.com/store/apps/details?id=com.bearable
- Nepanikař: https://play.google.com/store/apps/details?id=org.dontpanic&hl=cs&gl=CZ
- Sanity: https://www.teraz.sk/zdravie/vyskumnici-pripravili-aplikaciu-na-po/712250-clanok.html
- VOS.health: https://cc.cz/ceska-aplikace-pomaha-s-peci-o-mentalni-zdravi-jiz-35-milionu-lidi-ted-pridala-ai-terapeuta/
- Forbes CZ overview: https://forbes.cz/zklidnete-to-techto-osm-aplikaci-vam-pomuze-zvladnout-stres-a-zacit-novy-rok-s-vyrovnanou-mysli/

**Benchmarks and market data:**
- Retention: https://uxcam.com/blog/mobile-app-retention-benchmarks/
- Students: https://ct24.ceskatelevize.cz/clanek/domaci/univerzity-resi-dusevni-zdravi-studentu-377798
- NÚDZ youth monitoring: https://www.nudz.cz/fileadmin/user_upload/Tiskove_zpravy/TZ-Narodni_monitoring_dusevniho_zdravi_deti-_40___vykazuje_znamky_stredni_az_tezke_deprese__30___uzkosti._Odbornici_pripravuji_preventivni_opatreni.pdf
- Linka bezpečí trends: https://better-internet-for-kids.europa.eu/en/news/czech-helpline-sees-rise-challenging-cases
- Android share CZ: https://gs.statcounter.com/os-market-share/mobile/czech-republic
- Ipsos x AXA 2026: https://www.ipsos.com/sites/default/files/ct/news/documents/2026-07/Ipsos%20x%20AXA_Tla%C4%8Dov%C3%A1%20spr%C3%A1va_%20Glob%C3%A1lny%20prieskum%20o%20du%C5%A1evnom%20zdrav%C3%AD%202026_0.pdf
- IPčko youth and AI: https://ipcko.sk/engine/wp-content/uploads/2026/07/2026-MLADI-a-AI_ZISTENIA-a-ODPORUCANIA.pdf
- Noviny.sk youth statistics: https://www.noviny.sk/krimi/800379-co-trapi-mladych-ludi-statistiky-dusevneho-zdravia-su-alarmujuce
- Týdny pro duševní zdraví: https://www.nudz.cz/fileadmin/user_upload/Tiskove_zpravy/tz-v-cr-vrcholi-30-rocnik-tdz.pdf
- Dni nezábudiek: https://www.teraz.sk/zdravie/celoslovenska-zbierka-dni-nezabudiek-o/911686-clanok.html

**Known gaps:**
- No real CZ/SK Play search volumes.
- No SK Android share figure.
- Daylio's developer location is unverified.
- Not in the uploaded code copy: `data_extraction_rules.xml`, `file_paths.xml`, `widget_mood.xml`, `ic_notification`, the ProGuard rules and the Room schemas.
- To verify before relying on them:
  - Whether the Play Billing and In-App Review libraries add permissions.
  - The current Play donations policy.
  - Whether Google App campaigns can count installs without an SDK.
