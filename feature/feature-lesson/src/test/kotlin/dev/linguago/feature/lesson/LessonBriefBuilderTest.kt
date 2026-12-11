package dev.linguago.feature.lesson

import dev.linguago.core.domain.model.CulturalNote
import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.model.ExerciseId
import dev.linguago.core.domain.model.GrammarPoint
import dev.linguago.core.domain.model.GrammarPointId
import dev.linguago.core.domain.model.Lesson
import dev.linguago.core.domain.model.LessonId
import dev.linguago.core.domain.model.MicroLesson
import dev.linguago.core.domain.model.MicroLessonExample
import dev.linguago.core.domain.model.MicroLessonSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonBriefBuilderTest {
    @Test
    fun `usa la micro-clase autorizada`() {
        val lesson =
            lesson(
                microLesson =
                    MicroLesson(
                        title = "Condicionales",
                        goals = listOf("Reconocer la condición.", "Elegir la consecuencia."),
                        sections =
                            listOf(
                                MicroLessonSection(
                                    heading = "Regla",
                                    body = "If + pasado, would + infinitivo.",
                                    examples =
                                        listOf(
                                            MicroLessonExample("Si tuviera tiempo", "If I had time", "Condición irreal."),
                                        ),
                                ),
                            ),
                    ),
            )

        val brief = LessonBriefBuilder.build(lesson)

        assertEquals("Condicionales", brief.title)
        assertEquals(2, brief.goals.size)
        assertEquals("Regla", brief.sections.single().heading)
        assertEquals(
            "If I had time",
            brief.sections
                .single()
                .examples
                .single()
                .target,
        )
    }

    @Test
    fun `deriva la micro-clase de los metadatos de la leccion`() {
        val lesson =
            lesson(
                scenario = "Pedir una prórroga en una reunión.",
                canDo = "Puedo justificar una concesión.",
                grammarPoints =
                    listOf(
                        GrammarPoint(
                            id = GrammarPointId("gp-hedging"),
                            label = "Hedging",
                            description = "Suaviza una negativa con 'I'm afraid'.",
                        ),
                    ),
                culturalNotes = listOf(CulturalNote("play it by ear", "Decidir sobre la marcha.")),
                exercises = listOf(matchPairs()),
            )

        val brief = LessonBriefBuilder.build(lesson)

        assertEquals(lesson.title, brief.title)
        assertEquals(listOf("Puedo justificar una concesión."), brief.goals)
        assertEquals(
            listOf("Situación", "Regla: Hedging", "Cultura"),
            brief.sections.map { section -> section.heading },
        )
        assertTrue(brief.sections[1].body.contains("I'm afraid"))
        assertTrue(brief.sections[2].body.contains("play it by ear"))
    }

    @Test
    fun `sin metadatos sigue ofreciendo una micro-clase util`() {
        val brief = LessonBriefBuilder.build(lesson())

        assertEquals(listOf("Practicar «Lección de prueba» con ejercicios cortos."), brief.goals)
        assertEquals("Tema de la lección", brief.sections.single().heading)
    }

    @Test
    fun `prioriza ejemplos alineados con la gramatica`() {
        val lesson =
            lesson(
                grammarPoints =
                    listOf(
                        GrammarPoint(GrammarPointId("gp-past-continuous"), "Past continuous vs past simple"),
                        GrammarPoint(GrammarPointId("gp-used-to"), "Used to"),
                    ),
                microLesson =
                    MicroLesson(
                        title = "Un concierto inolvidable",
                        sections =
                            listOf(
                                MicroLessonSection(
                                    heading = "Lengua en contexto",
                                    body = "Modismo de la lección.",
                                    examples =
                                        listOf(
                                            MicroLessonExample("de uvas a peras", "once in a blue moon"),
                                        ),
                                ),
                            ),
                    ),
                exercises =
                    listOf(
                        Exercise.Translate(
                            id = ExerciseId("e1"),
                            sourcePhrase = "Estábamos esperando cuando empezó la banda.",
                            correctTokens = listOf("We", "were", "waiting", "when", "the", "band", "started."),
                        ),
                        Exercise.Translate(
                            id = ExerciseId("e2"),
                            sourcePhrase = "Solía ir a conciertos.",
                            correctTokens = listOf("I", "used", "to", "go", "to", "concerts."),
                        ),
                    ),
            )

        val brief = LessonBriefBuilder.build(lesson)

        assertEquals("Ejemplos de la lección", brief.sections.first().heading)
        val targets =
            brief.sections
                .first()
                .examples
                .map { example -> example.target }
        assertTrue(targets.any { target -> target.contains("were waiting") })
        assertTrue(targets.any { target -> target.contains("used to") })
        // El modismo queda como complemento después.
        assertTrue(
            brief.sections.drop(1).flatMap { section -> section.examples }.any { example ->
                example.target == "once in a blue moon"
            },
        )
    }

    private fun lesson(
        microLesson: MicroLesson? = null,
        scenario: String? = null,
        canDo: String? = null,
        grammarPoints: List<GrammarPoint> = emptyList(),
        culturalNotes: List<CulturalNote> = emptyList(),
        exercises: List<Exercise> = listOf(multipleChoice("e1")),
    ): Lesson =
        Lesson(
            id = LessonId("ls-test"),
            title = "Lección de prueba",
            exercises = exercises,
            scenario = scenario,
            canDo = canDo,
            grammarPoints = grammarPoints,
            culturalNotes = culturalNotes,
            microLesson = microLesson,
        )

    private fun multipleChoice(id: String): Exercise.MultipleChoice =
        Exercise.MultipleChoice(
            id = ExerciseId(id),
            question = "Elige",
            options = listOf("a", "b"),
            correctIndex = 0,
        )

    private fun matchPairs(): Exercise.MatchPairs =
        Exercise.MatchPairs(
            id = ExerciseId("e-match"),
            pairs = listOf(Exercise.MatchPair("hola", "Hello")),
        )
}
