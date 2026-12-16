# Nálada: marketing and launch input (senior mobile marketing → PM)

Sources: I read `README.md` (v1.6), `values/strings.xml`, `values-sk/strings.xml` and `Helplines.kt` under `/mnt/user-data/uploads/Mood/`. Research is from web searches on 16 Dec 2026. The store pages I fetched were cached copies from Oct–Dec 2026. Play's search results pages block automated fetching, so I could not get real CZ/SK search volumes. I mark the keyword priorities below as my judgement, to be checked after launch.

---

## 0. Launch blockers to settle first

1. **Closed test.** Personal developer accounts created after 13 Nov 2023 need a closed test with **at least 12 testers opted in for 14 days in a row** before they can apply for production access ([Play Help](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)). Recruit 25 or more testers, because people drop out.
2. **Health apps policy.** Three things are required ([Play Help, Health Content & Services](https://support.google.com/googleplay/android-developer/answer/16679511?hl=en)):
   - fill in the Health apps declaration in Play Console;
   - publish a privacy policy at a public URL that is not a PDF;
   - put this disclaimer in the description: *"not a medical device and does not diagnose, treat, cure, or prevent any medical condition"*, plus a reminder to consult a professional.

   The privacy policy can be a static web page. That does not touch the app's no-internet promise.
3. **No app icon yet.** The README lists it under "Next steps". The icon is the strongest lever on store conversion.
4. **Store screenshots.** The privacy switch (FLAG_SECURE) is on by default in release builds and blacks out screenshots. Turn it off on the device before capturing.
5. **Data safety form.** Declare "No data collected / no data shared". This matches the build: no INTERNET permission, no analytics, backup and device transfer excluded. **Never add an SDK without checking the merged manifest.** That includes Play In-App Review, Firebase and attribution SDKs. A single INTERNET permission breaks both the main promise and the `ob3_*` and `privacy_promise` texts.
6. **Price model.** Undecided. I avoided "zdarma" (free) in the copy. Add it only if it is true and will stay true.

---

## 1. Positioning and taglines

**Positioning statement (internal):**
For young Czechs and Slovaks who want to notice how they feel without being judged, nagged or tracked, Nálada is a private daily mood check-in. You find your shade with one drag of a colour orb, and a gentle companion grows with you. Unlike global mood trackers built around accounts, streaks and upsells, Nálada is native Czech and Slovak and has no internet access at all. Everything stays on your phone, and anyone can check that in Android's app permissions.

**Three pillars:**
- **Feel it, don't rate it.** The orb, 12 shades and intensity replace a 1–5 scale.
- **Gentle by design.** Klíček never wilts, there are no streaks, and a missed day costs nothing.
- **Private by architecture.** No internet, no account. This is a technical fact anyone can check, not just a policy.

| # | CZ | SK | EN |
|---|---|---|---|
| 1 | **Najdi odstín svého dne.** | **Nájdi odtieň svojho dňa.** | Find the shade of your day. |
| 2 | Pocity se mísí. Tvoje nálada taky. | Pocity sa miešajú. Tvoja nálada tiež. | Feelings blend. Your mood can too. |
| 3 | Tvoje dny. Tvoje nebe. Jen v tvém telefonu. | Tvoje dni. Tvoja obloha. Len v tvojom telefóne. | Your days, your sky. Only on your phone. |

I recommend #1 as the master tagline. It reuses the in-app line "Najdi svůj odstín" and the orb mechanic, and it makes no claims.

**How competitors position themselves:**

| App | Positioning | Scale | Data and money |
|---|---|---|---|
| **Daylio** (Habitics s.r.o.) | CZ title "Daylio deník: soukromý diář"; SK "Daylio denník: zápisník, diár". Combines "deníček nálad, měřič emocí a tajný zápisník". Mentions CBT, depression and bipolar ([CZ](https://play.google.com/store/apps/details?id=net.daylio&hl=cs&gl=CZ), [SK](https://play.google.com/store/apps/details?id=net.daylio&hl=sk&gl=SK), [EN](https://play.google.com/store/apps/details?id=net.daylio)) | 10M+, 4.7★ | Contains ads and IAP. Declares collection of app activity and device IDs, while its copy says "No ads, no tracking". |
| **How We Feel** | Nonprofit "emotional wellbeing journal" with Yale's Center for Emotional Intelligence ([Play](https://play.google.com/store/apps/details?id=org.howwefeel.moodmeter)) | 500K+, 4.2★ | Free. Data safety lists location sharing. |
| **Finch** | "Self-Care Pet". The pet grows as you do exercises. App name in English, listing partly in Czech ([Play CZ](https://play.google.com/store/apps/details?id=com.finch.finch&hl=cs&gl=CZ)) | 10M+, 4.9★ | IAP. Declares sharing of personal and financial info. |
| **Bearable** | Symptom, mood and period tracker for chronic conditions ([Play](https://play.google.com/store/apps/details?id=com.bearable)) | 500K+ | Server-side data. |
| **Nepanikař** (CZ, Nepanikař z.s.) | "první česká aplikace pro duševní zdraví" (the first Czech mental-health app): crisis, anxiety, self-harm, plus a mood graph ([Play](https://play.google.com/store/apps/details?id=org.dontpanic&hl=cs&gl=CZ)) | 500K+, 4.7★ | Free, open source. |
| **Sanity** (SK, VÚDPaP) | Youth psychoeducation: anxiety self-check, thought diary, mood tracking ([TASR](https://www.teraz.sk/zdravie/vyskumnici-pripravili-aplikaciu-na-po/712250-clanok.html)) | — | Free. |
| **VOS.health** (CZ) | Self-therapy plus an AI therapist, mostly US users ([CzechCrunch](https://cc.cz/ceska-aplikace-pomaha-s-peci-o-mentalni-zdravi-jiz-35-milionu-lidi-ted-pridala-ai-terapeuta/)) | 3.5M users | Funded by investors. |

**Where Nálada can win:**
- **Daylio** is the real incumbent and already owns "soukromý deník" (private diary) in CZ and SK.
- **Finch** owns the "growing companion" idea, but has IAP and broad data sharing.
- **Nepanikař** owns Czech crisis support. Treat it as a complement and possible partner, not a rival.
- Nobody else offers native CZ/SK, **zero network access** and a no-streak companion together. That combination is the position to own.

---

## 2. Target segments, ranked

1. **University students, 19–26 (CZ and SK).**
   - Why: In a NÚDZ study of nearly 19,000 students at 20 universities, 44% reported signs of moderate to severe depression. Universities are expanding counselling (MUNI, UK, UHK Point, Pardubice) ([ČT24](https://ct24.ceskatelevize.cz/clanek/domaci/univerzity-resi-dusevni-zdravi-studentu-377798)).
   - Where to reach them: student unions and faculty Instagram accounts, university counselling-centre resource lists (UK Carolina peer programme, MUNI, UHK Point), dorm posters with UTM-tagged QR codes, r/czech, r/Slovakia, student TikTok.
2. **Privacy-minded young adults, 22–35.**
   - Who: Daylio and Finch users who dislike ads, accounts and streaks. Android is the right platform: 68.5% mobile OS share in CZ, Nov 2026 ([StatCounter](https://gs.statcounter.com/os-market-share/mobile/czech-republic)).
   - Where: tech media (Svět Androida, Lupa.cz, Živě.cz, SK: Androidportal.sk), Reddit, privacy and open-source communities. The angle is "go to Settings > Apps > Nálada > Permissions and see for yourself".
3. **Older teens, 16–18.**
   - Why: NÚDZ's national monitoring of more than 6,000 9th-graders found 40% with signs of moderate to severe depression and 30% with anxiety ([NÚDZ 2023](https://www.nudz.cz/fileadmin/user_upload/Tiskove_zpravy/TZ-Narodni_monitoring_dusevniho_zdravi_deti-_40___vykazuje_znamky_stredni_az_tezke_deprese__30___uzkosti._Odbornici_pripravuji_preventivni_opatreni.pdf)). Linka bezpečí contacts on anxiety rose 31% in 2024 ([BIK](https://better-internet-for-kids.europa.eu/en/news/czech-helpline-sees-rise-challenging-cases)).
   - Where: only through trusted intermediaries (school counsellors, NGO resource lists), never paid targeting of minors. Set the Play target audience to 13+ and stay out of the Families programme.
4. **Adults in therapy or coaching.** Therapists often suggest mood logging. **Hold this segment until an export feature exists**, because there is nothing to show a therapist yet.
5. **Employer wellbeing programmes.** 84% would join employer mental-health programmes ([Ipsos x AXA 2026, 18-country sample](https://www.ipsos.com/sites/default/files/ct/news/documents/2026-07/Ipsos%20x%20AXA_Tla%C4%8Dov%C3%A1%20spr%C3%A1va_%20Glob%C3%A1lny%20prieskum%20o%20du%C5%A1evnom%20zdrav%C3%AD%202026_0.pdf)). This is a later B2B2C play.

---

## 3. ASO package

Play limits the title to 30 characters and bans emojis, ALL CAPS, ranking claims ("#1", "best"), price or promo text, unattributed testimonials and repetitive keywords ([Play Help](https://support.google.com/googleplay/android-developer/answer/9898842?hl=en)). The short description limit is 80 characters. I counted every string below.

### Titles

- **CZ:** `Nálada: deník nálad a pocitů` (28)
- **SK:** `Nálada: denník nálad a pocitov` (30)
- **EN (default/fallback):** `Nálada – private mood check-in` (30)
- **Experiment B (CZ):** `Nálada: soukromý deník nálad` (28). This competes head-on with Daylio's "soukromý". Test it through store listing experiments rather than starting with it.

### Short descriptions

- **CZ:** `Najdi odstín svého dne. Soukromý deník nálad bez internetu, účtu a sérií.` (73)
- **SK:** `Nájdi odtieň svojho dňa. Súkromný denník nálad bez internetu, účtu a sérií.` (75)
- **EN:** `Find the shade of your day. A private mood diary: no internet, no account.` (74)

### Long description: CZ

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
> • Čeština a slovenština
>
> SOUKROMÍ, KTERÉ SI MŮŽEŠ OVĚŘIT
> Nálada nemá oprávnění k internetu. Žádný účet, žádná analytika, žádné reklamy. Záznamy zůstávají jen v tomto telefonu a nezálohují se do cloudu. Proto při odinstalování aplikace nebo ztrátě telefonu zmizí.
>
> Nálada není zdravotnický prostředek a nediagnostikuje, neléčí, nevyléčí ani nepředchází žádnému onemocnění. Pokud se dlouhodobě necítíš dobře, obrať se na odborníka. Při ohrožení života volej 112.

### Long description: SK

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
> • Slovenčina a čeština
>
> SÚKROMIE, KTORÉ SI MÔŽEŠ OVERIŤ
> Nálada nemá povolenie na prístup na internet. Žiadny účet, žiadna analytika, žiadne reklamy. Záznamy ostávajú len v tomto telefóne a nezálohujú sa do cloudu. Preto pri odinštalovaní aplikácie alebo strate telefónu zmiznú.
>
> Nálada nie je zdravotnícka pomôcka a nediagnostikuje, nelieči, nevylieči ani nepredchádza žiadnemu ochoreniu. Ak sa dlhodobo necítiš dobre, obráť sa na odborníka. Pri ohrození života volaj 112.

**Claim check against the build:**
- Every feature in the copy exists in v1.6.
- "Žádné reklamy" (no ads) is true because the app has no network access.
- The data-loss sentence matches `ob3_note` in the app.
- The Slovak shade names (Spokojnosť, Uvoľnenie, Napätie, Zmiešané pocity) and tool names are copied from `values-sk/strings.xml`.
- "Vzorce" is the tab name in both `strings.xml` files.
- **A native Slovak speaker should proofread the SK copy.**
- The Czech "zdravotnický prostředek" disclaimer is a translation of Play's required English wording. Have a legal reviewer confirm it, and consider adding the English sentence as well.

### Keyword map

Play has no keyword field. It indexes the title, short description, long description and developer name. Use each target 2–4 times in natural sentences; stuffing breaks policy.

| Priority | CZ | SK | Placement | Reasoning |
|---|---|---|---|---|
| A | deník nálad, nálada | denník nálad, nálada | Title, short, long | Core intent. Also the brand word. Daylio's listings use the same terms. |
| A | soukromý deník | súkromný denník | Short, long | Daylio owns this. Our proof is stronger (no internet). |
| B | pocity, emoce | pocity, emócie | Title (CZ), long | Matches how people describe feelings; "měřič emocí" is a Daylio term. |
| B | mood tracker | mood tracker | Long (once, natural) | Young users search in English. |
| B | duševní zdraví | duševné zdravie | Long (once) | High volume but crowded and clinical. Use descriptively only. |
| C | úzkost, stres, vztek, smutek | úzkosť, stres, hnev, smútok | Long, as mood or shade names | Only describe; never write "pomáhá na úzkost" (helps with anxiety). |
| C | dechové cvičení, dýchání, 5-4-3-2-1 | dychové cvičenie | Long | Long-tail terms for the 60-second tools. |
| C | bez internetu, offline, bez účtu | bez internetu, offline | Short, long | Privacy seekers; this is the differentiator. |
| C | deníček, diář | denníček, diár | Test in experiments | Teen and casual words Daylio uses. |

Many users type without diacritics ("denik nalad"). After launch, check whether Play matches those queries using the search-term data in the Play Console acquisition report.

### Screenshot storyboard

Format: 8 portrait frames at 1080×1920. Caption at the top, the real app screen below, lavender-to-peach background like the app. One set per locale.

| # | Screen | CZ caption | SK caption |
|---|---|---|---|
| 1 | Dnes: orb mid-drag, Klíček's face reacting | Najdi odstín svého dne | Nájdi odtieň svojho dňa |
| 2 | Readout: "Napětí", 2 intensity dots, mood pills | 12 odstínů. Protože pocity se mísí. | 12 odtieňov. Lebo pocity sa miešajú. |
| 3 | Klíček growth: leaves → bud → flower, one accessory | Roste s tebou. Nikdy neuvadne. | Rastie s tebou. Nikdy nezvädne. |
| 4 | Obloha planetarium with constellation and star card | Každý den hvězdou na tvé obloze | Každý deň hviezdou na tvojej oblohe |
| 5 | Vzorce: week bars plus a "Souvislost" line | Všimni si, co tvé dny spojuje | Všimni si, čo tvoje dni spája |
| 6 | Chvilka pro tebe: Pomalý dech in progress | Minuta pro tebe – podle toho, jak se máš | Minúta pre teba – podľa toho, ako sa máš |
| 7 | Privacy onboarding page plus a no-wifi glyph | Bez internetu. Bez účtu. Jen tvůj telefon. | Bez internetu. Bez účtu. Len tvoj telefón. |
| 8 | Home screen with widget, plus the month share card | Klíček na ploše, měsíc jako souhvězdí | Klíčok na ploche, mesiac ako súhvezdie |

**Other store assets:**
- **Feature graphic** (1024×500): the orb rising as a star over the planetarium horizon, Klíček on the hill, and the tagline.
- **Promo video** (20–30 s, optional): drag the orb, the face changes, save, the star lights up in the sky, Klíček grows. End card shows "Bez internetu".

**Data rules for screenshots:**
- Use a real device and realistic but invented data.
- Show no crisis numbers and no distressing notes.
- The debug sample-data generator is fine for filling the Obloha and Vzorce screens.

---

## 4. Launch plan

The target launch date is **Tue 16 Feb 2027**, when the Czech summer semester starts. Avoid "Blue Monday" (18 Jan) as a hook: the idea is pseudo-science and makes light of low mood.

**Pre-launch (now – 15 Feb)**

| When | What |
|---|---|
| By 3 Jan | **Assets:** app icon, privacy-policy page (CZ/SK/EN), store assets v1. **Play Console:** Health apps declaration, data safety form, IARC rating, target audience 13+. **Safety:** re-verify the helpline numbers (README rule). |
| 4–18 Jan | **Closed test** with 25 or more testers: friends, 2–3 student groups, r/czech, r/Slovakia. Hold 5 short tester interviews about orb comprehension and whether people believe the privacy claim. Fix the top issues. |
| ~19 Jan | Apply for production access (allow several days for review). |
| ~25 Jan | **Pre-registration** on, with auto-install if eligible. Google recommends 3–6 weeks before launch ([Play](https://google.play/business/pre-registration/)). Send UTM-tagged links to all partners. |
| 25 Jan – 12 Feb | **Partner outreach:** pitch university counselling centres and student unions. **Press:** prepare a kit for tech media with the "check the permissions yourself" angle. **Content:** seed 10 short orb videos on TikTok and Instagram. |

**Launch week (16–22 Feb)**
- Production release in CZ and SK.
- Press embargo lifts on Tuesday.
- Reddit posts in r/czech and r/Slovakia, following each sub's self-promotion rules.
- Campus posters and stickers go up, each with its own UTM-tagged QR code.
- Ask closed-test users for honest reviews. Never offer incentives and never write reviews ourselves.
- Answer every review within 24 h, in the reviewer's language.

**Days 8–90 (to ~16 May)**

| Weeks | Focus |
|---|---|
| 2–4 | First **store listing experiment**: icon A/B, then screenshot order (lead with the orb vs. Klíček). **Custom store listings** for the "students" and "privacy" UTM audiences. |
| 5–8 | Run whichever creator tier the budget allows (section 5). First monthly "constellation" UGC push in early March, when users have February cards to share. Second experiment: short description. |
| 9–12 | Review analysis: tag every review by theme (privacy, Klíček, data loss, requests). Interview 5 more users. Decide on export and backup, the likely top request. Plan an autumn anchor around Týdny pro duševní zdraví (10 Sep – 10 Oct, FOKUS ČR + NÚDZ + Na rovinu, [NÚDZ](https://www.nudz.cz/fileadmin/user_upload/Tiskove_zpravy/tz-v-cr-vrcholi-30-rocnik-tdz.pdf)) and Slovakia's Dni nezábudiek (October, Liga za duševné zdravie, [TASR](https://www.teraz.sk/zdravie/celoslovenska-zbierka-dni-nezabudiek-o/911686-clanok.html)). |

**Measurement without in-app analytics:**
- Play Console store-listing acquisition reports and UTM-tracked channels.
- Store listing experiments.
- Day-1/7/30 retention, crash and ANR data from Play vitals.
- Review sentiment.
- Monthly user interviews.

**90-day targets (my working assumptions, not benchmarks):**

| Tier | Installs | Rating | Store conversion |
|---|---|---|---|
| €0 | 1,500 | ≥ 4.5 | ≥ 30% in CZ/SK |
| €1k | 4,000 | ≥ 4.5 | ≥ 30% in CZ/SK |
| €5k | 10,000 | ≥ 4.5 | ≥ 30% in CZ/SK |

---

## 5. Channels and partnerships, ranked by impact vs. effort

| Rank | Channel | Impact | Effort | Notes |
|---|---|---|---|---|
| 1 | ASO plus listing experiments | High | Low | Compounds over time; needs no budget. |
| 2 | University counselling centres and student unions | High | Medium | Ask them to list Nálada as a self-care resource, not to endorse it. UK (Carolina), MUNI, UHK Point, Pardubice, UP Olomouc ([ČT24](https://ct24.ceskatelevize.cz/clanek/domaci/univerzity-resi-dusevni-zdravi-studentu-377798)); Comenius University and others in SK. |
| 3 | Tech and privacy press (CZ/SK) | High | Low | A claim anyone can verify is a rare story: "Czech mood app with no internet permission". |
| 4 | Organic short video (orb drag, Klíček growing, sky) | Med–High | Medium | The mechanic works visually; the share card creates a monthly reason to post. |
| 5 | NGO relationships: Nevypusť duši, NÚDZ / Na rovinu, Linka bezpečí, FOKUS (CZ); IPčko, Liga za duševné zdravie (SK) | Medium, slow | Medium | Ask for a review of our crisis copy and helpline list. Offer to be listed among resources. Never imply endorsement without written consent. |
| 6 | Nepanikař cross-link | Medium | Low | Daily check-in vs. crisis app: a natural pair. Propose mutual mention. |
| 7 | Reddit and Discord communities | Low–Med | Low | Be transparent that you are the developer. |
| 8 | Paid (Google App campaigns, Meta/TikTok) | Medium | Medium | Google Ads can count Play installs without an SDK (verify during setup). Meta and TikTok cannot without an SDK, so use them only for reach with UTM-tagged store links. |

**€0 tier:** ranks 1–3, 5–7 and organic video, all done by the team.

**€1k tier:** everything in €0, plus:
- About €500: 4–5 CZ/SK micro-creators (study, journaling, wellbeing niches; 5–30k followers) at about €100 each, all adults with adult audiences, paid posts labelled as advertising under CZ/SK rules.
- About €300: Google App campaign test, CZ and SK only, 18+.
- About €200: campus posters, stickers and QR codes.

**€5k tier:** everything in €1k, plus:
- About €2,000: 2 mid-tier creators (50–150k followers).
- About €1,200: a professional 30 s promo video plus feature graphic.
- About €1,500: Google App campaigns at scale once store conversion is above 30%.
- About €300: a donation to IPčko or Linka bezpečí with **no "download = donation" mechanic**. That kind of mechanic makes a crisis cause a sales tool.

**Creator brief rules:**
- Show the creator's own real use.
- No claims about diagnosis, therapy or "curing" anxiety.
- No content about self-harm or crisis.
- Always show the "bez internetu" proof (the permissions screen).

---

## 6. Expansion

1. **Ukrainian (next).**
   - Reaches the Ukrainian community living in CZ and SK through the same channels.
   - The existing CZ/SK crisis lines still apply, so the cost is translation plus native review of the shade vocabulary.
2. **Polish.**
   - A large Android-heavy market, and a Slavic language close enough for shade-name adaptation.
   - Needs Polish crisis lines, re-verified before each release.
3. **German (DACH).**
   - The most privacy-sensitive large market, where the no-internet proof is worth most.
   - Higher creative and PR cost.
4. **English (global fallback).**
   - Needed for international press and reviews.
   - Default to "Find help" pointing to 112 or local emergency numbers only, until per-country lines are maintained.

**Rule for every new locale:** do not launch without verified local crisis lines and a native review of the emotion names. A crisis line in the wrong country is a safety failure, not a translation bug.

---

## 7. Risks

**Policy**
- Missing health declaration, privacy policy or disclaimer leads to rejection ([Play Help](https://support.google.com/googleplay/android-developer/answer/16679511?hl=en)).
- Claims like "helps with depression or anxiety" invite medical-claim enforcement. Daylio uses that language; we should not.
- Store metadata rules: no "#1", emojis or testimonials ([Play Help](https://support.google.com/googleplay/android-developer/answer/9898842?hl=en)).
- Target audience 13+: keep the app out of the Families programme and do not advertise to minors.

**The privacy promise is the brand**
- Any future SDK, crash reporter or "small" network call needs a privacy review first, and the texts and data safety form must change before it ships (README v1.0 rule).
- Store copy and the onboarding strings must always match.

**Data loss and reputation**
- With backup off, a lost or reset phone means lost history. Expect 1★ reviews ("I lost 6 months").
- Mitigation: the disclosure is already in onboarding and in the listing copy above. Prioritise an opt-in local export.

**Name**
- "Nálada" is a common Czech word. It is hard to own in search and may have trademark conflicts.
- Run ÚPV (CZ) and EUIPO searches before spending on brand, and keep "Klíček" as a secondary memorable asset.

**Sensitive-topic messaging**
- Follow safe-messaging practice: never mention suicide or self-harm methods, always pair low-mood content with help options, and no fear-based statistics in ads. The youth figures above are for partner decks, not ad copy.
- Re-verify helpline numbers before every release (`Helplines.kt`).

**Influencers**
- Mental-health creators may share personal crises. Brief them not to tie Nálada to crisis content.
- Disclosure labels are mandatory under CZ/SK rules.

**Share card**
- It is user-initiated and contains no notes, tags or dates, which is good. Do not build campaigns that pressure people to share their mood publicly.

**Closed-test timing**
- If testers drop below 12, the 14-day clock restarts and the 16 Feb date slips. Over-recruit.

---

### Source list

Play policy:
- https://support.google.com/googleplay/android-developer/answer/9898842?hl=en
- https://support.google.com/googleplay/android-developer/answer/16679511?hl=en
- https://support.google.com/googleplay/android-developer/answer/14151465?hl=en
- https://google.play/business/pre-registration/

Competitor store listings:
- https://play.google.com/store/apps/details?id=net.daylio (also `&hl=cs&gl=CZ` and `&hl=sk&gl=SK`)
- https://play.google.com/store/apps/details?id=org.howwefeel.moodmeter
- https://play.google.com/store/apps/details?id=com.finch.finch&hl=cs&gl=CZ
- https://play.google.com/store/apps/details?id=com.bearable
- https://play.google.com/store/apps/details?id=org.dontpanic&hl=cs&gl=CZ

Local apps and press:
- https://www.teraz.sk/zdravie/vyskumnici-pripravili-aplikaciu-na-po/712250-clanok.html
- https://cc.cz/ceska-aplikace-pomaha-s-peci-o-mentalni-zdravi-jiz-35-milionu-lidi-ted-pridala-ai-terapeuta/
- https://forbes.cz/zklidnete-to-techto-osm-aplikaci-vam-pomuze-zvladnout-stres-a-zacit-novy-rok-s-vyrovnanou-mysli/

Statistics and NGOs:
- NÚDZ youth monitoring (link in section 2)
- https://ct24.ceskatelevize.cz/clanek/domaci/univerzity-resi-dusevni-zdravi-studentu-377798
- https://better-internet-for-kids.europa.eu/en/news/czech-helpline-sees-rise-challenging-cases
- https://gs.statcounter.com/os-market-share/mobile/czech-republic
- Ipsos x AXA 2026 (link in section 2)
- https://ipcko.sk/engine/wp-content/uploads/2026/07/2026-MLADI-a-AI_ZISTENIA-a-ODPORUCANIA.pdf (IPčko: young Slovaks prefer counselling services to AI for serious issues)
- https://www.noviny.sk/krimi/800379-co-trapi-mladych-ludi-statistiky-dusevneho-zdravia-su-alarmujuce
- NÚDZ Týdny pro duševní zdraví and TASR Dni nezábudiek (links in section 4)

**Gaps:**
- No SK Android share figure (StatCounter's SK page needs JavaScript).
- No real CZ/SK Play search volumes; keyword priority is judgement.
- I did not verify where Habitics (Daylio) is based.
