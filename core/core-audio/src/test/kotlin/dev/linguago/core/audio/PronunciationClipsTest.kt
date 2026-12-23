package dev.linguago.core.audio

import org.junit.Assert.assertEquals
import org.junit.Test

/** Parser del manifiesto de clips de pronunciación (sin AssetManager). */
class PronunciationClipsTest {
    @Test
    fun `manifiesto valido se parsea en orden`() {
        val json =
            """
            {"version":1,"clips":[
              {"key":"en/hello","asset":"pronunciations/en/hello.opus","sha256":"aa"},
              {"key":"ja/こんにちは","asset":"pronunciations/ja/konnichiwa.opus","sha256":"bb"}
            ]}
            """.trimIndent()

        assertEquals(
            listOf(
                PronunciationClip("en/hello", "pronunciations/en/hello.opus", "aa"),
                PronunciationClip("ja/こんにちは", "pronunciations/ja/konnichiwa.opus", "bb"),
            ),
            parsePronunciationManifest(json),
        )
    }

    @Test
    fun `manifiesto ausente invalido o de otra version devuelve lista vacia`() {
        assertEquals(emptyList<PronunciationClip>(), parsePronunciationManifest(""))
        assertEquals(emptyList<PronunciationClip>(), parsePronunciationManifest("{"))
        assertEquals(emptyList<PronunciationClip>(), parsePronunciationManifest("null"))
        assertEquals(emptyList<PronunciationClip>(), parsePronunciationManifest("""{"version":2,"clips":[]}"""))
        assertEquals(emptyList<PronunciationClip>(), parsePronunciationManifest("""{"version":1}"""))
    }

    @Test
    fun `entradas incompletas o que no son objetos se descartan`() {
        val json =
            """
            {"version":1,"clips":[
              {"key":"en/hello","asset":"a.opus","sha256":"aa"},
              {"key":"","asset":"b.opus","sha256":"bb"},
              {"key":"en/world","sha256":"cc"},
              {"key":"en/bye","asset":"c.opus"},
              "no-es-objeto"
            ]}
            """.trimIndent()

        assertEquals(
            listOf(PronunciationClip("en/hello", "a.opus", "aa")),
            parsePronunciationManifest(json),
        )
    }

    @Test
    fun `version ausente se asume la uno`() {
        val json = """{"clips":[{"key":"en/hi","asset":"hi.opus","sha256":"dd"}]}"""

        assertEquals(
            listOf(PronunciationClip("en/hi", "hi.opus", "dd")),
            parsePronunciationManifest(json),
        )
    }
}
