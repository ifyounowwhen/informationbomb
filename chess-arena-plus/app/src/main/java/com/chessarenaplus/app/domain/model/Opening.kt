package com.chessarenaplus.app.domain.model

/** Ad ve açıklamalar çevrilebilir olsun diye burada değil, arayüz katmanındaki kaynaklardadır. */
enum class OpeningId { ITALIAN, SPANISH, SICILIAN, FRENCH, CARO_KANN, QUEENS_GAMBIT, KINGS_INDIAN }

data class Opening(val id: OpeningId, val fen: String)
