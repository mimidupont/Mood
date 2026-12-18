package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataResetTest {
    @Test fun deleteAllClearsCompanionAndReminder() {
        assertEquals(
            setOf("companion_name", "companion_accessory", "rem_enabled", "rem_hour", "rem_min", "rem_denied"),
            DELETE_ALL_PREF_KEYS.toSet(),
        )
    }

    @Test fun deleteAllKeepsLanguageOnboardingAndPrivacySwitch() {
        // keys owned by LanguagePrefs, OnboardingPrefs, PrivacyPrefs and ForYouHint
        listOf("lang", "onboarding_done_v1", "secure_screens", "for_you_peek_done").forEach {
            assertTrue("$it must survive", it !in DELETE_ALL_PREF_KEYS)
        }
    }
}
