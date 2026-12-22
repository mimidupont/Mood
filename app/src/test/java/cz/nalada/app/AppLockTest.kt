package cz.nalada.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTest {
    private val now = 10_000_000L

    @Test fun offNeverLocks() {
        assertFalse(shouldLock(enabled = false, deviceSecure = true, leftAt = null, now = now))
        assertFalse(shouldLock(enabled = false, deviceSecure = true, leftAt = now - 10 * LOCK_GRACE_MS, now = now))
    }

    @Test fun noScreenLockOnThePhoneNeverLocks() {
        // nobody can be locked out of their own diary
        assertFalse(shouldLock(enabled = true, deviceSecure = false, leftAt = null, now = now))
        assertFalse(shouldLock(enabled = true, deviceSecure = false, leftAt = now - 10 * LOCK_GRACE_MS, now = now))
    }

    @Test fun freshProcessLocks() {
        assertTrue(shouldLock(enabled = true, deviceSecure = true, leftAt = null, now = now))
    }

    @Test fun fiftyNineSecondsAwayDoesNotLock() {
        assertFalse(shouldLock(enabled = true, deviceSecure = true, leftAt = now - 59_000, now = now))
    }

    @Test fun sixtyOneSecondsAwayLocks() {
        assertTrue(shouldLock(enabled = true, deviceSecure = true, leftAt = now - 61_000, now = now))
    }

    @Test fun graceIsOneMinute() {
        assertTrue(LOCK_GRACE_MS == 60_000L)
    }
}
