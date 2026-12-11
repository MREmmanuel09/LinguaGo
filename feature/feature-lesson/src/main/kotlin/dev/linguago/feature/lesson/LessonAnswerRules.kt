package dev.linguago.feature.lesson

import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.usecase.ExerciseAnswer
import kotlin.math.abs

/** Corrección de una palabra en un dictado aprobado con advertencia. */
public data class WordCorrection(
    public val typed: String,
    public val expected: String,
)

/** Palabras esperadas que el STT no reconoció en una repetición oral. */
public data class PronunciationTip(
    public val missingWords: List<String>,
)

/** Estado visual de una palabra objetivo frente a lo reconocido (ADR-077). */
public enum class SpeechMatchStatus {
    /** Coincidencia exacta (verde). */
    MATCHED,

    /** Coincidencia fonética aproximada (ámbar). */
    APPROXIMATE,

    /** El STT no la reconoció (rojo). */
    MISSING,
}

/** Palabra de la frase objetivo alineada con la transcripción. */
public data class SpeechTokenMatch(
    public val word: String,
    public val status: SpeechMatchStatus,
)

/** Alineación inmutable palabra por palabra de la frase objetivo. */
public data class SpeechAlignment(
    public val tokens: List<SpeechTokenMatch>,
) {
    /** Palabras con coincidencia exacta o aproximada. */
    public val matched: Int get() = tokens.count { token -> token.status != SpeechMatchStatus.MISSING }

    public val total: Int get() = tokens.size

    /** Precisión 0..1 sobre la frase objetivo. */
    public val accuracy: Float get() = if (total == 0) 0f else matched.toFloat() / total
}

/** Resultado de «Escucha y repite» en tres niveles de tolerancia. */
public sealed interface VoiceRepeatEvaluation {
    /** Coincidencia alta (≥ 90 %): acierto pleno. */
    public data object Exact : VoiceRepeatEvaluation

    /** Aprobado con aviso (75–89 %): sin coste, con consejo de pronunciación. */
    public data class AcceptedWithPronunciationTip(
        public val tip: PronunciationTip,
    ) : VoiceRepeatEvaluation

    /** Por debajo del 75 %: segunda oportunidad y después fallo. */
    public data object Incorrect : VoiceRepeatEvaluation
}

/**
 * Tolerancia fonética de Vosk en «Escucha y repite»: expande contracciones,
 * empareja palabras idénticas o con Levenshtein ≤ 1 cuando la esperada tiene
 * ≥ 5 letras, y aprueba desde el 75 % de coincidencia sin castigar.
 */
public object VoiceRepeatRules {
    /** A partir de aquí la repetición es un acierto pleno. */
    public const val EXACT_RATIO: Float = 0.9f

    /** A partir de aquí se aprueba con aviso de pronunciación. */
    public const val ACCEPT_RATIO: Float = 0.75f

    public fun evaluate(
        recognized: String,
        target: String,
    ): VoiceRepeatEvaluation {
        val expected = words(target)
        if (expected.isEmpty()) return VoiceRepeatEvaluation.Incorrect
        val (matched, missing) = compare(expected, words(recognized))
        val ratio = matched.toFloat() / expected.size
        return when {
            ratio >= EXACT_RATIO -> VoiceRepeatEvaluation.Exact
            ratio >= ACCEPT_RATIO -> VoiceRepeatEvaluation.AcceptedWithPronunciationTip(PronunciationTip(missing))
            else -> VoiceRepeatEvaluation.Incorrect
        }
    }

    /** Fracción de palabras esperadas reconocidas (0..1), con la misma tolerancia. */
    public fun similarity(
        recognized: String,
        target: String,
    ): Float {
        val expected = words(target)
        if (expected.isEmpty()) return 0f
        return compare(expected, words(recognized)).first.toFloat() / expected.size
    }

    private fun words(text: String): List<String> =
        DictationRules
            .normalize(text)
            .split(' ')
            .flatMap { token -> CONTRACTIONS[token]?.split(' ') ?: listOf(token) }
            .filter { token -> token.isNotEmpty() }

