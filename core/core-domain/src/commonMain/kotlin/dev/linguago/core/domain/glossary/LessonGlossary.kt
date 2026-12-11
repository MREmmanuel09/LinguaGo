package dev.linguago.core.domain.glossary

import dev.linguago.core.domain.logic.VocabularyExtractor
import dev.linguago.core.domain.model.Course
import dev.linguago.core.domain.model.Lesson

/**
 * Glosario de la lección para el long-press de palabras (ADR-040): fusiona el
 * glosario curado del contenido (una o varias traducciones por término), los
 * ejemplos de la micro-clase y el vocabulario revisable (pares de MatchPairs,
 * kana/kanji e idiomas). Las claves se normalizan (minúsculas y sin
 * puntuación de borde) para el lookup por palabra. Además del sentido
 * término→traducciones, se añade el reverso de las traducciones de una sola
 * palabra (español→inglés), para que el long-press también responda en los
 * enunciados y frases origen.
 */
public object LessonGlossary {
    /** Construye el glosario término→traducciones de una lección. */
    public fun fromLesson(lesson: Lesson): Map<String, List<String>> {
        val forward = LinkedHashMap<String, MutableList<String>>()
        val reversed = LinkedHashMap<String, MutableList<String>>()

        fun add(
            term: String,
            translation: String,
        ) {
            val key = normalize(term)
            val value = translation.trim()
            if (key.isEmpty() || value.isEmpty()) return
            val values = forward.getOrPut(key) { mutableListOf() }
            if (values.none { existing -> existing.equals(value, ignoreCase = true) }) {
                values += value
            }
            if (value.none { char -> char.isWhitespace() }) {
                val reverseKey = normalize(value)
                val reverseValues = reversed.getOrPut(reverseKey) { mutableListOf() }
                val original = term.trim()
                if (reverseValues.none { existing -> existing.equals(original, ignoreCase = true) }) {
                    reverseValues += original
                }
            }
        }

        lesson.glossary.forEach { entry ->
            entry.translations.forEach { translation -> add(entry.term, translation) }
        }
        lesson.microLesson
            ?.sections
            .orEmpty()
            .flatMap { section -> section.examples }
            .forEach { example -> add(example.target, example.source) }
        VocabularyExtractor.fromLesson(lesson).forEach { pair -> add(pair.target, pair.source) }

        val merged = LinkedHashMap<String, MutableList<String>>()
        forward.forEach { (key, values) -> merged[key] = values }
        reversed.forEach { (key, values) ->
            val existing = merged[key]
            if (existing == null) {
                merged[key] = values
            } else {
                values.forEach { value ->
                    if (existing.none { current -> current.equals(value, ignoreCase = true) }) {
                        existing += value
                    }
                }
            }
        }
        return merged.mapValues { (_, values) -> values.toList() }
    }

    /**
     * Glosario de todo el curso: fusiona el de cada lección para que una
     * palabra curada en otra tanda también responda en la lección actual
     * (ADR-040). No inventa traducciones: solo reutiliza contenido existente.
     */
    public fun fromCourse(course: Course): Map<String, List<String>> {
        val merged = LinkedHashMap<String, MutableList<String>>()

        fun merge(
            key: String,
            value: String,
        ) {
            if (key.isEmpty() || value.isEmpty()) return
            val existing = merged.getOrPut(key) { mutableListOf() }
            if (existing.none { current -> current.equals(value, ignoreCase = true) }) existing += value
        }

        // 1) Contenido curado de todas las lecciones del curso.
        course.levels
            .flatMap { level -> level.units }
            .flatMap { unit -> unit.lessons }
            .forEach { lesson ->
                fromLesson(lesson).forEach { (key, values) -> values.forEach { value -> merge(key, value) } }
            }
        // 2) Relleno del glosario de respaldo (nunca pisa lo curado) con su
        // reverso para traducciones de una sola palabra.
        FallbackGlossary.entriesFor(course.toLanguage).forEach { (term, translations) ->
            val key = normalize(term)
            translations.forEach { translation ->
                merge(key, translation)
                if (translation.none { it.isWhitespace() }) merge(normalize(translation), term)
            }
        }
        // Formas españolas conjugadas y locuciones para el sentido inverso.
        FallbackGlossary.spanishFormsFor(course.toLanguage).forEach { (spanish, englishTerms) ->
            englishTerms.forEach { english -> merge(normalize(spanish), english) }
        }
        return merged.mapValues { (_, values) -> values.toList() }
    }

