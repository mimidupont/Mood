package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class BackupTest {
    private val at = ZonedDateTime.of(2027, 1, 10, 20, 15, 0, 0, ZoneId.of("Europe/Prague"))
    private fun e(date: String, x: Float = 0.42f, y: Float = 0.61f, savedAt: Long = 1000L, note: String = "", t: String = "") =
        MoodEntry(date, x, y, savedAt, note, t)

    // The test files are dated January 2027; "today" is pinned after them so the future-date rule (T21) doesn't apply.
    private val today = LocalDate.of(2027, 2, 1)
    private val nowMs = today.atStartOfDay(ZoneId.of("Europe/Prague")).toInstant().toEpochMilli()
    private fun ok(text: String) = parseBackup(text, today, nowMs) as BackupParse.Ok
    private fun failed(text: String) = (parseBackup(text, today, nowMs) as BackupParse.Failed).error

    private fun file(entries: String, format: Any = 1, app: String = "cz.nalada.app") =
        """{"app":"$app","format":$format,"exportedAt":"2027-01-10T20:15:00+01:00","companion":{"accessory":"NONE"},"entries":[$entries]}"""

    // ---- round trip ----

    @Test fun roundTripKeepsEveryField() {
        val entries = listOf(
            e("2027-01-09", 0.42f, 0.61f, 1736450000000L, "Káva na balkóně\n„uvozovky“ a ; středník", "SLEEP,WORK"),
            e("2027-01-08", 0.5f, 0.5f, 5L),
        )
        val text = encodeBackup(entries, BackupCompanion("Klíček", "SCARF"), at)
        val back = ok(text)
        assertEquals(0, back.skipped)
        assertEquals(entries.sortedBy { it.date }, back.backup.entries)
        assertEquals(BackupCompanion("Klíček", "SCARF"), back.backup.companion)
        assertEquals("2027-01-10T20:15:00+01:00", back.backup.exportedAt)
    }

    @Test fun defaultCompanionNameIsNotWritten() {
        val text = encodeBackup(listOf(e("2027-01-09")), BackupCompanion(null, "NONE"), at)
        assertTrue(!text.contains("\"name\""))
        assertNull(ok(text).backup.companion.name)
    }

    @Test fun coordinatesAreWrittenWithoutFloatNoise() {
        val text = encodeBackup(listOf(e("2027-01-09", 0.42f, 0.61f)), BackupCompanion(null, null), at)
        assertTrue(text, text.contains("0.42") && !text.contains("0.4199"))
    }

    @Test fun fileNames() {
        assertEquals("nalada-zaloha-2027-01-10.json", backupFileName("nalada-zaloha", LocalDate.of(2027, 1, 10)))
        assertEquals("nalada-tabulka-2027-01-10.csv", csvFileName("nalada-tabulka", LocalDate.of(2027, 1, 10)))
        assertEquals("nalada-backup-2027-01-10.json", backupFileName("nalada-backup", LocalDate.of(2027, 1, 10)))
        assertEquals("nalada-table-2027-01-10.csv", csvFileName("nalada-table", LocalDate.of(2027, 1, 10)))
    }

    // ---- T21: future dates and times ----

    @Test fun daysAfterTodayAreSkippedAndCounted() {
        val r = parseBackup(
            file("""{"date":"2027-01-31","x":0.5,"y":0.5,"savedAt":1},{"date":"2027-02-01","x":0.5,"y":0.5,"savedAt":1},{"date":"2027-02-02","x":0.5,"y":0.5,"savedAt":1}"""),
            today, nowMs,
        ) as BackupParse.Ok
        assertEquals(listOf("2027-01-31", "2027-02-01"), r.backup.entries.map { it.date }) // today itself is fine
        assertEquals(1, r.skipped)
    }

    @Test fun onlyFutureDaysMeansNothingToRestore() {
        assertEquals(BackupError.NO_ENTRIES, failed(file("""{"date":"2030-01-01","x":0.5,"y":0.5,"savedAt":1}""")))
    }

    @Test fun aSavedAtInTheFutureIsCappedAtNowSoItCannotWinEveryMerge() {
        val e = ok(file("""{"date":"2027-01-09","x":0.5,"y":0.5,"savedAt":99999999999999}""")).backup.entries.single()
        assertEquals(nowMs, e.updatedAt)
        // a later edit on the phone (after "now") still wins the next merge
        val local = e("2027-01-09", savedAt = nowMs + 1)
        assertEquals(0, planMerge(mapOf(local.date to local), listOf(e)).replaced)
    }

    // ---- refusing files ----

    @Test fun emptyOrNonJsonFilesAreUnreadable() {
        assertEquals(BackupError.UNREADABLE, failed(""))
        assertEquals(BackupError.UNREADABLE, failed("   "))
        assertEquals(BackupError.UNREADABLE, failed("date;shade\n2027-01-01;Klid"))
        assertEquals(BackupError.UNREADABLE, failed("[1,2,3]"))
        assertEquals(BackupError.UNREADABLE, failed("{\"app\":\"cz.nalada.app\""))
    }

    @Test fun otherAppsAndBrokenHeadersAreUnreadable() {
        assertEquals(BackupError.UNREADABLE, failed(file("", app = "com.other.app")))
        assertEquals(BackupError.UNREADABLE, failed(file("", format = "\"1\"")))
        assertEquals(BackupError.UNREADABLE, failed(file("", format = 0)))
        assertEquals(BackupError.UNREADABLE, failed("""{"app":"cz.nalada.app","format":1,"entries":{}}"""))
    }

    @Test fun aFutureFormatIsRefused() {
        assertEquals(BackupError.FUTURE_FORMAT, failed(file("""{"date":"2027-01-09","x":0.5,"y":0.5}""", format = 2)))
    }

    @Test fun aBackupWithoutDaysHasNoEntries() {
        assertEquals(BackupError.NO_ENTRIES, failed(file("")))
        assertEquals(BackupError.NO_ENTRIES, failed(file("""{"date":"nope","x":0.5,"y":0.5}""")))
    }

    @Test fun aByteOrderMarkIsIgnored() {
        assertEquals(1, ok("\uFEFF" + file("""{"date":"2027-01-09","x":0.5,"y":0.5}""")).backup.entries.size)
    }

    // ---- malformed rows ----

    @Test fun malformedRowsAreSkippedAndCounted() {
        val r = ok(
            file(
                listOf(
                    """{"date":"2027-01-09","x":0.5,"y":0.5,"savedAt":1}""",
                    """{"date":"2027-02-30","x":0.5,"y":0.5}""", // no such day
                    """{"date":"2027-01-10","x":"0.5","y":0.5}""", // x is not a number
                    """{"date":"2027-01-11","y":0.5}""", // x missing
                    """{"x":0.5,"y":0.5}""", // date missing
                    """42""",
                    """null""",
                ).joinToString(","),
            ),
        )
        assertEquals(6, r.skipped)
        assertEquals(listOf("2027-01-09"), r.backup.entries.map { it.date })
    }

    @Test fun valuesAreClampedAndNormalised() {
        val r = ok(file("""{"date":"2027-01-09","x":5,"y":-3,"note":"  ${"a".repeat(NOTE_MAX + 50)}  ","triggers":"WORK,UNKNOWN,SLEEP","savedAt":-7}"""))
        val d = r.backup.entries.single()
        val dist = kotlin.math.hypot(d.x - 0.5f, d.y - 0.5f)
        assertTrue("inside the orb: $dist", dist <= 0.5f + 1e-6f)
        assertEquals(NOTE_MAX, d.note.length)
        assertEquals("SLEEP,WORK", d.triggers)
        assertEquals(0L, d.updatedAt)
    }

    @Test fun missingOptionalFieldsGetDefaults() {
        val d = ok(file("""{"date":"2027-01-09","x":0.3,"y":0.4,"note":null,"triggers":null}""")).backup.entries.single()
        assertEquals("", d.note)
        assertEquals("", d.triggers)
        assertEquals(0L, d.updatedAt)
    }

    @Test fun aDayListedTwiceKeepsTheNewerOne() {
        val r = ok(
            file(
                """{"date":"2027-01-09","x":0.3,"y":0.3,"savedAt":5,"note":"old"},
                   {"date":"2027-01-09","x":0.6,"y":0.6,"savedAt":9,"note":"new"}""",
            ),
        )
        assertEquals("new", r.backup.entries.single().note)
        assertEquals(0, r.skipped)
    }

    @Test fun unknownAccessoryBecomesNone() {
        val text = """{"app":"cz.nalada.app","format":1,"companion":{"name":"  Lístek ","accessory":"JETPACK"},"entries":[{"date":"2027-01-09","x":0.5,"y":0.5}]}"""
        assertEquals(BackupCompanion("Lístek", "NONE"), ok(text).backup.companion)
    }

    // ---- merge ----

    @Test fun mergeAddsNewDaysAndKeepsTheNewerVersion() {
        val phone = listOf(
            e("2027-01-01", savedAt = 100, note = "phone newer"),
            e("2027-01-02", savedAt = 100, note = "phone older"),
            e("2027-01-03", savedAt = 100, note = "tie"),
            e("2027-01-04", savedAt = 100, note = "only on phone"),
        ).associateBy { it.date }
        val file = listOf(
            e("2027-01-01", savedAt = 50, note = "file older"),
            e("2027-01-02", savedAt = 200, note = "file newer"),
            e("2027-01-03", savedAt = 100, note = "tie from file"),
            e("2027-01-05", savedAt = 1, note = "only in file"),
        )
        val plan = planMerge(phone, file)
        assertEquals(4, plan.total)
        assertEquals(1, plan.newDays)
        assertEquals(3, plan.overlap)
        assertEquals(1, plan.replaced)
        assertEquals(setOf("file newer", "only in file"), plan.toWrite.map { it.note }.toSet())
        // nothing in the plan touches a day that is only on the phone
        assertTrue(plan.toWrite.none { it.date == "2027-01-04" })
    }

    @Test fun mergeIntoAnEmptyPhoneWritesEverything() {
        val file = listOf(e("2027-01-01"), e("2027-01-02"))
        val plan = planMerge(emptyMap(), file)
        assertEquals(file, plan.toWrite)
        assertEquals(0, plan.overlap)
    }

    @Test fun mergingTheSameFileTwiceChangesNothing() {
        val file = listOf(e("2027-01-01", savedAt = 3), e("2027-01-02", savedAt = 4))
        val plan = planMerge(file.associateBy { it.date }, file)
        assertTrue(plan.toWrite.isEmpty())
    }

    // ---- companion ----

    @Test fun companionFillsInOnlyDefaults() {
        val file = BackupCompanion("Lístek", "SCARF")
        assertEquals(file, companionToApply(BackupCompanion(null, "NONE"), file))
        assertEquals(BackupCompanion(null, null), companionToApply(BackupCompanion("Můj", "BOW"), file))
        assertEquals(BackupCompanion(null, "SCARF"), companionToApply(BackupCompanion("Můj", null), file))
        assertEquals(BackupCompanion("Lístek", null), companionToApply(BackupCompanion("", "BOW"), file))
        assertEquals(BackupCompanion(null, null), companionToApply(BackupCompanion(null, "NONE"), BackupCompanion(null, "NONE")))
    }

    // ---- CSV ----

    private val labels = CsvLabels(
        header = listOf("Datum", "Odstín", "Intenzita", "Nálada", "Štítky", "Poznámka"),
        shade = { it.name }, intensity = { it.name }, mood = { it.name }, trigger = { it.name.lowercase() },
    )

    @Test fun csvHasBomHeaderAndOneRowPerDay() {
        val csv = encodeCsv(listOf(e("2027-01-02", Mood.CALM.ax, Mood.CALM.ay, t = "WORK,SLEEP"), e("2027-01-01", 0.5f, 0.5f)), labels)
        assertTrue(csv.startsWith("\uFEFFDatum;Odstín;Intenzita;Nálada;Štítky;Poznámka\r\n"))
        val rows = csv.removePrefix("\uFEFF").split("\r\n").filter { it.isNotEmpty() }
        assertEquals(3, rows.size)
        assertEquals("2027-01-01;MIXED;MILD;", rows[1].substringBeforeLast(";").substringBeforeLast(";").substringBeforeLast(";") + ";")
        assertTrue(rows[2], rows[2].startsWith("2027-01-02;CALM;MODERATE;CALM;\"sleep, work\";"))
    }

    @Test fun csvCellsThatLookLikeFormulasStayText() {
        // Excel/LibreOffice would run "=…", "+…", "-…" and "@…" as formulas (CSV injection)
        assertEquals("'=SUM(A1:A9)", csvField("=SUM(A1:A9)"))
        assertEquals("'+420 777", csvField("+420 777"))
        assertEquals("'-1 den", csvField("-1 den"))
        assertEquals("'@kamarad", csvField("@kamarad"))
        assertEquals("\"'=HYPERLINK(\"\"x\"\";1)\"", csvField("=HYPERLINK(\"x\";1)")) // guarded, then quoted
        assertEquals("káva = radost", csvField("káva = radost")) // only the first character matters
        assertEquals("", csvField(""))
        val csv = encodeCsv(listOf(e("2027-01-01", 0.5f, 0.5f, note = "=1+1")), labels)
        assertTrue(csv, csv.endsWith(";'=1+1\r\n"))
    }

    @Test fun csvQuotesFieldsWithSeparatorsQuotesAndNewlines() {
        val csv = encodeCsv(listOf(e("2027-01-01", 0.5f, 0.5f, note = "a; \"b\"\nc")), labels)
        assertTrue(csv, csv.endsWith(";\"a; \"\"b\"\"\nc\"\r\n"))
    }
}
