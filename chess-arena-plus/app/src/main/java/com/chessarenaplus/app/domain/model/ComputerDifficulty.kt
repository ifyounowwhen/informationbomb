package com.chessarenaplus.app.domain.model

/** Seviyelerin motor ayarları data/engine/StockfishPlayer.kt içindedir. */
enum class ComputerDifficulty { EASY, HARD, MASTER }

/** Bilgisayara karşı oyunun ayarı. */
data class ComputerOpponent(val difficulty: ComputerDifficulty, val humanColor: PieceColor)
