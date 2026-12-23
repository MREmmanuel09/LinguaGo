package dev.linguago.core.audio

import dev.linguago.core.domain.model.Language
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

class WordPronunciationPlayerTest {
    @get:Rule
    val temporaryFolder: TemporaryFolder = TemporaryFolder()

    @Test
    fun `play delega en speakWord con speed y pronunciationKey`() {
        runBlocking {
            val fake = RecordingTtsEngine()
            val clips = FakeClipLibrary()
            val player = DefaultWordPronunciationPlayer(fake, clips, RecordingClipPlayer())
            val request =
                WordPronunciationRequest(
                    language = Language.ENGLISH,
                    text = "hello",
                    pronunciationKey = "en-hello",
                    speed = 0.75f,
                )

            assertTrue(player.play(request))

            assertEquals(listOf("en-hello"), clips.requested.toList())
            assertEquals(listOf(request), fake.speakWordRequests.toList())
            assertEquals(0.75f, fake.speakWordRequests.single().speed, 0f)
            assertEquals("en-hello", fake.speakWordRequests.single().pronunciationKey)
        }
    }

    @Test
    fun `clip disponible se reproduce y no llama al tts`() {
        runBlocking {
            val tts = RecordingTtsEngine()
            val clip = temporaryFolder.newFile("hello.opus")
            val clipPlayer = RecordingClipPlayer()
            val player =
                DefaultWordPronunciationPlayer(
                    tts,
                    FakeClipLibrary(mapOf("en/hello" to clip)),
                    clipPlayer,
                )

            assertTrue(player.play(WordPronunciationRequest(Language.ENGLISH, "hello", "en/hello")))

            assertEquals(listOf(clip), clipPlayer.played.toList())
            assertTrue(tts.speakWordRequests.isEmpty())
        }
    }

    @Test
    fun `sin clip cae al tts`() {
        runBlocking {
            val tts = RecordingTtsEngine()
            val clipPlayer = RecordingClipPlayer()
            val player = DefaultWordPronunciationPlayer(tts, FakeClipLibrary(), clipPlayer)
            val request = WordPronunciationRequest(Language.ENGLISH, "hello", "en/hello")

            assertTrue(player.play(request))

            assertEquals(listOf(request), tts.speakWordRequests.toList())
            assertTrue(clipPlayer.played.isEmpty())
        }
    }

    @Test
    fun `fallo de la libreria de clips cae al tts`() {
        runBlocking {
            val tts = RecordingTtsEngine()
            val clips = FakeClipLibrary().apply { failure = IllegalStateException("assets rotos") }
            val player = DefaultWordPronunciationPlayer(tts, clips, RecordingClipPlayer())
            val request = WordPronunciationRequest(Language.ENGLISH, "hello", "en/hello")

            assertTrue(player.play(request))

            assertEquals(listOf(request), tts.speakWordRequests.toList())
        }
    }

    @Test
    fun `si el reproductor de clips lanza cae al tts`() {
        runBlocking {
            val tts = RecordingTtsEngine()
            val clip = temporaryFolder.newFile("hello.opus")
            val clipPlayer = RecordingClipPlayer().apply { failure = IllegalStateException("codec") }
            val player =
                DefaultWordPronunciationPlayer(
                    tts,
                    FakeClipLibrary(mapOf("en/hello" to clip)),
                    clipPlayer,
                )
            val request = WordPronunciationRequest(Language.ENGLISH, "hello", "en/hello")

            assertTrue(player.play(request))

            assertEquals(listOf(clip), clipPlayer.played.toList())
            assertEquals(listOf(request), tts.speakWordRequests.toList())
        }
    }

    @Test
    fun `segunda llamada detiene la reproduccion en curso y serializa`() {
        runBlocking {
            val fake = RecordingTtsEngine(blocking = true)
            val player = DefaultWordPronunciationPlayer(fake, FakeClipLibrary(), RecordingClipPlayer())
            val firstRequest = WordPronunciationRequest(Language.ENGLISH, "hello")
            val secondRequest = WordPronunciationRequest(Language.ENGLISH, "world")

            val first = async { player.play(firstRequest) }
            fake.started.await()

            // El stop del segundo play libera el gate del fake, como el motor
            // real al cortar la locución: el primero termina y el segundo
            // pronuncia después, sin solaparse.
            assertTrue(player.play(secondRequest))
            assertTrue(first.await())

            assertEquals(1, fake.stopCalls.get())
            assertEquals(
                listOf("speakWord hello", "stop", "speakWord world"),
                fake.events.toList(),
            )
        }
    }

