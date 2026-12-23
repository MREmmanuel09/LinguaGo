package dev.linguago.feature.glossary

import dev.linguago.core.domain.lexicon.LexSense
import dev.linguago.core.domain.lexicon.LexiconEntry
import dev.linguago.core.domain.lexicon.WordForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Búsqueda y filtrado puro del glosario (sin Android). */
class GlossaryFilteringTest {
    private val house =
        entry(
            id = "en-house",
            lemma = "house",
            translations = listOf("casa"),
            forms = listOf(WordForm(surface = "houses", pronunciationKey = "en/houses")),
            partOfSpeech = "noun",
        )
    private val song =
        entry(
            id = "en-song",
            lemma = "song",
            translations = listOf("canción"),
            forms = listOf(WordForm(surface = "songs")),
            partOfSpeech = "noun",
        )
    private val run =
        entry(
            id = "en-run",
            lemma = "run",
            translations = listOf("correr"),
            forms = listOf(WordForm(surface = "ran", pronunciationKey = "en/ran")),
            partOfSpeech = "verb",
        )
    private val entries = listOf(house, song, run)

    @Test
    fun `sin filtros devuelve todas las entradas en orden`() {
        val result = GlossaryFiltering.filter(entries, GlossaryFilters())

        assertEquals(listOf("en-house", "en-song", "en-run"), result.map { it.id })
    }

    @Test
    fun `la busqueda ignora mayusculas en el lema`() {
        val result = GlossaryFiltering.filter(entries, GlossaryFilters(query = "HOUSE"))

        assertEquals(listOf("en-house"), result.map { it.id })
    }

    @Test
    fun `la busqueda encuentra por traduccion en espanol`() {
        val result = GlossaryFiltering.filter(entries, GlossaryFilters(query = "correr"))

        assertEquals(listOf("en-run"), result.map { it.id })
    }

    @Test
    fun `la busqueda encuentra por forma superficial`() {
        val result = GlossaryFiltering.filter(entries, GlossaryFilters(query = "houses"))

        assertEquals(listOf("en-house"), result.map { it.id })
    }

    @Test
    fun `la busqueda ignora diacriticos latinos`() {
        assertEquals(listOf("en-song"), GlossaryFiltering.filter(entries, GlossaryFilters(query = "cancion")).map { it.id })
        assertEquals("cancion", GlossaryFiltering.searchKey("Canción"))
        assertEquals("cancion", GlossaryFiltering.searchKey("CANCION"))
    }

    @Test
    fun `la busqueda exige todos los terminos`() {
        assertEquals(emptyList<LexiconEntry>(), GlossaryFiltering.filter(entries, GlossaryFilters(query = "casa correr")))
        assertEquals(listOf("en-house"), GlossaryFiltering.filter(entries, GlossaryFilters(query = "casa house")).map { it.id })
    }

    @Test
    fun `el filtro por inicial usa la primera letra del lema`() {
        val result = GlossaryFiltering.filter(entries, GlossaryFilters(initial = "R"))

        assertEquals(listOf("en-run"), result.map { it.id })
        assertEquals("H", GlossaryFiltering.initialOf(house))
    }

    @Test
    fun `la inicial agrupa kana por fila y el resto bajo otros`() {
        assertEquals("か", GlossaryFiltering.initialOf(entry(id = "ja-1", lemma = "がっこう")))
        assertEquals("か", GlossaryFiltering.initialOf(entry(id = "ja-2", lemma = "カメラ")))
        assertEquals("あ", GlossaryFiltering.initialOf(entry(id = "ja-3", lemma = "おいしい")))
        assertEquals(GlossaryFiltering.OTHER_GROUP, GlossaryFiltering.initialOf(entry(id = "ja-4", lemma = "学生")))
        assertEquals("A", GlossaryFiltering.initialOf(entry(id = "fr-1", lemma = "À demain")))
    }

