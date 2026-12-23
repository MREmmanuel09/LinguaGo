package dev.linguago.core.domain.lexicon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Resolución precisa contra el índice léxico: formas, multi-palabra y sentidos. */
public class GlossaryResolverTest {
    @Test
    public fun `resuelve por forma declarada y hereda su pronunciacion`() {
        val index = LexiconIndex(listOf(houseEntry()))

        val resolved = GlossaryResolver.resolve("The houses are big.", "en", index)

        val houses = resolved.tokens.first { token -> token.text == "houses" }
        assertEquals("house_en", houses.entryId)
        assertEquals("house_sense", houses.senseId)
        assertEquals(listOf("casa"), houses.translations)
        assertEquals(TokenStatus.RESOLVED, houses.status)
        assertEquals("voz/houses", houses.pronunciationKey)
        assertEquals("/ˈhaʊzɪz/", houses.ipa)
    }

    @Test
    public fun `resuelve por lema exacto sin pronunciacion`() {
        val index = LexiconIndex(listOf(houseEntry()))

        val resolved = GlossaryResolver.resolve("The house is old.", "en", index)

        val house = resolved.tokens.first { token -> token.text == "house" }
        assertEquals(listOf("casa"), house.translations)
        assertEquals(TokenStatus.RESOLVED, house.status)
        assertNull(house.pronunciationKey)
        assertNull(house.ipa)
    }

    @Test
    public fun `no infiere formas por sufijo`() {
        val index = LexiconIndex(listOf(houseEntry()))

        val resolved = GlossaryResolver.resolve("They housed us.", "en", index)

        val housed = resolved.tokens.first { token -> token.text == "housed" }
        assertEquals(TokenStatus.UNKNOWN, housed.status)
        assertNull(housed.entryId)
        assertTrue(housed.translations.isEmpty())
    }

    @Test
    public fun `la unidad multi-palabra gana a las palabras sueltas`() {
        val index =
            LexiconIndex(
                listOf(
                    simpleEntry("play_en", lemma = "play", translation = "jugar"),
                    simpleEntry("it_en", lemma = "it", translation = "lo"),
                    simpleEntry("by_en", lemma = "by", translation = "por"),
                    simpleEntry("ear_en", lemma = "ear", translation = "oído"),
                    simpleEntry(
                        "play_by_ear_en",
                        lemma = "play it by ear",
                        translation = "improvisar sobre la marcha",
                        multiWord = true,
                    ),
                ),
            )

        val resolved = GlossaryResolver.resolve("Let's play it by ear.", "en", index)

        val idiom = resolved.tokens.first { token -> token.entryId == "play_by_ear_en" }
        assertEquals("play it by ear", idiom.text)
        assertEquals("Let's play it by ear.".substring(idiom.start, idiom.end), idiom.text)
        assertEquals(listOf("improvisar sobre la marcha"), idiom.translations)
        assertEquals(TokenStatus.RESOLVED, idiom.status)
        assertTrue(resolved.tokens.none { token -> token.text == "ear" })
        assertTrue(resolved.tokens.none { token -> token.text == "play" })
    }

    @Test
    public fun `el homografo con dos sentidos queda ambiguo con alternativas`() {
        val index = LexiconIndex(listOf(bookEntry()))

        val resolved = GlossaryResolver.resolve("Read the book.", "en", index)

        val book = resolved.tokens.first { token -> token.text == "book" }
        assertEquals(TokenStatus.AMBIGUOUS, book.status)
        assertEquals("book_read", book.senseId)
        assertEquals(listOf("libro"), book.translations)
        assertEquals(listOf("reservar"), book.alternatives)
    }

    @Test
    public fun `la preferencia de sentido desambigua el homografo`() {
        val index = LexiconIndex(listOf(bookEntry()))

        val resolved =
            GlossaryResolver.resolve(
                "Read the book.",
                "en",
                index,
                preferredSenseIds = mapOf("book_en" to "book_reserve"),
            )

        val book = resolved.tokens.first { token -> token.text == "book" }
        assertEquals(TokenStatus.RESOLVED, book.status)
        assertEquals("book_reserve", book.senseId)
        assertEquals(listOf("reservar"), book.translations)
        assertEquals(listOf("libro"), book.alternatives)
    }

    @Test
    public fun `la palabra sin entrada queda desconocida`() {
        val index = LexiconIndex(listOf(houseEntry()))

        val resolved = GlossaryResolver.resolve("The banana sleeps.", "en", index)

        val banana = resolved.tokens.first { token -> token.text == "banana" }
        assertEquals(TokenStatus.UNKNOWN, banana.status)
        assertNull(banana.entryId)
        assertNull(banana.senseId)
        assertTrue(banana.translations.isEmpty())
        assertTrue(banana.alternatives.isEmpty())
    }

    @Test
    public fun `una entrada no responde en otro idioma`() {
        val index = LexiconIndex(listOf(houseEntry()))

        val resolved = GlossaryResolver.resolve("house", "es", index)

        assertEquals(TokenStatus.UNKNOWN, resolved.tokens.single().status)
    }