    /**
     * Alineación visual de [target] contra [recognized] con el MISMO
     * emparejado por multiset y tolerancia fonética que la evaluación: exacta
     * → MATCHED, aproximada → APPROXIMATE, sin pareja → MISSING.
     */
    public fun alignment(
        recognized: String,
        target: String,
    ): SpeechAlignment {
        val expected = words(target)
        val heard = words(recognized)
        val used = BooleanArray(heard.size)
        val tokens =
            expected.map { word ->
                val index = heard.indices.firstOrNull { index -> !used[index] && matches(word, heard[index]) }
                when {
                    index == null -> SpeechTokenMatch(word, SpeechMatchStatus.MISSING)
                    else -> {
                        used[index] = true
                        val status =
                            if (heard[index] == word) {
                                SpeechMatchStatus.MATCHED
                            } else {
                                SpeechMatchStatus.APPROXIMATE
                            }
                        SpeechTokenMatch(word, status)
                    }
                }
            }
        return SpeechAlignment(tokens)
    }

    /**
     * Palabras de [target] que el reconocedor no dijo: alineación por multiset
     * con tolerancia fonética. Garantiza que ninguna palabra realmente
     * presente en [recognized] se liste como faltante.
     */
    public fun findMissingSpeechWords(
        recognized: String,
        target: String,
    ): List<String> = missing(words(target), words(recognized))

    /** Empareja cada palabra esperada con una reconocida libre. */
    private fun missing(
        expected: List<String>,
        heard: List<String>,
    ): List<String> {
        val used = BooleanArray(heard.size)
        return expected.filter { word ->
            val index = heard.indices.firstOrNull { index -> !used[index] && matches(word, heard[index]) }
            if (index != null) {
                used[index] = true
                false
            } else {
                true
            }
        }
    }

    private fun compare(
        expected: List<String>,
        heard: List<String>,
    ): Pair<Int, List<String>> {
        val missing = missing(expected, heard)
        return (expected.size - missing.size) to missing
    }

    private fun matches(
        expected: String,
        heard: String,
    ): Boolean =
        expected == heard ||
            (expected.length >= PHONETIC_MIN_LENGTH && DictationRules.levenshtein(expected, heard) <= 1)

    private const val PHONETIC_MIN_LENGTH = 5

    /** Contracciones usuales expandidas en ambos lados antes de comparar. */
    private val CONTRACTIONS =
        mapOf(
            "i'm" to "i am",
            "you're" to "you are",
            "we're" to "we are",
            "they're" to "they are",
            "he's" to "he is",
            "she's" to "she is",
            "it's" to "it is",
            "that's" to "that is",
            "what's" to "what is",
            "there's" to "there is",
            "let's" to "let us",
            "don't" to "do not",
            "doesn't" to "does not",
            "didn't" to "did not",
            "isn't" to "is not",
            "aren't" to "are not",
            "wasn't" to "was not",
            "weren't" to "were not",
            "haven't" to "have not",
            "hasn't" to "has not",
            "hadn't" to "had not",
            "won't" to "will not",
            "can't" to "can not",
            "couldn't" to "could not",
            "shouldn't" to "should not",
            "wouldn't" to "would not",
            "i've" to "i have",
            "you've" to "you have",
            "we've" to "we have",
            "they've" to "they have",
            "i'll" to "i will",
            "you'll" to "you will",
            "we'll" to "we will",
            "they'll" to "they will",
            "i'd" to "i would",
            "you'd" to "you would",
            "we'd" to "we would",
            "they'd" to "they would",
        )
}

/**
 * Analizador de producción oral con tolerancia a Vosk (ADR-071): ideas clave
 * con coincidencia aproximada y etiquetas de gramática B1 reconocidas.
 */
public object FreeSpeakingAnalyzer {
    /** Ideas clave cubiertas por [text] (cada cluster cuenta una vez). */
    public fun keyIdeasCovered(
        clusters: List<List<String>>,
        text: String,
    ): Int {
        val heard = tokens(text)
        if (heard.isEmpty()) return 0
        val covered = clusters.count { cluster -> isClusterCovered(cluster, heard) }
        if (covered > 0 || heard.size < MIN_WORDS_FOR_BENEFIT) return covered
        // Una respuesta larga y semánticamente rica no merece 0/N: al menos
        // se le abona una idea cuando usa marcadores de intención.
        val hasIntent =
            INTENT_LEXICONS.any { lexicon ->
                heard.any { word -> lexicon.any { key -> wordsMatch(key, word) } }
            }
        return if (hasIntent) 1 else covered
    }