    @Test
    fun `el filtro de pronunciacion exige pronunciation key`() {
        val result = GlossaryFiltering.filter(entries, GlossaryFilters(onlyWithPronunciation = true))

        assertEquals(listOf("en-house", "en-run"), result.map { it.id })
        assertTrue(GlossaryEntryInfo.hasPronunciationKey(house))
        assertFalse(GlossaryEntryInfo.hasPronunciationKey(song))
    }

    @Test
    fun `el filtro por categoria gramatical`() {
        val result = GlossaryFiltering.filter(entries, GlossaryFilters(partOfSpeech = "verb"))

        assertEquals(listOf("en-run"), result.map { it.id })
    }

    @Test
    fun `los filtros se combinan`() {
        val result =
            GlossaryFiltering.filter(
                entries,
                GlossaryFilters(query = "casa", onlyWithPronunciation = true, initial = "H"),
            )

        assertEquals(listOf("en-house"), result.map { it.id })
        assertEquals(
            emptyList<LexiconEntry>(),
            GlossaryFiltering.filter(entries, GlossaryFilters(query = "casa", partOfSpeech = "verb")),
        )
    }

    @Test
    fun `las facetas listan iniciales y categorias ordenadas`() {
        val facets = GlossaryFiltering.facets(entries)

        assertEquals(listOf("H", "R", "S"), facets.initials)
        assertEquals(listOf("noun", "verb"), facets.partsOfSpeech)
    }

    @Test
    fun `las facetas ignoran entradas sin categoria`() {
        val facets = GlossaryFiltering.facets(listOf(entry(id = "x", lemma = "x")))

        assertEquals(listOf("X"), facets.initials)
        assertEquals(emptyList<String>(), facets.partsOfSpeech)
    }

    @Test
    fun `la etiqueta de pronunciacion prefiere ipa luego lectura y romaji`() {
        val ipa = entry(id = "a", lemma = "a", forms = listOf(WordForm(surface = "a", reading = "eit", ipa = "/eɪ/")))
        val reading = entry(id = "b", lemma = "b", forms = listOf(WordForm(surface = "b", reading = "bii", romaji = "bii")))
        val romaji = entry(id = "c", lemma = "c", forms = listOf(WordForm(surface = "c", romaji = "shii")))

        assertEquals("/eɪ/", GlossaryEntryInfo.pronunciationLabel(ipa))
        assertEquals("bii", GlossaryEntryInfo.pronunciationLabel(reading))
        assertEquals("shii", GlossaryEntryInfo.pronunciationLabel(romaji))
        assertNull(GlossaryEntryInfo.pronunciationLabel(song))
    }

    @Test
    fun `el texto hablado prefiere la forma del lema y hereda su clave`() {
        val entry =
            entry(
                id = "en-read",
                lemma = "read",
                forms =
                    listOf(
                        WordForm(surface = "reads", pronunciationKey = "en/reads"),
                        WordForm(surface = "read", pronunciationKey = "en/read"),
                    ),
            )

        assertEquals("read", GlossaryEntryInfo.spokenText(entry))
        assertEquals("en/read", GlossaryEntryInfo.pronunciationKey(entry))
    }

    @Test
    fun `el texto hablado cae al lema cuando no hay formas`() {
        val entry = entry(id = "en-hello", lemma = "hello")

        assertEquals("hello", GlossaryEntryInfo.spokenText(entry))
        assertNull(GlossaryEntryInfo.pronunciationKey(entry))
    }

    @Test
    fun `las formas relevantes excluyen la forma igual al lema`() {
        val entry =
            entry(
                id = "en-woman",
                lemma = "woman",
                forms = listOf(WordForm(surface = "woman"), WordForm(surface = "women"), WordForm(surface = "women")),
            )

        assertEquals(listOf("women"), GlossaryEntryInfo.forms(entry))
    }

    private fun entry(
        id: String,
        lemma: String,
        translations: List<String> = emptyList(),
        forms: List<WordForm> = emptyList(),
        partOfSpeech: String? = null,
    ): LexiconEntry =
        LexiconEntry(
            id = id,
            language = "en",
            lemma = lemma,
            partOfSpeech = partOfSpeech,
            senses = listOf(LexSense(id = "$id-s1", translations = translations)),
            forms = forms,
        )
}