    /**
     * Busca las traducciones de [word]: coincidencia exacta normalizada y, si
     * no hay, un fallback de singular y de inflexión verbal simple
     * (houses → house, started → start, working → work).
     */
    public fun lookup(
        glossary: Map<String, List<String>>,
        word: String,
    ): List<String>? {
        val key = normalize(word)
        if (key.isEmpty()) return null
        glossary[key]?.let { return it }
        for (candidate in candidates(key)) {
            glossary[candidate]?.let { return it }
        }
        // Español: tolera tildes y terminaciones de género/número.
        for (candidate in spanishCandidates(key)) {
            glossary[candidate]?.let { return it }
        }
        return null
    }

    /**
     * Variantes del español para el índice inverso: sin tildes y con la
     * terminación de género/número reducida a `-o` (rara → raro, raras → raro).
     */
    private fun spanishCandidates(key: String): List<String> =
        buildList {
            val folded = foldAccents(key)
            if (folded != key) add(folded)
            when {
                key.endsWith("as") && key.length > 2 -> add(key.dropLast(2) + "o")
                key.endsWith("os") && key.length > 2 -> add(key.dropLast(2) + "o")
                key.endsWith("a") && key.length > 1 -> add(key.dropLast(1) + "o")
                key.endsWith("s") && key.length > 1 -> add(key.dropLast(1))
            }
        }

    /** Quita tildes/variantes del español conservando la ñ. */
    private fun foldAccents(text: String): String =
        text
            .map { char ->
                when (char) {
                    'á', 'à' -> 'a'
                    'é', 'è' -> 'e'
                    'í', 'ì' -> 'i'
                    'ó', 'ò' -> 'o'
                    'ú', 'ù', 'ü' -> 'u'
                    else -> char
                }
            }.joinToString("")

    private fun candidates(key: String): List<String> =
        buildList {
            if (key.endsWith("'s") && key.length > 2) add(key.dropLast(2))
            if (key.endsWith("ies") && key.length > 3) add(key.dropLast(3) + "y")
            if (key.endsWith("es") && key.length > 2) add(key.dropLast(2))
            if (key.endsWith("s") && key.length > 1) add(key.dropLast(1))
            if (key.endsWith("ied") && key.length > 3) add(key.dropLast(3) + "y")
            if (key.endsWith("ed") && key.length > 2) {
                add(key.dropLast(2))
                add(key.dropLast(1))
            }
            if (key.endsWith("ing") && key.length > 3) {
                val stem = key.dropLast(3)
                add(stem)
                add(stem + "e")
                if (stem.length > 1 && stem.last() == stem[stem.length - 2]) {
                    add(stem.dropLast(1))
                }
            }
            if (key.endsWith("ier") && key.length > 3) add(key.dropLast(3) + "y")
            if (key.endsWith("ly") && key.length > 2) add(key.dropLast(2))
            if (key.endsWith("er") && key.length > 2) {
                add(key.dropLast(2))
                add(key.dropLast(1))
            }
            if (key.endsWith("est") && key.length > 3) {
                add(key.dropLast(3))
                add(key.dropLast(2))
            }
        }

    /**
     * Traducción de una opción o ficha: primero la frase completa y, si no
     * existe, composición palabra a palabra (politer than → más educado que).
     * `null` solo cuando ninguna palabra tiene entrada.
     */
    public fun lookupPhrase(
        glossary: Map<String, List<String>>,
        phrase: String,
    ): List<String>? {
        lookupExact(glossary, phrase)?.let { return it }
        val words = normalize(phrase).split(' ').filter { word -> word.isNotBlank() }
        if (words.size <= 1) return lookup(glossary, phrase)
        val parts = words.mapNotNull { word -> lookup(glossary, word)?.firstOrNull() }
        if (parts.isEmpty()) return null
        return listOf(parts.joinToString(" "))
    }

    /**
     * Busca una frase exacta normalizada en el glosario (modismos y
     * colocaciones del contenido, p. ej. `play it by ear`).
     */
    public fun lookupExact(
        glossary: Map<String, List<String>>,
        phrase: String,
    ): List<String>? {
        val key = normalize(phrase)
        if (key.isEmpty()) return null
        return glossary[key]
    }

    /** Clave de búsqueda: minúsculas, sin puntuación de borde y espacios colapsados. */
    public fun normalize(term: String): String =
        term
            .lowercase()
            .trim()
            .trim { char -> char in TRIM_CHARS }
            .replace(WHITESPACE, " ")
            .trim()

    private const val TRIM_CHARS = ".,;:!?¡¿\"'()«»—…"
    private val WHITESPACE = Regex("\\s+")
}
