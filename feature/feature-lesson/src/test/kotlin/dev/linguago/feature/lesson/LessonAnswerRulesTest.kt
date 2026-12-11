package dev.linguago.feature.lesson

import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.model.ExerciseId
import dev.linguago.core.domain.usecase.ExerciseAnswer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reglas de avance neutro (B-02) y de fichas indexadas (B-06). */
class LessonAnswerRulesTest {
    @Test
    fun `omitir voz conserva combo y no mueve contadores`() {
        val effects =
            LessonAnswerRules.effects(
                skipped = true,
                isCorrect = false,
                firstGrading = true,
                combo = 7,
            )

        assertEquals(7, effects.nextCombo)
        assertEquals(0, effects.correctDelta)
        assertEquals(0, effects.incorrectDelta)
        assertFalse(effects.addMistake)
    }

    @Test
    fun `omitir voz no altera la nota de la leccion`() {
        val before = LessonScoring.score(total = 10, correct = 8)
        val effects =
            LessonAnswerRules.effects(
                skipped = true,
                isCorrect = false,
                firstGrading = true,
                combo = 3,
            )
        val after = LessonScoring.score(total = 10, correct = 8 + effects.correctDelta)

        assertEquals(before.percentage, after.percentage)
        assertEquals(before.incorrect, after.incorrect)
    }

    @Test
    fun `el ejercicio omitido no entra en el denominador de la nota`() {
        val score =
            LessonAnswerRules.score(
                totalExercises = 7,
                skipped = 1,
                correct = 5,
            )

        assertEquals(6, score.total)
        assertEquals(1, score.incorrect)
        assertEquals(83, score.percentage)
    }

    @Test
    fun `respuesta incorrecta normal rompe combo y suma un error`() {
        val effects =
            LessonAnswerRules.effects(
                skipped = false,
                isCorrect = false,
                firstGrading = true,
                combo = 4,
            )

        assertEquals(0, effects.nextCombo)
        assertEquals(0, effects.correctDelta)
        assertEquals(1, effects.incorrectDelta)
        assertTrue(effects.addMistake)
    }

    @Test
    fun `dos fichas con el mismo texto se seleccionan por separado`() {
        val board =
            TokenBoard(
                available =
                    listOf(
                        IndexedToken(0, "la"),
                        IndexedToken(1, "la"),
                        IndexedToken(2, "casa"),
                    ),
                chosen = emptyList(),
            )

        val first = TokenBoardRules.toggle(0, board)
        assertEquals(listOf(0), first.chosen.map { token -> token.id })

        val second = TokenBoardRules.toggle(1, first)
        assertEquals(listOf(0, 1), second.chosen.map { token -> token.id })
        assertEquals(listOf(2), second.available.map { token -> token.id })
    }

    @Test
    fun `quitar una ficha repetida devuelve solo esa al tablero`() {
        val board =
            TokenBoard(
                available = listOf(IndexedToken(2, "casa")),
                chosen =
                    listOf(
                        IndexedToken(0, "la"),
                        IndexedToken(1, "la"),
                    ),
            )

        val result = TokenBoardRules.toggle(1, board)

        assertEquals(listOf(0), result.chosen.map { token -> token.id })
        assertEquals(listOf(2, 1), result.available.map { token -> token.id })
    }

    // --- Dictado escrito (ListenType): normalización y tolerancia ---

    private val expected = "let's meet outside cinema at seven"

    @Test
    fun `normaliza mayusculas signos y apostrofos curvos`() {
        assertEquals("let's meet at seven", DictationRules.normalize("  ¿Let’s   MEET at seven?!  "))
        assertEquals("don't stop", DictationRules.normalize("DON'T stop."))
    }

    @Test
    fun `conserva apostrofos internos pero recorta puntuacion de borde`() {
        assertEquals("it's fine", DictationRules.normalize("\"it's fine\","))
        assertEquals("we're here", DictationRules.normalize("we’re here;"))
    }

    @Test
    fun `dictado identico tras normalizar es Exact`() {
        assertEquals(
            DictationEvaluation.Exact,
            DictationRules.evaluate("Let’s meet outside cinema at seven.", expected),
        )
    }

    @Test
    fun `erratas de dedo en palabras largas se aprueban con advertencia`() {
        val result = DictationRules.evaluate("let's meet outiside cinemaa at seven", expected)

        assertEquals(
            DictationEvaluation.AcceptedWithTypoWarning(
                listOf(
                    WordCorrection(typed = "outiside", expected = "outside"),
                    WordCorrection(typed = "cinemaa", expected = "cinema"),
                ),
            ),
            result,
        )
    }

