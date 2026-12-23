package dev.linguago.core.audio

import dev.linguago.core.domain.model.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato TTS (ADR-003, RFC §4). Toda implementación (Piper/sherpa-onnx,
 * Kokoro, Supertonic o el TTS del sistema como fallback accesible) se
 * adapta a esta interfaz; la app no conoce el motor concreto (I1: offline,
 * la voz no depende de red).
 */
interface TtsEngine {
    /** Indica si el motor está listo para el idioma (consulta en memoria, ADR-020). */
    fun isReadyFor(language: Language): Boolean

    /** Disponibilidad en cuatro estados para la UI (Idle/Loading/Ready/Error). */
    fun readinessFor(language: Language): StateFlow<EngineReadiness>

    /** Pre-calienta el motor en `Dispatchers.IO` (idempotente y concurrente). */
    suspend fun warmUp(language: Language)

    /** Sintetiza y reproduce [text] en [language] a [speed] (1.0 normal, 0.75 lento, 0.50 muy lento). */
    suspend fun speak(
        text: String,
        language: Language,
        speed: Float = 1.0f,
    )

    /**
     * Pronuncia una sola palabra o frase corta del glosario ([request]), sin
     * exigir que la frase completa esté en `phonemes.bin`. La implementación
     * por defecto delega en [speak]; Piper la especializa (fonemas o lexicón
     * directo) y el sistema la hereda tal cual. Japonés cae hoy al sistema.
     */
    suspend fun speakWord(request: WordPronunciationRequest) {
        speak(request.text, request.language, request.speed)
    }

    /** Corta la reproducción en curso (antes de abrir el micrófono, ADR-070). */
    fun stop() {}
}

/**
 * Contrato STT (ADR-003, RFC §4). Implementaciones: Vosk Small (default),
 * Vosk Large (premium descargable), Whisper (alternativa).
 */
interface SttEngine {
    /** Indica si el motor está listo para el idioma (consulta en memoria, ADR-020). */
    fun isReadyFor(language: Language): Boolean

    /** Disponibilidad en cuatro estados para la UI (Idle/Loading/Ready/Error). */
    fun readinessFor(language: Language): StateFlow<EngineReadiness>

    /** Pre-calienta el motor en `Dispatchers.IO` (idempotente y concurrente). */
    suspend fun warmUp(language: Language)

    /**
     * Pide cerrar la captura en curso conservando el audio pendiente; `true`
     * si la implementación lo atenderá (así el llamador no cancela el job).
     */
    fun requestStop(): Boolean = false

    /**
     * Captura en vivo (ADR-020): emite energía RMS cada ~50 ms y los
     * parciales de Vosk; la última emisión trae el texto final. El flujo
     * cierra micrófono y recognizer al completarse o cancelarse.
     *
     * [hints] son frases esperadas (p. ej. la frase a repetir): el motor
     * Android las usa como gramática para sesgar la decodificación. Un motor
     * que no soporte sesgo las ignora.
     */
    fun observeTranscription(
        language: Language,
        hints: List<String> = emptyList(),
        mode: RecordingMode = RecordingMode.ShortPhrase,
    ): Flow<SpeechCaptureUpdate>

    /**
     * Reconoce el habla del usuario y devuelve la transcripción.
     * [hints] sesga el reconocimiento hacia las frases esperadas.
     */
    suspend fun transcribe(
        language: Language,
        hints: List<String> = emptyList(),
    ): TranscriptionResult
}

/** Resultado de una transcripción (normalización de acentos incluida). */
data class TranscriptionResult(
    val text: String,
    val confidence: Float,
)
