package cz.nalada.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Room safety net (T14): opens a database exactly as v0.2-v0.4 installs left it (schema v1) and upgrades it with the
 * app's own migration chain. Room validates the resulting schema against the entity, so a migration that drops data
 * or leaves a column wrong fails here, not on a user's phone. v3 (T44) adds a test that starts from v2.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MigrationTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val name = "migration-test.db"

    @After fun cleanUp() {
        ctx.deleteDatabase(name)
    }

    /** Schema v1: one orb per day, no note or tags yet (what MIGRATION_1_2 starts from). */
    private fun createV1(vararg rows: Array<Any>) {
        val file = ctx.getDatabasePath(name).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `mood_entries` (`date` TEXT NOT NULL, `x` REAL NOT NULL, `y` REAL NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`date`))",
            )
            // Room keeps its schema hash here; any old value is fine, the upgrade rewrites it.
            db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'v1')")
            rows.forEach { db.execSQL("INSERT INTO mood_entries (date, x, y, updatedAt) VALUES (?, ?, ?, ?)", it) }
            db.version = 1
        }
    }

    /** Schema v2 (v0.5-v1.9.0): entries with note and tags, nothing else yet (what MIGRATION_2_3 starts from). */
    private fun createV2(vararg rows: Array<Any>) {
        val file = ctx.getDatabasePath(name).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `mood_entries` (`date` TEXT NOT NULL, `x` REAL NOT NULL, `y` REAL NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, `note` TEXT NOT NULL DEFAULT '', `triggers` TEXT NOT NULL DEFAULT '', " +
                    "PRIMARY KEY(`date`))",
            )
            db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'v2')")
            rows.forEach { db.execSQL("INSERT INTO mood_entries (date, x, y, updatedAt, note, triggers) VALUES (?, ?, ?, ?, ?, ?)", it) }
            db.version = 2
        }
    }

    @Test fun v2EntriesNotesAndTagsSurviveTheUpgradeToV3() {
        createV2(
            arrayOf("2026-12-01", 0.25, 0.75, 1000L, "Zkouška z chemie", "WORK,SLEEP"),
            arrayOf("2026-12-02", 0.7, 0.36, 2000L, "", ""),
        )
        val db = openWithAppMigrations()
        try {
            runBlocking {
                assertEquals(
                    listOf(
                        MoodEntry("2026-12-01", 0.25f, 0.75f, 1000L, "Zkouška z chemie", "WORK,SLEEP"),
                        MoodEntry("2026-12-02", 0.7f, 0.36f, 2000L, "", ""),
                    ),
                    db.moods().getAll(),
                )
                // the new table exists and works
                assertEquals(emptyList<SelfNote>(), db.selfNotes().getAll())
                db.selfNotes().upsert(SelfNote("a", "Zvládneš to.", 5L))
                assertEquals(listOf(SelfNote("a", "Zvládneš to.", 5L)), db.selfNotes().getAll())
            }
        } finally {
            db.close()
        }
    }

    @Test fun deleteAllClearsDaysLinesAndOwnTagsTogether() {
        createV2(arrayOf("2026-12-01", 0.5, 0.5, 1L, "x", ""))
        val db = openWithAppMigrations()
        try {
            runBlocking {
                db.selfNotes().upsert(SelfNote("a", "Zvládneš to.", 5L))
                db.customTags().upsert(CustomTag("abcd1234", "kolej", hidden = false, createdAt = 1L))
                db.deleteUserData()
                assertEquals(0, db.moods().count())
                assertEquals(emptyList<SelfNote>(), db.selfNotes().getAll())
                assertEquals(emptyList<CustomTag>(), db.customTags().getAll())
            }
        } finally {
            db.close()
        }
    }

    /** Schema v3 (T44): v2 plus the lines-to-yourself table. */
    private fun createV3() {
        createV2(arrayOf("2026-12-01", 0.25, 0.75, 1000L, "Zkouška", "WORK"))
        SQLiteDatabase.openDatabase(ctx.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `self_notes` (`id` TEXT NOT NULL, `text` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.execSQL("INSERT INTO self_notes (id, text, createdAt) VALUES ('n1', 'Zvládneš to.', 7)")
            db.version = 3
        }
    }

    @Test fun v3DaysAndLinesSurviveTheUpgradeToV4AndOwnTagsWork() {
        createV3()
        val db = openWithAppMigrations()
        try {
            runBlocking {
                assertEquals(listOf(MoodEntry("2026-12-01", 0.25f, 0.75f, 1000L, "Zkouška", "WORK", customTags = "")), db.moods().getAll())
                assertEquals(listOf(SelfNote("n1", "Zvládneš to.", 7L)), db.selfNotes().getAll())
                db.customTags().upsert(CustomTag("abcd1234", "zkoušky", hidden = false, createdAt = 1L))
                assertEquals(1, db.moods().updateDetails("2026-12-01", "Zkouška", "WORK", "abcd1234", 9L))
                assertEquals("abcd1234", db.moods().getDay("2026-12-01")!!.customTags)
                assertEquals("WORK", db.moods().getDay("2026-12-01")!!.triggers)
            }
        } finally {
            db.close()
        }
    }

    private fun openWithAppMigrations() =
        Room.databaseBuilder(ctx, NaladaDb::class.java, name).addMigrations(*ALL_MIGRATIONS).build()

    @Test fun v1EntriesSurviveTheUpgradeUnchanged() {
        createV1(arrayOf("2026-11-30", 0.25, 0.75, 1000L), arrayOf("2026-12-01", 0.7, 0.36, 2000L))
        val db = openWithAppMigrations()
        try {
            val all = runBlocking { db.moods().getAll() }
            assertEquals(
                listOf(
                    MoodEntry("2026-11-30", 0.25f, 0.75f, 1000L, "", ""),
                    MoodEntry("2026-12-01", 0.7f, 0.36f, 2000L, "", ""),
                ),
                all,
            )
        } finally {
            db.close()
        }
    }

    @Test fun upgradedDatabaseTakesNotesAndTags() {
        createV1(arrayOf("2026-12-01", 0.5, 0.5, 1L))
        val db = openWithAppMigrations()
        try {
            runBlocking {
                assertEquals(1, db.moods().updateDetails("2026-12-01", "Káva", "SLEEP", "", 5L))
                val e = db.moods().getDay("2026-12-01")!!
                assertEquals("Káva", e.note)
                assertEquals("SLEEP", e.triggers)
                assertEquals(0.5f, e.x)
            }
        } finally {
            db.close()
        }
    }

    @Test fun theMigrationChainReachesTheCurrentVersionWithoutGaps() {
        var v = 1
        ALL_MIGRATIONS.forEach { m ->
            assertEquals("migration ${m.startVersion}->${m.endVersion} must start where the last one ended", v, m.startVersion)
            v = m.endVersion
        }
        assertEquals(DB_VERSION, v)
    }

    @Test fun theCurrentSchemaIsExported() {
        // Room writes app/schemas/.../<version>.json; the next migration test starts from it.
        val schema = java.io.File("schemas/cz.nalada.app.NaladaDb/$DB_VERSION.json")
        assert(schema.isFile) { "missing ${schema.absolutePath}" }
    }
}
