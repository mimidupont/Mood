package cz.nalada.app

import androidx.room.withTransaction
import androidx.room.Upsert
import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** One orb per day. [date] is an ISO local date ("2026-12-15"). The mix is always derived from (x, y). */
@Entity(tableName = "mood_entries")
data class MoodEntry(
    @PrimaryKey val date: String,
    val x: Float,
    val y: Float,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "") val note: String = "",
    /** Comma-separated [Trigger] names, in canonical order. */
    @ColumnInfo(defaultValue = "") val triggers: String = "",
    /** Comma-separated [CustomTag] ids, sorted (T45). Never mixed into [triggers]. */
    @ColumnInfo(defaultValue = "") val customTags: String = "",
) {
    fun point() = OrbPoint(x, y)
    fun triggerSet() = parseTriggers(triggers)
}

@Dao
interface MoodDao {
    /** [monthPrefix] is "yyyy-MM". */
    @Query("SELECT * FROM mood_entries WHERE date LIKE :monthPrefix || '%' ORDER BY date")
    fun observeMonth(monthPrefix: String): Flow<List<MoodEntry>>

    @Query("SELECT * FROM mood_entries ORDER BY date")
    fun observeAll(): Flow<List<MoodEntry>>

    /** Inclusive range of ISO dates. */
    @Query("SELECT * FROM mood_entries WHERE date BETWEEN :from AND :to ORDER BY date")
    fun observeRange(from: String, to: String): Flow<List<MoodEntry>>

    @Query("SELECT * FROM mood_entries WHERE date = :date")
    fun observeDay(date: String): Flow<MoodEntry?>

    @Query("SELECT * FROM mood_entries WHERE date = :date")
    suspend fun getDay(date: String): MoodEntry?

    /** Number of saved days: the companion grows with it. */
    @Query("SELECT COUNT(*) FROM mood_entries")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM mood_entries")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MoodEntry)

    /** Every entry, oldest first (backup export and import). */
    @Query("SELECT * FROM mood_entries ORDER BY date")
    suspend fun getAll(): List<MoodEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<MoodEntry>)

    /** Deletes one day. Returns the number of rows removed (0 if the day had no entry). */
    @Query("DELETE FROM mood_entries WHERE date = :date")
    suspend fun delete(date: String): Int

    @Query("DELETE FROM mood_entries")
    suspend fun deleteAll()

    /**
     * Changes only the note and tags of an existing day; the orb stays as saved. Returns the number of rows changed
     * (0 if the day has no entry, so nothing is created by accident).
     */
    @Query(
        "UPDATE mood_entries SET note = :note, triggers = :triggers, customTags = :customTags, updatedAt = :updatedAt " +
            "WHERE date = :date",
    )
    suspend fun updateDetails(date: String, note: String, triggers: String, customTags: String, updatedAt: Long): Int
}

/**
 * "Vzkaz pro sebe" (T44): one sentence the user wrote on a good day, offered back on a hard one. [id] is a random UUID,
 * so a backup can be imported twice without duplicates. The app never writes, suggests or changes a line.
 */
@Entity(tableName = "self_notes")
data class SelfNote(@PrimaryKey val id: String, val text: String, val createdAt: Long)

@Dao
interface SelfNoteDao {
    @Query("SELECT * FROM self_notes ORDER BY createdAt, id")
    fun observeAll(): Flow<List<SelfNote>>

    @Query("SELECT * FROM self_notes ORDER BY createdAt, id")
    suspend fun getAll(): List<SelfNote>

    @Upsert
    suspend fun upsert(note: SelfNote)

    /** Import only adds: a line whose id is already here is left as it is. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(notes: List<SelfNote>)

    @Query("DELETE FROM self_notes WHERE id = :id")
    suspend fun delete(id: String): Int

    @Query("DELETE FROM self_notes")
    suspend fun deleteAll()
}

/** A tag of your own (T45). [id]: see [isTagId]. A hidden tag is no longer offered; past days keep it. */
@Entity(tableName = "custom_tags")
data class CustomTag(@PrimaryKey val id: String, val label: String, val hidden: Boolean, val createdAt: Long)

@Dao
interface CustomTagDao {
    @Query("SELECT * FROM custom_tags ORDER BY createdAt, id")
    fun observeAll(): Flow<List<CustomTag>>

    @Query("SELECT * FROM custom_tags ORDER BY createdAt, id")
    suspend fun getAll(): List<CustomTag>

    @Upsert
    suspend fun upsert(tag: CustomTag)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(tags: List<CustomTag>)

    @Query("UPDATE custom_tags SET label = :label WHERE id = :id")
    suspend fun rename(id: String, label: String): Int

