package dev.linguago.feature.lesson

import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.model.Lesson

/** Ejemplo bilingüe de la micro-clase, listo para pintar. */
data class LessonBriefExampleUi(
    val source: String,
    val target: String,
    val note: String? = null,
)

/** Sección de reglas/ejemplos de la micro-clase. */
data class LessonBriefSectionUi(
    val heading: String,
    val body: String,
    val examples: List<LessonBriefExampleUi> = emptyList(),
)

/** Contenido completo de la micro-clase previa a los ejercicios. */
data class LessonBriefUi(
    val title: String,
    val goals: List<String>,
    val sections: List<LessonBriefSectionUi>,
    /** Enfoques gramaticales de la lección para las insignias de las reglas. */
    val focus: List<String> = emptyList(),
)

/**
 * Construye la micro-clase de una lección (ADR-028, ADR-036): usa el contenido
 * `microLesson` si existe y, si no, lo deriva de `scenario`, `canDo`,
 * `grammarPoints` y `culturalNotes`. El brief explica el tema; las mecánicas
 * de la interfaz ya no forman parte de esta pantalla.
 */
object LessonBriefBuilder {
    fun build(lesson: Lesson): LessonBriefUi =
        LessonBriefUi(
            title = lesson.microLesson?.title?.takeIf { it.isNotBlank() } ?: lesson.title,
            goals = goals(lesson),
            sections = sections(lesson),
            focus = lesson.grammarPoints.map { point -> point.label }.filter { it.isNotBlank() },
        )

    private fun goals(lesson: Lesson): List<String> {
        val authored =
            lesson.microLesson
                ?.goals
                .orEmpty()
                .filter { it.isNotBlank() }
        if (authored.isNotEmpty()) return authored
        lesson.canDo?.takeIf { it.isNotBlank() }?.let { return listOf(it) }
        val labels = lesson.grammarPoints.map { it.label }.filter { it.isNotBlank() }
        if (labels.isNotEmpty()) return listOf("Repasa: ${labels.joinToString(", ")}.")
        return listOf("Practicar «${lesson.title}» con ejercicios cortos.")
    }

    private fun sections(lesson: Lesson): List<LessonBriefSectionUi> {
        val authored =
            lesson.microLesson
                ?.sections
                .orEmpty()
                .map { section ->
                    LessonBriefSectionUi(
                        heading = section.heading,
                        body = section.body,
                        examples =
                            section.examples.map { example ->
                                LessonBriefExampleUi(
                                    source = example.source,
                                    target = example.target,
                                    note = example.note,
                                )
                            },
                    )
                }
        val base = if (authored.isNotEmpty()) authored else fallbackSections(lesson)
        // Los ejemplos que ilustran la gramática de la lección van primero; los
        // modismos y vocabulario de la micro-clase quedan como complemento.
        val aligned = grammarAlignedExamples(lesson)
        if (aligned.isEmpty()) return base
        return listOf(
            LessonBriefSectionUi(
                heading = "Ejemplos de la lección",
                body = "Así se ven las estructuras que vas a practicar.",
                examples = aligned,
            ),
        ) + base
    }

    /** Ejemplo bilingüe extraído de una oración real de la lección. */
    private data class BilingualExample(
        val english: String,
        val spanish: String,
    )

    /**
     * Un ejemplo por `grammarPoint`, elegido entre las oraciones reales de la
     * lección (traducciones de ejercicios y ejemplos de la micro-clase).
     */
    private fun grammarAlignedExamples(lesson: Lesson): List<LessonBriefExampleUi> {
        val labels = lesson.grammarPoints.map { point -> point.label }.filter { it.isNotBlank() }
        if (labels.isEmpty()) return emptyList()
        val candidates = bilingualCandidates(lesson)
        return labels
            .mapNotNull { label -> candidates.firstOrNull { example -> matchesGrammar(label, example.english) } }
            .distinctBy { example -> example.english }
            .take(MAX_ALIGNED_EXAMPLES)
            .map { example ->
                LessonBriefExampleUi(
                    source = example.spanish,
                    target = example.english,
                    note = "Ilustra «${labels.first { label -> matchesGrammar(label, example.english) }}».",
                )
            }
    }

