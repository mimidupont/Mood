package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionTest {
    @Test fun growthFollowsTotalSavedDays() {
        assertEquals(Growth.SPROUT, Growth.of(0))
        assertEquals(Growth.SPROUT, Growth.of(2))
        assertEquals(Growth.SEEDLING, Growth.of(3))
        assertEquals(Growth.LEAFY, Growth.of(7))
        assertEquals(Growth.BUD, Growth.of(14))
        assertEquals(Growth.BLOOM, Growth.of(30))
        assertEquals(Growth.DOUBLE_BLOOM, Growth.of(60))
        assertEquals(Growth.DOUBLE_BLOOM, Growth.of(5000))
    }

    @Test fun nextStageCountsDownAndEndsAtTheLast() {
        assertEquals(Growth.SEEDLING to 3, Growth.next(0))
        assertEquals(Growth.BLOOM to 1, Growth.next(29))
        assertNull(Growth.next(60))
    }

    @Test fun stagesAndUnlocksAreInIncreasingOrder() {
        assertTrue(Growth.entries.zipWithNext().all { (a, b) -> a.fromDays < b.fromDays })
        assertTrue(Accessory.entries.zipWithNext().all { (a, b) -> a.unlockDays < b.unlockDays })
        assertEquals(0, Accessory.NONE.unlockDays)
    }

    @Test fun lockedAccessoryIsNeverWorn() {
        assertEquals(Accessory.NONE, MascotLook.of(2, Accessory.GLASSES).accessory)
        assertEquals(Accessory.GLASSES, MascotLook.of(7, Accessory.GLASSES).accessory)
        assertEquals(Growth.LEAFY, MascotLook.of(7, Accessory.GLASSES).growth)
    }

    @Test fun unknownStoredAccessoryFallsBackToNone() {
        assertEquals(Accessory.NONE, Accessory.parse(null))
        assertEquals(Accessory.NONE, Accessory.parse("CROWN"))
        assertEquals(Accessory.BEANIE, Accessory.parse("BEANIE"))
    }
}
