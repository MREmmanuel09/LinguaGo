package dev.linguago.core.domain.lexicon

/**
 * Troceo de superficie sin conocimiento léxico: produce spans con offsets
 * sobre la fuente, pensados para que [GlossaryResolver] los case después
 * contra un [LexiconIndex].
 *
 * Para `en`/`pt`/`fr`/`es` (y cualquier idioma no japonés) un token es una
 * run de letras/dígitos Unicode con apóstrofos internos, equivalente al
 * patrón `[\p{L}\p{N}]+(?:['’][\p{L}\p{N}]+)*` aplicado carácter a carácter:
 * `don't`, `j'ai`, `l'école` y `qu'il` son un solo token, y la puntuación de
 * borde nunca entra en el span. Para `ja` no hay espacios entre palabras, así
 * que un token es una run del mismo tipo de script (kanji, hiragana,
 * katakana, latino, dígito u otra letra); la segmentación fina contra el
 * léxico la hace el resolver por coincidencia ávida más larga.
 */
public object WordTokenizer {
    /** Trocea [source] según las reglas del idioma [language]. */
    public fun tokenize(
        source: String,
        language: String,
    ): List<TokenSpan> {
        if (source.isEmpty()) return emptyList()
        val japanese = LexiconText.isJapanese(language)
        val spans = mutableListOf<TokenSpan>()
        var index = 0
        while (index < source.length) {
            val kind = scriptKind(source[index])
            if (kind == null) {
                index++
                continue
            }
            val start = index
            index++
            while (index < source.length) {
                val char = source[index]
                when {
                    LexiconText.isCombiningMark(char) -> index++
                    isInternalApostrophe(source, index, kind) -> index++
                    acceptsInRun(kind, scriptKind(char), japanese) -> index++
                    else -> break
                }
            }
            spans += TokenSpan(text = source.substring(start, index), start = start, end = index)
        }
        return spans
    }

    /**
     * `true` si el apóstrofo en [index] une dos piezas del mismo tipo de
     * script: exige letra/dígito del mismo tipo inmediatamente después.
     */
    private fun isInternalApostrophe(
        source: String,
        index: Int,
        kind: ScriptKind,
    ): Boolean {
        if (!isApostrophe(source[index])) return false
        if (kind != ScriptKind.LATIN && kind != ScriptKind.DIGIT && kind != ScriptKind.OTHER_LETTER) return false
        val next = index + 1
        return next < source.length && scriptKind(source[next]) == kind
    }

    private fun isApostrophe(char: Char): Boolean = char == '\'' || char == '’' || char == '‘'

    /**
     * En japonés solo continúa la run el mismo script; fuera de él todo
     * letra/dígito continúa el token abierto.
     */
    private fun acceptsInRun(
        runKind: ScriptKind,
        charKind: ScriptKind?,
        japanese: Boolean,
    ): Boolean {
        if (charKind == null) return false
        return !japanese || charKind == runKind
    }

    /** Tipo de script de un carácter, o `null` si no es letra ni dígito. */
    private fun scriptKind(char: Char): ScriptKind? {
        if (char.isDigit()) return ScriptKind.DIGIT
        if (!char.isLetter()) return null
        return when (char.code) {
            in 0x3400..0x4DBF, in 0x4E00..0x9FFF, in 0xF900..0xFAFF -> ScriptKind.KANJI
            0x3005, 0x3007 -> ScriptKind.KANJI
            in 0x3040..0x309F -> ScriptKind.HIRAGANA
            in 0x30A0..0x30FF, in 0x31F0..0x31FF, in 0xFF66..0xFF9D -> ScriptKind.KATAKANA
            in 0x41..0x5A, in 0x61..0x7A, in 0xC0..0x024F, in 0x1E00..0x1EFF -> ScriptKind.LATIN
            else -> ScriptKind.OTHER_LETTER
        }
    }

    /** Script de una run homogénea del tokenizer japonés. */
    internal enum class ScriptKind {
        KANJI,
        HIRAGANA,
        KATAKANA,
        LATIN,
        DIGIT,
        OTHER_LETTER,
    }
}
