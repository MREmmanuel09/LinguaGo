package dev.linguago.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gramática de Vosk para sesgar el STT hacia la frase esperada. */
class VoskGrammarTest {
    @Test
    fun sinPistasNoHayGramatica() {
        assertNull(VoskGrammar.fromHints(emptyList()))
        assertNull(VoskGrammar.fromHints(listOf("   ", "")))
    }

    @Test
    fun incluyeLaFraseSusPalabrasYElTokenDesconocido() {
        assertEquals(
            "[\"nice to meet you\",\"nice\",\"to\",\"meet\",\"you\",\"[unk]\"]",
            VoskGrammar.fromHints(listOf("Nice to meet you")),
        )
    }

    @Test
    fun deduplicaFrasesYPalabras() {
        val grammar = VoskGrammar.fromHints(listOf("good evening", "Good evening", "good night"))
        assertEquals(
            "[\"good evening\",\"good night\",\"good\",\"evening\",\"night\",\"[unk]\"]",
            grammar,
        )
    }

    @Test
    fun escapaComillasYBackslashes() {
        val grammar = VoskGrammar.fromHints(listOf("di \"hola\" \\ ya"))!!
        assertTrue(grammar, grammar.contains("\"di \\\"hola\\\" \\\\ ya\""))
    }

    @Test
    fun limpiaElTokenDesconocidoDeLaTranscripcion() {
        assertEquals("hello world", cleanVoskText("hello [unk] world"))
        assertEquals("", cleanVoskText("[unk]"))
        assertEquals("uno dos", cleanVoskText("  uno   dos  "))
    }
}