    /** Primer término de cada idea clave no cubierta (para sugerencias). */
    public fun missingKeyIdeas(
        clusters: List<List<String>>,
        text: String,
    ): List<String> {
        val heard = tokens(text)
        return clusters
            .filterNot { cluster -> isClusterCovered(cluster, heard) }
            .mapNotNull { cluster -> cluster.firstOrNull() }
    }

    private fun isClusterCovered(
        cluster: List<String>,
        heard: List<String>,
    ): Boolean =
        cluster.any { term -> termCovered(term, heard) } ||
            cluster.any { term -> intentCovered(term, heard) }

    /**
     * Coincidencia por intención: si el término del cluster pertenece a un
     * grupo léxico B1, se acepta cuando el texto usa cualquier término de ese
     * grupo (p. ej. «last year» cubre la idea de contexto pasado con «went»).
     */
    private fun intentCovered(
        term: String,
        heard: List<String>,
    ): Boolean {
        val termTokens = tokens(term)
        if (termTokens.isEmpty()) return false
        return INTENT_LEXICONS.any { lexicon ->
            termTokens.any { token -> token in lexicon } &&
                heard.any { word -> lexicon.any { key -> wordsMatch(key, word) } }
        }
    }

    /**
     * Etiquetas gramaticales detectadas sobre el texto real: pasado simple,
     * past continuous combinado, causa, hábito pasado, opinión/preferencia,
     * contraste, relativa, tiempo compuesto, modal y recomendación.
     */
    public fun b1GrammarLabels(text: String): List<String> {
        val tokens = tokens(text)
        if (tokens.isEmpty()) return emptyList()
        val labels = mutableListOf<String>()
        val pastSimple = hasSimplePast(tokens)
        if (hasPastContinuous(tokens) && pastSimple) labels += "Past continuous vs past simple"
        if (tokens.any { token -> token == "because" }) labels += "Conector de causa (because)"
        if (pastSimple) labels += "Pasado simple"
        if (tokens.zipWithNext().any { (first, second) -> first == "used" && second == "to" } ||
            tokens.any { token -> token in FREQUENCY_MARKERS }
        ) {
            labels += "Hábito / frecuencia (never / used to)"
        }
        if (hasOpinion(tokens)) labels += "Opinión / preferencia"
        if (tokens.any { token -> token in CONTRAST_CONNECTORS }) labels += "Contraste (but / although)"
        if (tokens.any { token -> token in RELATIVE_MARKERS } || hasRelativeThat(tokens)) {
            labels += "Cláusula relativa"
        }
        if (hasCompoundTense(tokens)) labels += "Tiempo compuesto"
        if (tokens.any { token -> token in MODALS }) labels += "Modal"
        if (hasRecommendation(tokens)) labels += "Recomendación"
        return labels.distinct()
    }

    /** `was/were + -ing` real en el texto. */
    private fun hasPastContinuous(tokens: List<String>): Boolean =
        tokens.zipWithNext().any { (auxiliary, verb) ->
            auxiliary in PAST_AUXILIARIES && verb.endsWith("ing")
        }

    /** Verbo en pasado simple que no sea el auxiliar de un `-ing`. */
    private fun hasSimplePast(tokens: List<String>): Boolean =
        tokens.indices.any { index ->
            val word = tokens[index]
            val isPast = word.endsWith("ed") || word in IRREGULAR_PASTS
            val isContinuousAuxiliary =
                word in PAST_AUXILIARIES && tokens.getOrNull(index + 1)?.endsWith("ing") == true
            isPast && !isContinuousAuxiliary
        }

    private fun hasOpinion(tokens: List<String>): Boolean =
        tokens.any { token -> token in PREFERENCE_WORDS } ||
            tokens.zipWithNext().any { (first, second) ->
                (first == "i" && second in OPINION_VERBS) ||
                    (first == "in" && second == "my")
            }

    private fun tokens(text: String): List<String> = DictationRules.normalize(text).split(' ').filter { token -> token.isNotEmpty() }

    private fun termCovered(
        term: String,
        heard: List<String>,
    ): Boolean {
        val expected = tokens(term)
        if (expected.isEmpty()) return false
        return expected.all { word -> heard.any { candidate -> wordsMatch(word, candidate) } }
    }

    /** Igualdad o Levenshtein ≤ 1 cuando la palabra esperada tiene ≥ 4 letras. */
    private fun wordsMatch(
        expected: String,
        heard: String,
    ): Boolean =
        expected == heard ||
            (expected.length >= FUZZY_MIN_LENGTH && DictationRules.levenshtein(expected, heard) <= 1)