    @Test
    fun `cambiar una palabra corta es Incorrect`() {
        assertEquals(
            DictationEvaluation.Incorrect,
            DictationRules.evaluate("let's meet outside cinema in seven", expected),
        )
        assertEquals(
            DictationEvaluation.Incorrect,
            DictationRules.evaluate("let's meet outside cinema on seven", expected),
        )
    }

    @Test
    fun `faltar o sobrar palabras es Incorrect`() {
        assertEquals(
            DictationEvaluation.Incorrect,
            DictationRules.evaluate("let's meet outside at seven", expected),
        )
        assertEquals(
            DictationEvaluation.Incorrect,
            DictationRules.evaluate("let's meet outside cinema at seven today", expected),
        )
    }

    @Test
    fun `la tolerancia depende de la longitud de la palabra esperada`() {
        assertEquals(0, DictationRules.toleranceFor("at"))
        assertEquals(1, DictationRules.toleranceFor("meet"))
        assertEquals(2, DictationRules.toleranceFor("outside"))
        // 5 letras: dos sustituciones superan la tolerancia de 1.
        assertEquals(
            DictationEvaluation.Incorrect,
            DictationRules.evaluate("let's maat outside cinema at seven", expected),
        )
    }

    // --- Escucha y repite (SpeakRepeat): tolerancia fonética ---

    @Test
    fun `siete de ocho palabras aprueba con aviso de pronunciacion`() {
        val result =
            VoiceRepeatRules.evaluate(
                recognized = "the series that you recommended is really",
                target = "the series that you recommended is really gripping",
            )

        assertTrue(result is VoiceRepeatEvaluation.AcceptedWithPronunciationTip)
        assertEquals(
            listOf("gripping"),
            (result as VoiceRepeatEvaluation.AcceptedWithPronunciationTip).tip.missingWords,
        )
        // 7/8 = 87.5 %: por encima del 85 %, siempre ámbar aprobado.
        assertEquals(
            7f / 8f,
            VoiceRepeatRules.similarity(
                "the series that you recommended is really",
                "the series that you recommended is really gripping",
            ),
            0.001f,
        )
    }

    @Test
    fun `una coincidencia alta es Exact`() {
        assertEquals(
            VoiceRepeatEvaluation.Exact,
            VoiceRepeatRules.evaluate("we are meeting at seven", "we're meeting at seven"),
        )
    }

    @Test
    fun `menos del setenta y cinco por ciento no aprueba`() {
        assertEquals(
            VoiceRepeatEvaluation.Incorrect,
            VoiceRepeatRules.evaluate("hello", "the cat is on the table"),
        )
    }

    @Test
    fun `tolera una edicion en palabras largas pero no en cortas`() {
        // "recomended" vs "recommended": 1 edición en 11 letras.
        assertEquals(
            VoiceRepeatEvaluation.Exact,
            VoiceRepeatRules.evaluate(
                "the series that you recomended is gripping",
                "the series that you recommended is gripping",
            ),
        )
        // "sit" (3 letras) no se tolera como "sat", aunque la frase apruebe.
        val result = VoiceRepeatRules.evaluate("we sat at home", "we sit at home")
        assertTrue(result is VoiceRepeatEvaluation.AcceptedWithPronunciationTip)
        assertEquals(
            listOf("sit"),
            (result as VoiceRepeatEvaluation.AcceptedWithPronunciationTip).tip.missingWords,
        )
    }

    @Test
    fun `una palabra reconocida nunca aparece como faltante`() {
        val target = "We were waiting outside when the band started playing"
        val recognized = "we were waiting outside when the band started"

        val missing = VoiceRepeatRules.findMissingSpeechWords(recognized, target)

        assertEquals(listOf("playing"), missing)
        assertFalse("outside" in missing)
        assertTrue(
            VoiceRepeatRules.evaluate(recognized, target) is VoiceRepeatEvaluation.AcceptedWithPronunciationTip,
        )
    }

    @Test
    fun `siete de ocho palabras aprueba con el ochenta y siete y medio por ciento`() {
        val target = "we were outside when the band started playing"
        val recognized = "we were outside when the band started"

        assertEquals(0.875f, VoiceRepeatRules.similarity(recognized, target), 0.001f)
        assertTrue(
            VoiceRepeatRules.evaluate(recognized, target) is VoiceRepeatEvaluation.AcceptedWithPronunciationTip,
        )
    }

