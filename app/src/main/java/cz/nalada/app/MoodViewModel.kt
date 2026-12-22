package cz.nalada.app

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import android.app.Application
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

/** What an import would do, shown to the user before anything is written. */
data class ImportPreview(val backup: Backup, val skipped: Int, val plan: MergePlan)

/** One-off results of a backup action, shown once by the Záloha card and then cleared. */
sealed interface BackupNotice {
    data class Error(val error: BackupError) : BackupNotice
    data object SaveFailed : BackupNotice
    data object BackupSaved : BackupNotice
    data object CsvSaved : BackupNotice
    data class Imported(val days: Int) : BackupNotice
    data object DataDeleted : BackupNotice
}

/** How many of Dnes's own write timestamps [MoodViewModel.isOwnWrite] remembers. */
private const val OWN_WRITES_KEPT = 16

class MoodViewModel(app: Application) : AndroidViewModel(app) {
    private val db = NaladaDb.get(app)
    private val dao = db.moods()
    private val notesDao = db.selfNotes()
    private val tagsDao = db.customTags()

    private val _todayDate = MutableStateFlow(LocalDate.now())

    /** The current date. Updates itself at midnight and whenever the app returns to the foreground. */
    val todayDate: StateFlow<LocalDate> = _todayDate.asStateFlow()

    /** Today's entry, or [TodayState.Loading] until the database has answered (T31: loading is not "no entry"). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val today: StateFlow<TodayState> = _todayDate
        .flatMapLatest { d -> dao.observeDay(d.toString()).map { TodayState.Loaded(d, it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayState.Loading)

    /**
     * `updatedAt` values written by Dnes itself, so it can tell its own save coming back from a change made elsewhere
     * (an import, a delete). Only the last few are needed; they live as long as the ViewModel, which is enough because
     * a write that comes back after process death has already been seen.
     */
    private val ownWrites = ArrayDeque<Long>()

    private fun newOwnWrite(): Long = synchronized(ownWrites) {
        // strictly increasing, so two quick writes never share a timestamp
        val at = maxOf(System.currentTimeMillis(), (ownWrites.lastOrNull() ?: 0L) + 1)
        ownWrites.addLast(at)
        while (ownWrites.size > OWN_WRITES_KEPT) ownWrites.removeFirst()
        at
    }

    fun isOwnWrite(updatedAt: Long): Boolean = synchronized(ownWrites) { updatedAt in ownWrites }

    /**
     * App lock (T38). Kept here so it survives rotation and a language change; a new process gets a new view model,
     * which [checkLock] always locks. [leftAt] is set in onStop (elapsedRealtime), [lockPrompting] while the system's
     * lock screen is up, so going to it never counts as time away.
     */
    var locked by mutableStateOf(false)
        private set

    /** Profil › Vzhled (T46). Read once; changed only here, so every screen follows at once. */
    var themeMode by mutableStateOf(ThemePrefs.mode(app))
        private set

    fun chooseTheme(mode: ThemeMode) {
        ThemePrefs.setMode(getApplication(), mode)
        themeMode = mode
    }
    var lockPrompting = false
    private var leftAt: Long? = null
    private var lockChecked = false

    fun leftApp(now: Long) {
        if (!lockPrompting) leftAt = now
    }

    /** From onStart. The first call in a process treats it as fresh; after that only a recorded trip away counts. */
    fun checkLock(enabled: Boolean, deviceSecure: Boolean, now: Long) {
        if (lockPrompting) return
        if (!deviceSecure || !enabled) {
            locked = false // the phone's lock was removed, or the switch is off: never lock anyone out
        } else if (!lockChecked) {
            if (shouldLock(enabled, deviceSecure, null, now)) locked = true
        } else {
            leftAt?.let { if (shouldLock(enabled, deviceSecure, it, now)) locked = true }
        }
        lockChecked = true
        leftAt = null
    }

    fun unlock() {
        locked = false
    }

    init {
        viewModelScope.launch {
            while (true) {
                val zone = ZoneId.systemDefault()
                val now = ZonedDateTime.now(zone)
                val midnight = now.toLocalDate().plusDays(1).atStartOfDay(zone)
                delay(Duration.between(now, midnight).toMillis() + 1_000)
                refreshToday()
            }
        }
    }

    /** Also called from the Activity's onResume: a coroutine delay does not count time the phone spent asleep. */
    fun refreshToday() {
        _todayDate.value = LocalDate.now()
    }

