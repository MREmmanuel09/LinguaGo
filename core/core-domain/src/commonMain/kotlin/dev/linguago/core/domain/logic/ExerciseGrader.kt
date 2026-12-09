package dev.linguago.core.domain.logic

import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.model.GrammarPoint
import dev.linguago.core.domain.model.GrammarPointId
import dev.linguago.core.domain.usecase.ExerciseAnswer
import java.text.Normalizer

/**
 * Resultado de calificar una respuesta (ADR-018/ADR-028): corrección más el
 * feedback estructurado del ejercicio, de error al fallar o de acierto al
 * acertar, para que la UI explique el resultado real.
 */
public data class GradingResult(
    public val isCorrect: Boolean,
    /** `ruleRef` del feedback de error (regla gramatical) cuando existe. */
    public val matchedErrorRuleId: GrammarPointId? = null,
    /** Explicación del error concreto; `null` si el ejercicio no la define. */
    public val diagnosticFeedback: String? = null,
    /** Explicación del acierto (ADR-028); `null` si el ejercicio no la define. */
    public val successExplanation: String? = null,
    /** `ruleRef` del feedback de acierto (regla gramatical) cuando existe. */
    public val matchedSuccessRuleId: GrammarPointId? = null,
    /**
     * `true` si la respuesta falló por poco (p. ej. una repetición hablada
     * muy cercana): la UI puede animar a reintentar con más contexto.
     */
    public val nearMiss: Boolean = false,
)

/**
 * Evaluador de respuestas del motor de aprendizaje (Fase 1). Es una función
 * pura, testeable sin entorno (I7): decide si la respuesta dada es correcta
 * para el ejercicio, sin efectos y sin excepciones. Las respuestas con un
 * tipo inesperado para el ejercicio evaluado se consideran incorrectas.
 */
public object ExerciseGrader {
    /**
     * Califica la respuesta y adjunta el feedback estructurado del ejercicio:
     * `feedbackOnError` al fallar y `feedbackOnSuccess` al acertar (ADR-028).
     * [grammarPoints] resuelve la detección gramatical de `FreeSpeakingPrompt`
     * (sin catálogo, el grader no exige patrones desconocidos, I3).
     */
    public fun grade(
        exercise: Exercise,
        answer: ExerciseAnswer,
        grammarPoints: List<GrammarPoint> = emptyList(),
    ): GradingResult {
        if (isCorrect(exercise, answer, grammarPoints)) {
            val success = exercise.feedbackOnSuccess
            return GradingResult(
                isCorrect = true,
                successExplanation = success?.explanation,
                matchedSuccessRuleId = success?.ruleRef,
            )
        }
        val feedback = exercise.feedbackOnError
        return GradingResult(
            isCorrect = false,
            matchedErrorRuleId = feedback?.ruleRef,
            diagnosticFeedback = feedback?.explanation,
            nearMiss = isNearMiss(exercise, answer),
        )
    }

    /** Fallo "casi": hoy solo aplica a repeticiones habladas. */
    private fun isNearMiss(
        exercise: Exercise,
        answer: ExerciseAnswer,
    ): Boolean =
        when (exercise) {
            is Exercise.SpeakRepeat ->
                answer is ExerciseAnswer.SpokenText &&
                    SpokenTextMatch.isNearMiss(answer.transcript, exercise.targetPhrase)
            else -> false
        }

    public fun isCorrect(
        exercise: Exercise,
        answer: ExerciseAnswer,
        grammarPoints: List<GrammarPoint> = emptyList(),
    ): Boolean =
        when (answer) {
            is ExerciseAnswer.OptionPicked -> gradeOptionPicked(exercise, answer.index)
            is ExerciseAnswer.TokenSequence -> gradeTokenSequence(exercise, answer.tokens)
            is ExerciseAnswer.MatchedPairs -> gradeMatchedPairs(exercise, answer.leftToRight)
            is ExerciseAnswer.TypedText -> gradeTypoable(exercise, answer.text)
            is ExerciseAnswer.SpokenText -> gradeRepeatable(exercise, answer.transcript)
            is ExerciseAnswer.FreeSpoken -> gradeFreeSpeaking(exercise, answer, grammarPoints)
            is ExerciseAnswer.ClozeFilled -> gradeCloze(exercise, answer.assignments)
        }