    @Test
    fun `una respuesta coherente detecta gramatica y al menos dos ideas`() {
        val text =
            "I never go to concert but it's a great idea to make in a future, " +
                "because a really like the rock bands"

        val labels = FreeSpeakingAnalyzer.b1GrammarLabels(text)
        assertTrue("Contraste (but / although)" in labels)
        assertTrue("Conector de causa (because)" in labels)
        assertTrue("Hábito / frecuencia (never / used to)" in labels)

        val clusters = listOf(listOf("concerts"), listOf("great idea"), listOf("rock bands"))
        assertTrue(FreeSpeakingAnalyzer.keyIdeasCovered(clusters, text) >= 2)
    }

    // --- Producción oral libre: aprobación calibrada ---

    @Test
    fun `doce palabras con dos ideas y uno si mas dos casi aprueban`() {
        val modelAnswer = "I've seen a series about a family that moves to a small town and the plot is really gripping"
        val minWords = FreeSpeakingRules.minExpectedWords(modelAnswer)
        val selfScore = FreeSpeakingRules.selfAssessmentScore(listOf(2, 1, 1))

        assertTrue(minWords <= 12)
        assertEquals(2.0f, selfScore, 0f)
        assertTrue(
            FreeSpeakingRules.isApproved(
                detectedWords = 12,
                matchedKeyIdeas = 2,
                selfAssessmentScore = selfScore,
                minExpectedWords = minWords,
            ),
        )
    }

    @Test
    fun `ocho palabras una idea y uno si mas dos casi aprueban`() {
        assertTrue(
            FreeSpeakingRules.isApproved(
                detectedWords = 8,
                matchedKeyIdeas = 1,
                selfAssessmentScore = FreeSpeakingRules.selfAssessmentScore(listOf(2, 1, 1)),
                minExpectedWords = 7,
            ),
        )
        // Sin ideas clave o con autoevaluación menor no hay aprobación.
        assertFalse(FreeSpeakingRules.isApproved(8, 0, 2.0f, 7))
        assertFalse(FreeSpeakingRules.isApproved(8, 1, 1f, 7))
    }

    @Test
    fun `las ideas clave se detectan con tolerancia fonetica`() {
        val clusters = listOf(listOf("outside the cinema"), listOf("a lot of people"))

        assertEquals(1, FreeSpeakingAnalyzer.keyIdeasCovered(clusters, "we met outsside the cinemaa at seven"))
        assertEquals(1, FreeSpeakingAnalyzer.keyIdeasCovered(clusters, "there were a lot of people"))
        assertEquals(0, FreeSpeakingAnalyzer.keyIdeasCovered(clusters, "hello there"))
    }

    @Test
    fun `detecta estructuras de gramatica b1 reales`() {
        val relativa = FreeSpeakingAnalyzer.b1GrammarLabels("The series that I watched was great")
        assertTrue("Cláusula relativa" in relativa)
        assertTrue("Pasado simple" in relativa)

        val causa = FreeSpeakingAnalyzer.b1GrammarLabels("I liked it because it was fun")
        assertTrue("Conector de causa (because)" in causa)
        assertTrue("Opinión / preferencia" in causa)

        assertTrue(
            "Contraste (but / although)" in
                FreeSpeakingAnalyzer.b1GrammarLabels("Although it was long, I finished it"),
        )
        assertTrue("Tiempo compuesto" in FreeSpeakingAnalyzer.b1GrammarLabels("I have seen that film"))
        assertTrue("Modal" in FreeSpeakingAnalyzer.b1GrammarLabels("I would try again"))
        assertTrue("Recomendación" in FreeSpeakingAnalyzer.b1GrammarLabels("I would recommend this book"))
        assertTrue(
            "Hábito / frecuencia (never / used to)" in
                FreeSpeakingAnalyzer.b1GrammarLabels("I used to go to concerts"),
        )
        assertEquals(emptyList<String>(), FreeSpeakingAnalyzer.b1GrammarLabels(""))
    }

    @Test
    fun `el past continuous solo se etiqueta si convive con pasado simple`() {
        assertTrue(
            "Past continuous vs past simple" in
                FreeSpeakingAnalyzer.b1GrammarLabels("I was walking when I saw him"),
        )

        val onlyPast = FreeSpeakingAnalyzer.b1GrammarLabels("I walked home")
        assertTrue("Pasado simple" in onlyPast)
        assertFalse("Past continuous vs past simple" in onlyPast)
    }

    @Test
    fun `una respuesta con ideas y causa detecta ambas`() {
        val text = "I like so much the concerts because I really like Maroon 5 band it's my favorite"
        val clusters = listOf(listOf("concert"), listOf("band"), listOf("favorite"))

        assertEquals(3, FreeSpeakingAnalyzer.keyIdeasCovered(clusters, text))
        assertTrue("Conector de causa (because)" in FreeSpeakingAnalyzer.b1GrammarLabels(text))
        assertTrue("Opinión / preferencia" in FreeSpeakingAnalyzer.b1GrammarLabels(text))
    }

