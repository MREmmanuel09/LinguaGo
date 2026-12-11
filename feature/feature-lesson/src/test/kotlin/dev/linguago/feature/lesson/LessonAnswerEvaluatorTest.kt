package dev.linguago.feature.lesson

import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.model.ExerciseId
import dev.linguago.core.domain.usecase.ExerciseAnswer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Evaluación previa: tolerancias y coste de corazón por tipo de respuesta. */
class LessonAnswerEvaluatorTest {
    private val translate =
        Exercise.Translate(
            id = ExerciseId("t1"),
            sourcePhrase = "Solía ir a conciertos",
            correctTokens = listOf("I", "used", "to", "go", "to", "concerts"),
        )

    private fun assess(
        exercise: Exercise = translate,
        answer: ExerciseAnswer,
        correction: Boolean = false,
        skipped: Boolean = false,
        retryCount: Int = 0,
        heartConsumed: Boolean = false,
        consumeHeart: Boolean = true,
    ): AnswerAssessment =
        LessonAnswerEvaluator.assess(
            exercise = exercise,
            answer = answer,
            correction = correction,
            skipped = skipped,
            retryCount = retryCount,
            heartConsumed = heartConsumed,
            consumeHeart = consumeHeart,
        )

    @Test
    fun `una respuesta cercana no pide corazon`() {
        val assessment =
            assess(answer = ExerciseAnswer.TokenSequence(listOf("I", "use", "to", "go", "to", "concerts")))

        assertTrue(assessment.nearMissCandidate)
        assertFalse(assessment.shouldConsumeHeart)
    }

    @Test
    fun `una respuesta lejana si pide corazon`() {
        val assessment = assess(answer = ExerciseAnswer.TokenSequence(listOf("hello")))

        assertFalse(assessment.nearMissCandidate)
        assertTrue(assessment.shouldConsumeHeart)
    }

    @Test
    fun `el primer fallo de voz no pide corazon`() {
        val assessment =
            assess(
                exercise = Exercise.SpeakRepeat(id = ExerciseId("v1"), targetPhrase = "the cat is here"),
                answer = ExerciseAnswer.SpokenText("hello"),
            )

        assertTrue(assessment.firstVoiceAttempt)
        assertFalse(assessment.shouldConsumeHeart)
    }

    @Test
    fun `en la revision nunca se pide corazon`() {
        val assessment =
            assess(
                answer = ExerciseAnswer.TokenSequence(listOf("hello")),
                correction = true,
            )

        assertFalse(assessment.shouldConsumeHeart)
    }
}
