package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** T37 (R18): "Open-source libraries" names every Maven group the release build ships, and nothing that is gone. */
class LicencesTest {
    private val shippedGroups = File("release-dependencies.txt").readLines()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .map { it.substringBefore(':') }
        .toSet()
    private val listedGroups = OPEN_SOURCE_LIBRARIES.flatMap { it.groups }.toSet()

    @Test fun everyShippedGroupIsListed() =
        assertEquals("groups missing from OPEN_SOURCE_LIBRARIES", emptySet<String>(), shippedGroups - listedGroups)

    @Test fun nothingListedThatIsNoLongerShipped() =
        assertEquals("groups no longer in the release build", emptySet<String>(), listedGroups - shippedGroups)

    @Test fun workManagerIsGone() = assertTrue(shippedGroups.none { it == "androidx.work" })
}
