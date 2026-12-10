package dev.linguago.feature.lesson

/** Reglas de racha de aciertos de la sesión de lección (ADR-033). */
internal object ComboRules {
    /** Aciertos consecutivos necesarios para recuperar un corazón (ADR-025). */
    const val STREAK_FOR_HEART_RECOVERY: Int = 4

    /** Siguiente valor del combo: suma en acierto y reinicia en error. */
    fun next(
        current: Int,
        isCorrect: Boolean,
    ): Int = if (isCorrect) current + 1 else 0

    /**
     * `true` cuando la nueva racha alcanza un múltiplo de
     * [STREAK_FOR_HEART_RECOVERY] y aún hay vidas que recuperar.
     */
    fun shouldRecoverHeart(
        newStreak: Int,
        currentHearts: Int,
        maxHearts: Int,
    ): Boolean =
        newStreak > 0 &&
            newStreak % STREAK_FOR_HEART_RECOVERY == 0 &&
            currentHearts < maxHearts
}
