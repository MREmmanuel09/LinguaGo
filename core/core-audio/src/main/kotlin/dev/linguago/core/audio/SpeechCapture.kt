package dev.linguago.core.audio

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/** Modo de captura (ADR-070): frase corta con corte por silencio o toma larga manual. */
public enum class RecordingMode {
    /** Frase corta: corta por endpoint/silencio y tope de 10 s. */
    ShortPhrase,

    /**
     * Toma larga (producción oral): sin VAD por pausas, tope de seguridad de
     * 3 minutos y parada únicamente manual.
     */
    LongForm,
}

/** Actualización de la captura en vivo para el visualizador de onda (ADR-020). */
public data class SpeechCaptureUpdate(
    /** Energía RMS en dBFS (≤ 0; el silencio cae al piso [SpeechCapture.SILENCE_DB]). */
    val rmsDb: Float,
    /** Último texto parcial de Vosk ("" mientras no haya). */
    val partialText: String,
    /** Texto final cuando la captura terminó; `null` mientras está en curso. */
    val finalText: String? = null,
)

/** Fuente de PCM 16-bit mono; el bucle reutiliza un único buffer de lectura. */
internal interface PcmSource {
    fun start()

    /** Llena [buffer] y devuelve bytes leídos; negativo indica error fatal. */
    fun read(buffer: ByteArray): Int

    fun release()
}

/**
 * Fachada de `org.vosk.Recognizer` (JNA) que resuelve el JSON fuera del
 * bucle: la captura solo maneja texto y así es testeable en JVM con fakes.
 */
internal interface StreamRecognizer {
    fun acceptWaveForm(
        buffer: ByteArray,
        length: Int,
    ): Boolean

    fun resultText(): String

    fun partialText(): String

    fun finalText(): String

    fun close()
}

/**
 * Buffer circular de pre-captura: retiene los últimos [slots] fragmentos y,
 * cuando se llena, entrega el más antiguo al recognizer. Así el ataque
 * inicial del audio llega completo y en orden antes que el resto del flujo,
 * en vez de en fragmentos de arranque en frío. Sin asignaciones por frame:
 * un único anillo y un único scratch reutilizado.
 */
internal class PreRollBuffer(
    private val chunkBytes: Int,
    private val slots: Int,
) {
    private val data = ByteArray(chunkBytes * slots.coerceAtLeast(1))
    private val lengths = IntArray(slots.coerceAtLeast(1))
    private val scratch = ByteArray(chunkBytes)
    private var count = 0
    private var next = 0

    inline fun offer(
        source: ByteArray,
        length: Int,
        consume: (ByteArray, Int) -> Unit,
    ) {
        if (slots <= 0) {
            consume(source, length)
            return
        }
        val copy = minOf(length, chunkBytes)
        if (count < slots) {
            source.copyInto(data, next * chunkBytes, 0, copy)
            lengths[next] = copy
            next = (next + 1) % slots
            count++
            return
        }
        val oldest = next
        val oldestLength = lengths[oldest]
        data.copyInto(scratch, 0, oldest * chunkBytes, oldest * chunkBytes + oldestLength)
        source.copyInto(data, oldest * chunkBytes, 0, copy)
        lengths[oldest] = copy
        next = (oldest + 1) % slots
        consume(scratch, oldestLength)
    }

    /** Entrega lo retenido en orden (una sola vez). */
    inline fun drain(consume: (ByteArray, Int) -> Unit) {
        if (slots <= 0) return
        val first = (next - count + slots) % slots
        repeat(count) { index ->
            val slot = (first + index) % slots
            val length = lengths[slot]
            data.copyInto(scratch, 0, slot * chunkBytes, slot * chunkBytes + length)
            consume(scratch, length)
        }
        count = 0
    }
}

