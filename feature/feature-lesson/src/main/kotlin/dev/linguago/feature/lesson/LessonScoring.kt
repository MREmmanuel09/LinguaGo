package dev.linguago.feature.lesson

import dev.linguago.core.domain.model.XP_PER_CORRECT_ANSWER
import kotlin.math.roundToInt

/** Resultado de la lección sobre el primer intento de cada ejercicio (ADR-036). */
data class LessonScore(
    val total: Int = 0,
    val correct: Int = 0,
    val incorrect: Int = 0,
    val percentage: Int = 0,
)

/** Cálculo determinista de la nota y el XP de la sesión (ADR-025/ADR-036). */
object LessonScoring {
    fun score(
        total: Int,
        correct: Int,
    ): LessonScore {
        val safeTotal = total.coerceAtLeast(0)
        val safeCorrect = correct.coerceIn(0, safeTotal)
        val incorrect = (safeTotal - safeCorrect).coerceAtLeast(0)
        val percentage =
            if (safeTotal == 0) {
                0
            } else {
                ((safeCorrect * 100.0) / safeTotal).roundToInt()
            }
        return LessonScore(
            total = safeTotal,
            correct = safeCorrect,
            incorrect = incorrect,
            percentage = percentage,
        )
    }

    /**
     * XP que suma un ejercicio acertado: una sola vez por ejercicio y solo
     * fuera de la corrección de errores (ADR-025/ADR-036).
     */
    fun awardXp(
        current: Int,
        awarded: Boolean,
    ): Int {
        val safe = current.coerceAtLeast(0)
        return if (awarded) safe + XP_PER_CORRECT_ANSWER else safe
    }

    /**
     * XP final e inmutable de la sesión: el mismo valor que muestra el resumen
     * y el que se persiste en progreso, racha y actividad diaria. Se anula si
     * la lección se canceló por quedarse sin vidas y nunca es negativo.
     */
    fun finalXp(
        earned: Int,
        cancelled: Boolean = false,
    ): Int = if (cancelled) 0 else earned.coerceAtLeast(0)
}