    @Test
    public fun `resuelve la locucion espanola buenos dias`() {
        val index =
            LexiconIndex(
                listOf(
                    simpleEntry(
                        "buenos_es",
                        lemma = "buenos",
                        translation = "buenos",
                        language = "es",
                    ),
                    simpleEntry(
                        "dias_es",
                        lemma = "días",
                        translation = "días",
                        language = "es",
                    ),
                    simpleEntry(
                        "buenos_dias_es",
                        lemma = "buenos días",
                        translation = "good morning",
                        language = "es",
                        multiWord = true,
                    ),
                ),
            )

        val resolved = GlossaryResolver.resolve("¡Buenos días! ¿Cómo estás?", "es", index)

        val greeting = resolved.tokens.first()
        assertEquals("Buenos días", greeting.text)
        assertEquals(listOf("good morning"), greeting.translations)
        assertEquals("buenos_dias_es", greeting.entryId)
        assertEquals(TokenStatus.RESOLVED, greeting.status)
    }

    @Test
    public fun `el japones se segmenta por coincidencia mas larga con offsets`() {
        val resolved =
            GlossaryResolver.resolve(
                "私は学生です",
                "ja",
                LexiconIndex(japaneseEntries()),
            )

        assertEquals(listOf("私", "は", "学生", "です"), resolved.tokens.map { token -> token.text })
        assertEquals(listOf(0 to 1, 1 to 2, 2 to 4, 4 to 6), resolved.tokens.map { token -> token.start to token.end })
        assertEquals(
            listOf("yo", "partícula de tema", "estudiante", "es"),
            resolved.tokens.map { token -> token.translations.single() },
        )
        assertTrue(resolved.tokens.all { token -> token.status == TokenStatus.RESOLVED })
        val student = resolved.tokens[2]
        assertEquals("がくせい", student.reading)
        assertEquals("gakusei", student.romaji)
        assertEquals("学生", "私は学生です".substring(student.start, student.end))
    }

    @Test
    public fun `el japones no casado queda por run de script`() {
        val resolved =
            GlossaryResolver.resolve(
                "私は猫です",
                "ja",
                LexiconIndex(japaneseEntries()),
            )

        assertEquals(listOf("私", "は", "猫", "です"), resolved.tokens.map { token -> token.text })
        val unknown = resolved.tokens[2]
        assertEquals(TokenStatus.UNKNOWN, unknown.status)
        assertEquals(2, unknown.start)
        assertEquals(3, unknown.end)
    }

    @Test
    public fun `el japones salta espacios y puntuacion entre tokens`() {
        val resolved =
            GlossaryResolver.resolve(
                "私 は 学生 です。",
                "ja",
                LexiconIndex(japaneseEntries()),
            )

        assertEquals(listOf("私", "は", "学生", "です"), resolved.tokens.map { token -> token.text })
        assertEquals(listOf(0 to 1, 2 to 3, 4 to 6, 7 to 9), resolved.tokens.map { token -> token.start to token.end })
    }

    private fun houseEntry(): LexiconEntry =
        LexiconEntry(
            id = "house_en",
            language = "en",
            lemma = "house",
            partOfSpeech = "noun",
            senses = listOf(LexSense(id = "house_sense", translations = listOf("casa"))),
            forms =
                listOf(
                    WordForm(
                        surface = "houses",
                        pronunciationKey = "voz/houses",
                        ipa = "/ˈhaʊzɪz/",
                    ),
                ),
        )

    private fun bookEntry(): LexiconEntry =
        LexiconEntry(
            id = "book_en",
            language = "en",
            lemma = "book",
            senses =
                listOf(
                    LexSense(id = "book_read", translations = listOf("libro"), context = "lectura"),
                    LexSense(id = "book_reserve", translations = listOf("reservar"), context = "viajes"),
                ),
        )

    private fun japaneseEntries(): List<LexiconEntry> =
        listOf(
            simpleEntry("watashi_ja", lemma = "私", translation = "yo", language = "ja"),
            simpleEntry("wa_ja", lemma = "は", translation = "partícula de tema", language = "ja"),
            simpleEntry("gaku_ja", lemma = "学", translation = "aprender", language = "ja"),
            LexiconEntry(
                id = "gakusei_ja",
                language = "ja",
                lemma = "学生",
                senses = listOf(LexSense(id = "gakusei_sense", translations = listOf("estudiante"))),
                forms =
                    listOf(
                        WordForm(surface = "学生", reading = "がくせい", romaji = "gakusei"),
                    ),
            ),
            simpleEntry("desu_ja", lemma = "です", translation = "es", language = "ja"),
        )

    private fun simpleEntry(
        id: String,
        lemma: String,
        translation: String,
        language: String = "en",
        forms: List<WordForm> = emptyList(),
        multiWord: Boolean = false,
    ): LexiconEntry =
        LexiconEntry(
            id = id,
            language = language,
            lemma = lemma,
            senses = listOf(LexSense(id = "${id}_sense", translations = listOf(translation))),
            forms = forms,
            multiWord = multiWord,
        )
}
