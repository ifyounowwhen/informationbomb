package com.chessarenaplus.app.core.designsystem.component

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import com.chessarenaplus.app.domain.model.PieceType

/** Taş çizimleri bu proje için hazırlanmıştır; 45x45 birimlik bir alana göredir. */
internal class PieceShape(val body: Path, val detail: Path?)

internal const val PIECE_VIEWPORT = 45f

private const val BASE = "M11 39 L34 39 L34 36.5 Q34 34 31.5 34 L13.5 34 Q11 34 11 36.5 Z"

private val shapes: Map<PieceType, PieceShape> by lazy {
    mapOf(
        PieceType.PAWN to shape(
            "M18 19 H27 L26 21.5 Q27 29 32 34 H13 Q18 29 19 21.5 Z " +
                "M22.5 8 a5.5 5.5 0 1 1 0 11 a5.5 5.5 0 1 1 0 -11 Z",
        ),
        PieceType.KNIGHT to shape(
            "M14 34 C14 27 21 25 21.5 20 C18 21.5 16 23.5 13.5 24.5 C11 25 9.5 22.5 10.5 20.5 " +
                "C13 17 13.5 12 18 9.5 L18.5 6 L21.5 9 C30 9.5 34 18 32.5 34 Z",
            detail = "M17.5 14 L18.6 14.6 M25 13 C28.5 17 29.5 23 29 30",
        ),
        PieceType.BISHOP to shape(
            "M22.5 10 C29 14 31 19 29 23.5 L26.5 26 L29 34 H16 L18.5 26 L16 23.5 C14 19 16 14 22.5 10 Z " +
                "M22.5 5.5 a2.3 2.3 0 1 1 0 4.6 a2.3 2.3 0 1 1 0 -4.6 Z",
            detail = "M22.5 15 V22 M19.5 18.5 H25.5 M18.5 26 H26.5",
        ),
        PieceType.ROOK to shape(
            "M12 9 H16.5 V12 H20.3 V9 H24.7 V12 H28.5 V9 H33 V16 L30 19 L31 31 L33 34 H12 L14 31 L15 19 L12 16 Z",
            detail = "M15 19 H30 M14 31 H31",
        ),
        PieceType.QUEEN to shape(
            "M8.5 13 L15 22 L15.5 10.5 L20.5 21 L22.5 9 L24.5 21 L29.5 10.5 L30 22 L36.5 13 L32 30 L33 34 H12 L13 30 Z " +
                "M22.5 5.5 a2 2 0 1 1 0 4 a2 2 0 1 1 0 -4 Z " +
                "M15.2 7.5 a2 2 0 1 1 0 4 a2 2 0 1 1 0 -4 Z " +
                "M29.8 7.5 a2 2 0 1 1 0 4 a2 2 0 1 1 0 -4 Z " +
                "M8 10 a2 2 0 1 1 0 4 a2 2 0 1 1 0 -4 Z " +
                "M37 10 a2 2 0 1 1 0 4 a2 2 0 1 1 0 -4 Z",
            detail = "M13 30 H32",
        ),
        PieceType.KING to shape(
            "M22.5 14 C27 14 26 17 26 18 C32 14 38 18 35.5 24 C34 28 32 30 32 34 H13 " +
                "C13 30 11 28 9.5 24 C7 18 13 14 19 18 C19 17 18 14 22.5 14 Z " +
                "M21.2 4.5 H23.8 V7 H26.3 V9.6 H23.8 V14 H21.2 V9.6 H18.7 V7 H21.2 Z",
            detail = "M22.5 19 V29 M13 30 Q22.5 27.5 32 30",
        ),
    )
}

private fun shape(body: String, detail: String? = null) =
    PieceShape(parse("$body $BASE"), detail?.let(::parse))

private fun parse(data: String): Path = PathParser().parsePathString(data).toPath()

internal fun shapeOf(type: PieceType): PieceShape = shapes.getValue(type)
