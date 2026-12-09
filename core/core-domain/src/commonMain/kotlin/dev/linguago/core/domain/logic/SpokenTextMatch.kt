package dev.linguago.core.domain.logic

import java.text.Normalizer

/**
 * Comparación tolerante de transcripciones del STT para ejercicios hablados.
 *
 * El STT no transcribe "casi nativo" igual que el modelo: cambia una vocal,
 * se come una terminación o une palabras. Exigir igualdad exacta castiga
 * pronunciaciones correctas, así que se compara por similitud de caracteres
 * normalizados (minúsculas, sin diacríticos latinos, sin puntuación ni
 * espacios) con un presupuesto de error proporcional a la longitud del
 * objetivo y acotado para no aceptar frases apenas parecidas.
 */
internal object SpokenTextMatch {
    /** Fracción de la longitud objetivo que puede diferir. */
    private const val MAX_ERROR_RATIO: Double = 0.2

    /** Tope absoluto de errores aceptados en frases largas. */
    private const val MAX_ERRORS: Int = 3

    /**
     * `true` si [transcript] coincide con [target] salvo errores de STT
     * tolerables. Una transcripción vacía nunca coincide.
     */
    fun isCloseEnough(
        transcript: String,
        target: String,
    ): Boolean {
        val expected = normalize(target)
        val actual = normalize(transcript)
        if (expected.isEmpty() || actual.isEmpty()) return false
        if (expected == actual) return true
        val allowed = minOf(MAX_ERRORS, maxOf(1, (expected.length * MAX_ERROR_RATIO).toInt()))
        return editDistance(expected, actual) <= allowed
    }

    /**
     * Minúsculas, sin marcas combinantes latinas (los dakuten japoneses son
     * contenido y quedan fuera del rango) y solo letras/dígitos: así la
     * puntuación, los espacios y las contracciones ortográficas no cuentan.
     */
    private fun normalize(text: String): String =
        Normalizer
            .normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(LATIN_DIACRITICS, "")
            .filter { char -> char.isLetterOrDigit() }

    /** Levenshtein clásico con dos filas. */
    private fun editDistance(
        first: String,
        second: String,
    ): Int {
        var previous = IntArray(second.length + 1) { index -> index }
        for (i in first.indices) {
            val current = IntArray(second.length + 1)
            current[0] = i + 1
            for (j in second.indices) {
                val substitution = if (first[i] == second[j]) 0 else 1
                current[j + 1] =
                    minOf(
                        previous[j + 1] + 1,
                        current[j] + 1,
                        previous[j] + substitution,
                    )
            }
            previous = current
        }
        return previous[second.length]
    }

    private val LATIN_DIACRITICS = Regex("[\\u0300-\\u036F]")
}