    private fun hasRelativeThat(tokens: List<String>): Boolean =
        tokens.zipWithNext().any { (word, next) -> word == "that" && next in RELATIVE_FOLLOWERS }

    private fun hasCompoundTense(tokens: List<String>): Boolean =
        tokens.zipWithNext().any { (auxiliary, participle) ->
            auxiliary in AUXILIARIES &&
                (participle.endsWith("ed") || participle in IRREGULAR_PARTICIPLES)
        }

    private fun hasRecommendation(tokens: List<String>): Boolean =
        tokens.zipWithNext().any { (modal, verb) ->
            modal in RECOMMENDATION_MODALS &&
                (verb.startsWith("recommend") || verb.startsWith("suggest"))
        }

    private const val FUZZY_MIN_LENGTH = 4
    private const val MIN_WORDS_FOR_BENEFIT = 12
    private val FREQUENCY_MARKERS =
        setOf("never", "always", "usually", "often", "sometimes", "rarely", "seldom", "every", "once", "twice")
    private val RELATIVE_MARKERS = setOf("who", "which", "where")
    private val RELATIVE_FOLLOWERS =
        setOf(
            "i",
            "you",
            "he",
            "she",
            "it",
            "we",
            "they",
            "the",
            "a",
            "an",
            "is",
            "was",
            "has",
            "have",
            "can",
            "will",
            "would",
            "could",
            "should",
        )
    private val CONTRAST_CONNECTORS = setOf("although", "however", "while", "whereas", "but", "though")
    private val MODALS = setOf("would", "should", "could")
    private val RECOMMENDATION_MODALS = setOf("would", "should", "could")
    private val OPINION_VERBS = setOf("think", "believe", "prefer")
    private val PREFERENCE_WORDS = setOf("like", "liked", "love", "loved", "hate", "prefer", "enjoy", "favorite", "favourite")
    private val PAST_AUXILIARIES = setOf("was", "were")
    private val IRREGULAR_PASTS =
        setOf(
            "was",
            "were",
            "went",
            "saw",
            "had",
            "did",
            "made",
            "took",
            "came",
            "got",
            "said",
            "told",
            "thought",
            "knew",
            "found",
            "gave",
            "left",
            "felt",
            "met",
            "paid",
            "read",
            "heard",
            "kept",
            "began",
            "bought",
            "brought",
            "caught",
            "chose",
            "drove",
            "ate",
            "fell",
            "flew",
            "forgot",
            "grew",
            "held",
            "lost",
            "rode",
            "ran",
            "sang",
            "sat",
            "slept",
            "spoke",
            "spent",
            "stood",
            "taught",
            "woke",
            "wore",
            "won",
            "wrote",
        )

    /** Grupos léxicos B1 para reconocer ideas clave por intención. */
    private val INTENT_LEXICONS =
        listOf(
            // Frecuencia / contexto temporal.
            setOf(
                "never",
                "always",
                "usually",
                "often",
                "sometimes",
                "rarely",
                "used",
                "went",
                "was",
                "were",
                "before",
                "last",
                "years",
                "ago",
                "when",
                "yesterday",
                "today",
                "now",
                "every",
            ),
            // Evento / escena musical.
            setOf(
                "concert",
                "concerts",
                "band",
                "bands",
                "music",
                "show",
                "stage",
                "song",
                "songs",
                "played",
                "sang",
                "singer",
                "crowd",
                "rock",
                "guitar",
                "album",
                "encore",
                "doors",
                "started",
                "night",
            ),
            // Valoración / motivo / sentimiento.
            setOf(
                "favorite",
                "favourite",
                "liked",
                "like",
                "loved",
                "love",
                "great",
                "amazing",
                "good",
                "nice",
                "best",
                "unforgettable",
                "excited",
                "happy",
                "recommend",
                "because",
                "enjoy",
                "idea",
                "felt",
            ),
        )
    private val AUXILIARIES = setOf("have", "has", "had")
    private val IRREGULAR_PARTICIPLES =
        setOf(
            "seen",
            "been",
            "gone",
            "done",
            "made",
            "taken",
            "written",
            "spoken",
            "bought",
            "got",
            "gotten",
            "given",
            "found",
            "left",
            "kept",
            "met",
            "paid",
            "read",
            "said",
            "told",
            "thought",
            "understood",
            "won",
            "lost",
            "eaten",
            "known",
            "shown",
            "chosen",
            "driven",
            "fallen",
            "felt",
            "heard",
            "held",
            "built",
            "sent",
            "spent",
            "taught",
            "caught",
            "brought",
        )
}

