package com.chessarenaplus.app.data.opening

import com.chessarenaplus.app.domain.model.Opening
import com.chessarenaplus.app.domain.model.OpeningId
import com.chessarenaplus.app.domain.repository.OpeningRepository
import java.time.LocalDate
import javax.inject.Inject

/** Uygulamayla gelen sabit açılış listesi; ağ bağlantısı gerektirmez. */
class LocalOpeningRepository @Inject constructor() : OpeningRepository {

    override suspend fun openingOfTheDay(date: LocalDate): Opening =
        openings[Math.floorMod(date.toEpochDay(), openings.size)]

    internal companion object {
        val openings = listOf(
            Opening(OpeningId.ITALIAN, "r1bqkbnr/pppp1ppp/2n5/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R b KQkq - 3 3"),
            Opening(OpeningId.SPANISH, "r1bqkbnr/pppp1ppp/2n5/1B2p3/4P3/5N2/PPPP1PPP/RNBQK2R b KQkq - 3 3"),
            Opening(OpeningId.SICILIAN, "rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2"),
            Opening(OpeningId.FRENCH, "rnbqkbnr/pppp1ppp/4p3/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2"),
            Opening(OpeningId.CARO_KANN, "rnbqkbnr/pp1ppppp/2p5/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2"),
            Opening(OpeningId.QUEENS_GAMBIT, "rnbqkbnr/ppp1pppp/8/3p4/2PP4/8/PP2PPPP/RNBQKBNR b KQkq - 0 2"),
            Opening(OpeningId.KINGS_INDIAN, "rnbqkb1r/pppppp1p/5np1/8/2PP4/8/PP2PPPP/RNBQKBNR w KQkq - 0 3"),
        )
    }
}
