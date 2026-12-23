package dev.linguago.core.domain.lexicon

/**
 * Normalización compartida del léxico preciso. Es deliberadamente mínima y
 * reversible en intención: minúsculas, apóstrofo tipográfico unificado a
 * straight quote, puntuación de borde recortada y espacios colapsados. No
 * pliega acentos ni aplica heurísticas de sufijo: dos superficies solo son la
 * misma clave si son iguales tras esta normalización.
 */
internal object LexiconText {
    /** Puntuación de borde recortable en superficies y lemas. */
    const val TRIM_CHARS: String = ".,;:!?¡¿\"'()«»“”‘’—…"

    private val WHITESPACE = Regex("\\s+")

    /** Subtag primario minúsculo de un idioma (`en-US` → `en`, `PT_BR` → `pt`). */
    fun normalizeLanguage(language: String): String =
        language
            .trim()
            .lowercase()
            .substringBefore('-')
            .substringBefore('_')

    /** `true` solo para el subtag primario japonés `ja`. */
    fun isJapanese(language: String): Boolean = normalizeLanguage(language) == "ja"

    /** `true` si [entryLanguage] puede responder a la petición [language]. */
    fun languageMatches(
        entryLanguage: String,
        language: String,
    ): Boolean {
        val entryCode = normalizeLanguage(entryLanguage)
        // Una entrada sin idioma declarado se trata como agnóstica: los
        // archivos bien formados siempre lo traen, pero el índice debe poder
        // construirse con fixtures mínimos sin perder candidatos en silencio.
        return entryCode.isEmpty() || entryCode == normalizeLanguage(language)
    }

    /** Clave de búsqueda de una superficie o de un token ya troceado. */
    fun normalizeSurface(surface: String): String {
        val folded =
            surface
                .lowercase()
                .replace('’', '\'')
                .replace('‘', '\'')
                .trim()
                .trim { char -> char in TRIM_CHARS }
        return folded
            .replace(WHITESPACE, " ")
            .trim()
            .trim { char -> char in TRIM_CHARS }
            .trim()
    }

    /** Superficie japonesa comparable carácter a carácter: normalizada y sin espacios. */
    fun normalizeJapaneseSurface(surface: String): String = normalizeSurface(surface).filterNot { char -> char.isWhitespace() }

    /** Pliegue de un carácter suelto para comparar superficies japonesas. */
    fun normalizeChar(char: Char): Char = if (char == '’') '\'' else char.lowercaseChar()

    /** `true` si el carácter no puede formar parte de ningún token (espacio o puntuación). */
    fun isSeparator(char: Char): Boolean = !char.isLetterOrDigit() && !isCombiningMark(char)

    /** Marcas diacríticas combinantes (p. ej. U+0301) que no deben romper un token. */
    fun isCombiningMark(char: Char): Boolean = char.code in 0x0300..0x036F
}
