package dev.linguago.feature.lesson

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.linguago.core.domain.logic.FreeSpeakingFeedback
import dev.linguago.core.domain.logic.FreeSpeakingVerdict
import dev.linguago.core.ui.components.FreeSpeakingPanel
import dev.linguago.core.ui.theme.LinguaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Jerarquía visible del repaso oral: entendido, resultado y autoevaluación. */
@RunWith(AndroidJUnit4::class)
class FreeSpeakingPanelTest {
    @get:Rule
    val compose = createComposeRule()

    private val modelAnswer = "Last year I made a decision and changed jobs to keep growing."

    private fun reviewPanel(writtenMode: Boolean = false) {
        compose.setContent {
            LinguaTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    FreeSpeakingPanel(
                        prompt = "Cuenta una decisión difícil.",
                        speechAvailable = true,
                        recording = false,
                        waveform = emptyList(),
                        liveKeywords = emptyList(),
                        partialTranscript = "",
                        transcript = "Last year I changed jobs because I wanted to learn",
                        durationMillis = 12_000,
                        feedback =
                            FreeSpeakingFeedback(
                                passes = true,
                                tokenCount = 10,
                                coveredClusters = 1,
                                totalClusters = 3,
                                detectedGrammarRefs = emptyList(),
                                wpm = 110.0,
                                verdict = FreeSpeakingVerdict.Pass,
                            ),
                        detectedGrammarLabels = listOf("Conector de causa"),
                        modelAnswer = modelAnswer,
                        criteria = listOf("Fluidez", "Vocabulario", "Ideas"),
                        selfAssessment = emptyMap(),
                        audioAvailable = true,
                        writtenMode = writtenMode,
                        onStart = {},
                        onStop = {},
                        onRate = { _, _ -> },
                        onPlayModel = {},
                        onSkip = {},
                    )
                }
            }
        }
    }

    @Test
    fun tras_evaluar_se_ven_lo_entendido_y_la_autoevaluacion() {
        reviewPanel()

        compose.onNodeWithText("Lo que entendimos").assertIsDisplayed()
        compose.onNodeWithText("Tu resultado").assertIsDisplayed()
        // La sugerencia aparece con 1 de 3 ideas clave.
        compose
            .onNodeWithText("Sugerencia: menciona por qué vale la pena o pon un ejemplo para sumar otra idea clave.")
            .assertIsDisplayed()
        compose.onNodeWithText("Autoevaluación").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun en_modo_escribir_el_resultado_ofrece_editar_respuesta() {
        reviewPanel(writtenMode = true)

        compose.onNodeWithText("Editar respuesta").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Reintentar grabación").assertDoesNotExist()
    }

    @Test
    fun la_respuesta_modelo_esta_plegada_y_se_despliega() {
        reviewPanel()

        compose.onNodeWithText("Ver respuesta modelo ▾").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(modelAnswer).assertDoesNotExist()

        compose.onNodeWithText("Ver respuesta modelo ▾").performClick()

        compose.onNodeWithText("Ocultar respuesta modelo ▴").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(modelAnswer).assertExists()
        compose.onNodeWithText("Escuchar modelo").assertExists()
    }
}