    fun saveToday(p: OrbPoint, note: String, triggers: String, customTags: String) {
        val at = newOwnWrite()
        viewModelScope.launch {
            // The date is read when the user saves, never cached, so a save after midnight can't touch yesterday.
            val date = LocalDate.now().toString()
            db.saveEntry(MoodEntry(date, p.x, p.y, at, note.trim(), triggers, customTags = customTags), creatingTags.toSet())
            Notifier.clear(getApplication()) // today is answered; the evening reminder has nothing left to ask (T32)
            MoodWidget.update(getApplication())
        }
    }

    /**
     * Saves a past day filled in or edited from Kalendář (T11). The UI only offers days inside the edit window
     * ([isEditableDay]); a future date is refused here as well, so nothing can be recorded ahead of time.
     */
    fun saveDay(date: LocalDate, p: OrbPoint, note: String, triggers: String, customTags: String) {
        viewModelScope.launch {
            if (date.isAfter(LocalDate.now())) return@launch
            db.saveEntry(
                MoodEntry(date.toString(), p.x, p.y, System.currentTimeMillis(), note.trim(), triggers, customTags = customTags),
                creatingTags.toSet(),
            )
            if (date == LocalDate.now()) Notifier.clear(getApplication())
            MoodWidget.update(getApplication())
        }
    }

    /**
     * Stores the note and tags of the saved day [date] right away, without touching the saved orb. Does nothing if that
     * day is not saved (the details then wait in the draft for Save). [date] is the day the user was editing, so a
     * sheet closed just after midnight still updates the day it was opened for (T31).
     */
    fun updateTodayDetails(date: LocalDate, note: String, triggers: String, customTags: String) {
        val at = newOwnWrite()
        viewModelScope.launch {
            db.saveDetails(date.toString(), note.trim(), triggers, customTags, at, creatingTags.toSet())
        }
    }

    // ---- Tags of your own (T45). The details sheet only creates them; Profil renames, hides and deletes. ----

    val customTags: StateFlow<List<CustomTag>> = tagsDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Ids created a moment ago whose insert may not be committed yet, so a quick save does not drop them. */
    private val creatingTags = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    sealed interface NewTag {
        data class Created(val id: String) : NewTag
        data class Refused(val why: TagCheck) : NewTag
    }

    /** Creates a tag at once (the sheet selects it). [builtIn]: built-in labels in the current language. */
    fun createTag(label: String, builtIn: List<String>): NewTag {
        val check = checkTagLabel(label, customTags.value, builtIn)
        if (check !is TagCheck.Ok) return NewTag.Refused(check)
        val tag = CustomTag(newTagId(), check.label, hidden = false, createdAt = System.currentTimeMillis())
        creatingTags += tag.id
        viewModelScope.launch {
            withContext(NonCancellable) { tagsDao.upsert(tag) }
            creatingTags -= tag.id
        }
        return NewTag.Created(tag.id)
    }

    fun renameTag(id: String, label: String, builtIn: List<String>): TagCheck {
        val check = checkTagLabel(label, customTags.value, builtIn, renaming = id)
        if (check is TagCheck.Ok) viewModelScope.launch { tagsDao.rename(id, check.label) }
        return check
    }

    /** Showing a hidden tag again is refused while [CUSTOM_TAGS_MAX] are visible. */
    fun setTagHidden(id: String, hidden: Boolean) {
        if (!hidden && !hasRoomForTag(customTags.value)) return
        viewModelScope.launch { tagsDao.setHidden(id, hidden) }
    }

    /** Behind a confirmation in Profil: the tag goes, and so does its id on every day (one transaction). */
    fun deleteTag(id: String) {
        viewModelScope.launch {
            withContext(NonCancellable) { db.deleteCustomTag(id, System.currentTimeMillis()) }
            MoodWidget.update(getApplication())
        }
    }

    // ---- Backup (T9): export and import through files the user picks; the app itself sends nothing ----

    private val _pendingImport = MutableStateFlow<ImportPreview?>(null)
    /** A read and checked backup waiting for the user's confirmation (kept here so it survives rotation). */
    val pendingImport: StateFlow<ImportPreview?> = _pendingImport.asStateFlow()

    private val _backupNotice = MutableStateFlow<BackupNotice?>(null)
    val backupNotice: StateFlow<BackupNotice?> = _backupNotice.asStateFlow()

    fun clearBackupNotice() { _backupNotice.value = null }

    /**
     * Writes [text] to the file the user picked. Mode "wt" truncates: with plain "w" some providers keep the old bytes
     * after the end when a longer file is overwritten, leaving junk rows in a CSV (T21). A provider that does not know
     * "wt" throws IllegalArgumentException (or FileNotFoundException); then "w" is used.
     */
    private suspend fun writeTo(uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
        val resolver = getApplication<Application>().contentResolver
        val bytes = text.toByteArray(Charsets.UTF_8)
        fun write(mode: String): Boolean = resolver.openOutputStream(uri, mode)?.use { it.write(bytes) } != null
        runCatching { write("wt") }.recoverCatching { write("w") }.getOrDefault(false)
    }