/**
 * Reglas de aprobación de la producción oral libre (F2.5): mínimo de palabras
 * realista según la respuesta modelo y aprobación con métricas + autoevaluación.
 */
public object FreeSpeakingRules {
    /** Autoevaluación mínima (3 Casi, 1 Sí + 1 Casi, o 2 Sí) para aprobar. */
    public const val MIN_SELF_ASSESSMENT: Float = 1.5f

    /** Palabras mínimas: 45 % de la respuesta modelo, entre 6 y 10. */
    public fun minExpectedWords(modelAnswer: String): Int {
        val modelWords = modelAnswer.split(WHITESPACE).count { word -> word.isNotBlank() }
        return minOf(10, (modelWords * MODEL_RATIO).toInt().coerceAtLeast(6))
    }

    /** Puntuación 0..N de la autoevaluación (0 = aún no, 1 = casi, 2 = sí). */
    public fun selfAssessmentScore(levels: Collection<Int>): Float = levels.sumOf { level -> level.coerceIn(0, 2) }.toFloat() / MAX_LEVEL

    /** Aprueba con palabras mínimas, ≥ 1 idea clave y autoevaluación ≥ 1.5. */
    public fun isApproved(
        detectedWords: Int,
        matchedKeyIdeas: Int,
        selfAssessmentScore: Float,
        minExpectedWords: Int,
    ): Boolean =
        detectedWords >= minExpectedWords &&
            matchedKeyIdeas >= 1 &&
            selfAssessmentScore >= MIN_SELF_ASSESSMENT

    /** Aprobado parcial (ámbar): faltan ideas clave por cubrir. */
    public fun isPartialApproval(
        matchedKeyIdeas: Int,
        totalKeyIdeas: Int,
    ): Boolean = matchedKeyIdeas < totalKeyIdeas

    /** El fallo solo se justifica con respuesta vacía, sin ideas o autoevaluación baja. */
    public fun isJustifiedFailure(
        detectedWords: Int,
        matchedKeyIdeas: Int,
        selfAssessmentScore: Float,
    ): Boolean =
        detectedWords < MIN_WORDS_TO_GRADE ||
            matchedKeyIdeas == 0 ||
            selfAssessmentScore < MIN_SELF_ASSESSMENT

    private const val MODEL_RATIO = 0.45f
    private const val MAX_LEVEL = 2f
    private const val MIN_WORDS_TO_GRADE = 5
    private val WHITESPACE = Regex("\\s+")
}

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
 * Alineación de la respuesta del usuario contra la esperada por Subsecuencia
 * Común Más Larga: solo las fichas fuera de la LCS se marcan como erróneas.
 */
public data class TokenAlignment(
    val matchedUserIndexes: Set<Int>,
    val matchedExpectedIndexes: Set<Int>,
)

/** Comparación de una respuesta escrita/construida con su secuencia esperada. */
public data class AnswerComparison(
    val userTokens: List<String>,
    val expectedTokens: List<String>,
    val alignment: TokenAlignment,
) {
    /** Cobertura de la respuesta esperada (0..1): aciertos / palabras esperadas. */
    val similarity: Float
        get() =
            if (expectedTokens.isEmpty()) {
                0f
            } else {
                alignment.matchedExpectedIndexes.size.toFloat() / expectedTokens.size
            }

    /** Índices de las fichas del usuario que no encajan en orden: las rojas. */
    val wrongUserIndexes: List<Int>
        get() = userTokens.indices.filterNot { index -> index in alignment.matchedUserIndexes }
}

/**
 * Reglas de avance de una respuesta (B-02, I3): omitir un ejercicio de voz es
 * neutro — conserva el combo, no mueve los contadores de nota ni añade el
 * ejercicio a la revisión de errores. El resto de respuestas delega en
 * [ComboRules] y en el primer grading del ejercicio.
 */
internal object LessonAnswerRules {
    /** Umbral de «casi»: segunda oportunidad ámbar sin coste. */
    const val NEAR_MISS_SIMILARITY: Float = 0.70f

