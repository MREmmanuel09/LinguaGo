package dev.linguago.core.audio

/**
 * Gramática de reconocimiento de Vosk a partir de frases esperadas.
 *
 * Vosk acepta una gramática JSON (`Recognizer(model, sampleRate, grammar)`)
 * que restringe la búsqueda a esas palabras: para un ejercicio de repetición
 * la frase objetivo (y sus palabras sueltas, que cubren los parciales) reduce
 * muchísimo las sustituciones del STT. `[unk]` deja el hueco para lo que no
 * encaje en la gramática.
 */
internal object VoskGrammar {
    /** Gramática JSON para [hints], o `null` si no hay frases útiles. */
    fun fromHints(hints: List<String>): String? {
        val phrases =
            hints
                .map { hint -> hint.trim().lowercase() }
                .filter { phrase -> phrase.isNotEmpty() }
                .distinct()
        if (phrases.isEmpty()) return null
        val words = phrases.flatMap { phrase -> phrase.split(WHITESPACE) }.distinct()
        val entries = (phrases + words + UNKNOWN_TOKEN).distinct()
        return entries.joinToString(prefix = "[", postfix = "]", separator = ",") { entry -> quote(entry) }
    }

    private fun quote(value: String): String =
        buildString {
            append('"')
            value.forEach { char ->
                when (char) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    else -> append(char)
                }
            }
            append('"')
        }

    private const val UNKNOWN_TOKEN = "[unk]"
    private val WHITESPACE = Regex("\\s+")
}
