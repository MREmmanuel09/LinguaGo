package dev.linguago.core.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.linguago.core.ui.theme.LinguaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tap de glosario preciso: traducción + audio, botón «Escuchar» y TalkBack. */
@RunWith(AndroidJUnit4::class)
class GlossedTextTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun el_tap_muestra_la_traduccion_y_reproduce_el_audio_una_vez() {
        var plays = 0
        var playedTerm: String? = null
        compose.setContent {
            LinguaTheme {
                GlossedText(
                    text = "hello",
                    tokens = listOf(GlossedToken(text = "hello", start = 0, end = 5)),
                    infoFor = { token ->
                        if (token.text == "hello") {
                            WordGlossaryInfo(
                                term = "hello",
                                translations = listOf("hola"),
                                pronunciationLabel = "/həˈləʊ/",
                                alternatives = listOf("buenas"),
                            )
                        } else {
                            null
                        }
                    },
                    onPlayAudio = { info ->
                        plays += 1
                        playedTerm = info.term
                    },
                )
            }
        }

        compose.onNodeWithText("hello").performTouchInput { click() }

        compose.onNodeWithText("hola").assertExists()
        compose.onNodeWithText("/həˈləʊ/").assertExists()
        compose.onNodeWithText("También: buenas").assertExists()
        assertEquals(1, plays)
        assertEquals("hello", playedTerm)
    }

    @Test
    fun el_boton_escuchar_del_tooltip_reproduce_de_nuevo() {
        var plays = 0
        compose.setContent {
            LinguaTheme {
                GlossedText(
                    text = "hello",
                    tokens = listOf(GlossedToken(text = "hello", start = 0, end = 5)),
                    infoFor = { token ->
                        WordGlossaryInfo(
                            term = token.text,
                            translations = listOf("hola"),
                        )
                    },
                    onPlayAudio = { plays += 1 },
                )
            }
        }

        compose.onNodeWithText("hello").performTouchInput { click() }
        assertEquals(1, plays)

        compose.onNodeWithContentDescription("Escuchar pronunciación").performClick()

        assertEquals(2, plays)
    }

    @Test
    fun sin_info_el_tap_avisa_en_vez_de_quedar_mudo() {
        var plays = 0
        compose.setContent {
            LinguaTheme {
                GlossedText(
                    text = "hello",
                    tokens = listOf(GlossedToken(text = "hello", start = 0, end = 5)),
                    infoFor = { null },
                    onPlayAudio = { plays += 1 },
                )
            }
        }

        compose.onNodeWithText("hello").performTouchInput { click() }

        compose.onNodeWithText("Sin traducción en el glosario").assertExists()
        assertEquals(0, plays)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun talkback_expone_la_accion_escuchar_palabra() {
        var plays = 0
        var playedTerm: String? = null
        compose.setContent {
            LinguaTheme {
                GlossedText(
                    text = "hello",
                    tokens = listOf(GlossedToken(text = "hello", start = 0, end = 5)),
                    infoFor = { token ->
                        WordGlossaryInfo(term = token.text, translations = listOf("hola"))
                    },
                    onPlayAudio = { info ->
                        plays += 1
                        playedTerm = info.term
                    },
                )
            }
        }

        compose
            .onNodeWithText("hello")
            .performCustomAccessibilityActionWithLabel("Escuchar palabra")

        assertEquals(1, plays)
        assertEquals("hello", playedTerm)
    }
}
