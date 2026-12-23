package dev.linguago.core.domain.lexicon

import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.Result
import dev.linguago.core.common.getOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Contrato JSON v1 del léxico preciso: decodificación estricta e indexación. */
public class LexiconJsonTest {
    @Test
    public fun `parsea un archivo lexico de ejemplo`() {
        val file = assertNotNull(LexiconJson.parse(EXAMPLE).getOrNull())

        assertEquals("en", file.language)
        assertEquals(2, file.entries.size)
        val house = file.entries.first()
        assertEquals("house_en", house.id)
        assertEquals("house", house.lemma)
        assertEquals("noun", house.partOfSpeech)
        assertEquals(listOf("casa"), house.senses.single().translations)
        assertEquals("houses", house.forms.single().surface)
        assertEquals("voz/houses", house.forms.single().pronunciationKey)
        assertEquals("/ˈhaʊzɪz/", house.forms.single().ipa)
        val book = file.entries[1]
        assertEquals(listOf("book_read", "book_reserve"), book.senses.map { sense -> sense.id })
        assertEquals("lectura", book.senses.first().context)
    }

    @Test
    public fun `indexa directamente desde el JSON`() {
        val index = assertNotNull(LexiconJson.index(EXAMPLE).getOrNull())

        assertEquals(2, index.entries.size)
        val resolved = GlossaryResolver.resolve("The houses.", "en", index)
        val houses = resolved.tokens.first { token -> token.text == "houses" }
        assertEquals("house_en", houses.entryId)
        assertEquals(listOf("casa"), houses.translations)
    }

    @Test
    public fun `aplica los valores por defecto del contrato`() {
        val file = assertNotNull(LexiconJson.parse(EXAMPLE).getOrNull())
        val book = file.entries[1]

        assertNull(book.partOfSpeech)
        assertTrue(book.forms.isEmpty())
        assertEquals(false, book.multiWord)
        assertNull(book.senses.first().register)
    }

    @Test
    public fun `el JSON invalido es un error de contenido`() {
        val broken = LexiconJson.parse("{ no es un json")
        val unknownKey = LexiconJson.parse(EXAMPLE.replace("\"language\": \"en\"", "\"language\": \"en\", \"sorpresa\": 1"))

        assertTrue(broken is Result.Error)
        assertEquals(LinguaError.InvalidContent, (broken as Result.Error).error)
        assertTrue(unknownKey is Result.Error)
    }

    private companion object {
        private const val EXAMPLE =
            """
            {
              "language": "en",
              "entries": [
                {
                  "id": "house_en",
                  "language": "en",
                  "lemma": "house",
                  "partOfSpeech": "noun",
                  "senses": [
                    {"id": "house_sense", "translations": ["casa"]}
                  ],
                  "forms": [
                    {"surface": "houses", "pronunciationKey": "voz/houses", "ipa": "/ˈhaʊzɪz/"}
                  ]
                },
                {
                  "id": "book_en",
                  "language": "en",
                  "lemma": "book",
                  "senses": [
                    {"id": "book_read", "translations": ["libro"], "context": "lectura"},
                    {"id": "book_reserve", "translations": ["reservar"], "context": "viajes"}
                  ]
                }
              ]
            }
            """
    }
}
