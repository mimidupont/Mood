package cz.nalada.app

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/*
 * The user-initiated backup (Nastavení › Záloha). Pure Kotlin + the platform's org.json, no Android types, so the format,
 * the validation and the merge rules are unit-tested (BackupTest). The app never sends this file anywhere: the user picks
 * where it goes through the system file picker.
 *
 * Format 1:
 * {"app":"cz.nalada.app","format":1,"exportedAt":"2027-01-10T20:15:00+01:00",
 *  "companion":{"name":"Klíček","accessory":"SCARF"},
 *  "entries":[{"date":"2027-01-09","x":0.42,"y":0.61,"savedAt":1736450000000,"note":"…","triggers":"SLEEP,WORK"}],
 *  "selfNotes":[{"id":"6f1c…","text":"…","createdAt":1736450000000}],
 *  "customTags":[{"id":"k3x9a0b2","label":"zkoušky","hidden":false,"createdAt":1736450000000}]}
 * An entry may also carry "customTags":"k3x9a0b2,…" (T45), ids from the top-level list. Both are optional.
 * "selfNotes" (T44) is optional: older files have none and still restore; older apps ignore it.
 * "companion.name" is left out while the companion still has its default (language-dependent) name.
 * Never change the meaning of a field: add new optional fields, or bump BACKUP_FORMAT (older apps then refuse the file).
 */

const val BACKUP_APP = "cz.nalada.app"
const val BACKUP_FORMAT = 1

/** Files larger than this are refused before reading (10 years of full notes is well under 3 MB). */
const val BACKUP_MAX_BYTES = 10 * 1024 * 1024

private val EXPORTED_AT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX")

/** The companion as stored: [name] is null while it has the default name; [accessory] is an [Accessory] name. */
data class BackupCompanion(val name: String?, val accessory: String?)

data class Backup(
    val exportedAt: String,
    val companion: BackupCompanion,
    val entries: List<MoodEntry>,
    /** Lines to yourself (T44); empty in files written before v1.9. */
    val selfNotes: List<SelfNote> = emptyList(),
    /** Tags of your own (T45); empty in files written before v1.9. */
    val customTags: List<CustomTag> = emptyList(),
)

enum class BackupError {
    /** Not JSON, not a Nálada backup, or the structure is broken. */
    UNREADABLE,
    /** Written by a newer app version ([BACKUP_FORMAT] is higher than this app knows). */
    FUTURE_FORMAT,
    /** A valid backup, but without a single readable day. */
    NO_ENTRIES,
}

sealed interface BackupParse {
    /** [skipped] = entries that were malformed and left out. */
    data class Ok(val backup: Backup, val skipped: Int) : BackupParse
    data class Failed(val error: BackupError) : BackupParse
}

/**
 * Suggested file names; the user can change them in the file picker. [prefix] comes from strings.xml
 * (`backup_file_prefix`, `csv_file_prefix`), so an English user gets "nalada-backup-…" (T21). Import never looks at the
 * name, so older files with other names still restore.
 */
fun backupFileName(prefix: String, date: LocalDate) = "$prefix-$date.json"

fun csvFileName(prefix: String, date: LocalDate) = "$prefix-$date.csv"

/** Float -> JSON number without float noise (0.42f is written as 0.42, not 0.41999998). */
private fun Float.json(): Double = toString().toDouble()

fun encodeBackup(
    entries: List<MoodEntry>,
    companion: BackupCompanion,
    exportedAt: ZonedDateTime,
    selfNotes: List<SelfNote> = emptyList(),
    customTags: List<CustomTag> = emptyList(),
): String {
    val c = JSONObject()
    companion.name?.takeIf { it.isNotBlank() }?.let { c.put("name", it) }
    c.put("accessory", companion.accessory ?: Accessory.NONE.name)
    val arr = JSONArray()
    entries.sortedBy { it.date }.forEach { e ->
        arr.put(
            JSONObject()
                .put("date", e.date)
                .put("x", e.x.json())
                .put("y", e.y.json())
                .put("savedAt", e.updatedAt)
                .put("note", e.note)
                .put("triggers", e.triggers)
                .apply { if (e.customTags.isNotEmpty()) put("customTags", e.customTags) },
        )
    }
    val root = JSONObject()
        .put("app", BACKUP_APP)
        .put("format", BACKUP_FORMAT)
        .put("exportedAt", exportedAt.format(EXPORTED_AT))
        .put("companion", c)
        .put("entries", arr)
    if (selfNotes.isNotEmpty()) {
        val notes = JSONArray()
        selfNotes.sortedWith(compareBy<SelfNote> { it.createdAt }.thenBy { it.id }).forEach {
            notes.put(JSONObject().put("id", it.id).put("text", it.text).put("createdAt", it.createdAt))
        }
        root.put("selfNotes", notes)
    }
    if (customTags.isNotEmpty()) {
        val tags = JSONArray()
        customTags.sortedWith(CUSTOM_TAG_ORDER).forEach {
            tags.put(JSONObject().put("id", it.id).put("label", it.label).put("hidden", it.hidden).put("createdAt", it.createdAt))
        }
        root.put("customTags", tags)
    }
    return root.toString(1)
}

