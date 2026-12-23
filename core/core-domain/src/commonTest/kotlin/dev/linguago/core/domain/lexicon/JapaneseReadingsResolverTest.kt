package dev.linguago.core.domain.lexicon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Resolución japonesa con lecturas anotadas: spans, lecturas y preferencias. */
public class JapaneseReadingsResolverTest {
    @Test
    public fun `la anotacion propaga la lectura y la pronunciacion de la forma`() {
        val resolved =
            GlossaryResolver.resolve(
                "学生",
                "ja",
                LexiconIndex(listOf(gakuseiEntry())),
                japaneseReadings = readings("学生" to listOf(annotated("学生", 0, 2, reading = "がくせい"))),
            )

        val student = resolved.tokens.single()
        assertEquals("学生", student.text)
        assertEquals(0, student.start)
        assertEquals(2, student.end)
        assertEquals("gakusei_ja", student.entryId)
        assertEquals("gakusei_sense", student.senseId)
        assertEquals(listOf("estudiante"), student.translations)
        assertEquals(TokenStatus.RESOLVED, student.status)
        assertEquals("がくせい", student.reading)
        assertEquals("voz/gakusei", student.pronunciationKey)
        assertEquals("/ɡakɯ̥seː/", student.ipa)
        assertEquals("gakusei", student.romaji)
    }

    @Test
    public fun `la anotacion propaga el romaji y manda sobre el de la forma`() {
        val resolved =
            GlossaryResolver.resolve(
                "先生",
                "ja",
                LexiconIndex(listOf(teacherEntry())),
                japaneseReadings =
                    readings("先生" to listOf(annotated("先生", 0, 2, reading = "せんせい", romaji = "sensei"))),
            )

        val teacher = resolved.tokens.single()
        assertEquals("せんせい", teacher.reading)
        assertEquals("sensei", teacher.romaji)
        assertEquals(TokenStatus.RESOLVED, teacher.status)
    }

    @Test
    public fun `un span desconocido conserva lectura y romaji`() {
        val resolved =
            GlossaryResolver.resolve(
                "猫",
                "ja",
                LexiconIndex(emptyList()),
                japaneseReadings = readings("猫" to listOf(annotated("猫", 0, 1, reading = "ねこ", romaji = "neko"))),
            )

        val cat = resolved.tokens.single()
        assertEquals(TokenStatus.UNKNOWN, cat.status)
        assertEquals("ねこ", cat.reading)
        assertEquals("neko", cat.romaji)
    }

    @Test
    public fun `un span sin entrada queda desconocido pero conserva la lectura`() {
        val source = "猫が好き"
        val resolved =
            GlossaryResolver.resolve(
                source,
                "ja",
                LexiconIndex(listOf(gakuseiEntry())),
                japaneseReadings =
                    readings(
                        source to
                            listOf(
                                annotated("猫", 0, 1, reading = "ねこ"),
                                annotated("が", 1, 2, reading = "が"),
                                annotated("好き", 2, 4, reading = "すき"),
                            ),
                    ),
            )

        assertEquals(listOf("猫", "が", "好き"), resolved.tokens.map { token -> token.text })
        assertEquals(listOf(0 to 1, 1 to 2, 2 to 4), resolved.tokens.map { token -> token.start to token.end })
        assertEquals(listOf("ねこ", "が", "すき"), resolved.tokens.map { token -> token.reading })
        resolved.tokens.forEach { token ->
            assertEquals(TokenStatus.UNKNOWN, token.status)
            assertNull(token.entryId)
            assertTrue(token.translations.isEmpty())
            assertEquals(source.substring(token.start, token.end), token.text)
        }
    }

    @Test
    public fun `la preferencia de sentido desambigua la anotacion`() {
        val resolved =
            GlossaryResolver.resolve(
                "橋",
                "ja",
                LexiconIndex(listOf(hashiEntry())),
                preferredSenseIds = mapOf("hashi_ja" to "hashi_palillos"),
                japaneseReadings = readings("橋" to listOf(annotated("橋", 0, 1, reading = "はし", lemma = "橋"))),
            )

        val hashi = resolved.tokens.single()
        assertEquals("hashi_ja", hashi.entryId)
        assertEquals("hashi_palillos", hashi.senseId)
        assertEquals(listOf("palillos"), hashi.translations)
        assertEquals(listOf("puente"), hashi.alternatives)
        assertEquals(TokenStatus.RESOLVED, hashi.status)
        assertEquals("はし", hashi.reading)
    }

