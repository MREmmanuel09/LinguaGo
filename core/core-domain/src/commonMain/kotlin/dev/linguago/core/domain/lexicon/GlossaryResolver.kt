package dev.linguago.core.domain.lexicon

/**
 * Resolución precisa de un texto contra un [LexiconIndex].
 *
 * Sin heurísticas de sufijos y sin composición palabra a palabra: solo
 * resuelven coincidencias exactas tras la normalización mínima del léxico
 * (minúsculas, apóstrofo unificado, puntuación de borde fuera
 * del token y espacios colapsados). Para `en`/`pt`/`fr`/`es` el orden es:
 * coincidencia multi-palabra más larga sobre la secuencia de tokens, forma
 * superficial exacta y, por último, lema exacto. Para `ja` se aplica una
 * coincidencia ávida por la superficie más larga del léxico en cada
 * posición, saltando espacios y puntuación del texto; lo no casado queda
 * como token desconocido por run de script. Si se entrega
 * [JapaneseReadings] y el texto está anotado, el japonés se trocea con esos
 * spans en vez de buscar coincidencias ávidas: cada anotación se casa por
 * superficie y, si no hay, por lema; su lectura manda sobre la de la forma y
 * un span sin entrada queda desconocido pero conserva la lectura para que la
 * interfaz pueda mostrar kana aunque no haya traducción.
 *
 * Selección de sentido: si `preferredSenseIds` trae una preferencia para la
 * entrada casada y ese sentido está entre los candidatos, se elige y el
 * token queda `RESOLVED`. Si hay un único sentido candidato, también
 * `RESOLVED`. En cualquier otro caso (varios sentidos de una entrada, o
 * varias entradas con la misma superficie) se elige el primer candidato en
 * orden del léxico, el token queda `AMBIGUOUS` y el resto de traducciones
 * viaja en [GlossaryToken.alternatives]. Las palabras sin entrada en el
 * idioma pedido quedan `UNKNOWN` con traducciones vacías.
 *
 * [GlossaryResolver.resolve] compara el idioma pedido por su subtag primario
 * minúsculo (`en-US` responde como `en`); una entrada sin idioma declarado
 * se considera agnóstica. La pronunciación (`pronunciationKey`, `ipa`,
 * `reading`, `romaji`) se hereda de la [WordForm] casada: la coincidencia por
 * lema deja esos campos a `null`, y la lectura y el romaji de una anotación
 * japonesa mandan sobre los de la forma.
 */
public object GlossaryResolver {
    /**
     * Resuelve [source] en [language] contra [index].
     *
     * [preferredSenseIds] mapea id de entrada → id de sentido preferido y
     * desambigua las entradas con más de un sentido. [japaneseReadings], si se
     * entrega, aporta el troceo anotado del japonés para los textos conocidos;
     * los textos sin anotación conservan la ruta ávida.
     */
    public fun resolve(
        source: String,
        language: String,
        index: LexiconIndex,
        preferredSenseIds: Map<String, String> = emptyMap(),
        japaneseReadings: JapaneseReadings? = null,
    ): ResolvedGlossaryText =
        if (LexiconText.isJapanese(language)) {
            resolveJapanese(source, language, index, preferredSenseIds, japaneseReadings)
        } else {
            resolveByTokens(source, language, index, preferredSenseIds)
        }

    /** Ruta en/pt/fr/es: multi-palabra más larga, forma exacta, lema exacto. */
    private fun resolveByTokens(
        source: String,
        language: String,
        index: LexiconIndex,
        preferredSenseIds: Map<String, String>,
    ): ResolvedGlossaryText {
        val spans = WordTokenizer.tokenize(source, language)
        if (spans.isEmpty()) return ResolvedGlossaryText(source, emptyList())
        val keys = spans.map { span -> LexiconText.normalizeSurface(span.text) }
        val tokens = mutableListOf<GlossaryToken>()
        var position = 0
        while (position < spans.size) {
            val multiWord = matchMultiWord(keys, position, language, index)
            if (multiWord != null) {
                val (candidates, length) = multiWord
                tokens +=
                    buildToken(
                        text = source.substring(spans[position].start, spans[position + length - 1].end),
                        start = spans[position].start,
                        end = spans[position + length - 1].end,
                        candidates = candidates,
                        preferredSenseIds = preferredSenseIds,
                    )
                position += length
                continue
            }
            val candidates =
                candidatesForLanguage(index.formsBySurface[keys[position]].orEmpty(), language)
                    .ifEmpty {
                        candidatesForLanguage(index.lemmaBySurface[keys[position]].orEmpty(), language)
                    }
            val span = spans[position]
            tokens +=
                if (candidates.isEmpty()) {
                    unknownToken(span.text, span.start, span.end)
                } else {
                    buildToken(span.text, span.start, span.end, candidates, preferredSenseIds)
                }
            position++
        }
        return ResolvedGlossaryText(source, tokens)
    }

