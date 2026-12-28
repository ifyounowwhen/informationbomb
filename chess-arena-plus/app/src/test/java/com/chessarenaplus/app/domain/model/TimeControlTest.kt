package com.chessarenaplus.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TimeControlTest {

    @Test
    fun `hazir sureler dogru kategori ve gosterime sahip`() {
        val expected = listOf(
            "1+0" to RatingCategory.BULLET,
            "2+1" to RatingCategory.BULLET,
            "3+0" to RatingCategory.BLITZ,
            "3+2" to RatingCategory.BLITZ,
            "5+0" to RatingCategory.BLITZ,
            "10+0" to RatingCategory.RAPID,
            "15+10" to RatingCategory.RAPID,
        )

        assertEquals(expected, TimeControl.presets.map { it.notation to it.category })
    }

    @Test
    fun `kategori sinirlari tahmini sureye gore belirlenir`() {
        assertEquals(RatingCategory.BULLET, TimeControl(179, 0).category)
        assertEquals(RatingCategory.BLITZ, TimeControl(180, 0).category)
        assertEquals(RatingCategory.BLITZ, TimeControl(479, 0).category)
        assertEquals(RatingCategory.RAPID, TimeControl(480, 0).category)
        assertEquals(RatingCategory.RAPID, TimeControl(60, 11).category)
    }

    @Test
    fun `tam dakika olmayan sure saniyeyle gosterilir`() {
        assertEquals("1:05+2", TimeControl(65, 2).notation)
    }

    @Test
    fun `gecersiz sureler reddedilir`() {
        assertThrows(IllegalArgumentException::class.java) { TimeControl(0, 5) }
        assertThrows(IllegalArgumentException::class.java) { TimeControl(60, -1) }
    }
}
