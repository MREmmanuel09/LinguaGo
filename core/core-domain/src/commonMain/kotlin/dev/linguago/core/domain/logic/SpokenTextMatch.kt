package dev.linguago.core.domain.logic

import java.text.Normalizer

/**
 * Comparación tolerante de transcripciones del STT para ejercicios hablados.
 *
 * El STT no transcribe "casi nativo" igual que el modelo: cambia una vocal,
 * se come una terminación, une palabras o elige un homófono. Exigir igualdad
 * exacta castiga pronunciaciones correctas, así que se compara en dos pasos:
 *
 * 1. Similitud de caracteres normalizados (minúsculas, sin diacríticos
 *    latinos, sin puntuación ni espacios) con un presupuesto de error
 *    proporcional a la longitud del objetivo y acotado.
 * 2. Clave fonética conservadora (pliegue de grafías equivalentes y esqueleto
 *    de consonantes): dos transcripciones que suenan igual (`there`/`their`,
 *    `meet`/`met`) aceptan aunque se escriban distinto.
 */
internal object SpokenTextMatch {
    /** Fracción de la longitud objetivo que puede diferir. */
    private const val MAX_ERROR_RATIO: Double = 0.2

    /** Tope absoluto de errores aceptados en frases largas. */
    private const val MAX_ERRORS: Int = 3

    /** Longitud mínima del esqueleto para aceptar por homofonía. */
    private const val MIN_PHONETIC_SKELETON: Int = 2

    /** Similitud mínima para clasificar un fallo como "casi". */
    private const val NEAR_MISS_SIMILARITY: Double = 0.6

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
        // Frases de 1-2 caracteres (partículas, artículos) exigen exactitud
        // salvo grafía equivalente (`to`/`too`): con tan poco contexto
        // cualquier error cambia el significado.
        if (expected.length <= 2) return phoneticFold(expected) == phoneticFold(actual)
        if (soundsAlike(expected, actual)) return true
        val allowed = minOf(MAX_ERRORS, maxOf(1, (expected.length * MAX_ERROR_RATIO).toInt()))
        return editDistance(phoneticFold(expected), phoneticFold(actual)) <= allowed
    }

    /**
     * `true` si [transcript] se parece bastante a [target] pero no lo
     * suficiente para aprobar: la UI puede decir "casi lo tienes" en vez de
     * un error genérico.
     */
    fun isNearMiss(
        transcript: String,
        target: String,
    ): Boolean {
        val expected = normalize(target)
        val actual = normalize(transcript)
        if (expected.isEmpty() || actual.isEmpty()) return false
        if (isCloseEnough(transcript, target)) return false
        val distance = editDistance(expected, actual)
        val similarity = 1.0 - distance.toDouble() / maxOf(expected.length, actual.length)
        return similarity >= NEAR_MISS_SIMILARITY
    }

    /**
     * Homofonía aproximada: mismo esqueleto de consonantes (las vocales no
     * cuentan) y lo bastante largo para que no sea coincidencia.
     */
    private fun soundsAlike(
        expected: String,
        actual: String,
    ): Boolean {
        val expectedSkeleton = skeleton(expected)
        val actualSkeleton = skeleton(actual)
        return expectedSkeleton.length >= MIN_PHONETIC_SKELETON &&
            expectedSkeleton == actualSkeleton
    }

    /** Consonantes de la clave fonética (sin vocales latinas). */
    private fun skeleton(text: String): String = phoneticFold(text).filterNot { char -> char in VOWELS }

    /**
     * Pliegue de grafías que suenan igual en las lenguas latinas del producto
     * (es/en/pt/fr): dígrafos equivalentes, c/z/s y qu/k unificados, b/v
     * intercambiables por acento, y letras dobles colapsadas. Es simétrico:
     * se aplica a ambos lados de la comparación.
     */
    private fun phoneticFold(text: String): String {
        val unfolded =
            text
                .replace("ph", "f")
                .replace("th", "t")
                .replace("ck", "k")
                .replace("qu", "k")
                .replace("x", "ks")
                .mapIndexed { index, char ->
                    when (char) {
                        'c' -> if (text.getOrNull(index + 1) in SOFT_C) 's' else 'k'
                        'z' -> 's'
                        'v' -> 'b'
                        'q' -> 'k'
                        else -> char
                    }
                }.joinToString("")
        return buildString {
            unfolded.forEach { char ->
                if (isEmpty() || last() != char) append(char)
            }
        }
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
    private val VOWELS = setOf('a', 'e', 'i', 'o', 'u')
    private val SOFT_C = setOf('e', 'i')
}
