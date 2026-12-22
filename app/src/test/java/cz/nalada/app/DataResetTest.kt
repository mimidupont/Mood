package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataResetTest {
    @Test fun deleteAllClearsCompanionReminderAndBackupDate() {
        assertEquals(
            setOf(
                "companion_name", "companion_accessory", "rem_enabled", "rem_hour", "rem_min", "rem_denied",
                // T39: the last backup date, the backup card's snooze and off switch, and which tab tips were seen
                "backup_last_at", "backup_snooze_until", "backup_remind_off", "tip_seen_calendar", "tip_seen_insights",
                "first_week_closed", // T40
                "month_notif", "month_seen", // T41
                "widget_offer_done", // T42
            ),
            DELETE_ALL_PREF_KEYS.toSet(),
        )
    }

    @Test fun deleteAllKeepsLanguageOnboardingAndPrivacySwitch() {
        // keys owned by LanguagePrefs, OnboardingPrefs, PrivacyPrefs, ForYouHint and AppLockPrefs (T38: the lock
        // stays on after "delete all", like the screenshot switch)
        listOf("lang", "onboarding_done_v1", "secure_screens", "calm_widget", "for_you_peek_done", AppLockPrefs.KEY, ThemePrefs.KEY).forEach {
            assertTrue("$it must survive", it !in DELETE_ALL_PREF_KEYS)
        }
    }
}
