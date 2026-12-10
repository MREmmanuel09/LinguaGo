package dev.linguago.core.ui.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.linguago.core.ui.theme.LinguaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Long-press de palabras: traducciones del glosario y aviso si no hay entrada. */
@RunWith(AndroidJUnit4::class)
class WordGlossaryTextTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun el_long_press_muestra_la_traduccion() {
        compose.setContent {
            LinguaTheme {
                WordGlossaryText(text = "hello", glossary = mapOf("hello" to listOf("hola", "buenas")))
            }
        }

        compose.onNodeWithText("hello").performTouchInput { longClick() }

        compose.onNodeWithText("hola").assertExists()
        compose.onNodeWithText("buenas").assertExists()
    }

    @Test
    fun sin_entrada_el_long_press_avisa_en_vez_de_no_responder() {
        compose.setContent {
            LinguaTheme {
                WordGlossaryText(text = "hello", glossary = emptyMap())
            }
        }

        compose.onNodeWithText("hello").performTouchInput { longClick() }

        compose.onNodeWithText("Sin traducción en el glosario").assertExists()
    }
}
