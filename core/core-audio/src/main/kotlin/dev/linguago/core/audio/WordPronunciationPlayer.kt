package dev.linguago.core.audio

import dev.linguago.core.domain.model.Language
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import javax.inject.Inject

/**
 * Petición de pronunciación de una sola entrada léxica (glosario de sonidos):
 * una palabra o frase corta, offline, sin depender de que la frase completa
 * esté en `phonemes.bin`.
 *
 * Cadena de fallback: [DefaultWordPronunciationPlayer] intenta primero el clip
 * offline de [pronunciationKey]; si no lo hay, [DefaultTtsEngine] usa Piper si
 * la voz está lista (fonemas precalculados o, para la palabra suelta,
 * directamente el `lexicon.txt`) y si no el TTS del sistema. Japonés hoy no
 * tiene voz Piper instalada: siempre cae al sistema salvo que exista clip.
 *
 * @property pronunciationKey clave del clip offline (`en/hello`); si hay un
 * clip verificado para ella se reproduce en lugar del TTS.
 */
public data class WordPronunciationRequest(
    public val language: Language,
    public val text: String,
    public val pronunciationKey: String? = null,
    public val speed: Float = 1.0f,
)

/**
 * Reproductor del glosario de sonidos: pronuncia una entrada léxica por vez.
 * Al reproducir otra entrada se corta la anterior; devuelve `false` si el
 * motor lanza al pronunciar (la cancelación del llamador se propaga).
 */
public interface WordPronunciationPlayer {
    /** Pronuncia [request] serializando con la reproducción en curso; `true` si no hubo error. */
    public suspend fun play(request: WordPronunciationRequest): Boolean

    /** Corta la reproducción en curso, si la hay. */
    public fun stop()
}

/**
 * Serializa el glosario con un [Mutex]: cada [play] corta la reproducción
 * previa (clip y TTS) antes de pronunciar la suya, de modo que nunca suenan
 * dos entradas a la vez.
 *
 * Cadena de reproducción:
 * 1. Si [WordPronunciationRequest.pronunciationKey] existe y
 *    [PronunciationClipLibrary] entrega un clip verificado, lo reproduce
 *    [ClipPlayer] (audio offline, sin motor de voz).
 * 2. Si no hay clip, el hash no coincide o la reproducción del clip lanza,
 *    delega en [TtsEngine.speakWord]: Piper (fonemas precalculados o lexicón
 *    directo) y, si la voz no está lista, el TTS del sistema.
 */
public class DefaultWordPronunciationPlayer
    @Inject
    constructor(
        private val tts: TtsEngine,
        private val clips: PronunciationClipLibrary,
        private val clipPlayer: ClipPlayer,
    ) : WordPronunciationPlayer {
        private val mutex = Mutex()

        @Volatile
        private var playing: Boolean = false

        override suspend fun play(request: WordPronunciationRequest): Boolean {
            // Corte previo fuera del Mutex: esperando el lock no se podría
            // interrumpir a la reproducción en curso hasta que terminara sola.
            if (playing) {
                stopActive()
            }
            return mutex.withLock {
                if (playing) {
                    stopActive()
                }
                playing = true
                try {
                    val clip = clipOrNull(request)
                    if (clip != null && playClip(clip)) {
                        true
                    } else {
                        tts.speakWord(request)
                        true
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    false
                } finally {
                    playing = false
                }
            }
        }

        override fun stop() {
            stopActive()
        }

        private fun stopActive() {
            tts.stop()
            clipPlayer.stop()
        }

        /** Clip verificado para la petición; un fallo de la fuente equivale a «sin clip». */
        private suspend fun clipOrNull(request: WordPronunciationRequest): File? {
            val key = request.pronunciationKey ?: return null
            return try {
                clips.clipFor(key)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                null
            }
        }

        /** `true` si el clip sonó completo; `false` para caer al TTS si el reproductor lanza. */
        private suspend fun playClip(clip: File): Boolean =
            try {
                clipPlayer.play(clip)
                true
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                false
            }
    }
