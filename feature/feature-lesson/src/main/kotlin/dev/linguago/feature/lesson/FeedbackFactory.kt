package dev.linguago.feature.lesson

import dev.linguago.core.domain.logic.GradingResult
import dev.linguago.core.domain.logic.answerKey
import dev.linguago.core.domain.model.CulturalNote
import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.model.GrammarPoint
import dev.linguago.core.domain.usecase.ExerciseAnswer

/**
 * Datos de una respuesta ya calificada que alimentan el feedback mostrado al
 * alumno: veredicto, tolerancias, comparación, contexto cultural y textos de
 * apoyo. No incluye corazones, combo ni XP: esos efectos los aplica la sesión.
 */
internal data class FeedbackContext(
    val exercise: Exercise,
    val grading: GradingResult,
    val assessment: AnswerAssessment,
    val isCorrect: Boolean,
    val canRetry: Boolean,
    val skipped: Boolean = false,
    val voiceSecondChance: Boolean = false,
    val nearMissSecondChance: Boolean = false,
    val spokenTranscript: String = "",
    val speechTarget: String? = null,
    val missingSpeechWords: List<String> = emptyList(),
    val culturalNote: CulturalNote? = null,
    val softSuccess: String? = null,
    val grammarPoints: List<GrammarPoint> = emptyList(),
    val speechTokens: List<SpeechTokenMatch> = emptyList(),
    val speechAccuracyPercent: Int = 0,
)

/**
 * Construye el [ExerciseFeedback] de una respuesta calificada sin tocar el
 * estado de la sesión: traduce el resultado del grader, la evaluación previa
 * y el contexto cultural a lo que pinta la UI.
 */
internal object FeedbackFactory {
    fun build(context: FeedbackContext): ExerciseFeedback =
        with(context) {
            ExerciseFeedback(
                isCorrect = isCorrect,
                diagnostic = diagnostic(),
                idiom = culturalNote?.idiom,
                culturalNote = culturalNote?.note,
                successExplanation =
                    if (grading.isCorrect && !skipped) {
                        successExplanation(exercise, grading, grammarPoints)
                    } else {
                        null
                    },
                correctAnswer =
                    if (canRetry || skipped || nearMissSecondChance) {
                        null
                    } else {
                        exercise.answerKey()
                    },
                retryAvailable = canRetry || nearMissSecondChance,
                nearMiss =
                    (grading.nearMiss || voiceSecondChance) &&
                        !assessment.dictationApproved &&
                        !assessment.voiceApproved,
                skipped = skipped,
                voiceSecondChance = voiceSecondChance,
                speechTarget = speechTarget,
                missingSpeechWords = missingSpeechWords,
                pronunciationTip =
                    (assessment.voiceRepeat as? VoiceRepeatEvaluation.AcceptedWithPronunciationTip)
                        ?.tip
                        ?.missingWords
                        .orEmpty(),
                softSuccess = softSuccess,
                speechTokens = speechTokens,
                speechAccuracyPercent = speechAccuracyPercent,
                nearMissSecondChance = nearMissSecondChance,
                nearMissHint =
                    if (nearMissSecondChance) {
                        assessment.comparison?.let { LessonAnswerRules.describeMismatch(it) }
                    } else {
                        null
                    },
                dictationCorrections =
                    (assessment.dictation as? DictationEvaluation.AcceptedWithTypoWarning)
                        ?.corrections
                        .orEmpty(),
            )
        }

    /** Explicación del fallo: segunda oportunidad de voz, comparación o nota estática. */
    private fun FeedbackContext.diagnostic(): String? =
        when {
            skipped -> null
            voiceSecondChance ->
                (exercise as? Exercise.SpeakRepeat)?.let { target ->
                    voiceRetryHint(target, ExerciseAnswer.SpokenText(spokenTranscript))
                }
            nearMissSecondChance -> null
            assessment.dictationApproved -> null
            else -> {
                val dynamic =
                    assessment.comparison
                        ?.let { LessonAnswerRules.describeMismatch(it) }
                        .orEmpty()
                val static = grading.diagnosticFeedback
                val userText = assessment.comparison?.userTokens?.joinToString(" ") ?: ""
                when {
                    dynamic.isNotEmpty() -> dynamic
                    static == null -> null
                    userText.isEmpty() || LessonAnswerRules.staticNoteIsUseful(static, userText) -> static
                    else -> null
                }
            }
        }

    /** Palabras reconocidas/faltantes para el aviso de segunda oportunidad. */
    private fun voiceRetryHint(
        exercise: Exercise.SpeakRepeat,
        answer: ExerciseAnswer.SpokenText,
    ): String {
        val recognized = answer.transcript.trim()
        val missing = VoiceRepeatRules.findMissingSpeechWords(recognized, exercise.targetPhrase)
        val parts = mutableListOf<String>()
        parts += if (recognized.isBlank()) "No reconocí nada" else "Reconocí: «$recognized»"
        if (missing.isNotEmpty()) parts += "Falta: ${missing.joinToString(" ")}"
        parts += "Inténtalo una vez más"
        return parts.joinToString(". ")
    }

    /** Explicación del acierto: la del grader, la de la regla o una de respaldo. */
    private fun successExplanation(
        exercise: Exercise,
        grading: GradingResult,
        grammarPoints: List<GrammarPoint>,
    ): String {
        grading.successExplanation?.takeIf { it.isNotBlank() }?.let { return it }
        val ruleId =
            grading.matchedSuccessRuleId
                ?: exercise.feedbackOnSuccess?.ruleRef
                ?: exercise.feedbackOnError?.ruleRef
        val rule = ruleId?.let { id -> grammarPoints.firstOrNull { point -> point.id == id } }
        if (rule != null) {
            val description = rule.description
            return if (description != null) {
                "La respuesta sigue la regla «${rule.label}»: $description"
            } else {
                "La respuesta sigue la regla «${rule.label}»."
            }
        }
        if (exercise is Exercise.FreeSpeakingPrompt) {
            return "Has cubierto las ideas clave y cumples los criterios de la tarea."
        }
        exercise.feedbackOnError
            ?.explanation
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }
        return when (exercise) {
            is Exercise.MultipleChoice,
            is Exercise.KanaChoose,
            is Exercise.KanjiReading,
            is Exercise.ParticleFill,
            is Exercise.ListenChoose,
            is Exercise.AudioOnlyPrompt,
            -> "Has elegido la opción que responde al ejercicio."
            is Exercise.Translate,
            is Exercise.OrderWords,
            -> "Has reconstruido la secuencia correcta."
            is Exercise.MatchPairs,
            is Exercise.SemanticMatch,
            -> "Todas las parejas son correctas."
            is Exercise.ListenType -> "Has escrito exactamente lo que se dijo."
            is Exercise.SpeakRepeat -> "La frase coincide con el modelo."
            is Exercise.ClozeDragDrop -> "Todos los huecos encajan."
            is Exercise.FreeSpeakingPrompt ->
                "Cumples los criterios de la tarea; compara tu respuesta con la modelo."
        }
    }
}
