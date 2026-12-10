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
    /** Precisión mínima (70 %) para aprobar la lección y desbloquear el nodo. */
    const val MIN_PASS_ACCURACY: Float = 0.70f

    /**
     * Precisión ponderada de la sesión: cada acierto al primer intento vale
     * `1.0` y cada error corregido en la revisión recupera `0.5`: repasar
     * ayuda a aprender y sumar XP, pero no regala el 100 %. `totalExercises`
     * no incluye los ejercicios omitidos (B-02).
     */
    fun calculateAccuracy(
        totalExercises: Int,
        firstTryCorrect: Int,
        mistakesCorrected: Int,
    ): Float {
        if (totalExercises <= 0) return 0f
        val total = totalExercises
        val points =
            firstTryCorrect.coerceIn(0, total).toFloat() +
                CORRECTED_MISTAKE_WEIGHT * mistakesCorrected.coerceIn(0, total)
        return (points / total).coerceIn(0f, 1f)
    }

    /** `true` si la precisión alcanza [MIN_PASS_ACCURACY]. */
    fun isLessonPassed(accuracy: Float): Boolean = accuracy >= MIN_PASS_ACCURACY

    /**
     * Ejercicios no superados a la primera: fallos de la ronda inicial más los
     * omitidos sin aprobar. Cierra la invariante con [countsConsistent].
     */
    fun missedOrSkipped(
        totalExercises: Int,
        firstTryCorrect: Int,
    ): Int = (totalExercises - firstTryCorrect).coerceAtLeast(0)

    /**
     * Invariante del resumen: `aciertos + errores/omisiones == total`. Evita
     * que la tabla del cierre pierda ejercicios omitidos o repasados.
     */
    fun countsConsistent(
        totalExercises: Int,
        firstTryCorrect: Int,
        missedOrSkipped: Int,
    ): Boolean = firstTryCorrect + missedOrSkipped == totalExercises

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

    /** Peso de un error corregido frente a un acierto al primer intento. */
    private const val CORRECTED_MISTAKE_WEIGHT = 0.5f
}
