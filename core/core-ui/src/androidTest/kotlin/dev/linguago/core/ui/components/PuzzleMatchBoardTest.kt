package dev.linguago.core.ui.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.linguago.core.ui.theme.LinguaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Validación inmediata por par: bloqueo verde de aciertos y flash de error. */
@RunWith(AndroidJUnit4::class)
class PuzzleMatchBoardTest {
    @get:Rule
    val compose = createComposeRule()

    private val pairs =
        listOf(
            PuzzlePairUi(left = "hola", right = "Hello"),
            PuzzlePairUi(left = "adiós", right = "Goodbye"),
            PuzzlePairUi(left = "gracias", right = "Thanks"),
        )

    private fun board(
        selectedLeft: Int? = null,
        selectedRight: Int? = null,
        matched: Map<Int, Int> = emptyMap(),
        wrongPair: Pair<Int, Int>? = null,
    ) {
        compose.setContent {
            LinguaTheme {
                PuzzleMatchBoard(
                    pairs = pairs,
                    shuffledRights = listOf(0, 1, 2),
                    selectedLeft = selectedLeft,
                    selectedRight = selectedRight,
                    matched = matched,
                    wrongPair = wrongPair,
                    onSelectLeft = {},
                    onMatchRight = {},
                )
            }
        }
    }

    @Test
    fun un_par_acertado_queda_bloqueado_en_verde() {
        val matched = mutableStateOf(mapOf(0 to 0))
        compose.setContent {
            LinguaTheme {
                PuzzleMatchBoard(
                    pairs = pairs,
                    shuffledRights = listOf(0, 1, 2),
                    selectedLeft = null,
                    matched = matched.value,
                    onSelectLeft = {},
                    onMatchRight = {},
                )
            }
        }

        compose.runOnIdle { assertEquals(mapOf(0 to 0), matched.value) }
        compose
            .onNodeWithText("hola")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Pareja correcta"))
        // El resto sigue disponible para emparejar.
        compose.onNodeWithText("Goodbye").assertIsDisplayed()
    }

    @Test
    fun todos_los_pares_resueltos_quedan_bloqueados_en_verde() {
        board(matched = mapOf(0 to 0, 1 to 1, 2 to 2))

        listOf("hola", "adiós", "gracias").forEach { word ->
            compose
                .onNodeWithText(word)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Pareja correcta"))
        }
    }

    @Test
    fun el_modo_de_validacion_inmediata_no_deja_boton_de_comprobar() {
        board(matched = mapOf(0 to 0))

        compose.onNodeWithText("Comprobar").assertDoesNotExist()
    }

    @Test
    fun un_fallo_muestra_error_y_no_borra_los_pares_acertados() {
        board(
            selectedLeft = 2,
            selectedRight = 1,
            matched = mapOf(0 to 0),
            wrongPair = 2 to 1,
        )

        compose
            .onNodeWithText("gracias")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Pareja incorrecta"))
        compose
            .onNodeWithText("Goodbye")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Pareja incorrecta"))
        // El par ya acertado se conserva en verde.
        compose
            .onNodeWithText("hola")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Pareja correcta"))
    }
}
