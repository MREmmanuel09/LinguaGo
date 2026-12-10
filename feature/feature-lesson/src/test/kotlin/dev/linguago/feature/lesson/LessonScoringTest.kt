package dev.linguago.feature.lesson

import dev.linguago.core.domain.model.XP_PER_CORRECT_ANSWER
import org.junit.Assert.assertEquals
import org.junit.Test

class LessonScoringTest {
    @Test
    fun `dos errores de diez dan ochenta por ciento`() {
        val score = LessonScoring.score(total = 10, correct = 8)

        assertEquals(10, score.total)
        assertEquals(8, score.correct)
        assertEquals(2, score.incorrect)
        assertEquals(80, score.percentage)
    }

    @Test
    fun `sin ejercicios no hay nota`() {
        val score = LessonScoring.score(total = 0, correct = 0)

        assertEquals(0, score.total)
        assertEquals(0, score.incorrect)
        assertEquals(0, score.percentage)
    }

    @Test
    fun `redondea al entero mas cercano y acota valores`() {
        assertEquals(67, LessonScoring.score(total = 3, correct = 2).percentage)
        assertEquals(0, LessonScoring.score(total = 5, correct = -2).correct)
        assertEquals(100, LessonScoring.score(total = 5, correct = 99).percentage)
    }

    @Test
    fun `solo suma xp cuando el intento lo merece`() {
        assertEquals(0, LessonScoring.awardXp(current = 0, awarded = false))
        assertEquals(XP_PER_CORRECT_ANSWER, LessonScoring.awardXp(current = 0, awarded = true))
        assertEquals(
            2 * XP_PER_CORRECT_ANSWER,
            LessonScoring.awardXp(current = XP_PER_CORRECT_ANSWER, awarded = true),
        )
    }

    @Test
    fun `el xp del resumen es exactamente el que se persiste`() {
        // Siete aciertos y un reintento fallido (no suma) dejan la sesión así.
        var earned = 0
        repeat(7) { earned = LessonScoring.awardXp(earned, awarded = true) }
        earned = LessonScoring.awardXp(earned, awarded = false)

        // RewardSheet y CompleteLessonUseCase reciben finalXp(earned): mismo valor.
        assertEquals(7 * XP_PER_CORRECT_ANSWER, LessonScoring.finalXp(earned))
    }

    @Test
    fun `el xp final se anula al cancelar y nunca es negativo`() {
        assertEquals(0, LessonScoring.finalXp(earned = 42, cancelled = true))
        assertEquals(0, LessonScoring.finalXp(earned = -5))
        assertEquals(42, LessonScoring.finalXp(earned = 42))
    }
}
