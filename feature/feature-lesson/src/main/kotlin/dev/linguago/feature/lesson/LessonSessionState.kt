package dev.linguago.feature.lesson

import dev.linguago.core.domain.hearts.HEARTS_MAX

/** Actividad de audio exclusiva: o se reproduce TTS o se captura STT. */
internal enum class AudioActivity { Idle, Playing, Recording }

/**
 * Estado mutable de la sesión de lección (ADR-074): vidas, banderas de cierre
 * y ejercicios ya calificados, corregidos o re-encolados. Centraliza los
 * cambios de corazones para que solo ocurran por acciones explícitas de la
 * sesión y no por la regeneración pasiva del repositorio.
 */

internal class LessonSessionState {
    /** Actividad de audio en curso (mutex TTS/STT, ADR-076). */
    var audioActivity: AudioActivity = AudioActivity.Idle
        private set

    /** `true` mientras el micrófono captura: el TTS queda bloqueado. */
    val isRecording: Boolean
        get() = audioActivity == AudioActivity.Recording

    /** Abre la captura del micrófono: excluye la reproducción. */
    fun beginRecording() {
        audioActivity = AudioActivity.Recording
    }

    /** Cierra la captura (fin, error o cancelación). */
    fun endRecording() {
        if (audioActivity == AudioActivity.Recording) audioActivity = AudioActivity.Idle
    }

    /** Abre la reproducción TTS: excluye la captura. */
    fun beginPlayback() {
        audioActivity = AudioActivity.Playing
    }

    /** Cierra la reproducción. */
    fun endPlayback() {
        if (audioActivity == AudioActivity.Playing) audioActivity = AudioActivity.Idle
    }

    /** Vidas de la sesión; solo cambian con [consumeHeart] o [recoverHeart]. */
    var hearts: Int = HEARTS_MAX
        private set

    /** `true` mientras la lección corre: congela la regeneración pasiva. */
    var active: Boolean = false
        private set

    /** Evita finalizar dos veces. */
    var finishing: Boolean = false

    /** Ejercicios ya calificados (un XP y una nota por ejercicio). */
    val gradedExercises: MutableSet<String> = mutableSetOf()

    /** Errores de la ronda inicial ya corregidos en la revisión. */
    val correctedMistakes: MutableSet<String> = mutableSetOf()

    /** Ejercicios re-encolados una vez en la revisión. */
    val requeuedMistakes: MutableSet<String> = mutableSetOf()

    /** Abre la sesión con las vidas reales del repositorio. */
    fun begin(initialHearts: Int) {
        hearts = initialHearts.coerceIn(0, HEARTS_MAX)
        active = true
        finishing = false
    }

    /** Cierra la sesión: la regeneración pasiva vuelve a reflejarse. */
    fun end() {
        active = false
    }

    /** Cobra una vida y devuelve el valor resultante (mínimo 0). */
    fun consumeHeart(): Int {
        hearts = (hearts - 1).coerceAtLeast(0)
        return hearts
    }

    /** Recupera una vida por racha y devuelve el valor resultante (tope máximo). */
    fun recoverHeart(): Int {
        hearts = (hearts + 1).coerceAtMost(HEARTS_MAX)
        return hearts
    }
}
