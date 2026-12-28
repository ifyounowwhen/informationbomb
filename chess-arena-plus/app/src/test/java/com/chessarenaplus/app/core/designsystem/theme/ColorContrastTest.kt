package com.chessarenaplus.app.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Metin/zemin çiftleri WCAG AA eşiğini (4.5:1) karşılamalıdır. */
class ColorContrastTest {

    @Test
    fun `acik tema okunabilir`() = assertReadable(LightColors)

    @Test
    fun `koyu tema okunabilir`() = assertReadable(DarkColors)

    @Test
    fun `yesil kart uzerindeki metinler okunabilir`() {
        assertContrast("krem/yeşil", Cream.luminance(), ClubGreen.luminance())
        assertContrast("altın/yeşil", Gold.luminance(), ClubGreen.luminance())
    }

    private fun assertReadable(scheme: ColorScheme) = with(scheme) {
        listOf(
            Triple("primary", onPrimary, primary),
            Triple("primaryContainer", onPrimaryContainer, primaryContainer),
            Triple("secondary", onSecondary, secondary),
            Triple("secondaryContainer", onSecondaryContainer, secondaryContainer),
            Triple("tertiary", onTertiary, tertiary),
            Triple("tertiaryContainer", onTertiaryContainer, tertiaryContainer),
            Triple("surface", onSurface, surface),
            Triple("surfaceVariant/surface", onSurfaceVariant, surface),
            Triple("surfaceVariant/container", onSurfaceVariant, surfaceContainer),
        ).forEach { (name, text, background) ->
            assertContrast(name, text.luminance(), background.luminance())
        }
    }

    private fun assertContrast(name: String, first: Float, second: Float) {
        val ratio = (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
        assertTrue("$name kontrastı düşük: $ratio", ratio >= 4.5f)
    }
}
