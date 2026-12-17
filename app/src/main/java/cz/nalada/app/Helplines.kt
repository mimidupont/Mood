package cz.nalada.app

import androidx.annotation.StringRes

/**
 * When the numbers below were last checked ("yyyy-MM"). Shown in the help dialog as "Ověřeno: 12/2026".
 * Update it only together with a re-verification by the founder.
 */
const val HELPLINES_VERIFIED = "2026-12"

/** "2026-12" -> "12/2026"; anything unexpected is shown as it is. */
fun verifiedLabel(verified: String = HELPLINES_VERIFIED): String {
    val parts = verified.split("-")
    return if (parts.size == 2 && parts.all { p -> p.isNotEmpty() && p.all { it.isDigit() } }) "${parts[1]}/${parts[0]}" else verified
}

/**
 * [chatUrl]: an optional web chat of the same service, opened in the browser. Only ever a URL the founder has verified;
 * TODO(founder): none supplied yet, so every line is phone-only for now.
 */
data class Helpline(val name: String, val number: String, @StringRes val description: Int, val chatUrl: String? = null) {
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
