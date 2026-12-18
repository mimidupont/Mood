package cz.nalada.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForYouHintTest {
    @Test fun peeksOnceOnASavedDayFromTheOrb() {
        assertTrue(ForYouHint.shouldPeek(hasSaved = true, onOrbPage = true, done = false, motionOn = true))
    }

    @Test fun neverBeforeSavingTwiceOffTheOrbOrWithAnimationsRemoved() {
        assertFalse(ForYouHint.shouldPeek(hasSaved = false, onOrbPage = true, done = false, motionOn = true))
        assertFalse(ForYouHint.shouldPeek(hasSaved = true, onOrbPage = true, done = true, motionOn = true))
        assertFalse(ForYouHint.shouldPeek(hasSaved = true, onOrbPage = false, done = false, motionOn = true))
        assertFalse(ForYouHint.shouldPeek(hasSaved = true, onOrbPage = true, done = false, motionOn = false))
    }
}
