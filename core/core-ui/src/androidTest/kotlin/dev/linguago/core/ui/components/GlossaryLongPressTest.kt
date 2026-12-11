package dev.linguago.core.ui.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.linguago.core.ui.theme.LinguaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Long-press de glosario en fichas y opciones sin alterar la selección. */
@RunWith(AndroidJUnit4::class)
class GlossaryLongPressTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun long_press_en_ficha_muestra_la_traduccion_sin_seleccionar() {
        var toggles = 0
        compose.setContent {
            LinguaTheme {
                TokenChip(
                    token = "concerts",
                    selected = false,
                    onToggle = { toggles += 1 },
                    translations = listOf("conciertos"),
                )
            }
        }

        compose.onNodeWithText("concerts").performTouchInput { longClick() }

        compose.onNodeWithText("conciertos").assertExists()
        assertEquals(0, toggles)
    }

    @Test
    fun long_press_en_opcion_muestra_la_traduccion_sin_elegir() {
        var picks = 0
        compose.setContent {
            LinguaTheme {
                OptionCard(
                    text = "politer than",
                    selected = false,
                    onClick = { picks += 1 },
                    translations = listOf("más educado que"),
                )
            }
        }

        compose.onNodeWithText("politer than").performTouchInput { longClick() }

        compose.onNodeWithText("más educado que").assertExists()
        assertEquals(0, picks)
    }
}
