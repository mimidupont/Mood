# Nálada – Finance Report (Finance Director, v1.0)

**Date:** Thu 17 Dec 2026. **Scope:** 12 months, Jan–Dec 2027, plus launch items being bought now (Dec 2026).
**Inputs:** PM strategy (`docs/Nalada-Strategy-and-Roadmap.md`, §6–9), marketing input (`docs/Nalada-marketing-input.md`), `README.md`, `CLAUDE.md`, and web research done today.
**Exchange rates (assumed, for planning only):** 1 EUR = 25 CZK; 1 USD ≈ 21.5 CZK.
**Labels:** **[Cited]** = a current price from a source (linked). **[Est.]** = my estimate. **[Confirm]** = the founder must confirm the actual figure. No actual spending has been reported to me, so the "spent" column holds only items to confirm. I have not invented any actuals.

> This report is not legal or tax advice. Every company-form, tax, trader-status and grant-eligibility point below must be **confirmed with a Czech accountant or lawyer** before you act on it.

---

## 1. Summary for the board

1. **We are a near-zero-cost operation, and we should stay one until launch data exists.** The recommended 2027 envelope is **"Lean": 75,000 CZK (€3,000)**. That covers about 40,000 CZK (€1,600) of launch and compliance items, a gated €1,000 marketing tranche, and a 10% reserve. The absolute minimum is about 6,500 CZK (€260) a year. A "Growth" envelope of about €8,500 is approved only if a grant or sponsor pays for it.
2. **No monetisation in 2027.** I agree with the PM and go slightly further: **no IAP, no tips, no subscription in 2027**, and we decide in Q4 2027 for 2028. There are three reasons:
   - At our scale even the optimistic case brings in under ~20,000 CZK a year.
   - The Play Billing library adds at least one network permission (`ACCESS_NETWORK_STATE`), and developers report that it adds full network access too. That threatens the core promise. **DevOps must verify this.**
   - Monetising probably makes the founder a "trader" under the EU Digital Services Act. Google then shows a personal developer's **home address and phone number** on the store listing from 1 Mar 2027.
