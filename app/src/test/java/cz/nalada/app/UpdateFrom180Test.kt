package cz.nalada.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Files written by the real 1.8.0 code (made-up data, 51 days): its database is updated to today's version, and its
 * backup is restored into an empty app. Days, notes and tags must come out identical. `nalada-1.8.0.txt` lists what
 * 1.8.0 itself read back, one day per line.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpdateFrom180Test {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val version = "1.8.0"

    private fun file(ext: String) = checkNotNull(javaClass.getResourceAsStream("/nalada-$version.$ext")) { "missing $ext" }.readBytes()
    private val expected get() = String(file("txt")).lines().filter { it.isNotEmpty() }
    private fun line(e: MoodEntry) = "${e.date}|${e.x}|${e.y}|${e.updatedAt}|${e.note.replace("\n", "\\n")}|${e.triggers}"

    private fun check(db: NaladaDb) = runBlocking {
        assertEquals(51, expected.size)
        assertEquals(expected, db.moods().getAll().map(::line))
        assertEquals(setOf(""), db.moods().getAll().map { it.customTags }.toSet())
        assertEquals(emptyList<SelfNote>(), db.selfNotes().getAll())
    }

    @Test fun theDatabaseUpdatesWithEveryDayNoteAndTag() {
        val name = "from-180.db"
        ctx.getDatabasePath(name).apply { parentFile?.mkdirs(); writeBytes(file("db")) }
        val db = Room.databaseBuilder(ctx, NaladaDb::class.java, name).addMigrations(*ALL_MIGRATIONS).build()
        try { check(db) } finally { db.close() }
    }

    @Test fun itsBackupRestoresCompletely() {
        val db = Room.inMemoryDatabaseBuilder(ctx, NaladaDb::class.java).build()
        try {
            val parsed = parseBackup(String(file("json")), LocalDate.of(2026, 12, 22), System.currentTimeMillis().coerceAtLeast(1_800_000_000_000L)) as BackupParse.Ok
            assertEquals(0, parsed.skipped)
            assertEquals(BackupCompanion("Lístek", "SCARF"), parsed.backup.companion)
            assertEquals(51, runBlocking { db.importBackup(parsed.backup) })
            check(db)
        } finally {
            db.close()
        }
    }
}
