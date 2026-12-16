package cz.nalada.app

import androidx.annotation.StringRes

data class Helpline(val name: String, val number: String, @StringRes val description: Int) {
    /** Digits only, for the dialer. */
    val dial: String get() = number.filter { it.isDigit() }
}

/**
 * Verified against official/news sources in Dec 2026 (Czech gov portal, police, Slovak ministries/TASR).
 * Re-verify before every release: numbers and hours change.
 */
object Helplines {
    const val EMERGENCY = "112"

    val czech = listOf(
        Helpline("Linka první psychické pomoci", "116 123", R.string.desc_adults),
        Helpline("Linka bezpečí", "116 111", R.string.desc_young),
    )

    val slovak = listOf(
        Helpline("Linka dôvery Nezábudka", "0800 800 566", R.string.desc_adults),
        Helpline("IPčko – Krízová linka pomoci", "0800 500 333", R.string.desc_crisis_any),
        Helpline("Linka detskej istoty", "116 111", R.string.desc_young),
    )
}
