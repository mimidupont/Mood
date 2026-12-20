package cz.nalada.app

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** T19: "Smazat všechna data" runs in a fixed order and to the end; old shared cards are cleaned up. */
class DeleteAllTest {
    @get:Rule val tmp = TemporaryFolder()

    private class Recorder(val entriesStarted: CompletableDeferred<Unit>? = null) : DeleteAllSteps {
        val calls = mutableListOf<String>()
        override suspend fun cancelReminder() { calls += "reminder" }
        override suspend fun clearPrefs() { calls += "prefs" }
        override suspend fun clearShareCache() { calls += "share" }
        override suspend fun deleteEntries() {
            entriesStarted?.complete(Unit)
            yield(); yield() // a suspension point where a cancelled caller would normally stop
            calls += "entries"
        }
        override suspend fun reloadCompanion() { calls += "companion" }
        override suspend fun updateWidget() { calls += "widget" }
    }

    private val fullOrder = listOf("reminder", "prefs", "share", "entries", "companion", "widget")

    @Test fun stepsRunInOrderPrefsBeforeEntries() = runBlocking {
        val r = Recorder()
        runDeleteAll(r)
        assertEquals(fullOrder, r.calls)
    }

    @Test fun leavingTheScreenHalfwayStillFinishesEveryStep() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val r = Recorder(started)
        val job = launch(Dispatchers.Default) { runDeleteAll(r) }
        started.await()
        job.cancel() // the ViewModel's scope goes away while entries are being deleted
        job.join()
        assertEquals(fullOrder, r.calls)
    }

    @Test fun shareFilesOlderThanTheLimitGoNewerStay() {
        val dir = tmp.newFolder("share")
        val now = 10_000_000L
        val old = File(dir, "old.png").apply { writeText("x"); setLastModified(now - SHARE_MAX_AGE_MS - 1) }
        val fresh = File(dir, "fresh.png").apply { writeText("x"); setLastModified(now - 1_000) }
        assertEquals(1, deleteShareFiles(dir, now, SHARE_MAX_AGE_MS))
        assertEquals(false, old.exists())
        assertEquals(true, fresh.exists())
    }

    @Test fun deleteAllRemovesEveryShareFileAndAMissingFolderIsFine() {
        val dir = tmp.newFolder("share2")
        File(dir, "nalada-month.png").writeText("x")
        assertEquals(1, deleteShareFiles(dir, System.currentTimeMillis(), 0))
        assertEquals(0, deleteShareFiles(File(tmp.root, "missing"), System.currentTimeMillis(), 0))
    }
}
