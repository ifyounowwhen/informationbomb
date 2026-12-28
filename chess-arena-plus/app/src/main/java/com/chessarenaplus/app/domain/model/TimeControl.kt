package com.chessarenaplus.app.domain.model

enum class RatingCategory { BULLET, BLITZ, RAPID }

/**
 * Bir oyunun süre ayarı. [notation] "3+2" biçimindedir: dakika + hamle başına saniye.
 */
data class TimeControl(val initialSeconds: Int, val incrementSeconds: Int) {

    init {
        require(initialSeconds > 0) { "Başlangıç süresi pozitif olmalı: $initialSeconds" }
        require(incrementSeconds >= 0) { "Artış negatif olamaz: $incrementSeconds" }
    }

    /** Kategori, 40 hamlelik bir oyunda oyuncu başına düşen tahmini süreye göre belirlenir. */
    val category: RatingCategory
        get() {
            val estimatedSeconds = initialSeconds + ESTIMATED_MOVES * incrementSeconds
            return when {
                estimatedSeconds < BLITZ_FROM_SECONDS -> RatingCategory.BULLET
                estimatedSeconds < RAPID_FROM_SECONDS -> RatingCategory.BLITZ
                else -> RatingCategory.RAPID
            }
        }

    val notation: String
        get() {
            val minutes = initialSeconds / 60
            val seconds = initialSeconds % 60
            val initial = if (seconds == 0) "$minutes" else "$minutes:${seconds.toString().padStart(2, '0')}"
            return "$initial+$incrementSeconds"
        }

    companion object {
        private const val ESTIMATED_MOVES = 40
        private const val BLITZ_FROM_SECONDS = 180
        private const val RAPID_FROM_SECONDS = 480

        val presets: List<TimeControl> = listOf(
            TimeControl(60, 0),
            TimeControl(120, 1),
            TimeControl(180, 0),
            TimeControl(180, 2),
            TimeControl(300, 0),
            TimeControl(600, 0),
            TimeControl(900, 10),
        )
    }
}
