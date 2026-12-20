package cz.nalada.app

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** T32: the reminder and the widget must resume the running app, never restart it. */
class AppIntentsTest {
    @Test fun opensLikeTheLauncherIcon() {
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED, OPEN_APP_FLAGS)
    }

    @Test fun neverClearsTheRunningScreen() {
        // CLEAR_TOP without SINGLE_TOP finished MainActivity and threw open drafts away
        assertEquals(0, OPEN_APP_FLAGS and Intent.FLAG_ACTIVITY_CLEAR_TOP)
        assertEquals(0, OPEN_APP_FLAGS and Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }

    @Test fun reminderAndWidgetHaveTheirOwnPendingIntents() {
        assertNotEquals(OPEN_APP_FROM_REMINDER, OPEN_APP_FROM_WIDGET)
    }
}
