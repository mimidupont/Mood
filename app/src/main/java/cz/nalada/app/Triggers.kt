package cz.nalada.app

import androidx.annotation.StringRes

/** Things the user can tag a day with. Stored by name, so never rename an entry; add new ones at the end. */
enum class Trigger(@StringRes val label: Int) {
    SLEEP(R.string.trg_sleep),
    WORK(R.string.trg_work),
    PEOPLE(R.string.trg_people),
    EXERCISE(R.string.trg_exercise),
    FAMILY(R.string.trg_family),
    HEALTH(R.string.trg_health),
    MONEY(R.string.trg_money),
    WEATHER(R.string.trg_weather),
}

fun parseTriggers(s: String): Set<Trigger> =
    s.split(',').mapNotNull { n -> Trigger.entries.firstOrNull { it.name == n } }.toSet()

/** Canonical order, so two equal sets always produce the same string. */
fun serializeTriggers(t: Set<Trigger>): String =
    Trigger.entries.filter { it in t }.joinToString(",") { it.name }