    /** Coincidencia multi-palabra más larga desde [position], o `null` si no hay. */
    private fun matchMultiWord(
        keys: List<String>,
        position: Int,
        language: String,
        index: LexiconIndex,
    ): Pair<List<LexiconCandidate>, Int>? {
        val longest = minOf(index.maxMultiWordTokenCount, keys.size - position)
        for (length in longest downTo 2) {
            val key = keys.subList(position, position + length).joinToString(separator = " ")
            val candidates =
                candidatesForLanguage(index.multiWordBySurface[key].orEmpty(), language)
            if (candidates.isNotEmpty()) return candidates to length
        }
        return null
    }

    /**
     * Ruta japonesa: si hay anotación para [source] se respeta su troceo;
     * si no, coincidencia ávida más larga saltando separadores.
     */
    private fun resolveJapanese(
        source: String,
        language: String,
        index: LexiconIndex,
        preferredSenseIds: Map<String, String>,
        japaneseReadings: JapaneseReadings?,
    ): ResolvedGlossaryText {
        val annotations = japaneseReadings?.tokensFor(source)
        if (annotations != null) {
            return resolveJapaneseAnnotations(source, language, index, preferredSenseIds, annotations)
        }
        val tokens = mutableListOf<GlossaryToken>()
        var position = 0
        while (position < source.length) {
            position =
                advanceJapanese(
                    source = source,
                    position = position,
                    language = language,
                    index = index,
                    preferredSenseIds = preferredSenseIds,
                    tokens = tokens,
                )
        }
        return ResolvedGlossaryText(source, tokens)
    }

    /**
     * Construye los tokens desde la anotación japonesa: conserva los offsets
     * del texto original, el orden y la ausencia de solapes (descartando
     * spans inconsistentes de una anotación corrupta).
     */
    private fun resolveJapaneseAnnotations(
        source: String,
        language: String,
        index: LexiconIndex,
        preferredSenseIds: Map<String, String>,
        annotations: List<JapaneseAnnotatedToken>,
    ): ResolvedGlossaryText {
        val tokens = mutableListOf<GlossaryToken>()
        var lastEnd = 0
        for (annotation in annotations) {
            val start = annotation.start
            val end = annotation.end
            val startsInOrder = start >= lastEnd && start >= 0
            val endsInRange = end <= source.length && start < end
            if (!startsInOrder || !endsInRange) continue
            lastEnd = end
            val candidates = japaneseCandidates(annotation, language, index)
            val text = source.substring(start, end)
            if (candidates.isEmpty()) {
                tokens += unknownToken(text, start, end, annotation.reading, annotation.romaji)
            } else {
                val resolved = buildToken(text, start, end, candidates, preferredSenseIds)
                tokens +=
                    resolved.copy(
                        reading = annotation.reading ?: resolved.reading,
                        romaji = annotation.romaji ?: resolved.romaji,
                    )
            }
        }
        return ResolvedGlossaryText(source, tokens)
    }

    /**
     * Candidatos de una anotación: superficie normalizada en formas y lemas y,
     * por último, el lema declarado por la anotación, siempre filtrado por
     * idioma. El primer grupo con candidatos gana, igual que en la ruta ávida.
     */
    private fun japaneseCandidates(
        annotation: JapaneseAnnotatedToken,
        language: String,
        index: LexiconIndex,
    ): List<LexiconCandidate> {
        val surface = LexiconText.normalizeSurface(annotation.surface)
        if (surface.isNotEmpty()) {
            val byForm = candidatesForLanguage(index.formsBySurface[surface].orEmpty(), language)
            if (byForm.isNotEmpty()) return byForm
            val bySurfaceLemma = candidatesForLanguage(index.lemmaBySurface[surface].orEmpty(), language)
            if (bySurfaceLemma.isNotEmpty()) return bySurfaceLemma
        }
        val lemma = annotation.lemma?.let { value -> LexiconText.normalizeSurface(value) }.orEmpty()
        if (lemma.isEmpty() || lemma == surface) return emptyList()
        return candidatesForLanguage(index.lemmaBySurface[lemma].orEmpty(), language)
    }

