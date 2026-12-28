package com.chessarenaplus.app.domain.repository

import com.chessarenaplus.app.domain.model.Opening
import java.time.LocalDate

interface OpeningRepository {
    /** Aynı gün için her zaman aynı açılışı döndürür. */
    suspend fun openingOfTheDay(date: LocalDate): Opening
}
