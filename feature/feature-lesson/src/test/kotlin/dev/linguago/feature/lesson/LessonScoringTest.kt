package dev.linguago.feature.lesson

import dev.linguago.core.domain.model.XP_PER_CORRECT_ANSWER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun `la precision pondera aciertos y errores corregidos`() {
        // 1/9 al primer intento + 8 corregidos = (1 + 4) / 9 = 55.5 %.
        val failed =
            LessonScoring.calculateAccuracy(
                totalExercises = 9,
                firstTryCorrect = 1,
                mistakesCorrected = 8,
            )
        assertEquals(0.5555f, failed, 0.001f)
        assertFalse(LessonScoring.isLessonPassed(failed))

        // 6/9 + 3 corregidos = (6 + 1.5) / 9 = 83.3 %.
        val passed =
            LessonScoring.calculateAccuracy(
                totalExercises = 9,
                firstTryCorrect = 6,
                mistakesCorrected = 3,
            )
        assertEquals(0.8333f, passed, 0.001f)
        assertTrue(LessonScoring.isLessonPassed(passed))
    }

    @Test
    fun `el umbral de aprobacion es exactamente setenta por ciento`() {
        assertEquals(0.70f, LessonScoring.MIN_PASS_ACCURACY, 0f)
        assertTrue(LessonScoring.isLessonPassed(0.70f))
        assertTrue(LessonScoring.isLessonPassed(0.7001f))
        assertFalse(LessonScoring.isLessonPassed(0.6999f))
        assertFalse(LessonScoring.isLessonPassed(LessonScoring.calculateAccuracy(10, 6, 1)))
        assertTrue(LessonScoring.isLessonPassed(LessonScoring.calculateAccuracy(10, 7, 0)))
    }

    @Test
    fun `aciertos mas errores u omisiones siempre suman el total`() {
        // 9 ejercicios: 4 aciertos a la primera, 5 fallos/omisiones.
        assertEquals(5, LessonScoring.missedOrSkipped(totalExercises = 9, firstTryCorrect = 4))
        assertTrue(
            LessonScoring.countsConsistent(
                totalExercises = 9,
                firstTryCorrect = 4,
                missedOrSkipped = LessonScoring.missedOrSkipped(9, 4),
            ),
        )
        assertTrue(LessonScoring.countsConsistent(9, 1, LessonScoring.missedOrSkipped(9, 1)))
        assertTrue(LessonScoring.countsConsistent(0, 0, LessonScoring.missedOrSkipped(0, 0)))
    }

    @Test
    fun `sin ejercicios la precision es cero`() {
        assertEquals(0f, LessonScoring.calculateAccuracy(0, 0, 0), 0f)
        assertEquals(1f, LessonScoring.calculateAccuracy(2, 9, 9), 0f)
    }
}