    /**
     * Compara la respuesta con la esperada en los tipos escritos/construidos
     * (Translate, OrderWords, ListenType y ClozeDragDrop); `null` en el resto.
     */
    fun compare(
        exercise: Exercise,
        answer: ExerciseAnswer,
    ): AnswerComparison? {
        val (user, expected) =
            when {
                exercise is Exercise.Translate && answer is ExerciseAnswer.TokenSequence ->
                    answer.tokens to exercise.correctTokens
                exercise is Exercise.OrderWords && answer is ExerciseAnswer.TokenSequence ->
                    answer.tokens to exercise.answerTokens
                exercise is Exercise.ListenType && answer is ExerciseAnswer.TypedText ->
                    words(answer.text) to words(exercise.transcription)
                exercise is Exercise.ClozeDragDrop && answer is ExerciseAnswer.ClozeFilled ->
                    exercise.blanks.mapNotNull { blank -> answer.assignments[blank.id] } to
                        exercise.blanks.map { blank -> blank.answer }
                else -> return null
            }
        if (expected.isEmpty()) return null
        return AnswerComparison(
            userTokens = user,
            expectedTokens = expected,
            alignment = align(user, expected),
        )
    }

    /** `true` si es el primer intento y la respuesta quedó cerca (≥ 70 %). */
    fun isNearMiss(
        comparison: AnswerComparison?,
        currentAttempt: Int,
    ): Boolean =
        comparison != null &&
            currentAttempt == 0 &&
            comparison.similarity >= NEAR_MISS_SIMILARITY

    /** Diagnóstico directo entre dos secuencias (misma lógica que [describeMismatch]). */
    fun describeMismatch(
        userAnswer: List<String>,
        expectedAnswer: List<String>,
    ): String = describeMismatch(AnswerComparison(userAnswer, expectedAnswer, align(userAnswer, expectedAnswer)))

    /**
     * Diagnóstico exacto de la diferencia real: sustitución, palabra
     * faltante/sobrante o desorden, en vez de notas genéricas.
     */
    fun describeMismatch(comparison: AnswerComparison): String {
        val user = comparison.userTokens
        val expected = comparison.expectedTokens
        val userKeys = user.map(::tokenKey)
        val expectedKeys = expected.map(::tokenKey)
        if (userKeys == expectedKeys) return ""

        val alignment = comparison.alignment
        val wrongUser = comparison.wrongUserIndexes
        val wrongExpected = expected.indices.filterNot { index -> index in alignment.matchedExpectedIndexes }
        val messages = mutableListOf<String>()

        // Sustituciones: fichas descolocadas cercanas en la secuencia o con
        // forma parecida (nunca la misma palabra, eso es un problema de orden).
        val remainingExpected = wrongExpected.toMutableList()
        val extras = mutableListOf<Int>()
        wrongUser.forEach { index ->
            val word = userKeys[index]
            val candidate =
                remainingExpected
                    .filter { expectedIndex ->
                        expectedKeys[expectedIndex] != word &&
                            (likelySameWord(word, expectedKeys[expectedIndex]) || abs(expectedIndex - index) <= 1)
                    }.minByOrNull { expectedIndex -> abs(expectedIndex - index) }
            if (candidate != null) {
                messages += "Cambiaste '${expected[candidate]}' por '${user[index]}'."
                remainingExpected.remove(candidate)
            } else {
                extras += index
            }
        }

        // Misma palabra a un lado y otro: está desubicada, no falta ni sobra.
        val remainingExtras = extras.toMutableList()
        val misplaced = mutableListOf<String>()
        val missing = mutableListOf<String>()
        remainingExpected.forEach { expectedIndex ->
            val key = expectedKeys[expectedIndex]
            val same = remainingExtras.firstOrNull { extraIndex -> userKeys[extraIndex] == key }
            if (same != null) {
                remainingExtras.remove(same)
                misplaced += expected[expectedIndex]
            } else {
                missing += expected[expectedIndex]
            }
        }
        missing.forEach { word -> messages += "Faltó la palabra '$word'." }
        val lastUserKey = userKeys.lastOrNull()
        remainingExtras.forEach { index ->
            val word = user[index]
            messages += if (userKeys[index] == lastUserKey) "Sobra '$word' al final." else "Sobra '$word'."
        }
        // Si solo hay desorden (mismas palabras), el aviso explica el intercambio.
        val sameWords = userKeys.sorted() == expectedKeys.sorted()
        if (misplaced.isNotEmpty() && sameWords) {
            orderHint(comparison)?.let { hint -> messages += hint }
                ?: misplaced.forEach { word -> messages += "Revisa la posición de '$word'." }
        } else {
            misplaced.forEach { word -> messages += "Revisa la posición de '$word'." }
        }
        if (messages.isEmpty()) {
            orderHint(comparison)?.let { hint -> messages += hint }
        }
        return messages.joinToString(" ")
    }