    @Test
    public fun `la anotacion casa por lema cuando la superficie no esta en el lexico`() {
        val resolved =
            GlossaryResolver.resolve(
                "見た",
                "ja",
                LexiconIndex(listOf(miruEntry())),
                japaneseReadings = readings("見た" to listOf(annotated("見た", 0, 2, reading = "みた", lemma = "見る"))),
            )

        val miru = resolved.tokens.single()
        assertEquals("miru_ja", miru.entryId)
        assertEquals(listOf("ver"), miru.translations)
        assertEquals("みた", miru.reading)
    }

    @Test
    public fun `conserva los offsets anotados con separadores entre tokens`() {
        val source = "私 は 学生"
        val resolved =
            GlossaryResolver.resolve(
                source,
                "ja",
                LexiconIndex(japaneseEntries()),
                japaneseReadings =
                    readings(
                        source to
                            listOf(
                                annotated("私", 0, 1, reading = "わたし"),
                                annotated("は", 2, 3, reading = "は"),
                                annotated("学生", 4, 6, reading = "がくせい"),
                            ),
                    ),
            )

        assertEquals(listOf(0 to 1, 2 to 3, 4 to 6), resolved.tokens.map { token -> token.start to token.end })
        assertEquals(listOf("私", "は", "学生"), resolved.tokens.map { token -> token.text })
        resolved.tokens.forEach { token ->
            assertEquals(source.substring(token.start, token.end), token.text)
        }
    }

    @Test
    public fun `si la anotacion no trae lectura se conserva la de la forma`() {
        val resolved =
            GlossaryResolver.resolve(
                "学生",
                "ja",
                LexiconIndex(listOf(gakuseiEntry())),
                japaneseReadings = readings("学生" to listOf(annotated("学生", 0, 2))),
            )

        assertEquals("がくせい_forma", resolved.tokens.single().reading)
    }

    @Test
    public fun `un texto sin anotar mantiene la ruta avida`() {
        val index = LexiconIndex(japaneseEntries())

        val greedy = GlossaryResolver.resolve("私は学生です", "ja", index)
        val withOtherReadings =
            GlossaryResolver.resolve(
                "私は学生です",
                "ja",
                index,
                japaneseReadings = readings("別の文" to listOf(annotated("別", 0, 1, reading = "べつ"))),
            )

        assertEquals(listOf("私", "は", "学生", "です"), greedy.tokens.map { token -> token.text })
        assertEquals(greedy, withOtherReadings)
    }

    private fun readings(vararg texts: Pair<String, List<JapaneseAnnotatedToken>>): JapaneseReadings =
        JapaneseReadings(
            JapaneseReadingsFile(
                version = 1,
                language = "ja",
                generator = "test",
                texts = texts.map { (text, tokens) -> JapaneseAnnotatedText(text, tokens) },
            ),
        )

    private fun annotated(
        surface: String,
        start: Int,
        end: Int,
        reading: String? = null,
        lemma: String? = null,
        romaji: String? = null,
    ): JapaneseAnnotatedToken =
        JapaneseAnnotatedToken(
            surface = surface,
            start = start,
            end = end,
            reading = reading,
            lemma = lemma,
            romaji = romaji,
        )

    private fun gakuseiEntry(): LexiconEntry =
        LexiconEntry(
            id = "gakusei_ja",
            language = "ja",
            lemma = "学生",
            senses = listOf(LexSense(id = "gakusei_sense", translations = listOf("estudiante"))),
            forms =
                listOf(
                    WordForm(
                        surface = "学生",
                        pronunciationKey = "voz/gakusei",
                        ipa = "/ɡakɯ̥seː/",
                        reading = "がくせい_forma",
                        romaji = "gakusei",
                    ),
                ),
        )

    private fun teacherEntry(): LexiconEntry =
        LexiconEntry(
            id = "sensei_ja",
            language = "ja",
            lemma = "先生",
            senses = listOf(LexSense(id = "sensei_sense", translations = listOf("profesor"))),
            forms = listOf(WordForm(surface = "先生", reading = "せんせい_forma", romaji = "sensei_forma")),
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

    private fun miruEntry(): LexiconEntry =
        LexiconEntry(
            id = "miru_ja",
            language = "ja",
            lemma = "見る",
            senses = listOf(LexSense(id = "miru_sense", translations = listOf("ver"))),
        )

    private fun japaneseEntries(): List<LexiconEntry> =
        listOf(
            simpleEntry("watashi_ja", lemma = "私", translation = "yo"),
            simpleEntry("wa_ja", lemma = "は", translation = "partícula de tema"),
            gakuseiEntry(),
            simpleEntry("desu_ja", lemma = "です", translation = "es"),
        )

    private fun simpleEntry(
        id: String,
        lemma: String,
        translation: String,
    ): LexiconEntry =
        LexiconEntry(
            id = id,
            language = "ja",
            lemma = lemma,
            senses = listOf(LexSense(id = "${id}_sense", translations = listOf(translation))),
        )
}
