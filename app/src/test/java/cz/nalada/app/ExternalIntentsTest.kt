package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ExternalIntentsTest {
    @Test fun dialStringKeepsOnlyDigitsAndALeadingPlus() {
        assertEquals("116123", dialString("116 123"))
        assertEquals("0800800566", dialString("0800 800 566"))
        assertEquals("+420116123", dialString(" +420 116 123 "))
        assertEquals("112", dialString(Helplines.EMERGENCY))
    }

    @Test fun theNumberIsShownAsWritten() {
        assertEquals("116 123", numberToShow("116 123"))
        assertEquals("112", numberToShow(" 112 "))
    }

    @Test fun everyHelplineDialsToDigits() {
        (Helplines.czech + Helplines.slovak).forEach { h ->
            assert(dialString(h.number).isNotEmpty() && dialString(h.number).all { it.isDigit() }) { h.name }
            assertEquals(h.dial, dialString(h.number))
        }
    }
}
