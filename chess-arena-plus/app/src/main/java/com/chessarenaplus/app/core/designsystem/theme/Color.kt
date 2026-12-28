package com.chessarenaplus.app.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Marka paleti. Ekranlar bunları değil, MaterialTheme.colorScheme rollerini kullanır. */
val ClubGreen = Color(0xFF183D32)
val Cream = Color(0xFFF1E8D5)
val Wood = Color(0xFFA87950)
val Gold = Color(0xFFC9A44C)
val Anthracite = Color(0xFF202522)

// Paletten türetilen tonlar: metin kontrastını sağlamak için gereklidir.
private val CreamLight = Color(0xFFFAF5EA)
private val CreamDeep = Color(0xFFE5D9C0)
private val GreenMist = Color(0xFFCFDDD3)
private val GreenLight = Color(0xFF9CC5B2)
private val GreenDeep = Color(0xFF245446)
private val WoodDark = Color(0xFF7A5230)
private val WoodLight = Color(0xFFDDB68F)
private val AnthraciteRaised = Color(0xFF2B322E)
private val AnthraciteHigh = Color(0xFF38413C)

internal val LightColors = lightColorScheme(
    primary = ClubGreen,
    onPrimary = Cream,
    primaryContainer = GreenMist,
    onPrimaryContainer = ClubGreen,
    secondary = WoodDark,
    onSecondary = CreamLight,
    secondaryContainer = CreamDeep,
    onSecondaryContainer = Color(0xFF4A2F18),
    tertiary = Gold,
    onTertiary = Anthracite,
    tertiaryContainer = Color(0xFFF0DDA8),
    onTertiaryContainer = Color(0xFF453500),
    background = Cream,
    onBackground = Anthracite,
    surface = Cream,
    onSurface = Anthracite,
    surfaceVariant = CreamDeep,
    onSurfaceVariant = Color(0xFF4C4A40),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CreamLight,
    surfaceContainer = CreamLight,
    surfaceContainerHigh = Color(0xFFEBE0CA),
    surfaceContainerHighest = CreamDeep,
    outline = Color(0xFF7D7663),
    outlineVariant = Color(0xFFD2C5A9),
)

internal val DarkColors = darkColorScheme(
    primary = GreenLight,
    onPrimary = Color(0xFF0B2A21),
    primaryContainer = GreenDeep,
    onPrimaryContainer = Cream,
    secondary = WoodLight,
    onSecondary = Color(0xFF422A14),
    secondaryContainer = Color(0xFF55402D),
    onSecondaryContainer = Cream,
    tertiary = Gold,
    onTertiary = Anthracite,
    tertiaryContainer = Color(0xFF5A4715),
    onTertiaryContainer = Color(0xFFF6E3AE),
    background = Anthracite,
    onBackground = Cream,
    surface = Anthracite,
    onSurface = Cream,
    surfaceVariant = AnthraciteHigh,
    onSurfaceVariant = Color(0xFFCDC6B5),
    surfaceContainerLowest = Color(0xFF181C1A),
    surfaceContainerLow = AnthraciteRaised,
    surfaceContainer = AnthraciteRaised,
    surfaceContainerHigh = Color(0xFF313934),
    surfaceContainerHighest = AnthraciteHigh,
    outline = Color(0xFF969080),
    outlineVariant = Color(0xFF4A524D),
)