    @Test
    fun `una idea de contexto pasado se reconoce por intencion`() {
        val clusters = listOf(listOf("years ago"))
        assertEquals(1, FreeSpeakingAnalyzer.keyIdeasCovered(clusters, "I went to a concert last year"))
    }

    @Test
    fun `tres casi con seis palabras y una idea aprueban`() {
        val score = FreeSpeakingRules.selfAssessmentScore(listOf(1, 1, 1))
        assertEquals(1.5f, score, 0f)
        assertTrue(
            FreeSpeakingRules.isApproved(
                detectedWords = 6,
                matchedKeyIdeas = 1,
                selfAssessmentScore = score,
                minExpectedWords = 6,
            ),
        )
    }

    @Test
    fun `el minimo de palabras es realista y acotado entre seis y diez`() {
        assertEquals(6, FreeSpeakingRules.minExpectedWords("Very short answer"))
        assertEquals(
            10,
            FreeSpeakingRules.minExpectedWords(
                "This model answer is deliberately long enough to push the ratio over the ten word cap " +
                    "because it keeps adding more and more words to the sentence without any real need at all",
            ),
        )
    }

    @Test
    fun `con cero ideas clave o autoevaluacion baja no se aprueba`() {
        assertFalse(FreeSpeakingRules.isApproved(12, 0, 2f, 8))
        assertFalse(FreeSpeakingRules.isApproved(12, 2, 1f, 8))
        assertFalse(FreeSpeakingRules.isApproved(6, 2, 2f, 8))
        assertTrue(FreeSpeakingRules.isJustifiedFailure(detectedWords = 4, matchedKeyIdeas = 2, selfAssessmentScore = 2f))
        assertTrue(FreeSpeakingRules.isJustifiedFailure(detectedWords = 12, matchedKeyIdeas = 0, selfAssessmentScore = 2f))
        assertTrue(FreeSpeakingRules.isJustifiedFailure(detectedWords = 12, matchedKeyIdeas = 2, selfAssessmentScore = 1f))
    }

    // --- Segunda oportunidad en ejercicios escritos: LCS y diagnóstico ---

    private fun translateExercise(): Exercise.Translate =
        Exercise.Translate(
            id = ExerciseId("t1"),
            sourcePhrase = "Solía ir a conciertos, pero ahora rara vez voy",
            correctTokens = listOf("I", "used", "to", "go", "to", "concerts", "but", "now", "I", "rarely", "go"),
        )

    @Test
    fun `la alineacion lcs marca solo las fichas desubicadas`() {
        val comparison =
            LessonAnswerRules.compare(
                translateExercise(),
                ExerciseAnswer.TokenSequence(
                    listOf("I", "use", "to", "go", "concerts", "but", "now", "I", "rarely", "go", "to"),
                ),
            )!!

        assertEquals(listOf(1, 10), comparison.wrongUserIndexes)
        assertTrue(comparison.similarity >= LessonAnswerRules.NEAR_MISS_SIMILARITY)
        assertEquals(
            "Cambiaste 'used' por 'use'. Revisa la posición de 'to'.",
            LessonAnswerRules.describeMismatch(comparison),
        )
    }

    @Test
    fun `diagnostica sustitucion faltante sobrante y orden`() {
        assertEquals(
            "Cambiaste 'was' por 'it's'.",
            LessonAnswerRules.describeMismatch(
                listOf("The", "encore", "it's", "the", "best", "part", "of", "the", "night"),
                listOf("The", "encore", "was", "the", "best", "part", "of", "the", "night"),
            ),
        )
        assertEquals(
            "Faltó la palabra 'now'.",
            LessonAnswerRules.describeMismatch(listOf("I", "go", "home"), listOf("I", "go", "home", "now")),
        )
        assertEquals(
            "Sobra 'please' al final.",
            LessonAnswerRules.describeMismatch(
                listOf("I", "go", "home", "now", "please"),
                listOf("I", "go", "home", "now"),
            ),
        )
        assertEquals(
            "Revisa el orden de 'were' y 'waiting'.",
            LessonAnswerRules.describeMismatch(
                listOf("we", "waiting", "were", "outside"),
                listOf("we", "were", "waiting", "outside"),
            ),
        )
    }

    @Test
    fun `una nota estatica se descarta si sus palabras ya estan bien escritas`() {
        val note = "Se escribe 'encore' con 'c' y 'night' con 'gh' muda."
        assertFalse(
            LessonAnswerRules.staticNoteIsUseful(note, "The encore it's the best part of the night"),
        )
        assertTrue(LessonAnswerRules.staticNoteIsUseful(note, "The encor was the best part"))
    }
}
