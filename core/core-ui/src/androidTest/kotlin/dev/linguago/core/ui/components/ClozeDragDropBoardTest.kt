package dev.linguago.core.ui.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.linguago.core.domain.logic.ClozePassageParser
import dev.linguago.core.ui.theme.LinguaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Hueco activo y alternancia tap/tap-deshacer del tablero de cloze. */
@RunWith(AndroidJUnit4::class)
class ClozeDragDropBoardTest {
    @get:Rule
    val compose = createComposeRule()

    private val segments = ClozePassageParser.parse("Deberíamos {{b1}} la reunión y {{b2}} el informe.")

    @Test
    fun tap_en_ficha_rellena_el_hueco_activo_y_avanza_al_siguiente() {
        val filled = mutableStateOf<Map<String, String>>(emptyMap())

        compose.setContent {
            LinguaTheme {
                ClozeDragDropBoard(
                    segments = segments,
                    options = listOf("reschedule", "cancel"),
                    filled = filled.value,
                    onAssign = { blankId, option -> filled.value = filled.value + (blankId to option) },
                    onClearBlank = { blankId -> filled.value = filled.value - blankId },
                    touchExplorationOverride = true,
                )
            }
        }

        compose.onNodeWithContentDescription("Hueco 1, activo, vacío").assertIsDisplayed()

        compose.onNodeWithText("reschedule").performClick()

        compose.runOnIdle { assertEquals(mapOf("b1" to "reschedule"), filled.value) }
        compose.onNodeWithContentDescription("Hueco 2, activo, vacío").assertIsDisplayed()
    }

    @Test
    fun la_frase_se_renderiza_como_oracion_continua_inline() {
        compose.setContent {
            LinguaTheme {
                ClozeDragDropBoard(
                    segments = segments,
                    options = listOf("reschedule", "cancel"),
                    filled = emptyMap(),
                    onAssign = { _, _ -> },
                    onClearBlank = {},
                    touchExplorationOverride = true,
                )
            }
        }

        // Cada palabra es un ítem inline del mismo flujo, no un bloque aparte.
        compose.onNodeWithText("Deberíamos").assertIsDisplayed()
        compose.onNodeWithText("reunión").assertIsDisplayed()
        compose.onNodeWithText("informe.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Hueco 1, activo, vacío").assertIsDisplayed()
        compose.onNodeWithContentDescription("Hueco 2, vacío").assertIsDisplayed()
    }

    @Test
    fun tap_en_hueco_lleno_libera_la_ficha_y_lo_deja_activo() {
        val filled = mutableStateOf<Map<String, String>>(mapOf("b1" to "reschedule", "b2" to "cancel"))

        compose.setContent {
            LinguaTheme {
                ClozeDragDropBoard(
                    segments = segments,
                    options = listOf("reschedule", "cancel"),
                    filled = filled.value,
                    onAssign = { blankId, option -> filled.value = filled.value + (blankId to option) },
                    onClearBlank = { blankId -> filled.value = filled.value - blankId },
                    touchExplorationOverride = true,
                )
            }
        }

        compose.onNodeWithContentDescription("Hueco 2: cancel").performClick()

        compose.runOnIdle { assertEquals(mapOf("b1" to "reschedule"), filled.value) }
        compose.onNodeWithContentDescription("Hueco 2, activo, vacío").assertIsDisplayed()
        compose.onNodeWithText("cancel").assertIsDisplayed()
    }
}