    @Test
    fun `segunda llamada corta el clip en curso y serializa`() {
        runBlocking {
            val clipA = temporaryFolder.newFile("a.opus")
            val clipB = temporaryFolder.newFile("b.opus")
            val clipPlayer = RecordingClipPlayer(blocking = true)
            val player =
                DefaultWordPronunciationPlayer(
                    RecordingTtsEngine(),
                    FakeClipLibrary(mapOf("en/a" to clipA, "en/b" to clipB)),
                    clipPlayer,
                )

            val first = async { player.play(WordPronunciationRequest(Language.ENGLISH, "a", "en/a")) }
            clipPlayer.started.await()

            assertTrue(player.play(WordPronunciationRequest(Language.ENGLISH, "b", "en/b")))
            assertTrue(first.await())

            assertEquals(1, clipPlayer.stopCalls.get())
            assertEquals(
                listOf("play a.opus", "stop", "play b.opus"),
                clipPlayer.events.toList(),
            )
        }
    }

    @Test
    fun `stop delega en el motor`() {
        val tts = RecordingTtsEngine()
        val clipPlayer = RecordingClipPlayer()
        val player = DefaultWordPronunciationPlayer(tts, FakeClipLibrary(), clipPlayer)

        player.stop()

        assertEquals(1, tts.stopCalls.get())
        assertEquals(1, clipPlayer.stopCalls.get())
    }

    @Test
    fun `excepcion del motor devuelve false`() {
        runBlocking {
            val fake = RecordingTtsEngine()
            fake.failure = IllegalStateException("sin voz")
            val player = DefaultWordPronunciationPlayer(fake, FakeClipLibrary(), RecordingClipPlayer())
            val request = WordPronunciationRequest(Language.JAPANESE, "こんにちは")

            assertFalse(player.play(request))
            assertEquals(listOf(request), fake.speakWordRequests.toList())
        }
    }

    @Test
    fun `speakWord por defecto delega en speak`() {
        runBlocking {
            val fake = SpeakOnlyTtsEngine()
            val player = DefaultWordPronunciationPlayer(fake, FakeClipLibrary(), RecordingClipPlayer())
            val request = WordPronunciationRequest(Language.ENGLISH, "hello", speed = 0.5f)

            assertTrue(player.play(request))

            assertEquals(
                listOf(Triple("hello", Language.ENGLISH, 0.5f)),
                fake.speakCalls.toList(),
            )
        }
    }

    private class FakeClipLibrary(
        private val clips: Map<String, File> = emptyMap(),
    ) : PronunciationClipLibrary {
        val requested = CopyOnWriteArrayList<String>()

        var failure: Exception? = null

        override suspend fun clipFor(key: String): File? {
            requested.add(key)
            failure?.let { throw it }
            return clips[key]
        }
    }

    private class RecordingClipPlayer(
        private val blocking: Boolean = false,
    ) : ClipPlayer {
        val played = CopyOnWriteArrayList<File>()
        val events = CopyOnWriteArrayList<String>()
        val stopCalls = AtomicInteger(0)
        val started = CompletableDeferred<Unit>()
        private val gate = CompletableDeferred<Unit>()

        var failure: Exception? = null

        override suspend fun play(file: File) {
            played.add(file)
            events.add("play ${file.name}")
            started.complete(Unit)
            if (blocking) {
                gate.await()
            }
            failure?.let { throw it }
        }

        override fun stop() {
            stopCalls.incrementAndGet()
            events.add("stop")
            gate.complete(Unit)
        }
    }

    private class RecordingTtsEngine(
        private val blocking: Boolean = false,
    ) : TtsEngine {
        val speakWordRequests = CopyOnWriteArrayList<WordPronunciationRequest>()
        val events = CopyOnWriteArrayList<String>()
        val stopCalls = AtomicInteger(0)
        val started = CompletableDeferred<Unit>()
        private val gate = CompletableDeferred<Unit>()

        var failure: Exception? = null

        override fun isReadyFor(language: Language): Boolean = true

        override fun readinessFor(language: Language): StateFlow<EngineReadiness> = MutableStateFlow(EngineReadiness.Ready)

        override suspend fun warmUp(language: Language) = Unit

        override suspend fun speak(
            text: String,
            language: Language,
            speed: Float,
        ) = Unit

        override suspend fun speakWord(request: WordPronunciationRequest) {
            speakWordRequests.add(request)
            events.add("speakWord ${request.text}")
            started.complete(Unit)
            if (blocking) {
                gate.await()
            }
            failure?.let { throw it }
        }

        override fun stop() {
            stopCalls.incrementAndGet()
            events.add("stop")
            gate.complete(Unit)
        }
    }

    private class SpeakOnlyTtsEngine : TtsEngine {
        val speakCalls = CopyOnWriteArrayList<Triple<String, Language, Float>>()

        override fun isReadyFor(language: Language): Boolean = true

        override fun readinessFor(language: Language): StateFlow<EngineReadiness> = MutableStateFlow(EngineReadiness.Ready)

        override suspend fun warmUp(language: Language) = Unit

        override suspend fun speak(
            text: String,
            language: Language,
            speed: Float,
        ) {
            speakCalls.add(Triple(text, language, speed))
        }
    }
}
