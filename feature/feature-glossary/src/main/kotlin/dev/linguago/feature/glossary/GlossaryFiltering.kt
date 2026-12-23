package dev.linguago.feature.glossary

import dev.linguago.core.domain.glossary.LessonGlossary
import dev.linguago.core.domain.lexicon.LexiconEntry
import java.text.Normalizer

/**
 * Filtros activos del glosario. Todos son opcionales y se combinan en AND:
 * texto libre, inicial del lema, disponibilidad de pronunciación y categoría
 * gramatical (esta última solo aparece si el léxico la declara).
 */
public data class GlossaryFilters(
    /** Texto de búsqueda; vacío significa «sin restricción». */
    val query: String = "",
    /** Grupo de inicial del lema seleccionado, o `null` para todas. */
    val initial: String? = null,
    /** `true` para mostrar solo entradas con alguna `pronunciationKey`. */
    val onlyWithPronunciation: Boolean = false,
    /** Categoría gramatical seleccionada, o `null` para todas. */
    val partOfSpeech: String? = null,
)

/** Facetas realmente presentes en un léxico, para no ofrecer filtros vacíos. */
public data class GlossaryFacets(
    /** Grupos de inicial disponibles, ordenados alfabéticamente. */
    val initials: List<String> = emptyList(),
    /** Categorías gramaticales declaradas, ordenadas alfabéticamente. */
    val partsOfSpeech: List<String> = emptyList(),
)

/**
 * Lógica pura de búsqueda y filtrado del glosario: no conoce Android ni
 * Compose, así que se prueba en JVM con entradas sintéticas.
 *
 * La búsqueda es insensible a mayúsculas y a diacríticos latinos (`canción`
 * coincide con `cancion`); los diacríticos del kana (dakuten/handakuten) se
 * conservan porque distinguen palabras japonesas.
 */
internal object GlossaryFiltering {
    /** Entradas que cumplen [filters], conservando el orden editorial del léxico. */
    fun filter(
        entries: List<LexiconEntry>,
        filters: GlossaryFilters,
    ): List<LexiconEntry> {
        val queryTokens = searchKey(filters.query).split(' ').filter { token -> token.isNotBlank() }
        return entries.filter { entry ->
            (filters.initial == null || initialOf(entry) == filters.initial) &&
                (!filters.onlyWithPronunciation || GlossaryEntryInfo.hasPronunciationKey(entry)) &&
                (filters.partOfSpeech == null || entry.partOfSpeech == filters.partOfSpeech) &&
                (queryTokens.isEmpty() || matchesQuery(entry, queryTokens))
        }
    }

    /** Facetas del léxico completo (no del resultado filtrado). */
    fun facets(entries: List<LexiconEntry>): GlossaryFacets =
        GlossaryFacets(
            initials =
                entries
                    .mapNotNull(::initialOf)
                    .distinct()
                    .sorted(),
            partsOfSpeech =
                entries
                    .mapNotNull { entry -> entry.partOfSpeech?.takeIf { it.isNotBlank() } }
                    .distinct()
                    .sorted(),
        )

    /** Inicial visible del lema agrupada (`House` → `H`, `がっこう` → `か`), o `null` si queda vacía. */
    fun initialOf(entry: LexiconEntry): String? = initialGroup(entry.lemma)

    /**
     * Grupo de filtro de [text] por su primer carácter: letra latina o dígito
     * tal cual, kana por fila del gojūon (`か` agrupa か〜ご) y cualquier otro
     * carácter (kanji, símbolos) bajo [OTHER_GROUP]. Agrupar evita cientos de
     * chips en idiomas como el japonés.
     */
    fun initialGroup(text: String): String? {
        val first = searchKey(text).firstOrNull() ?: return null
        return when {
            first in 'a'..'z' || first in '0'..'9' -> first.uppercaseChar().toString()
            first in HIRAGANA_RANGE || first in KATAKANA_RANGE -> kanaRow(first)
            else -> OTHER_GROUP
        }
    }

    /** Fila del gojūon de un kana (hiragana o katakana), o [OTHER_GROUP]. */
    private fun kanaRow(kana: Char): String {
        val hiragana = if (kana in KATAKANA_RANGE) kana - HIRAGANA_KATAKANA_OFFSET else kana
        return when (hiragana) {
            in '\u3041'..'\u304A' -> "あ"
            in '\u304B'..'\u3054' -> "か"
            in '\u3055'..'\u305E' -> "さ"
            in '\u305F'..'\u3069' -> "た"
            in '\u306A'..'\u306E' -> "な"
            in '\u306F'..'\u307D' -> "は"
            in '\u307E'..'\u3082' -> "ま"
            in '\u3083'..'\u3088' -> "や"
            in '\u3089'..'\u308D' -> "ら"
            in '\u308E'..'\u3093' -> "わ"
            else -> OTHER_GROUP
        }
    }

    /**
     * Clave de búsqueda: reutiliza [LessonGlossary.normalize] (minúsculas,
     * puntuación de borde y espacios) y pliega diacríticos latinos.
     */
    fun searchKey(text: String): String {
        val normalized = LessonGlossary.normalize(text)
        val decomposed = Normalizer.normalize(normalized, Normalizer.Form.NFD)
        val withoutLatinMarks = decomposed.filterNot { char -> char in LATIN_COMBINING_MARKS }
        return Normalizer
            .normalize(withoutLatinMarks, Normalizer.Form.NFC)
            .replace(WHITESPACE, " ")
            .trim()
    }

    /** `true` si todos los tokens de la consulta aparecen en la entrada. */
    private fun matchesQuery(
        entry: LexiconEntry,
        queryTokens: List<String>,
    ): Boolean {
        val haystack =
            searchKey(
                buildString {
                    append(entry.lemma)
                    entry.forms.forEach { form ->
                        append(' ')
                        append(form.surface)
                    }
                    entry.senses.forEach { sense ->
                        sense.translations.forEach { translation ->
                            append(' ')
                            append(translation)
                        }
                    }
                },
            )
        return queryTokens.all { token -> haystack.contains(token) }
    }

    /** Marcas combinantes latinas (U+0300–U+036F); el dakuten del kana queda fuera. */
    private val LATIN_COMBINING_MARKS = '\u0300'..'\u036F'
    private val WHITESPACE = Regex("\\s+")

    /** Etiqueta de grupo para lo que no es letra latina, dígito ni kana. */
    const val OTHER_GROUP: String = "他"

    private val HIRAGANA_RANGE = '\u3041'..'\u3096'
    private val KATAKANA_RANGE = '\u30A1'..'\u30F6'
    private const val HIRAGANA_KATAKANA_OFFSET = 0x60
}
