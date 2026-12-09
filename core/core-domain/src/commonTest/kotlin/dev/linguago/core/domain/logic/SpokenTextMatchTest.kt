package dev.linguago.core.domain.logic

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tolerancia del STT en respuestas habladas (casi nativo no es exacto). */
public class SpokenTextMatchTest {
    @Test
    public fun nearMissFlagsAlmostCorrectRepeats() {
        assertTrue(SpokenTextMatch.isNearMiss("nice meeting you", "Nice to meet you"))
        assertFalse(SpokenTextMatch.isNearMiss("completely different phrase", "Good evening"))
        // Lo que ya aprueba no es un "casi".
        assertFalse(SpokenTextMatch.isNearMiss("good evenin", "Good evening"))
    }

    @Test
    public fun exactPhraseMatches() {
        assertTrue(SpokenTextMatch.isCloseEnough("Good evening", "Good evening"))
    }

    @Test
    public fun ignoresCasePunctuationAndDiacritics() {
        assertTrue(SpokenTextMatch.isCloseEnough("buenas tardes!", "Buenas tardes"))
        assertTrue(SpokenTextMatch.isCloseEnough("¿Cómo estás?", "Como estas"))
    }

    @Test
    public fun toleratesOneSttErrorInShortPhrase() {
        // El STT se come la terminación: la pronunciación era correcta.
        assertTrue(SpokenTextMatch.isCloseEnough("good evenin", "Good evening"))
        // Confusión típica de una letra.
        assertTrue(SpokenTextMatch.isCloseEnough("helo", "hello"))
    }

    @Test
    public fun toleratesWordJoining() {
        assertTrue(SpokenTextMatch.isCloseEnough("iam hungry", "I am hungry"))
    }

    @Test
    public fun acceptsHomophonesWithTheSameSound() {
        assertTrue(SpokenTextMatch.isCloseEnough("their", "there"))
        assertTrue(SpokenTextMatch.isCloseEnough("met", "meet"))
        assertTrue(SpokenTextMatch.isCloseEnough("too", "to"))
    }

    @Test
    public fun shortParticlesStillRequireTheSameSound() {
        assertFalse(SpokenTextMatch.isCloseEnough("わ", "は"))
        assertFalse(SpokenTextMatch.isCloseEnough("e", "a"))
    }

    @Test
    public fun rejectsMissingContentWord() {
        assertFalse(SpokenTextMatch.isCloseEnough("nice to meet", "Nice to meet you"))
    }

    @Test
    public fun rejectsUnrelatedPhrase() {
        assertFalse(SpokenTextMatch.isCloseEnough("good morning", "Good evening"))
        assertFalse(SpokenTextMatch.isCloseEnough("hola", "buenas tardes"))
    }

    @Test
    public fun rejectsEmptyTranscript() {
        assertFalse(SpokenTextMatch.isCloseEnough("", "Good evening"))
        assertFalse(SpokenTextMatch.isCloseEnough("   ", "Good evening"))
        assertFalse(SpokenTextMatch.isCloseEnough("Good evening", ""))
    }

    @Test
    public fun worksForJapaneseByCharacters() {
        assertTrue(SpokenTextMatch.isCloseEnough("わたしはがくせい", "わたしはがくせいです"))
        assertFalse(SpokenTextMatch.isCloseEnough("きょうはいいてんき", "わたしはがくせいです"))
    }

    @Test
    public fun longPhraseAllowsAFewErrorsButNotAChunk() {
        val target = "I have been learning English for two years"
        assertTrue(SpokenTextMatch.isCloseEnough("I've been learning English for two years", target))
        assertFalse(SpokenTextMatch.isCloseEnough("I have been learning French for two years", target))
    }
}
