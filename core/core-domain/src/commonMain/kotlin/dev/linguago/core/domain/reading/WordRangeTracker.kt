package dev.linguago.core.domain.reading

/**
 * Respaldo temporal del seguimiento de palabras cuando el motor TTS del
 * dispositivo no emite `onRangeStart`: estima la palabra activa de forma
 * proporcional a los caracteres acumulados, al tiempo transcurrido y a la
 * velocidad de reproducción (1x, 0.75x, 0.50x).
 */
public class TemporalWordEstimator(
    private val words: List<GuidedReadingWord>,
) {
    /** Caracteres acumulados hasta el inicio de cada palabra (incluye espacio). */
    private val cumulative: IntArray =
        IntArray(words.size) { index ->
            words.take(index + 1).sumOf { word -> word.end - word.start + 1 }
        }

    private val totalChars: Int = cumulative.lastOrNull()?.coerceAtLeast(1) ?: 1

    /**
     * Índice estimado para [elapsedMillis] a [speed] (0.5 = mitad de rápido →
     * tarda el doble). Acotado a la lista de palabras.
     */
    public fun indexAt(
        elapsedMillis: Long,
        speed: Float,
    ): Int {
        if (words.isEmpty()) return -1
        val rate = speed.coerceIn(MIN_SPEED, MAX_SPEED)
        val expectedMillis = totalChars * MILLIS_PER_CHAR / rate
        val fraction = (elapsedMillis / expectedMillis).coerceIn(0f, 1f)
        val target = fraction * totalChars
        return cumulative.indexOfFirst { end -> end >= target }.coerceIn(0, words.lastIndex)
    }

    private companion object {
        /** Ritmo medio de lectura de una voz TTS a 1x. */
        const val MILLIS_PER_CHAR = 65f
        const val MIN_SPEED = 0.25f
        const val MAX_SPEED = 2f
    }
}

/**
 * Motor de seguimiento palabra por palabra de una lectura guiada.
 *
 * La vía principal son los rangos de caracteres que entrega
 * `UtteranceProgressListener.onRangeStart` (el adaptador Android llama a
 * [onRangeStart]); si el motor no los emite, [onTick] estima por tiempo con
 * [TemporalWordEstimator]. Es Kotlin puro: la UI le pasa el reloj transcurrido.
 */
public class WordRangeTracker(
    private val words: List<GuidedReadingWord>,
    private val estimator: TemporalWordEstimator = TemporalWordEstimator(words),
) {
    /** Índice de la palabra pronunciándose, o `-1` sin lectura. */
    public var activeWordIndex: Int = -1
        private set

    /** `true` en cuanto el motor entrega al menos un rango real. */
    public var hasRangeEvents: Boolean = false
        private set

    /** Mapea el rango `[start, end)` pronunciado a su palabra activa. */
    public fun onRangeStart(
        start: Int,
        end: Int,
    ): Int {
        if (words.isEmpty()) return -1
        hasRangeEvents = true
        val index =
            words
                .indexOfFirst { word -> word.start < end && start < word.end }
                .takeIf { it >= 0 }
                ?: nearestTo(start)
        activeWordIndex = index
        return index
    }

    /**
     * Avance temporal de respaldo: solo actúa mientras el motor no haya
     * entregado rangos reales. Devuelve el índice activo.
     */
    public fun onTick(
        elapsedMillis: Long,
        speed: Float = 1f,
    ): Int {
        if (hasRangeEvents) return activeWordIndex
        activeWordIndex = estimator.indexAt(elapsedMillis, speed)
        return activeWordIndex
    }

    /** Reinicia el seguimiento al empezar o repetir la lectura. */
    public fun reset() {
        activeWordIndex = -1
        hasRangeEvents = false
    }

    /** La puntuación entre palabras pertenece a la palabra anterior. */
    private fun nearestTo(charIndex: Int): Int {
        val preceding = words.indexOfLast { word -> word.start <= charIndex }
        return if (preceding >= 0) preceding else 0
    }
}
