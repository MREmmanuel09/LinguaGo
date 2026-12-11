package dev.linguago.core.domain.placement

/**
 * Reglas de calidad de distractores del examen de nivelación (ADR-075): un
 * distractor debe ser comparable en forma a la respuesta correcta para no
 * filtrar oraciones largas de C1/C2 en preguntas A1/A2 de una o dos palabras.
 * El nivel CEFR del mismo se garantiza en el generador (solo pool del nivel).
 */
public object PlacementDistractorRules {
    /** Margen relativo permitido en palabras y caracteres para respuestas largas. */
    public const val LENGTH_MARGIN: Float = 0.30f

    /** Máximo de palabras de un distractor cuando la respuesta es corta. */
    public const val MAX_WORDS_FOR_SHORT_ANSWER: Int = 3

    /** Palabras máximas de una respuesta considerada corta. */
    public const val SHORT_ANSWER_WORDS: Int = 2

    /**
     * `true` si [distractor] es una opción válida para [correct]:
     * - nunca vacío ni idéntico a la respuesta correcta;
     * - respuesta de 1–2 palabras → distractor de 1 a 3 palabras;
     * - respuesta de 3+ palabras → palabras y caracteres dentro de ±30 %;
     * - sin varias oraciones si la respuesta correcta es una sola.
     */
    public fun isValidDistractor(
        correct: String,
        distractor: String,
    ): Boolean {
        val correctWords = words(correct)
        val distractorWords = words(distractor)
        if (correctWords.isEmpty() || distractorWords.isEmpty()) return false
        if (normalized(correct) == normalized(distractor)) return false
        if (correctWords.size <= SHORT_ANSWER_WORDS && distractorWords.size > MAX_WORDS_FOR_SHORT_ANSWER) {
            return false
        }
        if (correctWords.size > SHORT_ANSWER_WORDS) {
            if (!withinMargin(distractorWords.size, correctWords.size)) return false
            if (!withinMargin(distractor.length, correct.length)) return false
        }
        if (sentenceCount(correct) <= 1 && sentenceCount(distractor) > 1) return false
        return true
    }

    /** Número aproximado de oraciones por terminadores seguidos de espacio o fin. */
    public fun sentenceCount(text: String): Int {
        if (text.isBlank()) return 0
        return SENTENCE_END.findAll(text.trim()).count().coerceAtLeast(1)
    }

    private fun withinMargin(
        value: Int,
        reference: Int,
    ): Boolean {
        val floor = reference * (1 - LENGTH_MARGIN)
        val ceil = reference * (1 + LENGTH_MARGIN)
        return value >= floor && value <= ceil
    }

    private fun words(text: String): List<String> = text.split(WHITESPACE).filter { word -> word.isNotBlank() }

    private fun normalized(text: String): String = text.lowercase().trim { char -> char.isWhitespace() || char in PUNCTUATION }

    private val SENTENCE_END = Regex("[.!?](\\s|$)")
    private val WHITESPACE = Regex("\\s+")
    private const val PUNCTUATION = ".,;:!?¿¡\"'()«»"
}