    /**
     * Correcto si y solo si todos los huecos reciben su respuesta esperada;
     * huecos sin asignar o con la opción equivocada invalidan. Asignaciones
     * de huecos desconocidos se ignoran.
     */
    private fun gradeCloze(
        exercise: Exercise,
        assignments: Map<String, String>,
    ): Boolean =
        when (exercise) {
            is Exercise.ClozeDragDrop ->
                exercise.blanks.isNotEmpty() &&
                    exercise.blanks.all { blank ->
                        val filled = assignments[blank.id] ?: return@all false
                        normalize(filled) == normalize(blank.answer)
                    }
            else -> false
        }

    private fun gradeOptionPicked(
        exercise: Exercise,
        index: Int,
    ): Boolean =
        when (exercise) {
            is Exercise.MultipleChoice -> index == exercise.correctIndex
            is Exercise.ListenChoose -> index == exercise.correctIndex
            is Exercise.AudioOnlyPrompt -> index == exercise.correctIndex
            is Exercise.KanaChoose -> exercise.romajiOptions.getOrNull(index) == exercise.correctRomaji
            is Exercise.KanjiReading -> exercise.readingOptions.getOrNull(index) == exercise.correctReading
            is Exercise.ParticleFill -> exercise.particles.getOrNull(index) == exercise.correctParticle
            else -> false
        }

    private fun gradeTokenSequence(
        exercise: Exercise,
        tokens: List<String>,
    ): Boolean =
        when (exercise) {
            is Exercise.Translate -> normalize(tokens) == normalize(exercise.correctTokens)
            is Exercise.OrderWords -> normalize(tokens) == normalize(exercise.answerTokens)
            else -> false
        }

    /** Correcto si y solo si cada izquierda canónica `i` apunta a la derecha
     * canónica `i`: la UI envía la asignación ya remapeada a índices canónicos
     * de la lista de pares del ejercicio MatchPairs.
     */
    private fun gradeMatchedPairs(
        exercise: Exercise,
        leftToRight: Map<Int, Int>,
    ): Boolean =
        when (exercise) {
            is Exercise.MatchPairs ->
                exercise.pairs.indices.all { index ->
                    leftToRight[index] == index
                }
            is Exercise.SemanticMatch ->
                exercise.pairs.indices.all { index ->
                    leftToRight[index] == index
                }
            else -> false
        }

    private fun gradeTypoable(
        exercise: Exercise,
        text: String,
    ): Boolean =
        when (exercise) {
            is Exercise.ListenType -> normalize(text) == normalize(exercise.transcription)
            else -> false
        }

    private fun gradeRepeatable(
        exercise: Exercise,
        transcript: String,
    ): Boolean =
        when (exercise) {
            // Tolerante al STT (casi nativo no es exacto): similitud acotada
            // en vez de igualdad de frase completa.
            is Exercise.SpeakRepeat -> SpokenTextMatch.isCloseEnough(transcript, exercise.targetPhrase)
            else -> false
        }

    /** Producción libre B2: veredicto determinista del grader heurístico (ADR-019). */
    private fun gradeFreeSpeaking(
        exercise: Exercise,
        answer: ExerciseAnswer.FreeSpoken,
        grammarPoints: List<GrammarPoint>,
    ): Boolean =
        when (exercise) {
            is Exercise.FreeSpeakingPrompt ->
                FreeSpeakingHeuristicGrader
                    .evaluate(
                        exercise = exercise,
                        grammarPoints = grammarPoints,
                        response =
                            SpokenFreeResponse(
                                transcript = answer.transcript,
                                durationMillis = answer.durationMillis,
                                selfAssessmentScore = answer.selfAssessmentScore,
                            ),
                    ).passes
            else -> false
        }

    /**
     * Normalización de frases libres: minúsculas, sin diacríticos latinos
     * (ADR-039), sin puntuación (incluida la japonesa) y con espacios
     * colapsados. Exige que ambas frases produzcan la misma secuencia de
     * palabras.
     */
    private fun normalize(text: String): String =
        Normalizer
            .normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(LATIN_DIACRITICS, "")
            .replace(PUNCTUATION, " ")
            .replace(WHITESPACE, " ")
            .trim()

    private val LATIN_DIACRITICS = Regex("[\\u0300-\\u036F]")
    private val PUNCTUATION = Regex("[\\p{P}]")
    private val WHITESPACE = Regex("\\s+")

    private fun normalize(tokens: List<String>): String = normalize(tokens.joinToString(" ").trim())
}
