package dev.linguago.core.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Garantiza que ningún slot tipográfico caiga a Roboto (B-12, V-08) y que se
 * respete el reparto editorial de ADR-066: Fraunces en titulares, Nunito en
 * texto de UI.
 */
class LinguaTypographyTest {
    private fun assertFamily(
        expected: FontFamily,
        style: TextStyle,
        name: String,
    ) {
        assertEquals("$name debe usar $expected", expected, style.fontFamily)
    }

    @Test
    fun los_titulares_usan_fraunces() {
        assertFamily(Fraunces, LinguaTypography.displayLarge, "displayLarge")
        assertFamily(Fraunces, LinguaTypography.displayMedium, "displayMedium")
        assertFamily(Fraunces, LinguaTypography.displaySmall, "displaySmall")
        assertFamily(Fraunces, LinguaTypography.headlineLarge, "headlineLarge")
        assertFamily(Fraunces, LinguaTypography.headlineMedium, "headlineMedium")
        assertFamily(Fraunces, LinguaTypography.headlineSmall, "headlineSmall")
        assertFamily(Fraunces, LinguaTypography.titleLarge, "titleLarge")
    }

    @Test
    fun el_texto_de_ui_usa_nunito() {
        assertFamily(Nunito, LinguaTypography.titleMedium, "titleMedium")
        assertFamily(Nunito, LinguaTypography.titleSmall, "titleSmall")
        assertFamily(Nunito, LinguaTypography.bodyLarge, "bodyLarge")
        assertFamily(Nunito, LinguaTypography.bodyMedium, "bodyMedium")
        assertFamily(Nunito, LinguaTypography.bodySmall, "bodySmall")
        assertFamily(Nunito, LinguaTypography.labelLarge, "labelLarge")
        assertFamily(Nunito, LinguaTypography.labelMedium, "labelMedium")
        assertFamily(Nunito, LinguaTypography.labelSmall, "labelSmall")
    }
}
