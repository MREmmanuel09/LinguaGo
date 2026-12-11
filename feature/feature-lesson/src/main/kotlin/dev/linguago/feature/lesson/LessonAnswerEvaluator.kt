package dev.linguago.feature.lesson

import dev.linguago.core.domain.logic.RetryPolicy
import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.usecase.ExerciseAnswer

/** Evaluación previa de una respuesta: tolerancias, alineación y coste de corazón. */
internal data class AnswerAssessment(
    val dictation: DictationEvaluation?,
    val voiceRepeat: VoiceRepeatEvaluation?,
    val comparison: AnswerComparison?,
    val dictationApproved: Boolean,
    val voiceApproved: Boolean,
    val firstVoiceAttempt: Boolean,
    val nearMissCandidate: Boolean,
    val shouldConsumeHeart: Boolean,
    /** Alineación palabra por palabra de la repetición oral (verde/ámbar/rojo). */
    val voiceAlignment: SpeechAlignment? = null,
)

/**
 * Reglas de evaluación de una respuesta antes de calificarla (ADR-074):
 * agrupa la tolerancia del dictado, la fonética de voz y el casi-acierto, y
 * decide si el intento puede costar un corazón. Pura respecto a la UI, para
 * poder probarla sin Android.
 */
internal object LessonAnswerEvaluator {
    fun assess(
        exercise: Exercise,
        answer: ExerciseAnswer,
        correction: Boolean,
        skipped: Boolean,
        retryCount: Int,
        heartConsumed: Boolean,
        consumeHeart: Boolean,
    ): AnswerAssessment {
        // Dictado (ListenType): tres niveles con tolerancia a erratas de dedo.
        val dictation =
            if (exercise is Exercise.ListenType && answer is ExerciseAnswer.TypedText) {
                DictationRules.evaluate(answer.text, exercise.transcription)
            } else {
                null
            }
        val dictationApproved =
            dictation is DictationEvaluation.Exact ||
                dictation is DictationEvaluation.AcceptedWithTypoWarning
        // «Escucha y repite»: 90 %+ acierto, 75-89 % aprobado con consejo de
        // pronunciación; por debajo, segunda oportunidad y luego fallo.
        val voiceRepeat =
            if (exercise is Exercise.SpeakRepeat && answer is ExerciseAnswer.SpokenText) {
                VoiceRepeatRules.evaluate(answer.transcript, exercise.targetPhrase)
            } else {
                null
            }
        val voiceApproved =
            voiceRepeat is VoiceRepeatEvaluation.Exact ||
                voiceRepeat is VoiceRepeatEvaluation.AcceptedWithPronunciationTip
        // Primer intento de voz: segunda oportunidad gratuita.
        val firstVoiceAttempt =
            exercise is Exercise.SpeakRepeat &&
                answer is ExerciseAnswer.SpokenText &&
                !skipped &&
                !correction &&
                retryCount == 0
        // Respuesta escrita cerca (≥ 70 %): segundo intento sin coste.
        val comparison = if (skipped || correction) null else LessonAnswerRules.compare(exercise, answer)
        val nearMissCandidate = LessonAnswerRules.isNearMiss(comparison, retryCount)
        val shouldConsumeHeart =
            !correction &&
                !dictationApproved &&
                !voiceApproved &&
                !firstVoiceAttempt &&
                !nearMissCandidate &&
                RetryPolicy.shouldRequestHeartConsumption(consumeHeart, heartConsumed)
        return AnswerAssessment(
            voiceAlignment =
                if (voiceRepeat != null && exercise is Exercise.SpeakRepeat && answer is ExerciseAnswer.SpokenText) {
                    VoiceRepeatRules.alignment(answer.transcript, exercise.targetPhrase)
                } else {
                    null
                },
            dictation = dictation,
            voiceRepeat = voiceRepeat,
            comparison = comparison,
            dictationApproved = dictationApproved,
            voiceApproved = voiceApproved,
            firstVoiceAttempt = firstVoiceAttempt,
            nearMissCandidate = nearMissCandidate,
            shouldConsumeHeart = shouldConsumeHeart,
        )
    }
}