    @Query("UPDATE custom_tags SET hidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: String, hidden: Boolean): Int

    @Query("DELETE FROM custom_tags WHERE id = :id")
    suspend fun delete(id: String): Int

    @Query("DELETE FROM custom_tags")
    suspend fun deleteAll()
}

/** Bump with every schema change, add a Migration to [ALL_MIGRATIONS] and export the schema (MigrationTest checks it). */
const val DB_VERSION = 4

@Database(entities = [MoodEntry::class, SelfNote::class, CustomTag::class], version = DB_VERSION, exportSchema = true)
abstract class NaladaDb : RoomDatabase() {
    abstract fun moods(): MoodDao
    abstract fun selfNotes(): SelfNoteDao
    abstract fun customTags(): CustomTagDao

    companion object {
        @Volatile private var instance: NaladaDb? = null

        fun get(context: Context): NaladaDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, NaladaDb::class.java, "nalada.db")
                .addMigrations(*ALL_MIGRATIONS)
                .build().also { instance = it }
        }
    }
}

/**
 * Every migration the app ships, oldest first. NaladaDb and MigrationTest both use this list, so the test always runs
 * the real chain. Never use fallbackToDestructiveMigration: it would silently delete every entry.
 */
val ALL_MIGRATIONS: Array<Migration> get() = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)

/** v1 -> v2: adds a note and trigger tags per entry. Existing entries keep their data. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE mood_entries ADD COLUMN note TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE mood_entries ADD COLUMN triggers TEXT NOT NULL DEFAULT ''")
    }
}

/** v2 -> v3 (T44): a new table for lines to yourself. Nothing in mood_entries changes. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `self_notes` (`id` TEXT NOT NULL, `text` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
    }
}

/** v3 -> v4 (T45): tags of your own, and a column for them on each day. Existing days get no own tags. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `custom_tags` (`id` TEXT NOT NULL, `label` TEXT NOT NULL, " +
                "`hidden` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL("ALTER TABLE mood_entries ADD COLUMN customTags TEXT NOT NULL DEFAULT ''")
    }
}

/**
 * The database part of "Smazat všechna data": every day, every line to yourself and every tag of your own, in one
 * transaction (T44, T45).
 */
suspend fun NaladaDb.deleteUserData() = withTransaction {
    moods().deleteAll()
    selfNotes().deleteAll()
    customTags().deleteAll()
}

/**
 * Every save of a whole day goes through here (Dnes, Kalendář, sample data). Ids of tags deleted meanwhile are dropped
 * (T45); [alsoKnown] are tags created a moment ago whose insert may still be on its way.
 */
suspend fun NaladaDb.saveEntry(entry: MoodEntry, alsoKnown: Set<String> = emptySet()) = withTransaction {
    val known = customTags().getAll().mapTo(HashSet()) { it.id } + alsoKnown
    moods().upsert(entry.copy(customTags = keepKnownTags(entry.customTags, known)))
}

/** Note and both kinds of tags of a saved day, without touching the orb. Returns 0 if the day is not saved. */
suspend fun NaladaDb.saveDetails(
    date: String,
    note: String,
    triggers: String,
    customTags: String,
    updatedAt: Long,
    alsoKnown: Set<String> = emptySet(),
): Int = withTransaction {
    val known = customTags().getAll().mapTo(HashSet()) { it.id } + alsoKnown
    moods().updateDetails(date, note, triggers, keepKnownTags(customTags, known), updatedAt)
}

/**
 * Deletes tag [id] and takes it off every day, in one transaction. Those days get a new `updatedAt`, so restoring an
 * older backup does not put the tag back on them. Returns the number of days changed.
 */
suspend fun NaladaDb.deleteCustomTag(id: String, now: Long): Int = withTransaction {
    val days = moods().getAll().filter { id in parseCustomTags(it.customTags) }
    moods().upsertAll(days.map { it.copy(customTags = withoutTag(it.customTags, id), updatedAt = now) })
    customTags().delete(id)
    days.size
}

/**
 * Restores [backup] into this database in one transaction: tags first (so the days can point at them), then the days
 * ([planMerge]), then the lines to yourself. Never deletes anything. Returns the number of days written.
 */
suspend fun NaladaDb.importBackup(backup: Backup): Int = withTransaction {
    val tags = planTagImport(customTags().getAll(), backup.customTags)
    customTags().insertAll(tags.toInsert)
    val entries = backup.entries.map { it.copy(customTags = remapCustomTags(it.customTags, tags.idMap)) }
    val plan = planMerge(moods().getAll().associateBy { it.date }, entries)
    moods().upsertAll(plan.toWrite)
    selfNotes().insertAll(planSelfNotes(selfNotes().getAll(), backup.selfNotes))
    plan.toWrite.size
}
