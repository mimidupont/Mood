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
    @Query("UPDATE mood_entries SET note = :note, triggers = :triggers, updatedAt = :updatedAt WHERE date = :date")
    suspend fun updateDetails(date: String, note: String, triggers: String, updatedAt: Long = System.currentTimeMillis()): Int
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

/** Bump with every schema change, add a Migration to [ALL_MIGRATIONS] and export the schema (MigrationTest checks it). */
const val DB_VERSION = 3

@Database(entities = [MoodEntry::class, SelfNote::class], version = DB_VERSION, exportSchema = true)
abstract class NaladaDb : RoomDatabase() {
    abstract fun moods(): MoodDao
    abstract fun selfNotes(): SelfNoteDao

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
val ALL_MIGRATIONS: Array<Migration> get() = arrayOf(MIGRATION_1_2, MIGRATION_2_3)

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

/** The database part of "Smazat všechna data": every day and every line to yourself, in one transaction (T44). */
suspend fun NaladaDb.deleteUserData() = withTransaction {
    moods().deleteAll()
    selfNotes().deleteAll()
}
