package dev.linguago.core.audio

import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechCaptureTest {
    @Test
    fun `emite un update por chunk y cierra con el texto final`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }
        val recognizer = FakeRecognizer()
        val speechCapture = capture(clock, source, recognizer)

        val updates = collectUpdates(speechCapture)

        assertEquals(4, updates.size)
        assertEquals(1, source.startCount)
        assertEquals(3, source.readCount)
        assertEquals(1, source.releaseCount)
        assertEquals(1, recognizer.closeCount)
        updates.dropLast(1).forEach { update -> assertNull(update.finalText) }
        assertEquals("", updates.last().finalText)
    }

    @Test
    fun `calcula rmsDb de una onda constante`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }

        val updates = collectUpdates(capture(clock, source, FakeRecognizer()))

        assertEquals(-20.0, updates.first().rmsDb.toDouble(), 0.05)
    }

    @Test
    fun `el silencio cae al piso de dB`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 0) }

        val updates = collectUpdates(capture(clock, source, FakeRecognizer()))

        assertEquals(SpeechCapture.SILENCE_DB.toDouble(), updates.first().rmsDb.toDouble(), 0.0)
    }

    @Test
    fun `propaga los parciales de vosk`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }
        val recognizer = FakeRecognizer(partials = listOf("ho", "hola"))

        val updates = collectUpdates(capture(clock, source, recognizer))

        assertEquals("ho", updates[0].partialText)
        assertEquals("hola", updates[1].partialText)
    }

    @Test
    fun `el endpoint con texto detiene la captura`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }
        val recognizer =
            FakeRecognizer(
                steps =
                    listOf(
                        FakeRecognizer.Step(endpoint = false),
                        FakeRecognizer.Step(endpoint = true, result = "good morning"),
                    ),
            )

        val updates = collectUpdates(capture(clock, source, recognizer, endpointGraceNanos = 0L))

        assertEquals(2, source.readCount)
        assertEquals(3, updates.size)
        assertEquals("good morning", updates.last().finalText)
    }

    @Test
    fun `endpoint sin texto no detiene la captura`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }
        val recognizer = FakeRecognizer(steps = listOf(FakeRecognizer.Step(endpoint = true)), finalText = "resto")

        val updates = collectUpdates(capture(clock, source, recognizer, endpointGraceNanos = 0L))

        assertEquals(3, source.readCount)
        assertEquals("resto", updates.last().finalText)
    }

    @Test
    fun `el endpoint prematuro se concatena y la captura continúa`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }
        val recognizer =
            FakeRecognizer(
                steps =
                    listOf(
                        FakeRecognizer.Step(endpoint = true, result = "buenos"),
                        FakeRecognizer.Step(endpoint = false),
                        FakeRecognizer.Step(endpoint = true, result = "días"),
                    ),
            )

        val updates = collectUpdates(capture(clock, source, recognizer, minCaptureNanos = 2 * CHUNK_NANOS))

        assertEquals(3, source.readCount)
        assertEquals("buenos días", updates.last().finalText)
    }

    @Test
    fun `la gracia del endpoint concatena el enunciado siguiente`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }
        val recognizer =
            FakeRecognizer(
                steps =
                    listOf(
                        FakeRecognizer.Step(endpoint = true, result = "buenos"),
                        FakeRecognizer.Step(endpoint = true, result = "días"),
                    ),
            )

        val updates =
            collectUpdates(
                capture(
                    clock,
                    source,
                    recognizer,
                    maxCaptureNanos = 8 * CHUNK_NANOS,
                    endpointGraceNanos = 2 * CHUNK_NANOS,
                ),
            )

        assertEquals(3, source.readCount)
        assertEquals("buenos días", updates.last().finalText)
    }

    @Test
    fun `el último parcial gana al finalResult si no hubo endpoint`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }
        val recognizer = FakeRecognizer(partials = listOf("hola"), finalText = "variante")

        val updates = collectUpdates(capture(clock, source, recognizer))

        assertEquals("hola", updates.last().finalText)
        assertEquals("hola", updates.last().partialText)
    }

    @Test
    fun `sin parciales ni endpoint usa finalResult`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }
        val recognizer = FakeRecognizer(finalText = "despedida")

        val updates = collectUpdates(capture(clock, source, recognizer))

        assertEquals("despedida", updates.last().finalText)
    }

    @Test
    fun `cancelación libera fuente y cierra recognizer`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }
        val recognizer = FakeRecognizer()
        val speechCapture = capture(clock, source, recognizer)

        runBlocking {
            val job =
                launch {
                    var emitted = 0
                    speechCapture.run {
                        emitted++
                        if (emitted == 2) cancel()
                    }
                }
            job.join()
            assertTrue(job.isCancelled)
        }

        assertEquals(1, source.releaseCount)
        assertEquals(1, recognizer.closeCount)
    }

    @Test
    fun `la parada manual drena el buffer antes del finalResult`() {
        val clock = FakeClock()
        var stop = false
        var reads = 0
        val source =
            FakeSource(clock) { buffer ->
                reads++
                if (reads >= 2) stop = true
                fillConstant(buffer, 3277)
            }
        val recognizer = FakeRecognizer(finalText = "hola mundo")
        val speechCapture =
            SpeechCapture(
                createSource = { source },
                createRecognizer = { recognizer },
                nanoTime = clock::nanoTime,
                maxCaptureNanos = 100 * CHUNK_NANOS,
                minCaptureNanos = 0L,
                endpointGraceNanos = 0L,
                shouldStop = { stop },
            )

        val updates = collectUpdates(speechCapture)

        // 2 lecturas del bucle + ~450 ms de drenado (9 chunks de 50 ms).
        assertTrue(source.readCount >= 11)
        // Antes del finalResult se inyecta el bloque de silencio de vaciado.
        assertTrue(recognizer.silenceFlushes >= SpeechCapture.SILENCE_FLUSH_CHUNKS)
        assertEquals("hola mundo", updates.last().finalText)
    }

    @Test
    fun `excepción de la fuente cierra todo una sola vez`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { error("audio roto") }
        val recognizer = FakeRecognizer()
        val speechCapture = capture(clock, source, recognizer)

        val failure = runCatching { runBlocking { speechCapture.run { } } }

        assertTrue(failure.exceptionOrNull() is IllegalStateException)
        assertEquals(1, source.releaseCount)
        assertEquals(1, recognizer.closeCount)
    }

    @Test
    fun `si falla el recognizer se libera la fuente`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }
        val speechCapture =
            SpeechCapture(
                createSource = { source },
                createRecognizer = { error("recognizer roto") },
                nanoTime = clock::nanoTime,
                maxCaptureNanos = 3 * CHUNK_NANOS,
            )

        val failure = runCatching { runBlocking { speechCapture.run { } } }

        assertTrue(failure.exceptionOrNull() is IllegalStateException)
        assertEquals(1, source.releaseCount)
    }

    @Test
    fun `un fallo al liberar la fuente no omite el cierre del recognizer`() {
        val clock = FakeClock()
        val source = FakeSource(clock, throwOnRelease = true) { buffer -> fillConstant(buffer, 3277) }
        val recognizer = FakeRecognizer()

        collectUpdates(capture(clock, source, recognizer))

        assertEquals(1, source.releaseCount)
        assertEquals(1, recognizer.closeCount)
    }

    @Test
    fun `el pre-buffer conserva el orden aunque el anillo de la vuelta`() {
        val clock = FakeClock()
        var counter = 0
        val source =
            FakeSource(clock) { buffer ->
                counter++
                val length = fillConstant(buffer, 3277)
                buffer[0] = counter.toByte()
                length
            }
        val recognizer = FakeRecognizer()
        val speechCapture =
            SpeechCapture(
                createSource = { source },
                createRecognizer = { recognizer },
                nanoTime = clock::nanoTime,
                maxCaptureNanos = 7 * CHUNK_NANOS,
                minCaptureNanos = 0L,
                endpointGraceNanos = 0L,
                preRollChunks = 2,
            )

        collectUpdates(speechCapture)

        // Con 2 slots el anillo da la vuelta varias veces sin perder ni desordenar.
        assertEquals((1..7).toList(), recognizer.acceptedFirstBytes)
    }

    @Test
    fun `la toma larga acumula segmentos tras una pausa`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }
        val recognizer =
            FakeRecognizer(
                steps =
                    listOf(
                        FakeRecognizer.Step(endpoint = true, result = "hola"),
                        FakeRecognizer.Step(endpoint = true, result = "mundo"),
                    ),
                partials = listOf("", "", "mundo"),
                finalText = "mundo",
            )
        val speechCapture =
            SpeechCapture(
                createSource = { source },
                createRecognizer = { recognizer },
                nanoTime = clock::nanoTime,
                maxCaptureNanos = 6 * CHUNK_NANOS,
                minCaptureNanos = 0L,
                endpointGraceNanos = 0L,
                mode = RecordingMode.LongForm,
                preRollChunks = 0,
            )

        val updates = collectUpdates(speechCapture)

        // Tras la pausa (endpoint), lo anterior sigue visible en el parcial.
        assertTrue(updates.any { update -> update.partialText == "hola mundo" })
        assertEquals("hola mundo", updates.last().finalText)
    }

    @Test
    fun `la toma larga se corta en el tope de tres minutos`() {
        val clock = FakeClock()
        val source = FakeSource(clock) { buffer -> fillConstant(buffer, 3277) }
        val recognizer = FakeRecognizer()
        val speechCapture =
            SpeechCapture(
                createSource = { source },
                createRecognizer = { recognizer },
                nanoTime = clock::nanoTime,
                mode = RecordingMode.LongForm,
                preRollChunks = 0,
            )

        collectUpdates(speechCapture)

        assertEquals((180_000_000_000L / CHUNK_NANOS).toInt(), source.readCount)
    }

    @Test
    fun `el pre-buffer entrega el ataque inicial completo y en orden`() {
        val clock = FakeClock()
        var counter = 0
        val source =
            FakeSource(clock) { buffer ->
                counter++
                val length = fillConstant(buffer, 3277)
                buffer[0] = counter.toByte()
                length
            }
        val recognizer = FakeRecognizer()
        val speechCapture =
            SpeechCapture(
                createSource = { source },
                createRecognizer = { recognizer },
                nanoTime = clock::nanoTime,
                maxCaptureNanos = 5 * CHUNK_NANOS,
                minCaptureNanos = 0L,
                endpointGraceNanos = 0L,
                preRollChunks = 2,
            )

        collectUpdates(speechCapture)

        // Ningún fragmento se pierde y el orden es el del micrófono.
        assertEquals(listOf(1, 2, 3, 4, 5), recognizer.acceptedFirstBytes)
    }

    private fun capture(
        clock: FakeClock,
        source: PcmSource,
        recognizer: StreamRecognizer,
        maxCaptureNanos: Long = 3 * CHUNK_NANOS,
        minCaptureNanos: Long = 0L,
        endpointGraceNanos: Long = 0L,
    ): SpeechCapture =
        SpeechCapture(
            source,
            recognizer,
            clock::nanoTime,
            maxCaptureNanos,
            minCaptureNanos,
            endpointGraceNanos,
            preRollChunks = 0,
        )

    private fun collectUpdates(capture: SpeechCapture): List<SpeechCaptureUpdate> =
        runBlocking {
            val updates = mutableListOf<SpeechCaptureUpdate>()
            capture.run { update -> updates.add(update) }
            updates
        }

    private fun fillConstant(
        buffer: ByteArray,
        sample: Int,
    ): Int {
        var index = 0
        while (index + 1 < buffer.size) {
            buffer[index] = (sample and 0xFF).toByte()
            buffer[index + 1] = ((sample shr 8) and 0xFF).toByte()
            index += 2
        }
        return buffer.size
    }

    private class FakeClock {
        private var now = 0L

        fun advance(by: Long) {
            now += by
        }

        fun nanoTime(): Long = now
    }

    private class FakeSource(
        private val clock: FakeClock,
        private val throwOnRelease: Boolean = false,
        private val fill: (ByteArray) -> Int,
    ) : PcmSource {
        var startCount = 0
        var readCount = 0
        var releaseCount = 0

        override fun start() {
            startCount++
        }

        override fun read(buffer: ByteArray): Int {
            readCount++
            val length = fill(buffer)
            clock.advance(CHUNK_NANOS)
            return length
        }

        override fun release() {
            releaseCount++
            if (throwOnRelease) error("release roto")
        }
    }

    private class FakeRecognizer(
        private val steps: List<Step> = emptyList(),
        private val partials: List<String> = emptyList(),
        private val finalText: String = "",
    ) : StreamRecognizer {
        var closeCount = 0
        private var reads = 0
        private var lastPartial = ""
        private var endpointResult = ""

        val acceptedFirstBytes = mutableListOf<Int>()
        var silenceFlushes = 0

        override fun acceptWaveForm(
            buffer: ByteArray,
            length: Int,
        ): Boolean {
            if ((0 until length).all { index -> buffer[index] == 0.toByte() }) {
                silenceFlushes++
            } else if (buffer.isNotEmpty()) {
                acceptedFirstBytes += buffer[0].toInt()
            }
            val step = steps.getOrElse(reads) { Step(endpoint = false) }
            reads++
            endpointResult = step.result
            return step.endpoint
        }

        override fun resultText(): String = endpointResult

        override fun partialText(): String {
            lastPartial = partials.getOrElse(reads - 1) { lastPartial }
            return lastPartial
        }

        override fun finalText(): String = finalText

        override fun close() {
            closeCount++
        }

        data class Step(
            val endpoint: Boolean,
            val result: String = "",
        )
    }

    private companion object {
        const val CHUNK_NANOS = 50_000_000L
    }
}
