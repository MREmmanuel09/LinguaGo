package dev.linguago.feature.lesson

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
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
                                        heading = "Ejemplos de la lección",
                                        body = "Así se ven las estructuras que vas a practicar.",
                                        examples =
                                            listOf(
                                                LessonBriefExampleUi(
                                                    source = "Estábamos esperando.",
                                                    target = "We were waiting.",
                                                    note = "Ilustra «Past continuous vs past simple».",
                                                ),
                                            ),
                                    ),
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

        compose.onNodeWithText("Ejemplos de la lección").assertExists()
        compose.onNodeWithText("We were waiting.").assertExists()
        compose.onAllNodesWithText("Future forms").onFirst().assertExists()
        compose.onAllNodesWithText("Question tags").onFirst().assertExists()
        // Regla y ejemplos viven en la misma tarjeta (pareados).
        compose
            .onNodeWithText("will, going to y presente continuo para planes; tags para confirmar.")
            .assertExists()
        compose.onAllNodesWithText("Ejemplo 1").onFirst().assertExists()
        compose.onNodeWithText("We're meeting on Saturday, aren't we?").assertExists()
        compose.onAllNodesWithText("Ejemplo 2").onFirst().assertExists()
        compose.onNodeWithText("See you later.").assertExists()
        compose.onNodeWithText("Nos vemos luego.").assertExists()
        compose.onNodeWithText("Empezar lección").assertIsDisplayed()
    }
}
