package dev.linguago.feature.lesson

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.linguago.core.ui.theme.LinguaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** La micro-clase renderiza reglas, insignias de enfoque y ejemplos numerados. */
@RunWith(AndroidJUnit4::class)
class LessonBriefScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun renderiza_reglas_ejemplos_y_enfoque() {
        compose.setContent {
            LinguaTheme {
                LessonBriefScreen(
                    brief =
                        LessonBriefUi(
                            title = "Planear el fin de semana",
                            goals = listOf("Proponer planes."),
                            focus = listOf("Future forms", "Question tags"),
                            sections =
                                listOf(
                                    LessonBriefSectionUi(
                                        heading = "Lengua en contexto",
                                        body = "will, going to y presente continuo para planes; tags para confirmar.",
                                        examples =
                                            listOf(
                                                LessonBriefExampleUi(
                                                    source = "Quedamos el sábado, ¿no?",
                                                    target = "We're meeting on Saturday, aren't we?",
                                                ),
                                                LessonBriefExampleUi(
                                                    source = "Nos vemos luego.",
                                                    target = "See you later.",
                                                ),
                                            ),
                                    ),
                                ),
                        ),
                    startLabel = "Empezar lección",
                    onStart = {},
                    onExit = {},
                )
            }
        }

        compose.onNodeWithText("Future forms").assertExists()
        compose.onNodeWithText("Question tags").assertExists()
        // Regla y ejemplos viven en la misma tarjeta (pareados).
        compose
            .onNodeWithText("will, going to y presente continuo para planes; tags para confirmar.")
            .assertExists()
        compose.onNodeWithText("Ejemplo 1").assertExists()
        compose.onNodeWithText("We're meeting on Saturday, aren't we?").assertExists()
        compose.onNodeWithText("Ejemplo 2").assertExists()
        compose.onNodeWithText("See you later.").assertExists()
        compose.onNodeWithText("Nos vemos luego.").assertExists()
        compose.onNodeWithText("Empezar lección").assertIsDisplayed()
    }
}
