package dev.linguago.core.domain.lexicon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Troceo del tokenizer léxico preciso: contracciones y runs de script. */
public class WordTokenizerTest {
    @Test
    public fun `las contracciones inglesas son un solo token`() {
        val tokens = WordTokenizer.tokenize("I don't think we've won.", language = "en")

        assertEquals(listOf("I", "don't", "think", "we've", "won"), tokens.map { token -> token.text })
        assertEquals(TokenSpan("don't", start = 2, end = 7), tokens[1])
    }

    @Test
    public fun `las elisiones francesas son un solo token`() {
        val tokens = WordTokenizer.tokenize("S'il vient à l'école, qu'il le dise.", language = "fr")

        assertEquals(
            listOf("S'il", "vient", "à", "l'école", "qu'il", "le", "dise"),
            tokens.map { token -> token.text },
        )
    }

    @Test
    public fun `los apostrofos de borde no entran en el token`() {
        val tokens = WordTokenizer.tokenize("'tis the books' end.", language = "en")

        assertEquals(listOf("tis", "the", "books", "end"), tokens.map { token -> token.text })
    }

    @Test
    public fun `el japones se trocea por runs de script`() {
        val source = "私はABC123です"
        val tokens = WordTokenizer.tokenize(source, language = "ja")

        assertEquals(
            listOf(
                TokenSpan("私", start = 0, end = 1),
                TokenSpan("は", start = 1, end = 2),
                TokenSpan("ABC", start = 2, end = 5),
                TokenSpan("123", start = 5, end = 8),
                TokenSpan("です", start = 8, end = 10),
            ),
            tokens,
        )
    }

    @Test
    public fun `sin letras ni digitos no hay tokens`() {
        assertTrue(WordTokenizer.tokenize("", language = "en").isEmpty())
        assertTrue(WordTokenizer.tokenize("¡¿…! ", language = "es").isEmpty())
    }
}
