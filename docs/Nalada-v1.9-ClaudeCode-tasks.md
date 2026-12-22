# Nálada v1.9 – tasks for Claude Code: trust, habit, value

Written 22 Dec 2026 against `main` at `4188be6` (v1.8.0, versionCode 7). Goal: eight features that make the app safer to
trust, easier to come back to, and more useful after the first week. Main user: a student of 19–26 who wants a quick,
gentle and private check-in.

`CLAUDE.md` applies in full. If this file and the code disagree, trust the code and say so in the README entry.

## Order

| Ticket | Feature | Size | Phase / branch |
|---|---|---|---|
| **T38** | App lock | M | A – `v1.9-trust-habit` |
| **T39** | One calm suggestion card + backup reminder | M | A |
| **T40** | "Your first week" card | S | A |
| **T41** | Month-end card and notification | M | A |
| **T42** | Widget suggestion | S | A |
| **T43** | Vzorce v2: shades, intensity, 90 days | M | B – `v1.9-value` |
| **T44** | A line to yourself (database v3) | M | B |
| **T45** | Your own tags (database v4) | L | B |
| **T46** | Dark theme | L | B, always last: it touches every screen |

**Checkpoint:** after T42, open the phase A pull request and stop. Start phase B only when the founder says so. T43–T46
are the part to check with 5–10 student interviews first.

## Before T38

- Branch from an up-to-date `main`. Run `testDebugUnitTest` and `assembleDebug`; both must pass before any change.
- Commit this file, and point `CLAUDE.md` to it as the current work queue (now it names `docs/IMPLEMENTATION_PLAN.md`,
  and its README instruction names the v1.7 heading).
- Add `## v1.9 - trust, habit, value` to `README.md`. Every ticket gets its entry there: what changed, where to tune it,
  what was NOT done.
- Set `versionName = "1.9.0"`, `versionCode = 8`. If 8 was already uploaded to Play, use the next free number.

## Rules for every ticket here

1. **No new libraries and no new permissions.** `ci/allowed-permissions.txt` and `ci/allowed-queries.txt` stay as they
   are. If a ticket seems to need one, stop and ask.
2. **Words describe, they never assess.** "Klid on 4 of 7 days" is fine. "Better", "worse", "improving", "risk",
   "symptom" and any score are not: they could move the app towards medical-device rules (legal review, L3).
3. **No guilt.** Never mention missed days, days in a row or "don't lose".
4. **No pop-ups.** Suggestions are cards on a page the user opened. At most one suggestion card shows at a time.
5. **The orb on Dnes must not move or change size.** Add nothing to the orb page.
6. **Personal data in a new place?** Then check all five: "Smazat všechna data" (`DELETE_ALL_PREF_KEYS`, or a step in
   `DeleteAllSteps`), backup export, backup import, the privacy texts, and `DataResetTest` / `DeleteAllTest`.
7. **Logic in pure functions with JVM tests**, as in `reminderOutcome` or `draftAction`. Pass in dates and times.
8. The strings below are suggestions in CS / SK / EN. Mark new Slovak `<!-- TODO: SK proofread -->` and new English
   `EN proofread`. Escape apostrophes in the XML.
9. After each ticket: unit tests and a debug build. For T38, T41, T44, T45, T46 and at the end of each phase also run
   `lintRelease assembleRelease bundleRelease` and `bash ci/check.sh`.
10. One commit per ticket: `T38: <summary>`. Write "NOT checked" for any device check you could not do.

---

# Phase A – trust and habit

## T38 – App lock

**Why:** anyone holding the unlocked phone can open the diary. That is the biggest gap in "private by architecture".

