package cz.nalada.app

import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T34: the private fields keep their keyboard action and add "don't learn from this". */
class PrivateInputTest {
    @Test fun addsTheFlagAndKeepsTheAction() {
        val out = withNoPersonalizedLearning(EditorInfo.IME_ACTION_DONE)
        assertTrue(out and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0)
        assertEquals(EditorInfo.IME_ACTION_DONE, out and EditorInfo.IME_MASK_ACTION)
    }

    @Test fun theClipLabelSaysNothingAboutHelp() {
        assertEquals("Nálada", CLIP_LABEL)
    }
}

/** T34 (R6): what face the home-screen widget may show. */
class WidgetFaceTest {
    private val sad = OrbPoint(Mood.SAD.ax, Mood.SAD.ay)

    @Test fun todaysFaceByDefault() = assertEquals(sad, widgetFace(sad, calm = false))

    @Test fun calmFaceWhenAskedFor() = assertEquals(OrbPoint(Mood.CALM.ax, Mood.CALM.ay), widgetFace(sad, calm = true))

    @Test fun notSavedYetIsSleepyEitherWay() {
        val sleepy = OrbPoint(Mood.TIRED.ax, Mood.TIRED.ay)
        assertEquals(sleepy, widgetFace(null, calm = false))
        assertEquals(sleepy, widgetFace(null, calm = true))
    }
}