// Strict readers: the platform org.json and the desktop one used in tests differ in how opt* coerces values
// (e.g. optString of a JSON null is "null" on Android), so types are checked explicitly.
private fun JSONObject.str(key: String): String? = opt(key) as? String
private fun JSONObject.num(key: String): Number? = opt(key) as? Number

/**
 * Reads a backup. Days after [today] are left out and counted as skipped, and `savedAt` is capped at [nowMillis]:
 * a time in the future would otherwise win every later merge against the user's real edits (T21).
 */
fun parseBackup(
    text: String,
    today: LocalDate = LocalDate.now(),
    nowMillis: Long = System.currentTimeMillis(),
): BackupParse {
    val root = try {
        JSONTokener(text.removePrefix("\uFEFF")).nextValue() as? JSONObject
    } catch (e: JSONException) {
        null
    } ?: return BackupParse.Failed(BackupError.UNREADABLE)

    if (root.str("app") != BACKUP_APP) return BackupParse.Failed(BackupError.UNREADABLE)
    val format = root.num("format")?.toDouble() ?: return BackupParse.Failed(BackupError.UNREADABLE)
    if (format > BACKUP_FORMAT) return BackupParse.Failed(BackupError.FUTURE_FORMAT)
    if (format != BACKUP_FORMAT.toDouble()) return BackupParse.Failed(BackupError.UNREADABLE)
    val arr = root.opt("entries") as? JSONArray ?: return BackupParse.Failed(BackupError.UNREADABLE)

    var skipped = 0
    val byDate = LinkedHashMap<String, MoodEntry>()
    for (i in 0 until arr.length()) {
        val e = (arr.opt(i) as? JSONObject)?.let { parseEntry(it, nowMillis) }
        if (e == null || LocalDate.parse(e.date).isAfter(today)) { skipped++; continue }
        val other = byDate[e.date]
        // a hand-edited file may list a day twice: keep the newer one, as the merge does
        if (other == null || e.updatedAt > other.updatedAt) byDate[e.date] = e
    }
    if (byDate.isEmpty()) return BackupParse.Failed(BackupError.NO_ENTRIES)

    val c = root.opt("companion") as? JSONObject
    val companion = BackupCompanion(
        name = c?.str("name")?.trim()?.take(CompanionPrefs.NAME_MAX)?.takeIf { it.isNotEmpty() },
        accessory = c?.str("accessory")?.let { Accessory.parse(it).name },
    )
    // Lines to yourself: optional; a malformed one is left out, the rest of the file still restores (T44).
    val notes = (root.opt("selfNotes") as? JSONArray)?.let { a ->
        (0 until a.length()).mapNotNull { (a.opt(it) as? JSONObject)?.let { o -> parseSelfNote(o, nowMillis) } }.distinctBy { it.id }
    }.orEmpty()
    // Tags of your own: optional; only ids of the exact format, labels cleaned like typed ones (T45).
    val tags = (root.opt("customTags") as? JSONArray)?.let { a ->
        (0 until a.length()).mapNotNull { (a.opt(it) as? JSONObject)?.let { o -> parseCustomTag(o, nowMillis) } }.distinctBy { it.id }
    }.orEmpty()
    return BackupParse.Ok(Backup(root.str("exportedAt").orEmpty(), companion, byDate.values.toList(), notes, tags), skipped)
}

/** Longest id accepted from a file: a UUID is 36 characters. */
private const val SELF_NOTE_ID_MAX = 64

/** One line from the file, or null if malformed. Text trimmed to [SELF_NOTE_MAX]; `createdAt` capped at now. */
private fun parseSelfNote(o: JSONObject, nowMillis: Long): SelfNote? {
    val id = o.str("id")?.trim()?.takeIf { it.isNotEmpty() && it.length <= SELF_NOTE_ID_MAX } ?: return null
    val text = cleanSelfNote(o.str("text") ?: return null) ?: return null
    val createdAt = (o.num("createdAt")?.toLong() ?: 0L).coerceIn(0L, nowMillis)
    return SelfNote(id, text, createdAt)
}

private fun parseCustomTag(o: JSONObject, nowMillis: Long): CustomTag? {
    val id = o.str("id")?.takeIf(::isTagId) ?: return null
    val label = cleanTagLabel(o.str("label") ?: return null).takeIf { it.isNotEmpty() } ?: return null
    val hidden = o.opt("hidden") == true
    val createdAt = (o.num("createdAt")?.toLong() ?: 0L).coerceIn(0L, nowMillis)
    return CustomTag(id, label, hidden, createdAt)
}

