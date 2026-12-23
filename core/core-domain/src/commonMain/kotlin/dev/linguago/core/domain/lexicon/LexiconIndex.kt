package dev.linguago.core.domain.lexicon

/** Candidato interno: una entrada, uno de sus sentidos y la forma casada. */
internal data class LexiconCandidate(
    /** Entrada propietaria del sentido. */
    val entry: LexiconEntry,
    /** Sentido candidato de la entrada. */
    val sense: LexSense,
    /** Forma superficial casada, o `null` si la coincidencia fue por lema. */
    val form: WordForm?,
)

/** Superficie multi-palabra indexada, con su nº de tokens y sus candidatos. */
internal data class LexiconMultiWordSurface(
    /** Clave normalizada de la superficie (tokens unidos por un espacio). */
    val surface: String,
    /** Nº de tokens de la superficie según el troceo de [WordTokenizer]. */
    val tokenCount: Int,
    /** Candidatos (entrada, sentido, forma) de esta superficie, en orden del léxico. */
    val candidates: List<LexiconCandidate>,
)

/** Superficie japonesa comparable sin espacios, para la coincidencia ávida. */
internal data class LexiconJapaneseSurface(
    /** Superficie normalizada y sin espacios que se busca en el texto. */
    val surface: String,
    /** Candidatos (entrada, sentido, forma) de esta superficie, en orden del léxico. */
    val candidates: List<LexiconCandidate>,
)

/**
 * Índice inmutable construido desde las entradas de un léxico.
 *
 * Internamente mantiene, por superficie normalizada, los candidatos
 * (entrada, sentido, forma) de tres familias separadas para que el resolver
 * pueda aplicar su orden de prioridad sin heurísticas: formas superficiales
 * declaradas, lemas exactos y superficies multi-palabra (las que contienen
 * espacio tras normalizar, esté o no marcada la entrada como `multiWord`)
 * ordenadas por longitud descendente. Para el japonés guarda además cada superficie sin espacios
 * agrupada por su primer carácter y ordenada de más larga a más corta.
 *
 * Las entradas sin sentidos no se indexan (nada traducible podría salir de
 * ellas) y las superficies que quedan en blanco tras normalizar se omiten.
 * El índice conserva todas las entradas recibidas en [entries], también las
 * no indexables, para inspección por la capa que lo construye.
 */
public class LexiconIndex(
    entries: List<LexiconEntry>,
) {
    /** Entradas recibidas al construir el índice, en el orden entregado. */
    public val entries: List<LexiconEntry> = entries.toList()

    /** Superficie normalizada de forma → candidatos, en orden del léxico. */
    internal val formsBySurface: Map<String, List<LexiconCandidate>>

    /** Superficie normalizada de lema → candidatos, en orden del léxico. */
    internal val lemmaBySurface: Map<String, List<LexiconCandidate>>

    /** Superficies multi-palabra ordenadas por nº de tokens descendente. */
    internal val multiWordSurfaces: List<LexiconMultiWordSurface>

    /** Clave multi-palabra → candidatos, para lookup directo por longitud. */
    internal val multiWordBySurface: Map<String, List<LexiconCandidate>>

    /** Nº máximo de tokens de una superficie multi-palabra indexada; 0 si no hay. */
    internal val maxMultiWordTokenCount: Int

    /** Superficies japonesas por primer carácter, de más larga a más corta. */
    internal val japaneseSurfacesByFirstChar: Map<Char, List<LexiconJapaneseSurface>>

    init {
        val formsAccumulator = mutableMapOf<String, MutableList<LexiconCandidate>>()
        val lemmaAccumulator = mutableMapOf<String, MutableList<LexiconCandidate>>()
        val multiWordAccumulator = mutableMapOf<String, MutableList<LexiconCandidate>>()
        val japaneseAccumulator = mutableMapOf<String, MutableList<LexiconCandidate>>()

        fun addCandidate(
            accumulator: MutableMap<String, MutableList<LexiconCandidate>>,
            key: String,
            candidate: LexiconCandidate,
        ) {
            val candidates = accumulator.getOrPut(key) { mutableListOf() }
            if (candidate !in candidates) candidates += candidate
        }

        fun indexSurface(
            normalizedSurface: String,
            candidate: LexiconCandidate,
        ) {
            val tokenCount = normalizedSurface.count { char -> char == ' ' } + 1
            if (tokenCount > 1) {
                addCandidate(multiWordAccumulator, normalizedSurface, candidate)
            } else if (candidate.form == null) {
                addCandidate(lemmaAccumulator, normalizedSurface, candidate)
            } else {
                addCandidate(formsAccumulator, normalizedSurface, candidate)
            }
            val japaneseSurface = LexiconText.normalizeJapaneseSurface(normalizedSurface)
            if (japaneseSurface.isNotEmpty()) {
                addCandidate(japaneseAccumulator, japaneseSurface, candidate)
            }
        }

        this.entries
            .filter { entry -> entry.senses.isNotEmpty() }
            .forEach { entry ->
                entry.senses.forEach { sense ->
                    val normalizedLemma = LexiconText.normalizeSurface(entry.lemma)
                    if (normalizedLemma.isNotEmpty()) {
                        indexSurface(normalizedLemma, LexiconCandidate(entry, sense, form = null))
                    }
                    entry.forms.forEach { form ->
                        val normalizedForm = LexiconText.normalizeSurface(form.surface)
                        if (normalizedForm.isNotEmpty()) {
                            indexSurface(normalizedForm, LexiconCandidate(entry, sense, form))
                        }
                    }
                }
            }

        formsBySurface = formsAccumulator.mapValues { (_, candidates) -> candidates.toList() }
        lemmaBySurface = lemmaAccumulator.mapValues { (_, candidates) -> candidates.toList() }
        multiWordBySurface = multiWordAccumulator.mapValues { (_, candidates) -> candidates.toList() }
        multiWordSurfaces =
            multiWordBySurface
                .entries
                .map { (surface, candidates) ->
                    LexiconMultiWordSurface(
                        surface = surface,
                        tokenCount = surface.count { char -> char == ' ' } + 1,
                        candidates = candidates,
                    )
                }.sortedWith(
                    compareByDescending<LexiconMultiWordSurface> { it.tokenCount }
                        .thenByDescending { it.surface.length },
                )
        maxMultiWordTokenCount = multiWordSurfaces.firstOrNull()?.tokenCount ?: 0
        // Como en la ruta por tokens, la forma declarada manda sobre el lema
        // cuando ambas superficies coinciden: así su pronunciación se hereda.
        val japaneseSurfaces =
            japaneseAccumulator.entries
                .map { (surface, candidates) ->
                    LexiconJapaneseSurface(
                        surface,
                        candidates.sortedBy { candidate -> if (candidate.form == null) 1 else 0 },
                    )
                }
        japaneseSurfacesByFirstChar =
            japaneseSurfaces
                .sortedWith(compareByDescending<LexiconJapaneseSurface> { it.surface.length })
                .groupBy { surface -> surface.surface.first() }
    }
}
