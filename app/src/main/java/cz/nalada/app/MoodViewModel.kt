package cz.nalada.app

import android.app.Application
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

class MoodViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = NaladaDb.get(app).moods()

    private val _todayDate = MutableStateFlow(LocalDate.now())

    /** The current date. Updates itself at midnight and whenever the app returns to the foreground. */
    val todayDate: StateFlow<LocalDate> = _todayDate.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val today: StateFlow<MoodEntry?> = _todayDate
        .flatMapLatest { dao.observeDay(it.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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

    fun saveToday(p: OrbPoint, note: String, triggers: String) {
        viewModelScope.launch {
            // The date is read when the user saves, never cached, so a save after midnight can't touch yesterday.
            val date = LocalDate.now().toString()
            dao.upsert(MoodEntry(date, p.x, p.y, System.currentTimeMillis(), note.trim(), triggers))
            MoodWidget.update(getApplication())
        }
    }

    /**
     * Stores today's note and tags right away, without touching the saved orb. Does nothing if today is not saved
     * yet (the details then wait in the draft for Save). Like [saveToday], the date is read at the moment of the call.
     */
    fun updateTodayDetails(note: String, triggers: String) {
        viewModelScope.launch {
            dao.updateDetails(LocalDate.now().toString(), note.trim(), triggers)
        }
    }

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

    /** Every saved entry, oldest first (the night sky). */
    val all: Flow<List<MoodEntry>> = dao.observeAll()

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
                dao.upsert(MoodEntry(date.toString(), p.x, p.y, System.currentTimeMillis(), "", triggers))
            }
        }
    }
}
