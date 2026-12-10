package dev.linguago.feature.lesson

/** Corrección de una palabra en un dictado aprobado con advertencia. */
public data class WordCorrection(
    public val typed: String,
    public val expected: String,
)

/**
 * Resultado de un dictado escrito en tres niveles: acierto pleno, aprobado
 * con erratas de dedo (sin coste) o fallo real.
 */
public sealed interface DictationEvaluation {
    /** Coincidencia exacta tras normalizar: acierto pleno. */
    public data object Exact : DictationEvaluation

    /** Aprobado con erratas: conserva corazones y racha, solo avisa. */
    public data class AcceptedWithTypoWarning(
        public val corrections: List<WordCorrection>,
    ) : DictationEvaluation

    /** Fallo real: palabras de más/faltantes, corta cambiada o distancia excesiva. */
    public data object Incorrect : DictationEvaluation
}

/**
 * Evaluación del dictado escrito (ListenType): normaliza lo tecleado y perdona
 * erratas de dedo según la longitud de la palabra esperada, sin perdonar
 * cambios en preposiciones, pronombres ni artículos cortos.
 */
internal object DictationRules {
    /** Signos que se recortan solo en los extremos de cada token. */
    private const val EDGE_PUNCTUATION = ".,?!¿¡;:\""

    private val WHITESPACE = Regex("\\s+")

    /**
     * Minúsculas, espacios colapsados, apóstrofos tipográficos unificados y
     * puntuación de borde eliminada por token; los apóstrofos internos
     * (`let's`, `don't`) se conservan.
     */
    fun normalize(text: String): String =
        text
            .lowercase()
            .replace('\u2019', '\'')
            .trim()
            .split(WHITESPACE)
            .map { token -> token.trim { char -> char in EDGE_PUNCTUATION } }
            .filter { token -> token.isNotEmpty() }
            .joinToString(" ")

    /** Tolerancia de erratas según la longitud de la palabra esperada. */
    fun toleranceFor(expectedWord: String): Int =
        when {
            expectedWord.length <= SHORT_WORD_MAX -> 0
            expectedWord.length <= MEDIUM_WORD_MAX -> 1
            else -> 2
        }

    fun evaluate(
        typed: String,
        expected: String,
    ): DictationEvaluation {
        val typedWords = normalize(typed).split(' ').filter { it.isNotEmpty() }
        val expectedWords = normalize(expected).split(' ').filter { it.isNotEmpty() }
        if (typedWords.size != expectedWords.size) return DictationEvaluation.Incorrect
        val corrections = mutableListOf<WordCorrection>()
        typedWords.zip(expectedWords).forEach { (typedWord, expectedWord) ->
            if (typedWord == expectedWord) return@forEach
            if (levenshtein(typedWord, expectedWord) > toleranceFor(expectedWord)) {
                return DictationEvaluation.Incorrect
            }
            corrections += WordCorrection(typed = typedWord, expected = expectedWord)
        }
        return if (corrections.isEmpty()) {
            DictationEvaluation.Exact
        } else {
            DictationEvaluation.AcceptedWithTypoWarning(corrections)
        }
    }

    /** Distancia de edición clásica (inserción, borrado y sustitución). */
    fun levenshtein(
        a: String,
        b: String,
    ): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var previous = IntArray(b.length + 1) { index -> index }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            for (j in 1..b.length) {
                val substitution = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] =
                    minOf(
                        current[j - 1] + 1,
                        previous[j] + 1,
                        previous[j - 1] + substitution,
                    )
            }
            val swap = previous
            previous = current
            current = swap
        }
        return previous[b.length]
    }

    private const val SHORT_WORD_MAX = 3
    private const val MEDIUM_WORD_MAX = 5
}

/** Efectos de una respuesta sobre combo, contadores y lista de errores. */
internal data class AnswerEffects(
    val nextCombo: Int,
    val correctDelta: Int,
    val incorrectDelta: Int,
    val addMistake: Boolean,
)

/**
 * Reglas de avance de una respuesta (B-02, I3): omitir un ejercicio de voz es
 * neutro — conserva el combo, no mueve los contadores de nota ni añade el
 * ejercicio a la revisión de errores. El resto de respuestas delega en
 * [ComboRules] y en el primer grading del ejercicio.
 */
internal object LessonAnswerRules {
    fun effects(
        skipped: Boolean,
        isCorrect: Boolean,
        firstGrading: Boolean,
        combo: Int,
    ): AnswerEffects =
        if (skipped) {
            AnswerEffects(
                nextCombo = combo,
                correctDelta = 0,
                incorrectDelta = 0,
                addMistake = false,
            )
        } else {
            AnswerEffects(
                nextCombo = ComboRules.next(combo, isCorrect),
                correctDelta = if (firstGrading && isCorrect) 1 else 0,
                incorrectDelta = if (firstGrading && !isCorrect) 1 else 0,
                addMistake = firstGrading && !isCorrect,
            )
        }

    /**
     * Nivel máximo de autoevaluación permitido según lo detectado por el STT:
     * si faltan ideas clave o palabras mínimas, no se pueden marcar más «Sí»
     * que ideas clave cubiertas (los criterios extra bajan como mucho a
     * «Casi»). Con métricas suficientes no se limita nada.
     */
    fun cappedSelfAssessmentLevel(
        requested: Int,
        matchedKeyIdeas: Int,
        totalKeyIdeas: Int,
        detectedWords: Int,
        minExpectedWords: Int,
        selfAssessment: Map<Int, Int>,
        maxLevel: Int = 2,
    ): Int {
        if (requested < maxLevel) return requested
        val missingIdeas = matchedKeyIdeas < totalKeyIdeas
        val fewWords = detectedWords < minExpectedWords
        if (!missingIdeas && !fewWords) return requested
        val allowedYes = matchedKeyIdeas.coerceAtLeast(0)
        val yesCount = selfAssessment.values.count { level -> level >= maxLevel }
        return if (yesCount >= allowedYes) (maxLevel - 1).coerceAtLeast(0) else requested
    }

    /**
     * Nota de la lección excluyendo los ejercicios omitidos (B-02): saltar voz
     * no reduce el porcentaje ni infla el denominador.
     */
    fun score(
        totalExercises: Int,
        skipped: Int,
        correct: Int,
    ): LessonScore = LessonScoring.score((totalExercises - skipped).coerceAtLeast(0), correct)
}

/** Tablero de fichas separado en disponibles y elegidas. */
internal data class TokenBoard(
    val available: List<IndexedToken>,
    val chosen: List<IndexedToken>,
)

/**
 * Alterna una ficha por [IndexedToken.id], no por texto (B-06, D-03): dos
 * ocurrencias de la misma palabra son fichas independientes y se pueden
 * seleccionar, reordenar y quitar por separado.
 */
internal object TokenBoardRules {
    fun toggle(
        id: Int,
        board: TokenBoard,
    ): TokenBoard {
        val chosen = board.chosen.firstOrNull { token -> token.id == id }
        if (chosen != null) {
            return TokenBoard(
                available = board.available + chosen,
                chosen = board.chosen - chosen,
            )
        }
        val token = board.available.firstOrNull { candidate -> candidate.id == id } ?: return board
        return TokenBoard(
            available = board.available - token,
            chosen = board.chosen + token,
        )
    }
}