    /**
     * Una nota estática (p. ej. de ortografía) solo aporta si no habla de
     * palabras que el usuario ya escribió bien.
     */
    fun staticNoteIsUseful(
        note: String,
        userText: String,
    ): Boolean {
        val quoted =
            QUOTED_WORD
                .findAll(note)
                .map { match -> match.groupValues[1].lowercase() }
                .filter { it.length >= 3 }
                .toList()
        if (quoted.isEmpty()) return true
        val userWords = words(userText).map(::tokenKey).toSet()
        return !quoted.all { word -> word in userWords }
    }

    /** Mensaje de orden cuando las palabras existen pero descolocadas. */
    private fun orderHint(comparison: AnswerComparison): String? {
        val alignment = comparison.alignment
        val user = comparison.userTokens
        val expected = comparison.expectedTokens
        // Primera ficha descolocada que sí existe en la respuesta esperada
        // (las sustituciones se explican aparte).
        val firstWrong =
            user.indices.firstOrNull { index ->
                index !in alignment.matchedUserIndexes &&
                    expected.any { expectedWord -> tokenKey(expectedWord) == tokenKey(user[index]) }
            } ?: return null
        val word = user[firstWrong]
        val expectedIndex = expected.indexOfFirst { expectedWord -> tokenKey(expectedWord) == tokenKey(word) }
        if (expectedIndex < 0) return null
        val expectedHere = expected.getOrNull(firstWrong)
        val userAtExpected = user.getOrNull(expectedIndex)
        return if (expectedHere != null &&
            userAtExpected != null &&
            tokenKey(userAtExpected) == tokenKey(expectedHere)
        ) {
            val ordered =
                listOf(expectedHere, word)
                    .sortedBy { candidate ->
                        expected.indexOfFirst { expectedWord -> tokenKey(expectedWord) == tokenKey(candidate) }
                    }
            "Revisa el orden de '${ordered[0]}' y '${ordered[1]}'."
        } else {
            "Revisa la posición de '$word'."
        }
    }

    /** LCS por programación dinámica con backtracking de índices. */
    private fun align(
        user: List<String>,
        expected: List<String>,
    ): TokenAlignment {
        val a = user.map(::tokenKey)
        val b = expected.map(::tokenKey)
        val dp = Array(a.size + 1) { IntArray(b.size + 1) }
        for (i in 1..a.size) {
            for (j in 1..b.size) {
                dp[i][j] =
                    if (a[i - 1] == b[j - 1]) {
                        dp[i - 1][j - 1] + 1
                    } else {
                        maxOf(dp[i - 1][j], dp[i][j - 1])
                    }
            }
        }
        val userIndexes = mutableSetOf<Int>()
        val expectedIndexes = mutableSetOf<Int>()
        var i = a.size
        var j = b.size
        while (i > 0 && j > 0) {
            when {
                a[i - 1] == b[j - 1] -> {
                    userIndexes += i - 1
                    expectedIndexes += j - 1
                    i--
                    j--
                }
                dp[i - 1][j] >= dp[i][j - 1] -> i--
                else -> j--
            }
        }
        return TokenAlignment(userIndexes, expectedIndexes)
    }

    private fun likelySameWord(
        user: String,
        expected: String,
    ): Boolean {
        if (abs(user.length - expected.length) > 3) return false
        if (user.firstOrNull() != expected.firstOrNull()) return false
        return true
    }

    private fun tokenKey(token: String): String = token.lowercase().trim { char -> char in TRIM_CHARS }

    private fun words(text: String): List<String> = text.split(WHITESPACE).filter { it.isNotBlank() }

    private val QUOTED_WORD = Regex("'([^']+)'")
    private const val TRIM_CHARS = ".,;:!?¡¿\""
    private val WHITESPACE = Regex("\\s+")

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
