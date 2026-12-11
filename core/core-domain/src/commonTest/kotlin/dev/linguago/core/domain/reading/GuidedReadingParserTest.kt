package dev.linguago.core.domain.reading

import dev.linguago.core.domain.model.CefrLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Validación estricta del JSON de lecturas guiadas. */
public class GuidedReadingParserTest {
    private val validJson =
        """
        {
          "version": 1,
          "readings": [
            {
              "id": "gr-a1-routine",
              "title": "Mi rutina",
              "level": "A1",
              "text": "I wake up at seven. I don't work on Sunday.",
              "questions": [
                { "prompt": "¿A qué hora me levanto?", "options": ["A las siete", "A las ocho"], "correctIndex": 0 },
                { "prompt": "¿Trabajo el domingo?", "options": ["Sí", "No"], "correctIndex": 1 }
              ]
            }
          ]
        }
        """.trimIndent()

    @Test
    public fun `parsea una lectura valida`() {
        val result = GuidedReadingParser.parse(validJson)

        assertTrue(result is GuidedReadingParser.ParseResult.Success)
        val reading = result.readings.single()
        assertEquals("gr-a1-routine", reading.id)
        assertEquals(CefrLevel.A1, reading.cefrLevel)
        assertEquals(2, reading.questions.size)
        assertEquals(listOf("I", "wake", "up", "at", "seven", "I", "don't", "work", "on", "Sunday"), reading.words.map { it.text })
    }

    @Test
    public fun `rechaza nivel desconocido`() {
        val result = GuidedReadingParser.parse(validJson.replace("\"A1\"", "\"Z9\""))

        assertTrue(result is GuidedReadingParser.ParseResult.Failure)
    }

    @Test
    public fun `rechaza preguntas insuficientes`() {
        val oneQuestion =
            """
            {
              "version": 1,
              "readings": [
                {
                  "id": "gr-a1-one",
                  "title": "Una pregunta",
                  "level": "A1",
                  "text": "Hello there.",
                  "questions": [
                    { "prompt": "¿Saludo?", "options": ["Sí", "No"], "correctIndex": 0 }
                  ]
                }
              ]
            }
            """.trimIndent()

        assertTrue(GuidedReadingParser.parse(oneQuestion) is GuidedReadingParser.ParseResult.Failure)
    }

    @Test
    public fun `rechaza indice correcto fuera de rango`() {
        val result = GuidedReadingParser.parse(validJson.replace("\"correctIndex\": 0", "\"correctIndex\": 9"))

        assertTrue(result is GuidedReadingParser.ParseResult.Failure)
    }

    @Test
    public fun `rechaza campos desconocidos`() {
        val result = GuidedReadingParser.parse(validJson.replace("\"version\": 1,", "\"version\": 1, \"extra\": true,"))

        assertTrue(result is GuidedReadingParser.ParseResult.Failure)
    }
}
