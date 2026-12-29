package com.chessarenaplus.app.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** Marka kimliği sabit kalsın diye Android 12+ dinamik renkleri bilinçli olarak kullanılmaz. */
@Composable
fun ChessArenaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ChessArenaTypography,
        content = content,
    )
}
