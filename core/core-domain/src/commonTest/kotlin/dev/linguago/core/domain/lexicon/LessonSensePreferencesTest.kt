package dev.linguago.core.domain.lexicon

import dev.linguago.core.domain.model.GlossaryEntry
import dev.linguago.core.domain.model.Lesson
import dev.linguago.core.domain.model.LessonId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Preferencias de sentido derivadas del glosario curado de una lección. */
public class LessonSensePreferencesTest {
    @Test
    public fun `prefiere el sentido cuya traduccion coincide con el glosario`() {
        val lesson =
            lesson(
                GlossaryEntry(term = "橋", translations = listOf("palillos")),
                GlossaryEntry(term = "学生", translations = listOf("estudiante")),
                GlossaryEntry(term = "desconocido", translations = listOf("nada")),
            )
        val index = LexiconIndex(listOf(hashiEntry(), gakuseiEntry()))

        val preferred = LessonSensePreferences.preferredSenseIds(lesson, index)

        assertEquals(
            mapOf("hashi_ja" to "hashi_palillos", "gakusei_ja" to "gakusei_sense"),
            preferred,
        )
        assertEquals(preferred, LessonSensePreferences.preferredSenseIds(lesson, index))
    }

    @Test
    public fun `varios candidatos que casan aportan cada entrada`() {
        val lesson = lesson(GlossaryEntry(term = "bank", translations = listOf("banco")))
        val index = LexiconIndex(listOf(simpleEntry("bank_finance", "bank", "banco"), simpleEntry("bank_river", "bank", "banco")))

        val preferred = LessonSensePreferences.preferredSenseIds(lesson, index)

        assertEquals(mapOf("bank_finance" to "bank_finance_sense", "bank_river" to "bank_river_sense"), preferred)
    }

    @Test
    public fun `el primer sentido editorial gana dentro de una entrada`() {
        val lesson = lesson(GlossaryEntry(term = "book", translations = listOf("reserva", "libro")))
        val index =
            LexiconIndex(
                listOf(
                    LexiconEntry(
                        id = "book_en",
                        language = "en",
                        lemma = "book",
                        senses =
                            listOf(
                                LexSense(id = "book_read", translations = listOf("libro")),
                                LexSense(id = "book_reserve", translations = listOf("reserva")),
                            ),
                    ),
                ),
            )

        assertEquals(mapOf("book_en" to "book_read"), LessonSensePreferences.preferredSenseIds(lesson, index))
    }

    @Test
    public fun `sin coincidencia no hay preferencia`() {
        val lesson = lesson(GlossaryEntry(term = "学生", translations = listOf("alumno")))
        val index = LexiconIndex(listOf(gakuseiEntry()))

        assertTrue(LessonSensePreferences.preferredSenseIds(lesson, index).isEmpty())
    }

    @Test
    public fun `una leccion sin glosario no aporta preferencias`() {
        assertTrue(LessonSensePreferences.preferredSenseIds(lesson(), LexiconIndex(listOf(gakuseiEntry()))).isEmpty())
    }

    private fun lesson(vararg glossary: GlossaryEntry): Lesson =
        Lesson(
            id = LessonId("lesson-test"),
            title = "Lección de prueba",
            exercises = emptyList(),
            glossary = glossary.toList(),
        )

    private fun gakuseiEntry(): LexiconEntry =
        LexiconEntry(
            id = "gakusei_ja",
            language = "ja",
            lemma = "学生",
            senses = listOf(LexSense(id = "gakusei_sense", translations = listOf("estudiante"))),
        )

    private fun hashiEntry(): LexiconEntry =
        LexiconEntry(
            id = "hashi_ja",
            language = "ja",
            lemma = "橋",
            senses =
                listOf(
                    LexSense(id = "hashi_puente", translations = listOf("puente")),
                    LexSense(id = "hashi_palillos", translations = listOf("palillos")),
                ),
        )

    private fun simpleEntry(
        id: String,
        lemma: String,
        translation: String,
    ): LexiconEntry =
        LexiconEntry(
            id = id,
            language = "en",
            lemma = lemma,
            senses = listOf(LexSense(id = "${id}_sense", translations = listOf(translation))),
        )
}