3. **Compliance deadline nobody has listed yet:** every Play developer account must declare **trader or non-trader status by 1 Feb 2027**, and new accounts declare when they are created ([Play Help 17594752](https://support.google.com/googleplay/android-developer/answer/17594752?hl=en)). For a free app with no income, "non-trader" looks defensible, but **confirm with a lawyer or accountant**: a false declaration can get the account suspended.
4. **Company form: do not incorporate before launch.** A free app needs no entity. The real funding route is grants, and the main state programme accepts only NGOs that have been active for at least a year. So **a z.s. (spolek) is the likely vehicle**, set up in Q2–Q3 2027 once the launch data justifies it. An s.r.o. only makes sense if we choose a commercial path (B2B licences). Being an OSVČ for this alone is the worst option at main-activity rates (8,769 CZK a month minimum).
5. **Paid acquisition is gated, staged and killable.** No paid euro before week 5 (around 22 Mar). We release €1,000 only if store conversion is ≥ 30%, rating ≥ 4.5 and crash-free ≥ 99.5%, and the Feb cohort's D30 retained installers have been measured. Spending stops automatically if cost per install or paid-cohort retention misses the thresholds in §3.4. The €5k tier is **not** company money: it needs external funding.

---

## 2. Cost base

### 2.1 Spent to date (to confirm with the founder)

I have no spending records. These are the items most likely already paid:

| Item | Likely amount | CZK | EUR | Status |
|---|---|---|---|---|
| Google Play developer account (one-time) | US$25 [Cited: [Play Help 6112435](https://support.google.com/googleplay/android-developer/answer/6112435?hl=en)] | ~540 | ~22 | [Confirm] paid? personal or organization account? |
| AI / tool subscription (Claude, used for Claude Code) | Pro $20/month billed monthly ($17 on annual billing); Max from $100/month. Claude Code is included in paid plans [Cited: [claude.com/pricing](https://claude.com/pricing)] | 430–2,150 per month | 17–86 per month | [Confirm] plan and months paid so far |
| Personal phone(s) used for testing | — | 0 (own device) | 0 | [Confirm] |
| Anything else (fonts, assets, courses, domain) | — | ? | ? | [Confirm] |

**Action for the founder:** send me one line per expense (date, item, amount, card/account) by 23 Dec. From January everything goes into a single sheet (format in §3.5).

### 2.2 Committed and forecast, Dec 2026 – Dec 2027 ("Lean" plan)

| # | Item | Basis | CZK | EUR | When | Type |
|---|---|---|---|---|---|---|
| 1 | AI subscription (Claude Pro, 12 months) | $20/month [Cited] | 5,200 | 208 | Monthly | Recurring. **If the founder is on Max: 25,800 CZK / €1,032.** Stay on Pro unless usage limits measurably block delivery |
| 2 | Final icon artwork + feature graphic (the README says the current icon is a placeholder) | CZ freelancer, 1 concept + 1 revision [Est.]. International benchmark: a Dribbble icon service lists $750 ([Dribbble](https://dribbble.com/services/188497-App-Icon-Design)) | 10,000 | 400 | Dec–Jan | One-off |
| 3 | Low-end test phone (2–3 GB RAM; PM gap #26) | Second-hand or entry model [Est.] | 3,000 | 120 | Dec | One-off; borrow one if you can: €0 |
| 4 | Domain for the privacy-policy page (.cz) | 666.99 CZK/year excl. VAT ([Hostinger](https://www.hostinger.com/cz/tld/domena-cz)); about 807 incl. 21% VAT | 810 | 32 | Dec | Yearly |
| 5 | Hosting of the static privacy page | GitHub Pages / Cloudflare Pages free tier [Est.] | 0 | 0 | Dec | — |
| 6 | Trademark knock-out search + short IP-attorney opinion | ÚPV/EUIPO databases are free to search; 1 h opinion [Est.] | 5,000 | 200 | Jan | One-off |
| 7 | CZ trademark filing (only if the search is clear) | ÚPV: 5,000 CZK for up to 3 classes; −20% (max 1,000 CZK) for e-filing ([BusinessInfo](https://www.businessinfo.cz/sluzby/zapis-narodni-ochranne-znamky/)) | 4,000 | 160 | Q1 | Conditional |
| 8 | Legal review: CZ/SK disclaimer wording + privacy policy | Fixed-fee review [Est.] | 8,000 | 320 | Dec–Jan | One-off |
| 9 | Accountant consultation (entity form, trader status, tax) | 1–2 h [Est.] | 3,000 | 120 | Jan | One-off |
| 10 | Entity set-up (placeholder, decided in Q3) | z.s.: no court fee historically ([epravo](https://www.epravo.cz/top/clanky/poplatky-spojene-se-zapisem-do-spolkoveho-rejstriku-96615.html); exemption to be re-verified) | 1,000 | 40 | Q3 | Conditional |
| | **Subtotal, non-marketing** | | **≈ 40,000** | **≈ 1,600** | | |
| 11 | Marketing €1k tranche (marketing's tier: creators €500, Google App campaign €300, posters €200) | Marketing input §5 | 25,000 | 1,000 | From ~22 Mar, gated (§3.4) | Conditional |
| 12 | Reserve (10%) | — | 6,500 | 260 | — | Board-released only |
| | **Lean envelope (rounded)** | | **75,000** | **3,000** | | |

**Cash timing:** about 27,000 CZK (€1,080) falls in Dec–Feb (items 2–4, 6, 8, 9 and AI months). That is the launch peak. After launch the run-rate is about 430 CZK (€17) a month plus any gated marketing.

### 2.3 Items deliberately **not** budgeted in 2027

| Item | Price | Why not now |
|---|---|---|
| EUIPO trademark (covers CZ + SK + future PL/DE) | €850 for 1 class, €900 for 2, +€150 per class after that ([Gerben](https://www.gerbenlaw.com/blog/what-is-the-cost-to-register-a-trademark-in-the-european-union/); check the EUIPO schedule) = 21,250–26,250 CZK | "Nálada" means "mood" in Czech, which is a descriptiveness risk for a mood app. Get the IP opinion first (item 6). Possibly file a figurative mark (orb + word) at expansion in 2028 |
| Professional promo video (€1,200 in marketing's €5k tier) | ~30,000 CZK | Make it in-house first. Fund it only from grant money |
| s.r.o. running costs (accountant, statements) | ~2,000–4,000 CZK/month [Est.] = 24,000–48,000/year | No commercial income planned in 2027 |
| Virtual office address (for public trader contact) | ~300–700 CZK/month [Est.] | Only needed if we become a trader |
| Paid crash/analytics tools | — | Forbidden by the privacy rules (`CLAUDE.md` rule 1) |

---

## 3. Spending policy and budget envelopes

### 3.1 Envelope options for 2027

| Envelope | What it buys | CZK | EUR | Funded by | My view |
|---|---|---|---|---|---|
| **Minimum ("€0 marketing")** | Domain, AI Pro, dev fee if unpaid; icon made in-house; no legal review; no trademark | ~6,500 | ~260 | Founder | Possible, but it skips the legal review of the disclaimer and the trademark check. Those are the two cheapest risks to remove |
| **Lean (recommended)** | Table 2.2: the launch quality items, compliance review, and the €1k marketing tranche **only if gated** | **75,000** | **3,000** | Founder | **Approve.** Every line either removes a launch risk or is gated on data |
| **Growth** | Lean + marketing €5k tier (+€4,000) + EUIPO filing + entity admin for 6 months | ~212,000 | ~8,500 | **Grant/sponsor only** | Do not fund from founder money in 2027. Unlock after May D30 data, and only with external money |

### 3.2 Monthly cap

- **Run-rate cap:** 6,250 CZK (€250) per month for non-marketing spend.
- **One-off launch allowance:** 30,000 CZK (€1,200), usable Dec 2026 – Feb 2027 for items 2, 3, 6 and 8.
- **Marketing** is outside the monthly cap. It is released only in tranches under the go/no-go rule (§3.4).

### 3.3 Approval thresholds

| Spend | Who approves | Condition |
|---|---|---|
| ≤ 2,500 CZK (€100), one-off, within a budget line | Founder alone | Logged in the sheet within 7 days |
| 2,500–12,500 CZK (€100–500), or outside a budget line | Founder + Finance Director (written OK) | Purpose and expected return stated in one line |
| > 12,500 CZK (€500), **any** recurring commitment > 1,000 CZK/month, any contract > 3 months, any use of the reserve | **Chairman of the board** (written), with CEO input | Business case + kill criterion |
| Anything that adds an SDK, library or paid service touching the app or user data | **Blocked** unless the DevOps lead confirms the merged release manifest has no new permissions | No exceptions: this is the brand |
| Brand spend beyond the icon (merch, logo variants, printed material > 1,000 CZK) | Chairman | Only after the trademark opinion is clear |

**Never, at any price:** ads, data sales, attribution or analytics SDKs, paid reviews, incentivised reviews.

### 3.4 Go/no-go rule for paid acquisition

**Gate 0. No paid spend before Mon 22 Mar 2027** (week 5 after go-live). That gives 4 weeks of organic baseline and lets the 16 Feb cohort reach D30 (18 Mar).

**Gate 1. Release tranche A, €300 Google App campaign test (CZ+SK, 18+)**, only if **all** of these hold, measured in Play Console:
- store-listing conversion CZ/SK ≥ 30% on ≥ 500 listing visitors;
- rating ≥ 4.5 with ≥ 20 reviews;
- crash-free users ≥ 99.5% and ANR below Play's bad-behaviour threshold;
- D30 retained installers of the Feb cohort measured. Working floor: ≥ 30% still installed. **This is my assumption, to be recalibrated on the real Feb cohort**, because "retained installers" is not the same as activity.

**Gate 2. Release tranche B, €700 (creators €500, posters €200)**, after tranche A has spent €300, only if:
- cost per install (CPI) on the paid campaign is ≤ €0.60 (≈ 15 CZK), **and**
- the paid cohort's D30 retained installers are ≥ 80% of the organic cohort's in the same weeks.

**Kill rules (checked weekly, any one stops the spend):**
- CPI > €1.00 after €150 spent;
- paid-cohort D30 retained installers < 60% of organic;
- rating falls below 4.4;
- a creator post brings < 50 UTM-attributed installs per €100 (i.e. CPI > €2). We do not rebook that creator.

**Gate 3. €5k tier (Growth):** only with external money **and** ≥ 2 monthly cohorts of D30 data (from about May 2027) **and** gates 1–2 met.

### 3.5 Monthly board report (one page, first working day of each month)

| Block | Content |
|---|---|
| Cash | Spent this month / year to date / envelope remaining (CZK, EUR); top 3 items |
| Commitments | Recurring subscriptions; anything signed |
| Funnel | Store visitors, conversion %, installs (organic vs UTM vs paid), uninstalls |
| Quality | Crash-free %, ANR %, rating, review count |
| Retention | D30 retained installers by monthly cohort; opt-in pulse results (from PM §9) |
| Paid | Spend, CPI, paid vs organic D30; gate status (green/red) |
| Funding | Grant applications pipeline and deadlines |
| Decisions needed | ≤ 3 items for the chairman |

---

## 4. Monetisation assessment

### 4.1 Platform facts that drive the numbers

- **Play service fee (EEA, from 30 Jun 2026).** For **new installs**, the fee for one-time in-app purchases or paid apps is 20% standard, 15% in the Apps & Games programme, and **10% on the first $1M of annual earnings**. Recurring subscriptions are 10%. A **billing fee** is added: "5% in the currently launched markets" ([Play Help 16954621](https://support.google.com/googleplay/android-developer/answer/16954621); [Play Help 112622](https://support.google.com/googleplay/android-developer/answer/112622?hl=en); [Engadget](https://www.engadget.com/apps/google-ends-is-30-percent-app-store-fee-and-welcomes-third-party-app-stores-185248673.html)). **I model 15% all-in (10% + 5%)** on the VAT-exclusive price. The EEA billing fee is not stated explicitly, so we **confirm it in the Console**.
- **VAT.** Google is "responsible for determining, charging, and remitting VAT for all Google Play Store purchases" in the EU. CZ and SK are tax-inclusive price countries ([Play Help 138000](https://support.google.com/googleplay/android-developer/answer/138000?hl=en)). I model CZ VAT at 21%. SK's standard rate is higher (23%, [Confirm]), so SK nets slightly less.
- **Our net from a 179 CZK sale (CZ):** 179 / 1.21 = 147.9 CZK excl. VAT; minus 15% = **≈ 126 CZK (€5.0)** before income tax.
- **Tips and donations.** Play billing "must not be used" for tax-exempt donations ([Payments policy 9858738](https://support.google.com/googleplay/android-developer/answer/9858738?hl=en)). Google has acted on donation links (the [AnkiDroid case](https://groups.google.com/g/anki-android/c/eP4nJMMuzvc/m/_c319Z_wBwAJ)). A "tip" to the developer would therefore have to be an ordinary Play Billing in-app product. Charity donations are a separate, policy-sensitive path.

### 4.2 The privacy blocker: does Play Billing add network permissions?

| Evidence | What it says |
|---|---|
| Google Play SDK Index, Play Billing | Lists the Android permission **ACCESS_NETWORK_STATE**, "Recently added (in version 6.0.0)" ([SDK Index](https://play.google.com/sdks/details/com-android-billingclient-billing)) |
| Developer report, r/androiddev (Jul 2024) | "Play Billing Library v6 silently adds the internet permission". The Console showed "View network connections" **and** "Have full network access" ([thread](https://axebps-redlib.hf.space/r/androiddev/comments/1e4ctxd/psa_play_billing_library_v6_silently_adds_the)). Commenters say purchases are handled by the Play Store app, and claim removal via manifest override still works. **Unverified** |
| Release notes | The library embeds `com.android.vending.BILLING` (since 1.0). Latest version: **9.2.1 (8 Dec 2026)** ([release notes](https://developer.android.com/google/play/billing/release-notes)) |
| My own check | I tried to download the AAR to read its manifest. The download host is blocked from my environment, so **not verified** |

**Finance conclusion:** treat Play Billing as **incompatible with the promise until proven otherwise**.

**Ticket for the DevOps lead (spike, no merge):** add `billing-ktx 9.2.1` on a throwaway branch and build a release. Report every permission in the merged manifest. Try `tools:node="remove"` on `INTERNET` and `ACCESS_NETWORK_STATE`. Run a test purchase on the internal track and check that it still completes. The PM decides whether a "Nálada+" purchase stays compatible with the copy "Nálada nemá oprávnění k internetu" even if the permissions are stripped.

**Privacy-safe alternative to evaluate in Q4:** a separate **paid "Nálada+ klíč" app** on Play. The main app only checks that the key app is installed, so neither app needs the Billing library or network access. Fee: 10% + billing fee on paid-app purchases. Play policy compliance of key apps: **[Confirm]** with the PM and DevOps.

### 4.3 Scenario model, 2027 (16 Feb – 31 Dec)

**Common assumptions [Est.]:**
- **Installs in 2027:** pessimistic 3,000 / base 8,000 / optimistic 20,000. These extend marketing's 90-day targets: €0 = 1,500, €1k = 4,000, €5k = 10,000.
- **D30 active share:** 5% / 8% / 12%. Health and fitness median D30 is 5%; strong apps reach 8–12% (UXCam, cited in the PM's §9).
- **D30 actives:** 150 / 640 / 2,400.

| Option | Key assumptions | Pessimistic | Base | Optimistic | Fit with promise | Verdict |
|---|---|---|---|---|---|---|
| **Free** | — | 0 | 0 | 0 | Perfect | **2027 model** |
| **One-time unlock "Nálada+"** (cosmetics, themes, year poster) | 179 CZK; net ≈126 CZK; converts 2% / 4% / 6% of D30 actives. 2% is the PM's test target; freemium commonly cited at 2–5% ([appopportunity](https://appopportunity.com/blog/indie-app-revenue-models-2026), unsourced) | 3 buyers → **~380 CZK** | 26 → **~3,300 CZK** | 144 → **~18,100 CZK (€725)** | Only if 4.2 is resolved | Test in 2028 at the earliest |
| **Tip jar** (Play Billing consumable) | 79 CZK avg; net ≈55 CZK; 0.5% / 1% / 2% of actives (no reliable benchmark found; my assumption) | ~55 CZK | ~330 CZK | ~2,650 CZK | Same blocker as above | **No.** Not worth the permission risk |
| **Subscription** | 49 CZK/month; net ≈34 CZK; 1% / 2% / 3% of actives; 6 paid months on average | ~410 CZK | ~2,700 CZK | ~14,900 CZK | Poor: invites paywalls on core value | **No** (agree with PM) |
| **B2B / edu kits** (facilitator kit for counselling centres, employer workshops; app stays free) | 0 / 1 / 3 deals × 15,000 CZK, Q4 only | 0 | 15,000 | 45,000 | Excellent: no change to the app | **Explore from Q3.** Needs an invoicing entity |
| **Grants / sponsorship** | See §5 | 0 | 0 in 2027 | ~100,000 (e.g. one foundation accelerator) | Excellent | **Main route.** Prepare in 2027 |
| **Ads** | — | — | — | — | Breaks the promise | **Never** |

All IAP revenue figures are before income tax and before the fixed costs that monetising triggers:
- trader status and a public address, or a virtual office at ~4,000–8,000 CZK/year;
- an accountant;
- 2–3 person-weeks of development for Nálada+ (PM effort "M").

**In every IAP scenario, 2027 net contribution is ≤ 0.**

### 4.4 Recommendation

- **2027: free, no IAP, no tips.** Keep "no zdarma claims" in copy (PM §6.1), so a later unlock breaks no promise.
- **Test in 2027 at zero cost:**
  - the DevOps billing-manifest spike;
  - a willingness-to-pay question in the day-30 opt-in pulse ("Would you pay 179 Kč once for extra themes and the year poster?");
  - 3 conversations with university counselling centres about a facilitator kit.
- **Decide in Q4 2027 for 2028.**
- **Signals that would change my mind:** D30 actives > 2,000, pulse willingness-to-pay ≥ 15%, and a clean manifest with a working purchase. Or a B2B buyer asking for an invoice.

**Disagreement with the PM:** the PM puts a Nálada+ experiment in Q4 2027 "if goal = income". I would move it to **2028**, after the entity and trader questions are settled. Expected Q4 revenue is a few hundred CZK, which does not justify the address exposure or the permission risk.

---

## 5. Funding options and company form

### 5.1 Grants and partners

| Source | Fit | Who can apply | Amount | Deadline / timing | Next step |
|---|---|---|---|---|---|
| **MZd "Podpora zdraví a zdravotní péče"** (CZ Ministry of Health) | Medium: priority C (mental illness, patient organisations, peer work). Prevention appears only in narrower priorities | Spolky, ústavy, o.p.s., church legal persons, universities. **Active ≥ 1 year in the field**; data box required | Minimum 20,000 CZK per project | The 2027 call ran **31 Aug – 30 Sep 2026** ([MZd](https://mzd.gov.cz/vyzva-program-podpora-zdravi-a-zdravotni-pece-2027/); [call PDF](https://mzd.gov.cz/wp-content/uploads/2026/08/01-Vyzva-PZ-2027.pdf)). The next call is expected around Aug–Sep 2027 [Inferred] | A z.s. founded in mid-2027 probably fails the 1-year rule in Sep 2027, so the realistic target is **autumn 2028**. Alternative: apply through an **existing partner NGO** (FOKUS, Nevypusť duši) as a sub-project |
| **Laboratoř Nadace Vodafone** (tech for social good) | High: a tech project with social impact | Teams/projects (rules to check) | Finalists: **100,000 CZK + 6-month acceleration** (11th year; [BusinessInfo](https://www.businessinfo.cz/clanky/virtualni-trenazer-resuscitace-ci-digitalni-logoped-startuje-11-rocnik-laboratore-nadace-vodafone/)) | Historically applications in autumn, bootcamp in November [Confirm the 2027 dates] | Watch for the 2027 call; prepare a 1-page pitch with launch data |
| **OpenAI EMEA Youth & Wellbeing Grant** | Possible | Unknown (the page would not load) | Unknown | Unknown | [Confirm] eligibility for CZ/SK; low priority |
| **SK: Ministry of Education, university student mental health** | Indirect: €5.4M from the Slovakia Eurofund programme goes **to universities** for counselling and peer programmes ([STVR](https://enrsi.stvr.sk/articles/news/411318/the-ministry-of-education-research-development-and-youth-to-support-projects-improving-university-students-mental-health)) | Universities | — | Running | Offer Nálada free as a resource in funded counselling programmes (Comenius etc.). This is a channel, not cash for us |
| **Nadace ČEZ "Wellbeing ve vzdělávání"**, **Nadace KB** (children in care) | Low: schools and children's homes conflict with the PM's no-school-recruitment rule for 2027 | Schools / NGOs | — | 2026 calls | Skip in 2027 |
| **Nadace O2, Nadační fond Avast, municipal health grants** | Unknown | — | — | My search found no current call | [Confirm] at Q2 review; Prague 1–22 districts and regional health grants usually require an NGO |
| **EU4Health / Horizon** | Low: consortium-scale | Consortia | Large | — | Not before 2028+ |

**Partners (non-cash):** NGO and university listings as in PM §6.7. Marketing's €300 donation to IPčko or Linka bezpečí: I support it in principle, but only **from grant money or once an entity exists**. A private donation framed as part of a launch can read as cause marketing.

### 5.2 Company form (confirm with an accountant)

| Option | Set-up cost | Running cost | Grants | Commercial income | Trader / address | Verdict |
|---|---|---|---|---|---|---|
| **Private individual, free app, no entity** | 0 | 0 | No | None | Likely non-trader [Confirm] | **2027 default until Q3** |
| **OSVČ (živnost)** | Trade licence 800–1,000 CZK ([Vivid](https://vivid.money/cs-cz/blog/jak-zalozit-sro/)) | Main activity: min. **5,281 social + 3,488 health = 8,769 CZK/month in 2027**. Secondary activity (founder employed): no social insurance if the 2027 tax base ≤ **123,992 CZK**; health on actual income ([Průvodce podnikáním](https://www.pruvodcepodnikanim.cz/clanek/minimalni-zalohy-osvc-v-roce-2027-prehledne/)) | No | Yes | Trader; **home address public** unless a separate business address is used | Only as a *secondary* activity, if small IAP/B2B income appears |
| **z.s. (spolek)** | Court fee historically waived (re-verify); statutes can be self-drafted. Civil Code requires founders: **[Confirm] minimum number** (I believe 3) | Simple bookkeeping, annual filing [Est. 0–1,000 CZK/month] | **Yes** (MZd, foundations) | Secondary economic activity allowed | Entity address | **Recommended vehicle for the grant route. Decide in Q3 2027**, earlier if a partner grant needs it |
| **s.r.o.** | Cheapest route (model articles, notary registers): 2,000 + 500 + 800 = **~3,300 CZK**; custom articles ≈ 8,000+ CZK; capital from 1 CZK ([Vivid](https://vivid.money/cs-cz/blog/jak-zalozit-sro/)) | Double-entry accounting, statements [Est. 24,000–48,000 CZK/year] | Rarely | Yes | Company address | Only if B2B or IAP becomes a real line (2028) |
| **o.p.s.** | Higher | Higher | Yes | Limited | — | Not needed |

**Play account:** an organization account needs a legal entity, so keep the personal account for launch. Apps can be transferred to an organization account later. Keep Play App Signing and both keystore backups (README / PM §1a).

### 5.3 Funding next steps

| By | Action | Owner |
|---|---|---|
| 23 Dec | Send the spending list (§2.1); confirm the Play account type and AI plan | Founder |
| **Before 1 Feb 2027** | Declare **non-trader** status in Play Console (after a 30-min accountant/lawyer check) | Founder |
| 15 Jan | Trademark knock-out search and IP opinion; decide on ÚPV filing | Founder |
| Jan | Accountant consultation: z.s. vs s.r.o. vs nothing; number of founders a z.s. needs; tax on any small income | Founder + FD |
| Apr | Contact FOKUS / Nevypusť duši about partnering on a sub-project | CEO / marketing |
| Jun | Board decision: found a z.s. (yes/no) | Chairman |
| Sep–Oct | Vodafone Laboratoř application (if open); MZd call via a partner NGO | CEO + FD |
| Q4 | 2028 monetisation decision (§4.4 signals) | Board |

---

## 6. Risks and open questions

### 6.1 Disagreements with colleagues (flagged)

| Topic | Colleague's position | My position |
|---|---|---|
| 90-day install targets (marketing) | €0 = 1,500, €1k = 4,000, €5k = 10,000 | **Optimistic.** They imply +2,500 installs for €1,000 (€0.40 incremental CPI) and +8,500 for €5,000 (€0.59). Also, the €1k tranche can only start in week 5, which leaves about 8 weeks of the 90-day window. I plan on **half** of the paid uplift and treat marketing's numbers as stretch targets |
| €5k tier (marketing) | Release with grant/sponsor money after D30 data | Agree, but **not in 2027 founder money under any circumstances**. The €1,200 pro video should be attempted in-house first |
| Day-1/7/30 retention "from Play vitals" (marketing) | — | Agree with the PM's correction: Play gives **retained installers**, not activity. My gates use retained installers, calibrated on our own cohorts |
| Nálada+ in Q4 2027 (PM) | Experiment if goal = income | Defer to 2028 (§4.4) |
| €300 NGO donation (marketing) | Part of the €5k tier | Only from grant money or via an entity |

### 6.2 Risks

| # | Risk | L / I | Mitigation |
|---|---|---|---|
| 1 | Missing the **1 Feb 2027 trader declaration** → update restrictions or removal | M / H | Calendar it; declare after an accountant check |
| 2 | Monetising → trader → **founder's home address public** from 1 Mar 2027 | M / H | No monetisation in 2027; use an entity address before any income |
| 3 | Billing library adds network permissions → **brand promise broken** | H / Critical | DevOps spike; no Billing merge without board approval |
| 4 | "Nálada" not registrable (descriptive) or conflicting → forced rebrand after money is spent on assets | M / M | €200 opinion before filing; keep Klíček as a secondary asset |
| 5 | AI tool costs creep (Max plan, extra tools) | M / L | Recurring spend > 1,000 CZK/month needs chairman approval |
| 6 | Paid spend on a leaky funnel | M / M | Gates and kill rules in §3.4 |
| 7 | Grant eligibility timing (1-year NGO rule) delays funding to 2028–29 | H / M | Partner NGO route; foundations with lighter rules |
| 8 | Founder's time is the real cost (unpriced) | H / H | Board to decide whether to value it; I record hours monthly |
| 9 | FX and price changes (USD tools, Play fees "market-specific") | L / L | Review quarterly |

### 6.3 Open questions for the chairman

1. **12-month goal:** impact, portfolio or income? (Same question as the PM's Q1.) My budget assumes **impact + sustainability**, not income.
2. Do you approve the **Lean envelope of 75,000 CZK (€3,000)**, the monthly cap and the approval thresholds?
3. What have we spent so far, and which AI plan are you on (Pro or Max)?
4. Is the Play account personal? Can you file the **non-trader declaration** before 1 Feb 2027?
5. Are you willing to found a **z.s.** with co-founders in 2027, if grants are the funding route?
6. Is your time to be costed in the board report (hours × a notional rate)?
7. Do you accept that **no** paid marketing happens before 22 Mar and that it is automatically stopped if the kill rules trigger?

---

### Sources

- Play registration fee: https://support.google.com/googleplay/android-developer/answer/6112435?hl=en
- Developer verification FAQ: https://developer.android.com/developer-verification/guides/faq
- Service fees: https://support.google.com/googleplay/android-developer/answer/16954621 · https://support.google.com/googleplay/android-developer/answer/112622?hl=en · https://www.engadget.com/apps/google-ends-is-30-percent-app-store-fee-and-welcomes-third-party-app-stores-185248673.html
- VAT: https://support.google.com/googleplay/android-developer/answer/138000?hl=en
- Payments policy: https://support.google.com/googleplay/android-developer/answer/9858738?hl=en · AnkiDroid case: https://groups.google.com/g/anki-android/c/eP4nJMMuzvc/m/_c319Z_wBwAJ
- Trader status (DSA): https://support.google.com/googleplay/android-developer/answer/17594752?hl=en · https://www.itechpost.com/articles/237912/20261127/google-play-make-android-developer-addresses-public-under-new-privacy-policy.htm
- Billing permissions: https://play.google.com/sdks/details/com-android-billingclient-billing · https://axebps-redlib.hf.space/r/androiddev/comments/1e4ctxd/psa_play_billing_library_v6_silently_adds_the · https://developer.android.com/google/play/billing/release-notes
- Conversion: https://appopportunity.com/blog/indie-app-revenue-models-2026 · https://revenuecat.com/blog/growth/subscription-app-trends-benchmarks-2026
- Company forms: https://vivid.money/cs-cz/blog/jak-zalozit-sro/ · https://www.pruvodcepodnikanim.cz/clanek/minimalni-zalohy-osvc-v-roce-2027-prehledne/ · https://www.epravo.cz/top/clanky/poplatky-spojene-se-zapisem-do-spolkoveho-rejstriku-96615.html
- Trademarks: https://www.businessinfo.cz/sluzby/zapis-narodni-ochranne-znamky/ · https://www.gerbenlaw.com/blog/what-is-the-cost-to-register-a-trademark-in-the-european-union/
- Grants: https://mzd.gov.cz/vyzva-program-podpora-zdravi-a-zdravotni-pece-2027/ · https://mzd.gov.cz/wp-content/uploads/2026/08/01-Vyzva-PZ-2027.pdf · https://www.businessinfo.cz/clanky/virtualni-trenazer-resuscitace-ci-digitalni-logoped-startuje-11-rocnik-laboratore-nadace-vodafone/ · https://enrsi.stvr.sk/articles/news/411318/the-ministry-of-education-research-development-and-youth-to-support-projects-improving-university-students-mental-health
- Domain / design / tools: https://www.hostinger.com/cz/tld/domena-cz · https://dribbble.com/services/188497-App-Icon-Design · https://claude.com/pricing

**Not verified (gaps):**
- the Billing AAR manifest (download blocked);
- the EEA billing-fee rate;
- SK VAT rate;
- the current z.s. court-fee exemption and the minimum number of founders;
- 2027 dates for Vodafone Laboratoř;
- Nadace O2 / Avast / municipal calls;
- OpenAI grant terms;
- CZ icon-design market rates;
- the D-U-N-S cost.
