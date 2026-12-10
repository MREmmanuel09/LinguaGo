package dev.linguago.core.ui.components

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.linguago.core.ui.theme.LinguaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Burbuja conversacional del enunciado: contexto, texto y slot acoplado. */
@RunWith(AndroidJUnit4::class)
class DialoguePromptBubbleTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun muestra_contexto_enunciado_y_contenido_extra() {
        compose.setContent {
            LinguaTheme {
                DialoguePromptBubble(
                    prompt = "¿Quedamos el sábado?",
                    context = "Planear el fin de semana",
                    trailing = { Text(text = "reproductor") },
                )
            }
        }

        compose.onNodeWithText("Planear el fin de semana").assertIsDisplayed()
        compose.onNodeWithText("¿Quedamos el sábado?").assertIsDisplayed()
        compose.onNodeWithText("reproductor").assertIsDisplayed()
        compose.onNodeWithText("L").assertIsDisplayed()
    }

    @Test
    fun sin_contexto_ni_slot_solo_muestra_la_burbuja() {
        compose.setContent {
            LinguaTheme {
                DialoguePromptBubble(prompt = "Describe tu rutina.")
            }
        }

        compose.onNodeWithText("Describe tu rutina.").assertIsDisplayed()
    }
}
