package cz.nalada.app

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The companion is a seedling sprite: the sprout on its head grows with every saved day (two leaves, then three, a bud,
 * a flower, a second flower). Growth counts ALL saved days, not a streak: a missed day never costs anything and the
 * plant never wilts. Milestones unlock accessories; once unlocked, they stay unlocked.
 */
enum class Growth(val fromDays: Int, @StringRes val label: Int) {
    SPROUT(0, R.string.growth_sprout),
    SEEDLING(3, R.string.growth_seedling),
    LEAFY(7, R.string.growth_leafy),
    BUD(14, R.string.growth_bud),
    BLOOM(30, R.string.growth_bloom),
    DOUBLE_BLOOM(60, R.string.growth_double_bloom);

    companion object {
        fun of(days: Int): Growth = entries.last { days >= it.fromDays }

        /** The next stage and how many more saved days it needs, or null at the last stage. */
        fun next(days: Int): Pair<Growth, Int>? = entries.firstOrNull { it.fromDays > days }?.let { it to it.fromDays - days }
    }
}

/** Stored by name, so never rename an entry; add new ones at the end. */
enum class Accessory(val unlockDays: Int, @StringRes val label: Int) {
    NONE(0, R.string.acc_none),
    BOW(3, R.string.acc_bow),
    GLASSES(7, R.string.acc_glasses),
    HEADPHONES(12, R.string.acc_headphones),
    SCARF(18, R.string.acc_scarf),
    STAR_STICKERS(25, R.string.acc_stars),
    BEANIE(35, R.string.acc_beanie);

    fun unlocked(days: Int) = days >= unlockDays

    companion object {
        fun parse(name: String?): Accessory = entries.firstOrNull { it.name == name } ?: NONE
    }
}

/** What the companion looks like: its growth stage and the accessory it wears (if already unlocked). */
data class MascotLook(val growth: Growth = Growth.SPROUT, val accessory: Accessory = Accessory.NONE) {
    companion object {
        val Default = MascotLook()

        /** An accessory that is not unlocked yet is never worn, even if the stored choice says so. */
        fun of(days: Int, chosen: Accessory) = MascotLook(Growth.of(days), if (chosen.unlocked(days)) chosen else Accessory.NONE)
    }
}

/** The look every [Mascot] in the app wears. Screens before setup (language, onboarding) use the default sprout. */
val LocalMascotLook = staticCompositionLocalOf { MascotLook.Default }

/** The companion's name and chosen accessory. */
data class CompanionSettings(val name: String, val accessory: Accessory)

object CompanionPrefs {
    private const val FILE = "settings"
    const val NAME_MAX = 20
    private const val KEY_NAME = "companion_name"
    private const val KEY_ACCESSORY = "companion_accessory"
    /** Everything this object stores; cleared by "Smazat všechna data". */
    val KEYS = listOf(KEY_NAME, KEY_ACCESSORY)

    private fun p(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun load(ctx: Context): CompanionSettings {
        val localized = LanguagePrefs.localized(ctx)
        val name = p(ctx).getString(KEY_NAME, null)?.takeIf { it.isNotBlank() }
            ?: localized.getString(R.string.companion_default_name)
        return CompanionSettings(name, Accessory.parse(p(ctx).getString(KEY_ACCESSORY, null)))
    }

    /** The raw stored values for a backup: name is null while the companion has its default name. */
    fun stored(ctx: Context) = BackupCompanion(
        name = p(ctx).getString(KEY_NAME, null)?.takeIf { it.isNotBlank() },
        accessory = Accessory.parse(p(ctx).getString(KEY_ACCESSORY, null)).name,
    )

    fun setName(ctx: Context, name: String) = p(ctx).edit().putString(KEY_NAME, name.trim().take(NAME_MAX)).apply()
    fun setAccessory(ctx: Context, a: Accessory) = p(ctx).edit().putString(KEY_ACCESSORY, a.name).apply()
}
