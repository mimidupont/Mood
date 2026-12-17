package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test

class ReleaseConfigTest {
    /**
     * The real gate: the values in AboutUi.kt must be fit for a release.
     * TODO(founder, T16): ignored only while the founder's privacy page and mailbox do not exist yet (decision of
     * 17 Dec 2026: "use placeholder for now"). Remove @Ignore in the same commit that puts the real values in;
     * no build with placeholders may be uploaded to Play.
     */
    @Ignore("T16: placeholders until the founder supplies the privacy-policy URL and feedback email")
    @Test fun theShippedValuesAreReal() {
        assertEquals(emptyList<String>(), releaseConfigProblems(PRIVACY_POLICY_URL, FEEDBACK_EMAIL))
    }

    @Test fun theCurrentPlaceholdersAreCaught() {
        // Guards the guard: today's placeholders must be reported, so un-ignoring the test above can never pass with them.
        assertTrue(releaseConfigProblems(PRIVACY_POLICY_URL, FEEDBACK_EMAIL).isNotEmpty())
    }

    @Test fun realLookingValuesPass() {
        assertEquals(emptyList<String>(), releaseConfigProblems("https://nalada.github.io/privacy/", "nalada.feedback@gmail.com"))
    }

    @Test fun placeholdersAndBadValuesFail() {
        assertTrue(releaseConfigProblems("https://example.com/nalada/privacy-TODO", "nalada@gmail.com").isNotEmpty())
        assertTrue(releaseConfigProblems("https://nalada.github.io/privacy/", "TODO@example.com").isNotEmpty())
        assertTrue("http is not enough", releaseConfigProblems("http://nalada.github.io/privacy/", "a@b.cz").isNotEmpty())
        assertTrue(releaseConfigProblems("https://", "a@b.cz").isNotEmpty())
        assertTrue("no @", releaseConfigProblems("https://nalada.github.io/", "nalada.gmail.com").isNotEmpty())
        assertTrue("no domain", releaseConfigProblems("https://nalada.github.io/", "nalada@").isNotEmpty())
        assertTrue("two @", releaseConfigProblems("https://nalada.github.io/", "a@b@c.cz").isNotEmpty())
        assertTrue("todo in any case", releaseConfigProblems("https://nalada.github.io/todo", "a@b.cz").isNotEmpty())
    }
}