    private fun bilingualCandidates(lesson: Lesson): List<BilingualExample> {
        val pairs = mutableListOf<BilingualExample>()
        lesson.exercises.forEach { exercise ->
            if (exercise is Exercise.Translate) {
                pairs +=
                    BilingualExample(
                        english = exercise.correctTokens.joinToString(" "),
                        spanish = exercise.sourcePhrase,
                    )
            }
        }
        lesson.microLesson
            ?.sections
            .orEmpty()
            .flatMap { section -> section.examples }
            .forEach { example -> pairs += BilingualExample(english = example.target, spanish = example.source) }
        return pairs
    }

    /** Heurística etiqueta→estructura sobre la oración en inglés. */
    private fun matchesGrammar(
        label: String,
        sentence: String,
    ): Boolean {
        val lower = sentence.lowercase()
        val tokens = lower.split(NON_LETTERS).filter { it.isNotBlank() }
        return when {
            label.contains("past continuous", ignoreCase = true) ->
                tokens.zipWithNext().any { (aux, verb) -> aux in PAST_AUXILIARIES && verb.endsWith("ing") }
            label.contains("used to", ignoreCase = true) -> "used to" in lower
            label.contains("present perfect", ignoreCase = true) ->
                tokens.zipWithNext().any { (aux, verb) ->
                    aux in setOf("have", "has") && (verb.endsWith("ed") || verb.endsWith("en"))
                }
            label.contains("relative", ignoreCase = true) ->
                tokens.any { token -> token in setOf("who", "which", "that", "where") }
            label.contains("question tag", ignoreCase = true) ->
                QUESTION_TAG.containsMatchIn(lower)
            label.contains("passive", ignoreCase = true) ->
                tokens.zipWithNext().any { (aux, verb) ->
                    aux in setOf("was", "were", "is", "are", "been") &&
                        (verb.endsWith("ed") || verb.endsWith("en"))
                }
            label.contains("comparative", ignoreCase = true) || label.contains("superlative", ignoreCase = true) ->
                "more " in lower || "most " in lower || tokens.any { token -> token.endsWith("er") || token.endsWith("est") }
            label.contains("modal", ignoreCase = true) ->
                tokens.any { token -> token in setOf("must", "might", "could", "would", "should") }
            label.contains("future", ignoreCase = true) -> "will " in lower || "going to" in lower
            label.contains("purpose", ignoreCase = true) -> "so that" in lower || "in order to" in lower
            else -> false
        }
    }

    private const val MAX_ALIGNED_EXAMPLES = 2
    private val PAST_AUXILIARIES = setOf("was", "were")
    private val NON_LETTERS = Regex("[^a-z']+")
    private val QUESTION_TAG = Regex(",\\s*(isn't|aren't|wasn't|weren't|don't|doesn't|didn't|won't|can't|is|are|do|does|did|will|can)\\b")

    private fun fallbackSections(lesson: Lesson): List<LessonBriefSectionUi> {
        val sections = mutableListOf<LessonBriefSectionUi>()
        lesson.scenario?.takeIf { it.isNotBlank() }?.let { scenario ->
            sections += LessonBriefSectionUi(heading = "Situación", body = scenario)
        }
        for (point in lesson.grammarPoints) {
            if (point.label.isBlank()) continue
            sections +=
                LessonBriefSectionUi(
                    heading = "Regla: ${point.label}",
                    body =
                        point.description?.takeIf { it.isNotBlank() }
                            ?: "Fíjate en esta regla al resolver los ejercicios.",
                )
        }
        val cultural =
            lesson.culturalNotes.filter { note -> note.idiom.isNotBlank() && note.note.isNotBlank() }
        if (cultural.isNotEmpty()) {
            sections +=
                LessonBriefSectionUi(
                    heading = "Cultura",
                    body = cultural.joinToString("\n") { note -> "${note.idiom}: ${note.note}" },
                )
        }
        if (sections.isNotEmpty()) return sections
        return listOf(
            LessonBriefSectionUi(
                heading = "Tema de la lección",
                body =
                    "Esta lección se centra en «${lesson.title}» dentro del nivel " +
                        "${lesson.cefrLevel}. Observa el vocabulario y las estructuras de los ejemplos " +
                        "antes de practicar.",
            ),
        )
    }
}