/** One day from the file, or null if it is malformed. Coordinates are clamped to the orb; tags are normalised. */
private fun parseEntry(o: JSONObject, nowMillis: Long): MoodEntry? {
    val date = o.str("date")?.let {
        try { LocalDate.parse(it) } catch (e: DateTimeParseException) { null }
    } ?: return null
    val x = o.num("x")?.toFloat()?.takeIf { it.isFinite() } ?: return null
    val y = o.num("y")?.toFloat()?.takeIf { it.isFinite() } ?: return null
    val p = OrbPoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f)).clampedToCircle()
    val savedAt = (o.num("savedAt")?.toLong() ?: 0L).coerceIn(0L, nowMillis)
    val note = o.str("note").orEmpty().trim().take(NOTE_MAX)
    val triggers = serializeTriggers(parseTriggers(o.str("triggers").orEmpty()))
    val customTags = serializeCustomTags(parseCustomTags(o.str("customTags").orEmpty())) // bad ids dropped (T45)
    return MoodEntry(date.toString(), p.x, p.y, savedAt, note, triggers, customTags = customTags)
}

/**
 * What an import would do. [toWrite] holds only days that are new or newer in the file; nothing is ever deleted.
 * [overlap] = days in both; of those, [replaced] take the file's version (newer savedAt) and the rest stay as they are
 * (a tie keeps the phone's version).
 */
data class MergePlan(val toWrite: List<MoodEntry>, val total: Int, val newDays: Int, val overlap: Int, val replaced: Int)

fun planMerge(existing: Map<String, MoodEntry>, incoming: List<MoodEntry>): MergePlan {
    val write = ArrayList<MoodEntry>()
    var newDays = 0
    var overlap = 0
    var replaced = 0
    for (e in incoming) {
        val local = existing[e.date]
        when {
            local == null -> { newDays++; write += e }
            else -> {
                overlap++
                if (e.updatedAt > local.updatedAt) { replaced++; write += e }
            }
        }
    }
    return MergePlan(write, incoming.size, newDays, overlap, replaced)
}

/**
 * The file's companion name and accessory fill in only what this phone still has at its default (never renamed, no
 * accessory chosen), so a companion already customised here is never overwritten.
 */
fun companionToApply(local: BackupCompanion, file: BackupCompanion): BackupCompanion = BackupCompanion(
    name = file.name.takeIf { local.name.isNullOrBlank() && !it.isNullOrBlank() },
    accessory = file.accessory.takeIf {
        Accessory.parse(local.accessory) == Accessory.NONE && Accessory.parse(it) != Accessory.NONE
    },
)

/** Localised labels for the CSV, supplied by the caller (strings.xml in the app, fixed texts in tests). */
class CsvLabels(
    val header: List<String>,
    val shade: (Shade) -> String,
    val intensity: (Intensity) -> String,
    val mood: (Mood) -> String,
    val trigger: (Trigger) -> String,
)

/** Semicolons: Czech and Slovak Excel use them as the list separator (the comma is the decimal mark there). */
private const val CSV_SEP = ";"

/** A cell starting with one of these is read as a formula by Excel and LibreOffice (CSV injection). */
private val FORMULA_START = charArrayOf('=', '+', '-', '@')

/** Quotes when needed; a cell that would start a formula gets a leading ' so it shows as plain text (T21). */
internal fun csvField(raw: String): String {
    val s = if (raw.isNotEmpty() && raw[0] in FORMULA_START) "'$raw" else raw
    return if (s.any { it == ';' || it == '"' || it == '\n' || it == '\r' || it == ',' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
}

/**
 * A readable, export-only table: date, shade, intensity, top mood, tags, note. UTF-8 with a BOM so Excel shows
 * diacritics; CRLF line ends. It is not a backup and cannot be imported.
 */
fun encodeCsv(entries: List<MoodEntry>, labels: CsvLabels, customTags: List<CustomTag> = emptyList()): String {
    val sb = StringBuilder("\uFEFF")
    sb.append(labels.header.joinToString(CSV_SEP, transform = ::csvField)).append("\r\n")
    entries.sortedBy { it.date }.forEach { e ->
        val p = e.point()
        val row = listOf(
            e.date,
            labels.shade(Shade.of(p)),
            labels.intensity(Intensity.of(p)),
            labels.mood(MoodBlend.top3(p).first().mood),
            // built-in tags, then your own (T45); a label is user text, so csvField guards it like the note
            (e.triggerSet().sortedBy { it.ordinal }.map { labels.trigger(it) } + customTagLabels(e.customTags, customTags)).joinToString(", "),
            e.note,
        )
        sb.append(row.joinToString(CSV_SEP, transform = ::csvField)).append("\r\n")
    }
    return sb.toString()
}