    /** Reads at most [BACKUP_MAX_BYTES]; null if the file can't be read or is larger. */
    private suspend fun readFrom(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > BACKUP_MAX_BYTES) return@runCatching null
                }
                out.toString(Charsets.UTF_8.name())
            }
        }.getOrNull()
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val entries = dao.getAll()
            val notes = notesDao.getAll() // lines to yourself go into the backup too (T44)
            val tags = tagsDao.getAll() // and tags of your own (T45)
            val companion = CompanionPrefs.stored(getApplication())
            // off the main thread: years of notes make a big string (T21)
            val text = withContext(Dispatchers.Default) { encodeBackup(entries, companion, ZonedDateTime.now(), notes, tags) }
            val ok = writeTo(uri, text)
            // Only a file that was really written counts as a backup: not a cancel, a failure or a CSV (T39).
            if (ok) {
                BackupPrefs.setLastAt(getApplication(), System.currentTimeMillis())
                tipsChanged()
            }
            _backupNotice.value = if (ok) BackupNotice.BackupSaved else BackupNotice.SaveFailed
        }
    }

    fun exportCsv(uri: Uri, labels: CsvLabels) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.Default) { encodeCsv(dao.getAll(), labels, tagsDao.getAll()) }
            _backupNotice.value = if (writeTo(uri, text)) BackupNotice.CsvSaved else BackupNotice.SaveFailed
        }
    }

    /** Reads and checks a file, then waits in [pendingImport] for confirmation. Nothing is written yet. */
    fun previewImport(uri: Uri) {
        viewModelScope.launch {
            val text = readFrom(uri) ?: run { _backupNotice.value = BackupNotice.Error(BackupError.UNREADABLE); return@launch }
            when (val r = withContext(Dispatchers.Default) { parseBackup(text) }) {
                is BackupParse.Failed -> _backupNotice.value = BackupNotice.Error(r.error)
                is BackupParse.Ok -> {
                    val plan = planMerge(dao.getAll().associateBy { it.date }, r.backup.entries)
                    _pendingImport.value = ImportPreview(r.backup, r.skipped, plan)
                }
            }
        }
    }

    fun cancelImport() { _pendingImport.value = null }

    /**
     * Writes the confirmed import: new days, and days whose backup version is newer. Never deletes. The merge is planned
     * again inside the transaction, so a day saved since the preview is still compared fairly.
     */
    fun confirmImport() {
        val preview = _pendingImport.value ?: return
        _pendingImport.value = null
        viewModelScope.launch {
            // T19: runs to the end even if the screen is closed halfway, so the user's "Obnovit" is never half done
            // (the entries are one transaction either way; this also covers the companion and the notice).
            withContext(NonCancellable) {
                // days, tags of your own and lines to yourself in one transaction (T44, T45)
                val written = db.importBackup(preview.backup)
                val ctx = getApplication<Application>()
                val c = companionToApply(CompanionPrefs.stored(ctx), preview.backup.companion)
                c.name?.let { CompanionPrefs.setName(ctx, it) }
                c.accessory?.let { CompanionPrefs.setAccessory(ctx, Accessory.parse(it)) }
                reloadCompanion()
                MoodWidget.update(ctx)
                _backupNotice.value = BackupNotice.Imported(written)
            }
        }
    }

    // ---- Deleting (T10): always behind a confirmation dialog in the UI ----

    /** Deletes one saved day; the companion count, sky and widget follow from the database. */
    fun deleteDay(date: String) {
        viewModelScope.launch {
            dao.delete(date)
            MoodWidget.update(getApplication())
        }
    }

    /**
     * "Smazat všechna data": every entry, the companion's name and accessory, and the reminder (settings and the
     * scheduled alarm). Language, onboarding and the privacy switch stay (see [DELETE_ALL_PREF_KEYS]).
     */
    fun deleteAllData() {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            runDeleteAll(object : DeleteAllSteps {
                override suspend fun cancelReminder() {
                    ReminderScheduler.cancel(ctx)
                    Notifier.clear(ctx)
                    MonthSkyScheduler.cancel(ctx) // the month notification (T41) acts on the user's behalf too
                    MonthNotifier.clear(ctx)
                }
                override suspend fun clearPrefs() = clearUserPrefs(ctx)
                override suspend fun clearShareCache() {
                    withContext(Dispatchers.IO) { deleteShareFiles(shareCacheDir(ctx), System.currentTimeMillis(), 0) }
                }
                // the days and the lines to yourself go together, in one transaction (T44)
                override suspend fun deleteEntries() = db.deleteUserData()
                override suspend fun reloadCompanion() = this@MoodViewModel.reloadCompanion()
                override suspend fun updateWidget() = MoodWidget.update(ctx)
            })
            _dataResets.value += 1
            _backupNotice.value = BackupNotice.DataDeleted
        }
    }

    private val _dataResets = MutableStateFlow(0)
    /** Goes up by one after every "Smazat všechna data", so cards that read settings directly read them again (T19). */
    val dataResets: StateFlow<Int> = _dataResets.asStateFlow()

    // ---- The companion: grows with every saved day, wears an unlocked accessory ----

    /** How many days have been saved in total (not a streak). */
    val dayCount: StateFlow<Int> = dao.observeCount().stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _companion = MutableStateFlow(CompanionPrefs.load(app))
    val companion: StateFlow<CompanionSettings> = _companion.asStateFlow()

    val look: StateFlow<MascotLook> = combine(dayCount, _companion) { days, c -> MascotLook.of(days, c.accessory) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, MascotLook.Default)

    /** Re-reads the companion settings (the default name follows the in-app language). */
    fun reloadCompanion() {
        _companion.value = CompanionPrefs.load(getApplication())
    }

    fun setCompanionName(name: String) {
        CompanionPrefs.setName(getApplication(), name)
        reloadCompanion()
        viewModelScope.launch { MoodWidget.update(getApplication()) }
    }

    fun setAccessory(a: Accessory) {
        CompanionPrefs.setAccessory(getApplication(), a)
        reloadCompanion()
        viewModelScope.launch { MoodWidget.update(getApplication()) }
    }

    // ---- Lines to yourself (T44). Written, changed and deleted only by the user. ----

    val selfNotes: StateFlow<List<SelfNote>> = notesDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Adds a line; refused (false) when it is blank or [SELF_NOTES_MAX] lines already exist. */
    fun addSelfNote(text: String) {
        val clean = cleanSelfNote(text) ?: return
        viewModelScope.launch {
            withContext(NonCancellable) {
                db.withTransaction {
                    if (notesDao.getAll().size < SELF_NOTES_MAX) {
                        notesDao.upsert(SelfNote(java.util.UUID.randomUUID().toString(), clean, System.currentTimeMillis()))
                    }
                }
            }
        }
    }

    /** New text for a line; it keeps its id and date. Blank text is ignored (deleting is its own, confirmed action). */
    fun editSelfNote(note: SelfNote, text: String) {
        val clean = cleanSelfNote(text) ?: return
        viewModelScope.launch { notesDao.upsert(note.copy(text = clean)) }
    }

    fun deleteSelfNote(id: String) {
        viewModelScope.launch { notesDao.delete(id) }
    }

    /** Every saved entry, oldest first (the night sky). */
    val all: Flow<List<MoodEntry>> = dao.observeAll()

    // ---- Suggestions (T39): one quiet card at a time, and the tab dot that points to it ----

    private val _tipsTick = MutableStateFlow(0)

    /** Settings the suggestions read have changed (a backup, a snooze, a tab opened): compute them again. */
    private fun tipsChanged() {
        _tipsTick.value += 1
    }

    val allEntries: StateFlow<List<MoodEntry>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val suggestionState: StateFlow<SuggestionState?> =
        combine(allEntries, _todayDate, _tipsTick, _dataResets) { entries, today, _, _ ->
            val ctx = getApplication<Application>()
            SuggestionState(
                today = today,
                zone = ZoneId.systemDefault(),
                savedDays = entries.size,
                todayShade = entries.lastOrNull { it.date == today.toString() }?.let { Shade.of(it.point()) },
                lastBackupAt = BackupPrefs.lastAt(ctx),
                lastChangeAt = entries.maxOfOrNull { it.updatedAt },
                backupSnoozedUntil = BackupPrefs.snoozedUntil(ctx),
                backupOff = BackupPrefs.off(ctx),
                previousMonthDays = daysIn(YearMonth.from(today).minusMonths(1), entries.map { it.date }),
                monthSeen = MonthSkyPrefs.seen(ctx),
                widgetPlaced = MoodWidget.placed(ctx),
                widgetPinSupported = MoodWidget.pinSupported(ctx),
                widgetOfferDone = WidgetOfferPrefs.done(ctx),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The card for the top of Kalendář, or null. */
    val suggestion: StateFlow<Suggestion?> = suggestionState
        .map { s -> s?.let(::nextSuggestion) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The Indigo dot on the Kalendář tab: a suggestion waits that the tab has not shown yet. */
    val calendarDot: StateFlow<Boolean> = combine(suggestionState, _tipsTick) { s, _ ->
        val sug = s?.let(::nextSuggestion) ?: return@combine false
        TabTips.seen(getApplication(), TabTips.CALENDAR) != suggestionId(sug, s)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Opening Kalendář clears its dot; the card itself stays until it is used or dismissed. */
    fun calendarOpened() {
        val s = suggestionState.value ?: return
        val sug = nextSuggestion(s) ?: return
        TabTips.markSeen(getApplication(), TabTips.CALENDAR, suggestionId(sug, s))
        tipsChanged()
    }

    /** "Teď ne" on the backup card. */
    fun snoozeBackup() {
        BackupPrefs.snooze(getApplication(), LocalDate.now().plusDays(BACKUP_SNOOZE_DAYS))
        tipsChanged()
    }

    /** "Už nepřipomínat" on the card (false), or the switch in the Záloha card. */
    fun setBackupReminder(on: Boolean) {
        BackupPrefs.setOff(getApplication(), !on)
        tipsChanged()
    }

    // ---- "Your first week" on Vzorce (T40) ----

    /** The card shows: 7–13 saved days and not closed. */
    val firstWeekShown: StateFlow<Boolean> = combine(dayCount, _tipsTick, _dataResets) { days, _, _ ->
        firstWeekVisible(days, TabTips.firstWeekClosed(getApplication()))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** The dot on the Vzorce tab: the card shows and Vzorce has not been opened since. */
    val insightsDot: StateFlow<Boolean> = combine(firstWeekShown, _tipsTick) { shown, _ ->
        shown && TabTips.seen(getApplication(), TabTips.INSIGHTS) != TabTips.FIRST_WEEK_ID
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun insightsOpened() {
        if (!firstWeekShown.value) return
        TabTips.markSeen(getApplication(), TabTips.INSIGHTS, TabTips.FIRST_WEEK_ID)
        tipsChanged()
    }

    fun closeFirstWeek() {
        TabTips.closeFirstWeek(getApplication())
        tipsChanged()
    }

    /** "Ukázat" or "Teď ne" on the month card: either way that month's card is done (T41). */
    fun monthCardSeen(month: YearMonth) {
        MonthSkyPrefs.setSeen(getApplication(), month)
        tipsChanged()
    }

    /** Either button on the widget card: it is offered once (T42). */
    fun widgetOfferDone() {
        WidgetOfferPrefs.setDone(getApplication())
        tipsChanged()
    }

    /** From onResume: a widget may have been placed or removed, a day may have changed, while the app was away. */
    fun refreshSuggestions() = tipsChanged()

    fun backupReminderOn(): Boolean = !BackupPrefs.off(getApplication())

    fun lastBackupAt(): Long? = BackupPrefs.lastAt(getApplication())

    fun month(ym: YearMonth): Flow<List<MoodEntry>> = dao.observeMonth(ym.toString())

    fun range(from: LocalDate, to: LocalDate): Flow<List<MoodEntry>> =
        dao.observeRange(from.toString(), to.toString())

    /**
     * Debug builds only: fills past days that have NO entry yet with plausible data
     * (Sundays lean anxious, other days lean calm). Never touches existing entries.
     */
    fun seedSampleData() {
        if (!isDebuggable(getApplication())) return
        viewModelScope.launch {
            val r = Random(42)
            val today = LocalDate.now()
            for (i in 1..29) {
                val date = today.minusDays(i.toLong())
                if (r.nextInt(6) == 0) continue // leave some gaps
                if (dao.getDay(date.toString()) != null) continue // keep real entries
                val mood = when {
                    date.dayOfWeek == DayOfWeek.SUNDAY -> Mood.ANXIOUS
                    r.nextBoolean() -> Mood.CALM
                    else -> Mood.entries[r.nextInt(Mood.entries.size)]
                }
                val p = OrbPoint(
                    mood.ax + (r.nextFloat() - 0.5f) * 0.1f,
                    mood.ay + (r.nextFloat() - 0.5f) * 0.1f,
                ).clampedToCircle()
                val triggers = when (mood) {
                    Mood.ANXIOUS -> serializeTriggers(setOf(Trigger.WORK))
                    Mood.CALM -> if (r.nextInt(10) < 7) serializeTriggers(setOf(Trigger.EXERCISE)) else ""
                    else -> ""
                }
                db.saveEntry(MoodEntry(date.toString(), p.x, p.y, System.currentTimeMillis(), "", triggers, customTags = ""))
            }
        }
    }
}
