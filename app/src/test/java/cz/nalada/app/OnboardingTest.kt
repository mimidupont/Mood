package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnboardingTest {
    @Test fun reminderIsTheLastPage() {
        assertEquals(PAGES - 1, REMINDER_PAGE)
        assertEquals(REMINDER_PAGE - 1, PRIVACY_PAGE)
    }

    @Test fun skipNeverPassesThePrivacyPage() {
        for (page in 0 until PRIVACY_PAGE) assertEquals(PRIVACY_PAGE, onboardingSkipTarget(page))
    }

    @Test fun skipFromPrivacyGoesToTheReminderOffer() {
        assertEquals(REMINDER_PAGE, onboardingSkipTarget(PRIVACY_PAGE))
    }

    @Test fun noSkipOnTheLastPage() {
        assertNull(onboardingSkipTarget(REMINDER_PAGE))
    }
}