    /** Avanza un tramo japonés desde [position] añadiendo su token. */
    private fun advanceJapanese(
        source: String,
        position: Int,
        language: String,
        index: LexiconIndex,
        preferredSenseIds: Map<String, String>,
        tokens: MutableList<GlossaryToken>,
    ): Int {
        if (LexiconText.isSeparator(source[position])) return position + 1
        val match = matchJapaneseSurface(source, position, language, index)
        if (match != null) {
            val (candidates, end) = match
            tokens +=
                buildToken(
                    text = source.substring(position, end),
                    start = position,
                    end = end,
                    candidates = candidates,
                    preferredSenseIds = preferredSenseIds,
                )
            return end
        }
        val run =
            WordTokenizer.tokenize(source.substring(position), language).firstOrNull()
                ?: return position + 1
        tokens += unknownToken(run.text, position + run.start, position + run.end)
        return position + run.end
    }

    /** Superficie japonesa más larga que casa en [position], con su fin exclusivo. */
    private fun matchJapaneseSurface(
        source: String,
        position: Int,
        language: String,
        index: LexiconIndex,
    ): Pair<List<LexiconCandidate>, Int>? {
        val surfaces =
            index.japaneseSurfacesByFirstChar[LexiconText.normalizeChar(source[position])].orEmpty()
        for (surface in surfaces) {
            val end = matchSurfaceAt(source, position, surface.surface)
            if (end == null) continue
            val candidates = candidatesForLanguage(surface.candidates, language)
            if (candidates.isNotEmpty()) return candidates to end
        }
        return null
    }

    /**
     * Fin exclusivo si [surface] casa desde [start] saltando los espacios y
     * la puntuación que aparezcan entre caracteres del texto; `null` si no.
     */
    private fun matchSurfaceAt(
        source: String,
        start: Int,
        surface: String,
    ): Int? {
        var sourceIndex = start
        var surfaceIndex = 0
        while (surfaceIndex < surface.length) {
            if (sourceIndex >= source.length) return null
            val char = source[sourceIndex]
            if (LexiconText.isSeparator(char)) {
                sourceIndex++
                continue
            }
            if (LexiconText.normalizeChar(char) != surface[surfaceIndex]) return null
            sourceIndex++
            surfaceIndex++
        }
        return sourceIndex
    }

    /** Filtra los candidatos al idioma pedido (ver la nota de idioma del resolver). */
    private fun candidatesForLanguage(
        candidates: List<LexiconCandidate>,
        language: String,
    ): List<LexiconCandidate> = candidates.filter { candidate -> LexiconText.languageMatches(candidate.entry.language, language) }

    /** Token sin coincidencia: sin ids ni traducciones y con estado desconocido. */
    private fun unknownToken(
        text: String,
        start: Int,
        end: Int,
        reading: String? = null,
        romaji: String? = null,
    ): GlossaryToken =
        GlossaryToken(
            text = text,
            start = start,
            end = end,
            reading = reading,
            romaji = romaji,
            translations = emptyList(),
            status = TokenStatus.UNKNOWN,
        )

    /** Aplica la selección de sentido documentada y construye el token resuelto. */
    private fun buildToken(
        text: String,
        start: Int,
        end: Int,
        candidates: List<LexiconCandidate>,
        preferredSenseIds: Map<String, String>,
    ): GlossaryToken {
        val preferred =
            candidates.firstOrNull { candidate ->
                preferredSenseIds[candidate.entry.id] == candidate.sense.id
            }
        val chosen = preferred ?: candidates.first()
        val distinctSenses =
            candidates
                .map { candidate -> candidate.entry.id to candidate.sense.id }
                .distinct()
        val alternatives =
            candidates
                .filter { candidate ->
                    candidate.entry.id != chosen.entry.id || candidate.sense.id != chosen.sense.id
                }.flatMap { candidate -> candidate.sense.translations }
                .distinct()
        val form = chosen.form
        return GlossaryToken(
            text = text,
            start = start,
            end = end,
            entryId = chosen.entry.id,
            senseId = chosen.sense.id,
            pronunciationKey = form?.pronunciationKey,
            ipa = form?.ipa,
            reading = form?.reading,
            romaji = form?.romaji,
            translations = chosen.sense.translations,
            status = if (preferred != null || distinctSenses.size == 1) TokenStatus.RESOLVED else TokenStatus.AMBIGUOUS,
            alternatives = alternatives,
        )
    }
}
