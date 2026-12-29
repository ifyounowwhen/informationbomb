package com.chessarenaplus.app.feature.home

import androidx.annotation.StringRes
import com.chessarenaplus.app.R
import com.chessarenaplus.app.domain.model.OpeningId

internal class OpeningTexts(
    @StringRes val name: Int,
    @StringRes val moves: Int,
    @StringRes val idea: Int,
)

internal val OpeningId.texts: OpeningTexts
    get() = when (this) {
        OpeningId.ITALIAN -> OpeningTexts(
            R.string.opening_italian_name, R.string.opening_italian_moves, R.string.opening_italian_idea,
        )
        OpeningId.SPANISH -> OpeningTexts(
            R.string.opening_spanish_name, R.string.opening_spanish_moves, R.string.opening_spanish_idea,
        )
        OpeningId.SICILIAN -> OpeningTexts(
            R.string.opening_sicilian_name, R.string.opening_sicilian_moves, R.string.opening_sicilian_idea,
        )
        OpeningId.FRENCH -> OpeningTexts(
            R.string.opening_french_name, R.string.opening_french_moves, R.string.opening_french_idea,
        )
        OpeningId.CARO_KANN -> OpeningTexts(
            R.string.opening_caro_kann_name, R.string.opening_caro_kann_moves, R.string.opening_caro_kann_idea,
        )
        OpeningId.QUEENS_GAMBIT -> OpeningTexts(
            R.string.opening_queens_gambit_name,
            R.string.opening_queens_gambit_moves,
            R.string.opening_queens_gambit_idea,
        )
        OpeningId.KINGS_INDIAN -> OpeningTexts(
            R.string.opening_kings_indian_name,
            R.string.opening_kings_indian_moves,
            R.string.opening_kings_indian_idea,
        )
    }
