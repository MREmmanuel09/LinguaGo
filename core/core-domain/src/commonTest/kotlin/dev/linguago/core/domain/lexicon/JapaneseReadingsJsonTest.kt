package dev.linguago.core.domain.lexicon

import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.Result
import dev.linguago.core.common.getOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Contrato JSON de las lecturas japonesas anotadas: parseo estricto y defaults. */
public class JapaneseReadingsJsonTest {
    @Test
    public fun `parsea un archivo de lecturas de ejemplo`() {
        val readings = assertNotNull(JapaneseReadingsJson.parse(EXAMPLE).getOrNull())

        val tokens = assertNotNull(readings.tokensFor("私は学生です"))
        assertEquals(4, tokens.size)
        val first = tokens.first()
        assertEquals("私", first.surface)
        assertEquals(0, first.start)
        assertEquals(1, first.end)
        assertEquals("わたし", first.reading)
        assertEquals("私", first.lemma)
        assertEquals("名詞", first.pos)
        assertEquals("watashi", first.romaji)
        val student = tokens[2]
        assertEquals("学生", student.surface)
        assertEquals(2, student.start)
        assertEquals(4, student.end)
        assertEquals("がくせい", student.reading)
        assertEquals("gakusei", student.romaji)
    }

    @Test
    public fun `un texto no anotado no tiene tokens`() {
        val readings = assertNotNull(JapaneseReadingsJson.parse(EXAMPLE).getOrNull())

        assertNull(readings.tokensFor("猫が好き"))
        assertNull(readings.tokensFor(""))
    }

    @Test
    public fun `aplica los valores por defecto del contrato`() {
        val file =
            JapaneseReadingsJson.json.decodeFromString(
                JapaneseReadingsFile.serializer(),
                MINIMAL,
            )

        assertNull(file.generator)
        assertTrue(file.overrides.isEmpty())
        val text = file.texts.single()
        val token = text.tokens.single()
        assertNull(token.reading)
        assertNull(token.lemma)
        assertNull(token.pos)
        assertNull(token.romaji)
    }

    @Test
    public fun `el JSON invalido es un error de contenido`() {
        val broken = JapaneseReadingsJson.parse("{ no es un json")
        val unknownKey =
            JapaneseReadingsJson.parse(
                EXAMPLE.replace("\"language\": \"ja\"", "\"language\": \"ja\", \"sorpresa\": 1"),
            )
        val wrongType =
            JapaneseReadingsJson.parse(
                EXAMPLE.replace("\"version\": 1", "\"version\": \"uno\""),
            )
        val missingTexts = JapaneseReadingsJson.parse("""{"version": 1, "language": "ja"}""")

        listOf(broken, unknownKey, wrongType, missingTexts).forEach { result ->
            assertTrue(result is Result.Error)
            assertEquals(LinguaError.InvalidContent, (result as Result.Error).error)
        }
    }

    private companion object {
        private const val EXAMPLE =
            """
            {
              "version": 1,
              "language": "ja",
              "generator": "japanese_spans.py",
              "overrides": {"何": "なに"},
              "texts": [
                {
                  "text": "私は学生です",
                  "tokens": [
                    {"surface": "私", "start": 0, "end": 1, "reading": "わたし", "lemma": "私", "pos": "名詞", "romaji": "watashi"},
                    {"surface": "は", "start": 1, "end": 2, "reading": "は", "lemma": "は", "pos": "助詞"},
                    {"surface": "学生", "start": 2, "end": 4, "reading": "がくせい", "lemma": "学生", "pos": "名詞", "romaji": "gakusei"},
                    {"surface": "です", "start": 4, "end": 6, "reading": "です", "lemma": "です", "pos": "助動詞"}
                  ]
                }
              ]
            }
            """

        private const val MINIMAL =
            """
            {
              "version": 1,
              "language": "ja",
              "texts": [
                {"text": "猫", "tokens": [{"surface": "猫", "start": 0, "end": 1}]}
              ]
            }
            """
    }
}
