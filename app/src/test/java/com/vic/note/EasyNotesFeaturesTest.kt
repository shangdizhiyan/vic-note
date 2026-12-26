package com.vic.note

import com.vic.note.data.PinCrypto
import com.vic.note.model.NotePaperColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EasyNotesFeaturesTest {

    @Test
    fun pinCrypto_hashesAndVerifiesSafely() {
        val hash = PinCrypto.hashPin("1234")
        assertTrue(hash.length == 64)
        assertFalse(hash.contains("1234"))
        assertTrue(PinCrypto.verifyPin("1234", hash))
        assertFalse(PinCrypto.verifyPin("0000", hash))
        assertFalse(PinCrypto.verifyPin("1234", null))
    }

    @Test
    fun notePaperColor_mapsAllEightColorsWithFallback() {
        assertEquals(8, NotePaperColor.entries.size)
        assertEquals(NotePaperColor.GOKU_PEACH, NotePaperColor.fromId("goku_peach"))
        assertEquals(NotePaperColor.DEFAULT, NotePaperColor.fromId("unknown_id"))
    }
}
