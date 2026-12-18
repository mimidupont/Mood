package cz.nalada.app

import android.content.Context

/**
 * "Chvilka pro tebe" is a second page of Dnes that only exists once today is saved, and it was easy to miss.
 * So, once per install, the page slides in a little and back on its own. This remembers that it already did.
 * Not personal data: "Smazat všechna data" keeps it (see DELETE_ALL_PREF_KEYS).
 */
object ForYouHint {
    private const val FILE = "settings"
    private const val KEY = "for_you_peek_done"

    /** How far the page slides in, as a share of the screen width, and how long each half of the move takes. */
    const val PEEK_FRACTION = 0.28f
    const val PEEK_MS = 450
    /** Pause after saving before the peek, so the "Uloženo" change is seen first. */
    const val PEEK_DELAY_MS = 700L

    fun done(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun setDone(ctx: Context) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, true).apply()
    }

    /**
     * Peek only when the second page exists, the user is on the orb and has never seen it. With "remove animations"
     * on there is no peek at all (the page dots still show the way); it then counts as done, so it never surprises later.
     */
    fun shouldPeek(hasSaved: Boolean, onOrbPage: Boolean, done: Boolean, motionOn: Boolean): Boolean =
        hasSaved && onOrbPage && !done && motionOn
}
