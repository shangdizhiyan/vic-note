package com.vic.note

import com.vic.note.model.DragonImportanceLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class DragonImportanceTest {

    @Test
    fun fromStars_mapsAllSevenLevelsAndClampsOutOfRange() {
        assertEquals(7, DragonImportanceLevel.entries.size)
        assertEquals(DragonImportanceLevel.ONE_STAR, DragonImportanceLevel.fromStars(0))
        assertEquals(DragonImportanceLevel.ONE_STAR, DragonImportanceLevel.fromStars(1))
        assertEquals(DragonImportanceLevel.FOUR_STAR, DragonImportanceLevel.fromStars(4))
        assertEquals(DragonImportanceLevel.SEVEN_STAR, DragonImportanceLevel.fromStars(7))
        assertEquals(DragonImportanceLevel.SEVEN_STAR, DragonImportanceLevel.fromStars(99))
        assertEquals("神龙必达", DragonImportanceLevel.fromStars(7).rankTitle)
        assertEquals("日常闪念", DragonImportanceLevel.fromStars(1).rankTitle)
    }
}
