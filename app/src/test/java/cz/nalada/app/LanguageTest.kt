package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * CLAUDE.md rule 2 as a test: every language file has the same keys, and each string asks for the same
 * placeholders (%1$d, %s…) in every language, so a translation can never crash String.format or drop a number.
 */
class LanguageTest {
    private val res = File("src/main/res")
    private val files = mapOf(
        LanguagePrefs.CS to File(res, "values/strings.xml"),
        LanguagePrefs.SK to File(res, "values-sk/strings.xml"),
        LanguagePrefs.EN to File(res, "values-en/strings.xml"),
    )

    private val entry = Regex("""<(string|plurals) name="([^"]+)"[^>]*>(.*?)</\1>""", RegexOption.DOT_MATCHES_ALL)
    private val placeholder = Regex("""%(\d+\$)?[sd]""")

    /** key -> sorted placeholders used anywhere in that string (all plural items together). */
    private fun read(f: File): Map<String, List<String>> =
        entry.findAll(f.readText()).associate { m ->
            m.groupValues[2] to placeholder.findAll(m.groupValues[3]).map { it.value }.distinct().sorted().toList()
        }

    @Test fun everyShippedLanguageHasAFile() {
        assertEquals(LanguagePrefs.SUPPORTED.toSet(), files.keys)
        files.values.forEach { assertTrue("missing $it", it.isFile) }
    }

    @Test fun allLanguagesHaveTheSameKeys() {
        val cs = read(files.getValue(LanguagePrefs.CS)).keys
        files.forEach { (lang, f) ->
            val keys = read(f).keys
            assertEquals("$lang is missing keys", emptySet<String>(), cs - keys)
            assertEquals("$lang has extra keys", emptySet<String>(), keys - cs)
        }
    }

    @Test fun placeholdersMatchCzech() {
        val cs = read(files.getValue(LanguagePrefs.CS))
        files.forEach { (lang, f) ->
            read(f).forEach { (key, ph) -> assertEquals("$lang/$key", cs[key], ph) }
        }
    }

    /** Names that stay as they are in every language (T33); every other Czech or Slovak letter in English is a slip. */
    private val keptNames = listOf("Nálada", "Náladě", "Klíček")
    private val czSkLetters = Regex("[áčďéěíňóřšťúůýžľĺŕôäÁČĎÉĚÍŇÓŘŠŤÚŮÝŽĽĹŔÔÄ]")

    @Test fun englishHasNoCzechOrSlovakTextLeft() {
        val text = entry.findAll(files.getValue(LanguagePrefs.EN).readText())
        val slips = text.mapNotNull { m ->
            val v = keptNames.fold(m.groupValues[3]) { acc, n -> acc.replace(n, "") }
            czSkLetters.find(v)?.let { "${m.groupValues[2]}: ${m.groupValues[3].trim().take(60)}" }
        }.toList()
        assertEquals("English strings with Czech/Slovak letters", emptyList<String>(), slips)
    }

    @Test fun czechAndSlovakPhonesKeepTheirLanguageOthersGetEnglish() {
        assertEquals(LanguagePrefs.CS, LanguagePrefs.suggestedFor("cs"))
        assertEquals(LanguagePrefs.SK, LanguagePrefs.suggestedFor("sk"))
        assertEquals(LanguagePrefs.EN, LanguagePrefs.suggestedFor("en"))
        assertEquals(LanguagePrefs.EN, LanguagePrefs.suggestedFor("de"))
    }
}