**Decision: use the phone's own screen lock, not a separate Nálada PIN.** `KeyguardManager
.createConfirmDeviceCredentialIntent()` needs no permission and no library. The system screen takes the phone's PIN,
pattern or password, and a fingerprint or face where the phone offers it. Nálada stores no secret, and there is no
forgotten PIN that would cost someone their diary. The method is deprecated since API 29 but works on API 26–36:
suppress the warning with a comment. Do **not** add `androidx.biometric`; it brings `USE_BIOMETRIC` and
`USE_FINGERPRINT`. The trade-off goes in the description text: whoever knows the phone's PIN can open Nálada too.

**Do**
- New `AppLock.kt`:
  - `AppLockPrefs` in the `settings` file, key `app_lock`, default off. Like the privacy switches, it stays on "Smazat
    všechna data", so do not add it to `DELETE_ALL_PREF_KEYS`; add it to the survivors in `DataResetTest`.
  - `LOCK_GRACE_MS = 60_000L`.
  - Pure `shouldLock(enabled, deviceSecure, leftAt: Long?, now: Long)`: false if off or the phone has no screen lock;
    true if `leftAt` is null (fresh process); otherwise true once the grace time has passed.
    Use `SystemClock.elapsedRealtime()`, so changing the clock cannot bypass the lock.
- Keep `locked`, `leftAt` and `prompting` in `MoodViewModel`: they survive rotation, and a new process starts locked.
  In `MainActivity`, set `leftAt` in `onStop` unless `isChangingConfigurations`, and evaluate in `onStart`. A trip
  shorter than the grace time (file picker, dialer, share sheet) does not lock.
- **While locked, do not compose the app content.** An overlay is not enough: sheets and dialogs are separate windows
  and would stay on top of it. Wrap everything after onboarding in a `rememberSaveableStateHolder()`
  `SaveableStateProvider("app")`, so an unsaved orb, an open note and pending file-picker results come back after
  unlocking. The holder itself must stay composed while locked. This builds on T31.
- `LockScreen`: app gradient, the default calm `Mascot` (never today's face), the app name and an "Odemknout" button.
  No mood, name or date. Ask once automatically, only while the activity is resumed. If cancelled, wait for the button;
  never loop. Back leaves the app.
- **Crisis help stays reachable without unlocking:** a "Potřebuji pomoc" text button on `LockScreen` opens
  `HelpDialog`, which holds no personal data.
- `PrivacyCard`: a switch "Zamykat Náladu" above the screenshot switch. Turning it on or off first needs a successful
  confirmation; cancelling leaves it as it was. Without a screen lock on the phone (`isDeviceSecure` false), the switch
  is disabled with a hint.
- Turning the lock on also turns on "Hide content in screenshots", visibly; otherwise the recent-apps view could still
  show the diary. The user can turn it off again.
- If the phone's screen lock is removed later, Nálada opens normally and Profil shows the hint. Never lock people out.
- If the confirm intent is null or cannot start, treat the phone as not secure. Do not crash.

| Key | CS | SK | EN |
|---|---|---|---|
| `lock_label` | Zamykat Náladu | Zamykať Náladu | Lock Nálada |
| `lock_desc` | Otevře se až po odemčení otiskem, tváří nebo kódem telefonu. Kdo zná kód telefonu, otevře i Náladu. | Otvorí sa až po odomknutí odtlačkom, tvárou alebo kódom telefónu. Kto pozná kód telefónu, otvorí aj Náladu. | Opens only after your phone's fingerprint, face or PIN. Anyone who knows the phone's PIN can open Nálada too. |
| `lock_needs_device` | Nejdřív si v nastavení telefonu zapni zámek obrazovky. | Najprv si v nastaveniach telefónu zapni zámok obrazovky. | First set a screen lock in your phone's settings. |
| `lock_unlock` | Odemknout | Odomknúť | Unlock |
| `lock_help` | Potřebuji pomoc | Potrebujem pomoc | I need help |

**Done when**
- `AppLockTest` covers: off, no screen lock, fresh process, 59 s, 61 s.
- Permissions are unchanged.
- On a device:
  - a cold start locks;
  - after 2 minutes away with an open note sheet, the app locks, nothing personal is visible, and the text is back after
    unlocking;
  - rotation, a language change and a short file-picker trip do not lock;
  - restoring a backup after more than a minute in the file picker still works;
  - cancelling does not loop;
  - help works while locked;
  - the diary does not flash before the lock screen. If it does, note it and ask.

## T39 – One calm suggestion card, and a backup reminder

**Why:** there is no cloud copy, so a lost phone means a lost diary. T41 and T42 need a quiet place for a suggestion too,
so build that place once.

**Do**
- New `Suggestions.kt`: `enum class Suggestion { MONTH, BACKUP, WIDGET }` and a pure
  `nextSuggestion(state: SuggestionState): Suggestion?` that returns at most one, in that order. In this ticket only
  `BACKUP` can be returned; T41 and T42 add theirs.
- If today is saved with a shade in `DIFFICULT_SHADES`, return null. A hard day is not the day for housekeeping.
- Show it as a `SuggestionCard` at the top of `CalendarScreen`, above the month title: one sentence, one main action, one
  quiet "Teď ne", touch targets ≥ 48 dp.
- While a suggestion waits, the Kalendář tab icon has a small Indigo dot. Opening the tab clears the dot; the card stays
  until it is used or dismissed. TalkBack reads "Kalendář, nový tip". Write the dot so that T40 can reuse it for Vzorce.
- **Backup rule:** at least `BACKUP_MIN_DAYS = 14` saved days, **and** no successful backup in the last
  `BACKUP_EVERY_DAYS = 30` days (or ever), **and** something saved since the last backup, **and** not snoozed. "Teď ne"
  snoozes for 30 days. "Už nepřipomínat" turns it off; a switch in the Záloha card turns it on again.
- `BackupPrefs` stores the last successful backup time, the snooze date and the off switch. Write the time only after
  `writeTo` returned true in `exportBackup`. A CSV does not count. Add the keys to `DELETE_ALL_PREF_KEYS` and update
  the exact set in `DataResetTest`.
- "Uložit zálohu" on the card opens the same `CreateDocument` picker as `BackupCard`: share that code, do not copy it.
  Show the result (`BackupNotice`) in Kalendář and clear it there, so it does not reappear in Profil later.
- `BackupCard` in Profil also shows "Poslední záloha: 12. prosince 2026" or "Zatím bez zálohy".
- No notification for backups.

| Key | CS | SK | EN |
|---|---|---|---|
| `suggest_backup` | Tvoje dny jsou jen v tomto telefonu. Chceš si je uložit do zálohy? | Tvoje dni sú len v tomto telefóne. Chceš si ich uložiť do zálohy? | Your days are only on this phone. Would you like to save a backup? |
| `suggest_later` | Teď ne | Teraz nie | Not now |
| `suggest_never` | Už nepřipomínat | Už nepripomínať | Don't remind me |
| `backup_last` | Poslední záloha: %1$s | Posledná záloha: %1$s | Last backup: %1$s |
| `backup_none` | Zatím bez zálohy | Zatiaľ bez zálohy | No backup yet |
| `tab_has_tip` | %1$s, nový tip | %1$s, nový tip | %1$s, new tip |

**Done when**
- `SuggestionsTest` covers: 13 and 14 days, never backed up, 29 and 30 days since a backup, nothing new since the
  backup, snoozed, turned off, a hard day today.
- A cancelled or failed save does not count as a backup.
- "Smazat všechna data" also forgets the last backup date.

## T40 – "Your first week" card

**Why:** Vzorce gives one sentence at 7 days. The first week deserves a small, warm result.

**Do**
- Pure `firstWeek(entries: List<MoodEntry>): FirstWeek?` in `InsightsModel.kt`. It uses the **first 7 saved days by date**
  (they need not be consecutive): 7 orb points, the most frequent `Shade` with its count, and the most used tag if it
  appears at least twice. On a tie between shades, name none and say "Každý den trochu jiný".
- Show it at the top of `InsightsScreen` while the total is 7–13 saved days and the card is not dismissed. People who
  already have more never see it. Read the entries from the start, not from the 30-day range.
- Content: title, seven `MoodThumb`s in date order, one sentence on the most frequent shade, one on the tag, the companion
  in its current growth stage, a close button.
- Show the tab dot from T39 on Vzorce from the 7th saved day until the tab is opened.
- Store "seen" and "dismissed" with keys in `DELETE_ALL_PREF_KEYS`.
- **Not in this ticket:** sharing the week as a picture. `RecapDialog` is built around a month; reuse would need a
  separate decision.

| Key | CS | SK | EN |
|---|---|---|---|
| `week_title` | Tvůj první týden | Tvoj prvý týždeň | Your first week |
| `week_shade` | Nejčastěji: %1$s (%2$d ze 7 dnů). | Najčastejšie: %1$s (%2$d zo 7 dní). | Most often: %1$s (%2$d of 7 days). |
| `week_mixed` | Každý den trochu jiný. | Každý deň trochu iný. | Every day a little different. |
| `week_tag` | Často u toho bylo: %1$s. | Často pri tom bolo: %1$s. | Often alongside: %1$s. |

**Done when** `FirstWeekTest` covers: 6, 7, 13 and 14 days, gaps between days, a tie, a tag used once and twice, unsorted
input. TalkBack reads the seven orbs as dates with shades, not as seven unnamed images.

## T41 – Month-end card and notification

**Why:** the month constellation is the best thing to share, and nothing tells people it is ready.

**Do**
- **The card works without notifications.** `Suggestion.MONTH` is returned in the first `MONTH_CARD_DAYS = 7` days of a
  month if the previous month has at least `MONTH_MIN_DAYS = 5` saved days and was not dismissed. "Ukázat" switches
  Kalendář to that month and opens the existing `RecapDialog`; opening or dismissing it counts as seen (store the
  `yyyy-MM`).
- **Notification:** on the 1st at `MONTH_NOTIF_HOUR = 10`, one inexact alarm. Follow `WidgetMidnight` and
  `ReminderScheduler`: explicit non-exported receiver, `goAsync()`, request code `7003`, notification id `2`, and the next
  month is always scheduled in `finally`.
  - Pure `nextMonthStart(now, hour)` and `monthOutcome(enabled, savedDays, now)`. Post only on the 1st, between 10:00
    and 20:00, with at least 5 saved days in the previous month.
  - If the phone was off all day, skip it silently; the card is still there.
  - Set the alarm again in `TimeChangeReceiver` and at app start.
- `ReminderCard` gets a second switch, "Měsíc na obloze". It is **on by default only while the daily reminder is on**;
  once the user touches it, their choice counts. Reuse the existing permission flow and never ask for the permission
  automatically.
- Give it its own channel, `monthly_sky`, and extend `Notifier.renameChannel` to both channels. The lock screen shows
  only `notif_public_text`.
- A tap resumes the app with `openAppPendingIntent` and a **new request code**. Do not add extras or deep links: that
  intent deliberately does not reach a running activity (T32). The dot on Kalendář shows the way.
- Add its preference keys to `ReminderPrefs.KEYS`. `cancelReminder()` in `deleteAllData` must also cancel this alarm and
  clear its notification.

| Key | CS | SK | EN |
|---|---|---|---|
| `month_ready` | Tvůj měsíc na obloze je hotový. | Tvoj mesiac na oblohe je hotový. | Your month in the sky is ready. |
| `month_show` | Ukázat | Ukázať | Show me |
| `month_notif_label` | Měsíc na obloze | Mesiac na oblohe | Month in the sky |
| `month_notif_desc` | Jednou měsíčně, když je hotové tvoje souhvězdí. | Raz mesačne, keď je hotové tvoje súhvezdie. | Once a month, when your constellation is ready. |

**Done when**
- Tests cover: December to January, a daylight-saving change, 4 and 5 saved days, 09:59 / 10:00 / 20:01, the 2nd of the
  month, and the switch default with the reminder on and off.
- The daily reminder still behaves as before (`ReminderFireTest`).

## T42 – Widget suggestion

**Why:** the widget is the gentlest daily nudge the app has, and most people never find it.

**Do**
- `Suggestion.WIDGET`: at least `WIDGET_MIN_DAYS = 3` saved days, `MoodWidget.placed()` is false, the launcher supports
  pinning (`AppWidgetManager.isRequestPinAppWidgetSupported`), and it was never offered before. Offer it **once**; both
  buttons end it for good. The key goes in `DELETE_ALL_PREF_KEYS`.
- "Přidat" calls `requestPinAppWidget` with `MoodWidgetProvider`. Wrap it: some launchers return false or throw. In that
  case show a short text on how to add a widget by hand (long-press the home screen, then Widgets).
- Profil gets a permanent row "Přidat widget na plochu" in the privacy card, next to the calm-face switch, for people who
  said no. Hide it when pinning is not supported.
- The card says that the widget shows today's face and that Profil has a calm face for more privacy.

| Key | CS | SK | EN |
|---|---|---|---|
| `suggest_widget` | %1$s může bydlet i na tvé ploše. Ukazuje dnešní tvář; klidnou si zapneš v Profilu. | %1$s môže bývať aj na tvojej ploche. Ukazuje dnešnú tvár; pokojnú si zapneš v Profile. | %1$s can live on your home screen too. It shows today's face; you can choose a calm one in Profile. |
| `widget_add` | Přidat widget na plochu | Pridať widget na plochu | Add the widget to the home screen |
| `widget_add_manual` | Podrž prst na ploše telefonu a vyber Widgety, potom Nálada. | Podrž prst na ploche telefónu a vyber Widgety, potom Nálada. | Touch and hold your home screen, choose Widgets, then Nálada. |

`%1$s` is the companion's name. Users can rename it, so keep it in the nominative.

**Done when** tests cover the rule and the order MONTH, BACKUP, WIDGET. On a device: the system dialog opens, the widget
appears with the right face, and the midnight refresh is scheduled (`onEnabled`).

## End of phase A

Run the full CI command and the release build, then a smoke test on a device: update from 1.8.0 over existing data, save a
day, lock and unlock, back up, restore, delete everything. Open the pull request, list everything NOT checked, and
**stop for the founder**.

---

# Phase B – more value

## T43 – Vzorce v2: shades, intensity, 90 days

**Why:** Dnes speaks in 12 shades and 3 intensities, while Vzorce only counts 6 moods over 30 days.

**Do**
- Add a selector, 30 days (default) or 90 days, saved with `rememberSaveable`. It applies to everything below "This week".
- **Most frequent shades:** the top 3 by `Shade.of(entry.point())` with "x of y days". Put the counting in one function
  that `monthRecap` uses too, so the two never disagree.
- **Intensity:** three plain bars (mírná, střední, silná) with day counts. No average, no arrow, no trend sentence.
- **Weeks:** one column per calendar week (5 or 13). Each column is the average of `MoodBlend.weights` over that week's
  saved days. A week without entries is an empty track, never a zero. Reuse the look of `DayBar`, and label the start of
  each month.
- `weekdayPattern` and `triggerPattern` keep working on the 6 moods and use the selected range. Twelve shades would almost
  never reach `minShare`. Do not lower the thresholds.
- Keep the 7-day minimum and the crisis card. With fewer than 7 days in the range, show the existing empty state with
  "Ještě %d dní do prvních vzorců" as a plural.
- Bars must not rely on colour alone: names and numbers are always visible, and TalkBack reads each week as one sentence.
- Compute off the main thread, or once per change of data and range, not on every recomposition.

**Done when**
- Tests cover: range edges (day 30, day 90), ties, MIXED, empty weeks, a year change, all entries in one week.
- `monthRecap` results are unchanged (`RecapModelTest`).
- No new string compares periods or judges them.

## T44 – A line to yourself

**Why:** on a good day the user writes one sentence; on a hard day Klíček can offer it back. Personal, offline, and in the
app's own tone.

**Data (database v3)**
- New entity `SelfNote(id: String PK, text: String, createdAt: Long)` in table `self_notes`; the id is a random UUID.
- `DB_VERSION = 3`, `MIGRATION_2_3` creates the table, added to `ALL_MIGRATIONS`; export the schema. Keep the v1 test
  and add one from v2 that proves entries, notes and tags are unchanged.
- `SELF_NOTE_MAX = 200` characters, `SELF_NOTES_MAX = 20` lines.

**Do**
- **Writing:** on `ForYouPage`, when today's shade is JOY, CALM or JOY_CALM, a card below the 60-second tool: "Napiš si
  větu pro těžší den." It opens a small sheet with one field inside `NoKeyboardLearning`. Once 20 lines exist, do not
  show the card.
- **Reading:** on `ForYouPage`, when today's shade is in `DIFFICULT_SHADES` and a line exists: "Máš tu vzkaz od sebe."
  The text appears **only after a tap**, with the date it was written; an old line can hurt, so opening it is a choice.
  Below it: "Jiný vzkaz" (if there is more than one) and "Smazat" with a confirmation.
- The crisis card must not move further down because of this. Place the new card **below** the crisis card on hard days.
- Pure `pickSelfNote(notes, date, skip)`: the same line all day, another one the next day where possible.
- **Managing:** Profil gets "Vzkazy pro sebe": list, edit, delete with confirmation.
- Never show a line on the widget, in a notification, on the shared month picture or in the CSV. The app never writes,
  suggests or changes a line.
- **Backup:** an optional array `selfNotes` in the JSON. `BACKUP_FORMAT` stays 1, because the file's own rule allows new
  optional fields and older apps ignore them. Import adds lines with unknown ids, never deletes or overwrites, trims to
  the limits, skips malformed ones and caps `createdAt` at now. Old backups without the array must still restore. Write
  lines and entries in the same transaction.
- **Delete all:** `deleteEntries()` in `deleteAllData` clears this table too, in one transaction.
- **Texts to update:** `backup_desc`, `delete_all_body`, and `privacy_promise` if needed. List old and new wording in the
  README for the founder's approval, as in T12.

| Key | CS | SK | EN |
|---|---|---|---|
| `selfnote_title` | Vzkazy pro sebe | Odkazy pre seba | Lines to yourself |
| `selfnote_write` | Napiš si větu pro těžší den. | Napíš si vetu pre ťažší deň. | Write yourself a line for a harder day. |
| `selfnote_waiting` | Máš tu vzkaz od sebe. | Máš tu odkaz od seba. | There's a line here from you. |
| `selfnote_open` | Přečíst | Prečítať | Read it |
| `selfnote_other` | Jiný vzkaz | Iný odkaz | Another one |
| `selfnote_written` | Napsáno %1$s | Napísané %1$s | Written on %1$s |

**Done when**
- Tests cover: migration from v1 and v2; a backup round trip; an old file; a malformed line; importing the same file twice
  without duplicates; `pickSelfNote` with 0, 1 and 3 lines; delete all.
- Everything works with the app lock from T38 on.

## T45 – Your own tags

**Why:** eight fixed tags do not fit everyone. Students would add "zkoušky" or "kolej".

**Data (database v4)**
- New table `custom_tags(id TEXT PK, label TEXT, hidden INTEGER, createdAt INTEGER)`; the id is 8 random lowercase letters
  or digits.
- New column on `mood_entries`: `customTags TEXT NOT NULL DEFAULT ''`, comma-separated ids in a fixed order.
- **Do not put custom ids into the `triggers` column.** `parseTriggers` drops unknown names, so the next save would delete
  them silently.
- `DB_VERSION = 4`, `MIGRATION_3_4`, exported schema, migration tests from v1, v2 and v3.
- `CUSTOM_TAGS_MAX = 12`, `TAG_LABEL_MAX = 24`. Trim labels; refuse blanks and duplicates, ignoring case and including the
  built-in labels in the current language.

**The main risk is losing tags in existing code.** Every place that builds or compares a `MoodEntry` must carry the new
field:
- `saveToday`, `saveDay`, `updateTodayDetails`, and `MoodDao.updateDetails`;
- `HomeScreen`: the draft state, LOAD and RESET, `detailCount`, and `onAddToNote`;
- `DayEditorDialog`, its `onSave`, `dayEditChanged`, and `detailsChanged`;
- `encodeBackup`, `parseEntry`, the CSV, and the debug sample data.

Do not rely on the default value in these places: pass `customTags` explicitly.

**Do**
- `DetailsSheet` shows built-in chips, then custom ones, then "+ Vlastní" while there is room. A new tag is created and
  selected at once. The sheet only adds tags.
- Profil › "Vlastní štítky" renames, hides, shows and deletes. Keep this out of the sheet: deleting changes saved days, and
  T31 would then reload Dnes and drop an unsaved orb.
  - Hide: the tag is no longer offered, and past days keep it. If a hidden tag is on the day being edited, still show it.
  - Delete: a confirmation says on how many days it is used. One transaction removes the tag and its id from all days and
    updates their `updatedAt`, so restoring an older backup does not bring it back onto those days.
  - Before saving a draft, drop ids that no longer exist.
- Show custom tags wherever built-in ones appear: Kalendář, the CSV and Vzorce. On Obloha's star card change **only** the
  tag line (allowed exception to the scope freeze).
- `triggerPattern` and `firstWeek` accept both kinds with the same thresholds and a fixed order for ties.
- **Backup:** an optional `customTags` list at the top level and an optional field per entry; `BACKUP_FORMAT` stays 1. On
  import: accept only ids of the exact format; for a known id keep the phone's label; for a new id whose label already
  exists here, map it to the local tag; drop unknown ids from entries. Above the limit of 12, import the tag as hidden
  instead of losing it.
- `delete all` clears the table. Update `backup_desc` and `delete_all_body` if the wording no longer fits.
- The shared month picture never contains tags; that stays.

| Key | CS | SK | EN |
|---|---|---|---|
| `tag_add` | + Vlastní | + Vlastný | + Your own |
| `tag_hint` | Třeba zkoušky nebo kolej | Napríklad skúšky alebo internát | For example exams or dorm |
| `tag_manage` | Vlastní štítky | Vlastné štítky | Your own tags |
| `tag_hide` | Skrýt | Skryť | Hide |
| `tag_exists` | Takový štítek už máš. | Taký štítok už máš. | You already have this tag. |

The delete confirmation is a plural in all three languages, for example EN "It's on %d days. It will be removed from them."

**Done when**
- Tests cover: all migrations; parsing and fixed order; a save through **each** path listed above keeps custom tags; rename;
  hide; delete across several days; backup round trip, old file, label mapping, bad ids, the limit; the CSV with `;` and a
  leading `=` in a label.
- On a device: add a tag on Dnes, save, edit the same day in Kalendář, restart the app, and the tag is still there.

## T46 – Dark theme

**Why:** the usual check-in is at 20:00, and a white screen is harsh in the evening.

**Do**
- New `Theme.kt`: `NaladaColors` with named roles (ink, muted, accent, card, chip, chipText, track, hairline, disabled,
  danger, gradient and so on), a light and a dark set, `LocalNaladaColors`, and `NaladaTheme`, which also gives
  `MaterialTheme` a matching `ColorScheme` for dialogs, menus, the time picker and text fields.
- **The light theme must look exactly as it does now.** Move the existing values first, compare, then add the dark set.
- To keep call sites unchanged, turn `Ink`, `Muted`, `Indigo` and `AppGradient` into
  `val Ink: Color @Composable @ReadOnlyComposable get() = LocalNaladaColors.current.ink`. The compiler then shows every
  non-composable use; pass the colour in there.
- Replace `Color.White` and hard-coded hex values on screens with roles (about 40 uses of `Color.White`, plus private
  constants such as `SAVE_DISABLED_BG`, `Track` and `Hairline`). White text on Indigo may need its own `onAccent` role.
- **Stay as they are:** `Mood` colours, `Mascot.kt` drawing, Obloha, and the shared month picture. Check that the orb's
  glow and the mascot's outline are visible on the dark background; if not, stop and ask instead of changing the drawing.
- Profil: "Vzhled" with Podle telefonu (default), Světlý, Tmavý. The setting stays on "Smazat všechna data".
- System bars: light icons when the theme is dark **or** Obloha is open (`setSystemBars`).
- Splash and window background: `values-night/colors.xml`. On API 31+ also call `UiModeManager.setApplicationNightMode`, so
  the splash follows the in-app choice. Below that, a brief mismatch is acceptable; note it.
- Widget: move the text colours to resources and add night versions of them and of `widget_background`. The widget follows
  the phone.
- Extend `ci/check.sh`: fail on new `Color.White` or `Color(0x` in `app/src/main` outside an explicit allow-list (`Theme.kt`
  and the files named above).

| Key | CS | SK | EN |
|---|---|---|---|
| `theme_title` | Vzhled | Vzhľad | Appearance |
| `theme_system` | Podle telefonu | Podľa telefónu | Same as phone |
| `theme_light` | Světlý | Svetlý | Light |
| `theme_dark` | Tmavý | Tmavý | Dark |

**Done when**
- `ThemeContrastTest` checks every text and background pair in both sets: at least 4.5:1 for text, 3:1 for icons and
  controls.
- Every screen was looked at in both themes: language setup, onboarding, Dnes with a disabled and an active Save,
  "Chvilka pro tebe", a tool, Kalendář with the editor, Vzorce, Obloha, Profil, all dialogs and sheets, the lock screen, and
  the widget. List any not checked.
- Switching the theme keeps an unsaved orb and an open sheet.

## End of phase B

- Full CI, then an update test over real data from 1.8.0 **and** from the phase A build: day count, notes and tags must be
  identical before and after.
- Restore a backup made with 1.8.0.
- Update `CLAUDE.md` (database version, number of tests, theme rule) and the README's "Next steps".
- Open the pull request and stop.

---

# For the founder

Defaults chosen here. Say so before the ticket starts if you want something else.

| Ticket | Default | Alternative |
|---|---|---|
| T38 | Uses the phone's own lock | A separate Nálada PIN: keeps out people who know the phone's PIN, but a forgotten PIN needs a recovery plan |
| T38 | Locks after 1 minute away | At once, or after 5 minutes |
| T41 | Month notification is on only if the daily reminder is on | Off for everyone until switched on |
| T46 | Dark theme follows the phone | Light until switched on |

Yours to do: approve the changed privacy, backup and delete texts (T44, T45), have the Slovak and English proofread, verify
the helplines again before the release, and update the store texts. No new data is collected or shared, so the Data
safety answers should not change; check them once more before the upload.
