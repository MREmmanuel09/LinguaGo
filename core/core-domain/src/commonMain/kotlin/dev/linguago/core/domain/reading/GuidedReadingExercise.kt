package dev.linguago.core.domain.reading

import dev.linguago.core.domain.model.CefrLevel

/**
 * Palabra de una lectura guiada con su rango de caracteres `[start, end)` en
 * el texto completo. Inmutable por construcción (solo `val`): la capa de UI la
 * anota `@Immutable` al exponerla en su estado.
 */
public data class GuidedReadingWord(
    public val text: String,
    public val start: Int,
    public val end: Int,
)

/** Pregunta de comprensión lectora con sus opciones. */
public data class GuidedReadingQuestion(
    public val prompt: String,
    public val options: List<String>,
    public val correctIndex: Int,
)

/**
 * Ejercicio offline de «Lectura Guiada Sincronizada»: texto completo, sus
 * palabras indexadas con rangos de caracteres y 2–3 preguntas de comprensión.
 * Todos los campos son `val` y las listas se copian inmutables.
 */
public data class GuidedReadingExercise(
    public val id: String,
    public val title: String,
    public val cefrLevel: CefrLevel,
    public val text: String,
    public val words: List<GuidedReadingWord>,
    public val questions: List<GuidedReadingQuestion>,
) {
    public companion object {
        /**
         * Construye el ejercicio tokenizando [text] en palabras: letras,
         * dígitos y apóstrofos internos (`don't` cuenta como una palabra).
         */
        public fun create(
            id: String,
            title: String,
            cefrLevel: CefrLevel,
            text: String,
            questions: List<GuidedReadingQuestion>,
        ): GuidedReadingExercise =
            GuidedReadingExercise(
                id = id,
                title = title,
                cefrLevel = cefrLevel,
                text = text,
                words = tokenize(text),
                questions = questions.toList(),
            )

        private val WORD_PATTERN = Regex("[\\p{L}\\p{N}]+(?:['’][\\p{L}]+)*")

        /** Palabras del texto con sus rangos `[start, end)` en orden. */
        public fun tokenize(text: String): List<GuidedReadingWord> =
            WORD_PATTERN
                .findAll(text)
                .map { match ->
                    GuidedReadingWord(
                        text = match.value,
                        start = match.range.first,
                        end = match.range.last + 1,
                    )
                }.toList()
    }
}
