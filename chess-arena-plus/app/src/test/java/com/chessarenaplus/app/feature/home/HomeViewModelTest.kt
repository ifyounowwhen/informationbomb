package com.chessarenaplus.app.feature.home

import com.chessarenaplus.app.domain.model.BoardPosition
import com.chessarenaplus.app.domain.model.Opening
import com.chessarenaplus.app.domain.model.OpeningId
import com.chessarenaplus.app.domain.repository.OpeningRepository
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val fen = "rnbqkbnr/pppp1ppp/4p3/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2"
    private val requestedDates = mutableListOf<LocalDate>()
    private val repository = object : OpeningRepository {
        override suspend fun openingOfTheDay(date: LocalDate): Opening {
            requestedDates += date
            return Opening(OpeningId.FRENCH, fen)
        }
    }

    // UTC'de 28 Aralık 22:30, İstanbul'da 29 Aralık 01:30.
    private val clock = Clock.fixed(Instant.parse("2026-12-28T22:30:00Z"), ZoneId.of("Europe/Istanbul"))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `yenileme gunun acilisini kullanicinin yerel tarihine gore yukler`() {
        val viewModel = HomeViewModel(repository, clock)
        assertNull(viewModel.uiState.value.opening)

        viewModel.refresh()

        assertEquals(listOf(LocalDate.of(2026, 12, 29)), requestedDates)
        assertEquals(
            OpeningOfTheDay(OpeningId.FRENCH, BoardPosition.fromFen(fen)),
            viewModel.uiState.value.opening,
        )
    }
}