/**
 * Bucle de captura streaming (ADR-020/ADR-070): lee chunks de ~50 ms
 * (1600 bytes a 16 kHz mono 16-bit), calcula la energía RMS sin asignaciones
 * por frame y emite un [SpeechCaptureUpdate] por lectura. Un buffer circular
 * de [PRE_ROLL_CHUNKS] fragmentos (400 ms) entrega el ataque inicial completo
 * antes del flujo en vivo. Termina al agotar el plazo, por cancelación
 * cooperativa o cuando [shouldStop] pide cerrar: entonces se siguen leyendo
 * los frames pendientes durante [FINAL_DRAIN_NANOS] (450 ms), inyecta 250 ms
 * de silencio PCM y solo entonces llama al `finalResult`. En todos los casos libera la fuente y cierra el recognizer
 * en `finally`.
 *
 * Tolerancia al endpoint prematuro de Vosk (ADR-043): el endpoint corta en
 * pausas breves y deja frases truncadas. Con [minCaptureNanos], todo
 * endpoint con texto que llegue antes de ese umbral no corta la captura: su
 * enunciado se concatena y se sigue escuchando; uno posterior abre una
 * ventana de gracia de [endpointGraceNanos]. Si dentro de la gracia llega
 * otro enunciado se concatena y la gracia se reinicia; si expira sin nuevo
 * audio, la captura termina con el texto acumulado. En
 * [RecordingMode.LongForm] no hay corte por silencio ni por gracia: solo la
 * parada manual o el tope de [LONG_FORM_MAX_CAPTURE_NANOS].
 */
