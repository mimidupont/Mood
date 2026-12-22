package cz.nalada.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T45: every save path keeps tags of your own; delete and import work on a real (in-memory) database. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CustomTagsDbTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), NaladaDb::class.java)
        .allowMainThreadQueries().build()
    private val exams = CustomTag("exams001", "zkoušky", hidden = false, createdAt = 1L)
    private val dorm = CustomTag("dorm0002", "kolej", hidden = false, createdAt = 2L)

    @After fun close() = db.close()

    private fun day(date: String, custom: String, at: Long = 10L) = MoodEntry(date, 0.5f, 0.5f, at, "", "WORK", customTags = custom)

    @Test fun saveEntryKeepsOwnTagsAndDropsDeletedOnes() = runBlocking {
        db.customTags().insertAll(listOf(exams, dorm))
        db.saveEntry(day("2027-01-01", "dorm0002,exams001,gone0003"))
        assertEquals("dorm0002,exams001", db.moods().getDay("2027-01-01")!!.customTags)
        assertEquals("WORK", db.moods().getDay("2027-01-01")!!.triggers)
        // a tag created a moment ago (insert still on its way) is kept
        db.saveEntry(day("2027-01-02", "new00004"), alsoKnown = setOf("new00004"))
        assertEquals("new00004", db.moods().getDay("2027-01-02")!!.customTags)
    }

    @Test fun saveDetailsKeepsOwnTagsAndTheOrb() = runBlocking {
        db.customTags().insertAll(listOf(exams))
        db.saveEntry(MoodEntry("2027-01-01", 0.2f, 0.8f, 1L, "", "", customTags = ""))
        assertEquals(1, db.saveDetails("2027-01-01", "káva", "SLEEP", "exams001", 5L))
        val e = db.moods().getDay("2027-01-01")!!
        assertEquals(MoodEntry("2027-01-01", 0.2f, 0.8f, 5L, "káva", "SLEEP", customTags = "exams001"), e)
        assertEquals(0, db.saveDetails("2027-01-09", "x", "", "exams001", 5L)) // no day, nothing created
    }

    @Test fun renameAndHideKeepTheTagOnPastDays() = runBlocking {
        db.customTags().insertAll(listOf(exams))
        db.saveEntry(day("2027-01-01", "exams001"))
        db.customTags().rename("exams001", "zkouškové")
        db.customTags().setHidden("exams001", true)
        assertEquals(listOf(exams.copy(label = "zkouškové", hidden = true)), db.customTags().getAll())
        assertEquals(listOf("zkouškové"), customTagLabels(db.moods().getDay("2027-01-01")!!.customTags, db.customTags().getAll()))
    }

    @Test fun deleteTakesTheTagOffEveryDayAndMarksThemChanged() = runBlocking {
        db.customTags().insertAll(listOf(exams, dorm))
        db.saveEntry(day("2027-01-01", "exams001"))
        db.saveEntry(day("2027-01-02", "dorm0002,exams001"))
        db.saveEntry(day("2027-01-03", "dorm0002"))
        assertEquals(2, db.deleteCustomTag("exams001", now = 99L))
        assertEquals(listOf("" to 99L, "dorm0002" to 99L, "dorm0002" to 10L), db.moods().getAll().map { it.customTags to it.updatedAt })
        assertEquals(listOf(dorm), db.customTags().getAll())
        // restoring an older backup does not put it back on those days (they are newer now)
        val old = Backup("", BackupCompanion(null, null), listOf(day("2027-01-01", "exams001", at = 50L)), customTags = listOf(exams))
        assertEquals(0, db.importBackup(old))
        assertEquals("", db.moods().getDay("2027-01-01")!!.customTags)
    }

    @Test fun importMapsLabelsAndAddsNothingTwice() = runBlocking {
        db.customTags().insertAll(listOf(exams))
        val fileExams = CustomTag("other001", "Zkoušky", hidden = false, createdAt = 5L) // same label, other phone
        val backup = Backup(
            "", BackupCompanion(null, null),
            listOf(day("2027-01-05", "other001,dorm0002,unkn0005")),
            customTags = listOf(fileExams, dorm),
        )
        assertEquals(1, db.importBackup(backup))
        assertEquals(listOf(exams, dorm), db.customTags().getAll())
        assertEquals("dorm0002,exams001", db.moods().getDay("2027-01-05")!!.customTags)
        assertEquals(0, db.importBackup(backup))
        assertEquals(listOf(exams, dorm), db.customTags().getAll())
    }
}
