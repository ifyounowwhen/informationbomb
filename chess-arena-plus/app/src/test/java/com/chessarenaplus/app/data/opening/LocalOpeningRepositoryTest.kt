package com.chessarenaplus.app.data.opening

import com.chessarenaplus.app.domain.model.BoardPosition
import com.chessarenaplus.app.domain.model.OpeningId
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalOpeningRepositoryTest {

    private val repository = LocalOpeningRepository()

    @Test
    fun `ardisik gunler tum acilislari dolasir ve basa doner`() = runTest {
        val start = LocalDate.of(2026, 12, 28)
        val count = OpeningId.entries.size

        val week = (0L until count).map { repository.openingOfTheDay(start.plusDays(it)).id }

        assertEquals(OpeningId.entries.toSet(), week.toSet())
        assertEquals(week.first(), repository.openingOfTheDay(start.plusDays(count.toLong())).id)
    }

    @Test
    fun `1970 oncesi tarih hata vermez`() = runTest {
        repository.openingOfTheDay(LocalDate.of(1969, 12, 31))
    }

    @Test
    fun `tum acilis konumlari okunabilir`() {
        LocalOpeningRepository.openings.forEach { BoardPosition.fromFen(it.fen) }
    }
}