internal class SpeechCapture(
    private val createSource: () -> PcmSource,
    private val createRecognizer: () -> StreamRecognizer,
    private val nanoTime: () -> Long,
    private val maxCaptureNanos: Long = DEFAULT_MAX_CAPTURE_NANOS,
    private val minCaptureNanos: Long = DEFAULT_MIN_CAPTURE_NANOS,
    private val endpointGraceNanos: Long = DEFAULT_ENDPOINT_GRACE_NANOS,
    private val shouldStop: () -> Boolean = { false },
    private val mode: RecordingMode = RecordingMode.ShortPhrase,
    private val preRollChunks: Int = PRE_ROLL_CHUNKS,
) {
    constructor(
        source: PcmSource,
        recognizer: StreamRecognizer,
        nanoTime: () -> Long,
        maxCaptureNanos: Long = DEFAULT_MAX_CAPTURE_NANOS,
        minCaptureNanos: Long = DEFAULT_MIN_CAPTURE_NANOS,
        endpointGraceNanos: Long = DEFAULT_ENDPOINT_GRACE_NANOS,
        mode: RecordingMode = RecordingMode.ShortPhrase,
        preRollChunks: Int = PRE_ROLL_CHUNKS,
    ) : this(
        { source },
        { recognizer },
        nanoTime,
        maxCaptureNanos,
        minCaptureNanos,
        endpointGraceNanos,
        { false },
        mode,
        preRollChunks,
    )

    /**
     * Captura hasta la expiración de la gracia del endpoint, el plazo o la
     * cancelación, y devuelve el texto final; la última emisión lleva
     * [SpeechCaptureUpdate.finalText] no nulo.
     */
    suspend fun run(emit: suspend (SpeechCaptureUpdate) -> Unit): String {
        val buffer = ByteArray(STREAM_CHUNK_BYTES)
        val preRoll = PreRollBuffer(chunkBytes = STREAM_CHUNK_BYTES, slots = preRollChunks)
        var text = ""
        var partial = ""
        var lastEndpointAt: Long? = null
        var rmsDb = SILENCE_DB
        val source = createSource()
        var recognizer: StreamRecognizer? = null
        try {
            val activeRecognizer = createRecognizer()
            recognizer = activeRecognizer
            source.start()
            val startedAt = nanoTime()
            val effectiveMax = if (mode == RecordingMode.LongForm) LONG_FORM_MAX_CAPTURE_NANOS else maxCaptureNanos
            val effectiveGrace = if (mode == RecordingMode.LongForm) Long.MAX_VALUE else endpointGraceNanos
            val deadline = startedAt + effectiveMax
            val minUntil = startedAt + minCaptureNanos
            var readFailed = false
            var graceDone = false
            var stopRequested = false

            suspend fun process(
                chunk: ByteArray,
                length: Int,
                now: Long,
            ) {
                rmsDb = rmsDbOf(chunk, length)
                val finalized = activeRecognizer.acceptWaveForm(chunk, length)
                val hypothesis = if (finalized) activeRecognizer.resultText() else ""
                if (hypothesis.isNotBlank()) text = merge(text, hypothesis)
                if (finalized && hypothesis.isNotBlank() && now >= minUntil) lastEndpointAt = now
                partial = activeRecognizer.partialText()
                // En toma larga se muestra lo acumulado para no perder frases
                // anteriores tras una pausa.
                val live = if (mode == RecordingMode.LongForm) merge(text, partial) else partial
                emit(SpeechCaptureUpdate(rmsDb = rmsDb, partialText = live))
            }

            while (!readFailed && !graceDone && nanoTime() < deadline) {
                currentCoroutineContext().ensureActive()
                if (shouldStop()) {
                    stopRequested = true
                    break
                }
                val now = nanoTime()
                val endpointAt = lastEndpointAt
                if (endpointAt != null && now - endpointAt >= effectiveGrace) {
                    graceDone = true
                } else {
                    val read = source.read(buffer)
                    if (read < 0) {
                        readFailed = true
                    } else if (read > 0) {
                        preRoll.offer(buffer, read) { chunk, length -> process(chunk, length, now) }
                    }
                }
            }
            if (stopRequested) {
                // Parada manual: se siguen leyendo frames reales del búfer
                // antes del finalResult para no amputar la última sílaba.
                val until = nanoTime() + FINAL_DRAIN_NANOS
                while (nanoTime() < until) {
                    val drainNow = nanoTime()
                    val read = source.read(buffer)
                    if (read <= 0) break
                    preRoll.offer(buffer, read) { chunk, length -> process(chunk, length, drainNow) }
                }
                // Bloque final de silencio PCM: fuerza a Vosk a vaciar su
                // ventana acústica interna antes de pedir el resultado.
                flushSilence(activeRecognizer)
            }
            preRoll.drain { chunk, length -> process(chunk, length, nanoTime()) }
            text = merge(text, partial.ifBlank { activeRecognizer.finalText() })
            emit(SpeechCaptureUpdate(rmsDb = rmsDb, partialText = partial, finalText = text))
            return text
        } finally {
            runCatching { source.release() }
            runCatching { recognizer?.close() }
        }
    }

    /** Alimenta [SILENCE_FLUSH_CHUNKS] fragmentos de silencio PCM al recognizer. */
    private fun flushSilence(recognizer: StreamRecognizer) {
        val silence = ByteArray(STREAM_CHUNK_BYTES)
        repeat(SILENCE_FLUSH_CHUNKS) {
            recognizer.acceptWaveForm(silence, silence.size)
        }
    }

    /**
     * Concatena enunciados sucesivos sin duplicar el que ya termina igual:
     * el `finalResult` de Vosk repite el último enunciado reconocido.
     */
    private fun merge(
        previous: String,
        next: String,
    ): String =
        when {
            next.isBlank() -> previous
            previous.endsWith(next) -> previous
            else -> if (previous.isBlank()) next else "$previous $next"
        }

    /** RMS en dBFS sobre PCM 16-bit little-endian, sin asignaciones al heap. */
    private fun rmsDbOf(
        buffer: ByteArray,
        length: Int,
    ): Float {
        var sum = 0L
        var index = 0
        while (index + 1 < length) {
            val sample = (buffer[index].toInt() and 0xFF) or (buffer[index + 1].toInt() shl 8)
            sum += sample.toLong() * sample
            index += 2
        }
        val samples = length / 2
        if (samples == 0) return SILENCE_DB
        val rms = sqrt(sum.toDouble() / samples)
        if (rms <= 0.0) return SILENCE_DB
        val db = DBFS_FACTOR * log10(rms / PCM_FULL_SCALE)
        return max(SILENCE_DB, db.toFloat())
    }

    internal companion object {
        /** Piso de silencio del visualizador (dBFS). */
        const val SILENCE_DB = -60f

        /** Lectura de 1600 bytes ≈ 50 ms a 16 kHz mono 16-bit. */
        const val STREAM_CHUNK_BYTES = 1600

        /** Tope absoluto de captura de frase: 10 s. */
        const val DEFAULT_MAX_CAPTURE_NANOS = 10_000_000_000L

        /** Tope de seguridad de la toma larga: 3 minutos (ADR-070). */
        const val LONG_FORM_MAX_CAPTURE_NANOS = 180_000_000_000L

        /** Un endpoint con texto antes de esto es prematuro y no corta. */
        const val DEFAULT_MIN_CAPTURE_NANOS = 1_500_000_000L

        /** Escucha extra tras un enunciado para capturar su continuación. */
        const val DEFAULT_ENDPOINT_GRACE_NANOS = 1_200_000_000L

        /** Drenado del búfer tras una parada manual antes del finalResult. */
        const val FINAL_DRAIN_NANOS = 450_000_000L

        /** 250 ms de silencio (5 fragmentos de 50 ms) para vaciar la ventana de Vosk. */
        const val SILENCE_FLUSH_CHUNKS = 5

        /** Pre-captura circular: 8 chunks de 50 ms = 400 ms de ataque inicial. */
        const val PRE_ROLL_CHUNKS = 8
        private const val DBFS_FACTOR = 20.0
        private const val PCM_FULL_SCALE = 32768.0
    }
}
