package cz.nalada.app

/**
 * Why a privacy-policy URL or feedback address is not fit for a store release (T16, High H1). Empty means fine.
 * Play requires a working privacy-policy link that matches the store listing, and testers' feedback must reach a
 * real mailbox, so placeholders ("example.com", "TODO") must never ship.
 */
fun releaseConfigProblems(privacyUrl: String, feedbackEmail: String): List<String> = buildList {
    for ((name, value) in listOf("PRIVACY_POLICY_URL" to privacyUrl, "FEEDBACK_EMAIL" to feedbackEmail)) {
        if (value.contains("example.com", ignoreCase = true)) add("$name is a placeholder (example.com)")
        if (value.contains("TODO", ignoreCase = true)) add("$name still contains TODO")
        if (value.any { it.isWhitespace() }) add("$name contains a space")
    }
    if (!privacyUrl.startsWith("https://") || privacyUrl.length <= "https://".length) add("PRIVACY_POLICY_URL must be an https:// address")
    val at = feedbackEmail.indexOf('@')
    if (at <= 0 || at != feedbackEmail.lastIndexOf('@') || !feedbackEmail.substring(at + 1).contains('.')) {
        add("FEEDBACK_EMAIL is not an email address")
    }
}
