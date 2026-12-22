package cz.nalada.app

import kotlin.random.Random

/** At most this many tags of your own are offered at once; hidden ones do not count (T45). */
const val CUSTOM_TAGS_MAX = 12

/** A tag is a word or two ("zkoušky", "kolej"), not a sentence. */
const val TAG_LABEL_MAX = 24

/** 8 random lowercase letters or digits. Anything else in a backup or a stored day is ignored. */
private val TAG_ID = Regex("[a-z0-9]{8}")
private const val TAG_ID_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789"

fun isTagId(s: String): Boolean = TAG_ID.matches(s)

fun newTagId(random: Random = Random.Default): String = String(CharArray(8) { TAG_ID_CHARS[random.nextInt(TAG_ID_CHARS.length)] })

/**
 * Custom tag ids of a day. Kept in their own column, never in `triggers`: [parseTriggers] drops unknown names, so the
 * next save would delete them silently.
 */
fun parseCustomTags(s: String): Set<String> = s.split(',').map { it.trim() }.filter(::isTagId).toSortedSet()

/** Fixed order (by id), so two equal sets always give the same string. */
fun serializeCustomTags(ids: Collection<String>): String = ids.filter(::isTagId).toSortedSet().joinToString(",")

/** Trimmed, inner spaces collapsed, cut to [TAG_LABEL_MAX]. */
fun cleanTagLabel(s: String): String = s.trim().replace(Regex("\\s+"), " ").take(TAG_LABEL_MAX).trim()

/** Tags in the order they are offered and listed: oldest first. */
val CUSTOM_TAG_ORDER: Comparator<CustomTag> = compareBy<CustomTag> { it.createdAt }.thenBy { it.id }

sealed interface TagCheck {
    data class Ok(val label: String) : TagCheck
    data object Blank : TagCheck
    data object Exists : TagCheck
    data object Full : TagCheck
}

/**
 * Whether [label] can be a new tag, or the new name of tag [renaming]. Blanks are refused, and so are duplicates,
 * ignoring case, of another tag of your own (hidden ones too) or of a built-in tag in the current language ([builtIn]).
 */
fun checkTagLabel(label: String, tags: List<CustomTag>, builtIn: List<String>, renaming: String? = null): TagCheck {
    val clean = cleanTagLabel(label)
    if (clean.isEmpty()) return TagCheck.Blank
    val taken = tags.filter { it.id != renaming }.map { it.label } + builtIn
    if (taken.any { it.equals(clean, ignoreCase = true) }) return TagCheck.Exists
    if (renaming == null && !hasRoomForTag(tags)) return TagCheck.Full
    return TagCheck.Ok(clean)
}

fun hasRoomForTag(tags: List<CustomTag>): Boolean = tags.count { !it.hidden } < CUSTOM_TAGS_MAX

/** Tags offered in the details sheet: the visible ones, plus a hidden one if it is on the day being edited. */
fun offeredTags(tags: List<CustomTag>, selected: Set<String>): List<CustomTag> =
    tags.filter { !it.hidden || it.id in selected }.sortedWith(CUSTOM_TAG_ORDER)

/** Labels of the day's own tags, in [CUSTOM_TAG_ORDER]; ids with no tag are left out. */
fun customTagLabels(customTags: String, tags: List<CustomTag>): List<String> {
    val ids = parseCustomTags(customTags)
    return tags.filter { it.id in ids }.sortedWith(CUSTOM_TAG_ORDER).map { it.label }
}

/** Before a draft is saved: ids of tags deleted meanwhile are dropped. */
fun keepKnownTags(customTags: String, known: Set<String>): String = serializeCustomTags(parseCustomTags(customTags).filter { it in known })

fun withoutTag(customTags: String, id: String): String = serializeCustomTags(parseCustomTags(customTags) - id)

fun daysWithTag(entries: List<MoodEntry>, id: String): Int = entries.count { id in parseCustomTags(it.customTags) }

/** What a backup's tags do here: [toInsert] are new; [idMap] turns a file id into the id used on this phone. */
data class TagImport(val toInsert: List<CustomTag>, val idMap: Map<String, String>)

/**
 * A known id keeps this phone's label. A new id whose label already exists here (ignoring case) maps to the tag here.
 * Other tags are added; above [CUSTOM_TAGS_MAX] visible ones they come in hidden instead of being lost.
 */
fun planTagImport(local: List<CustomTag>, incoming: List<CustomTag>): TagImport {
    val map = local.associate { it.id to it.id }.toMutableMap()
    val byLabel = local.associateBy { it.label.lowercase() }.toMutableMap()
    var visible = local.count { !it.hidden }
    val insert = ArrayList<CustomTag>()
    for (t in incoming.distinctBy { it.id }.sortedWith(CUSTOM_TAG_ORDER)) {
        if (t.id in map) continue
        val same = byLabel[t.label.lowercase()]
        if (same != null) { map[t.id] = same.id; continue }
        val hidden = t.hidden || visible >= CUSTOM_TAGS_MAX
        if (!hidden) visible++
        val added = t.copy(hidden = hidden)
        insert += added
        map[t.id] = t.id
        byLabel[t.label.lowercase()] = added
    }
    return TagImport(insert, map)
}

/** A day's ids through [TagImport.idMap]; ids that are neither in the file's list nor here are dropped. */
fun remapCustomTags(customTags: String, idMap: Map<String, String>): String =
    serializeCustomTags(parseCustomTags(customTags).mapNotNull { idMap[it] })

/** A tag of either kind, for Vzorce. Fixed order for ties: built-in ones in [Trigger] order, then own ones by id. */
sealed interface DayTag {
    data class BuiltIn(val trigger: Trigger) : DayTag
    data class Custom(val id: String) : DayTag
}

val DAY_TAG_ORDER: Comparator<DayTag> = compareBy<DayTag> { (it as? DayTag.BuiltIn)?.trigger?.ordinal ?: Int.MAX_VALUE }
    .thenBy { (it as? DayTag.Custom)?.id.orEmpty() }

/** Every tag of the day. [known]: own tag ids that still exist (null: take all). */
fun MoodEntry.dayTags(known: Set<String>? = null): List<DayTag> =
    triggerSet().sortedBy { it.ordinal }.map { DayTag.BuiltIn(it) } +
        parseCustomTags(customTags).filter { known == null || it in known }.map { DayTag.Custom(it) }
