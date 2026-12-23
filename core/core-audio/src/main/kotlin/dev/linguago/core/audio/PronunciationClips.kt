package dev.linguago.core.audio

import android.content.Context
import android.media.MediaPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.linguago.core.common.DispatcherProvider
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Clip de pronunciación offline declarado en `pronunciations/manifest.json`:
 * [key] es la clave léxica (`en/hello`), [assetPath] la ruta del asset y
 * [sha256] el hash con el que se verifica antes de reproducirlo (ADR-006).
 */
public data class PronunciationClip(
    public val key: String,
    public val assetPath: String,
    public val sha256: String,
)

/**
 * Fuente de clips de pronunciación por clave léxica. La implementación real
 * ([AssetPronunciationClipLibrary]) copia el asset a caché y lo verifica;
 * `null` significa «sin clip» y el reproductor cae al TTS.
 */
public interface PronunciationClipLibrary {
    /** Clip verificado para [key], o `null` si no existe, no hay manifiesto o el hash no coincide. */
    public suspend fun clipFor(key: String): File?
}

/**
 * Contrato mínimo de reproducción de un clip local. [play] suspende hasta que
 * el clip termina o hasta que [stop] lo corta (que la suspensión retorne, no
 * que lance): así el reproductor del glosario puede reutilizar su Mutex.
 */
public interface ClipPlayer {
    /** Reproduce [file] hasta el final; lanza si el reproductor no puede. */
    public suspend fun play(file: File)

    /** Corta y libera la reproducción activa, si la hay. */
    public fun stop()
}

/**
 * Parser del manifiesto de clips (`pronunciations/manifest.json`):
 * `{"version":1,"clips":[{"key":"en/hello","asset":"...","sha256":"..."}]}`.
 *
 * Tolera JSON inválido, versión desconocida o entradas incompletas
 * devolviendo lista vacía (o sin esas entradas): un manifiesto roto solo
 * desactiva los clips, nunca rompe la pronunciación (cae al TTS).
 */
internal fun parsePronunciationManifest(json: String): List<PronunciationClip> =
    runCatching {
        val root = JSONObject(json)
        if (root.optInt("version", MANIFEST_VERSION) != MANIFEST_VERSION) {
            emptyList()
        } else {
            val clips = root.optJSONArray("clips") ?: JSONArray()
            buildList {
                for (index in 0 until clips.length()) {
                    val clip = clips.optJSONObject(index)
                    if (clip != null) {
                        val key = clip.optString("key").trim()
                        val asset = clip.optString("asset").trim()
                        val sha256 = clip.optString("sha256").trim()
                        if (key.isNotEmpty() && asset.isNotEmpty() && sha256.isNotEmpty()) {
                            add(PronunciationClip(key = key, assetPath = asset, sha256 = sha256))
                        }
                    }
                }
            }
        }
    }.getOrDefault(emptyList())

/**
 * [PronunciationClipLibrary] sobre los assets de la app: lee el manifiesto
 * una vez, localiza la clave, copia el asset a `cacheDir/pronunciations/`
 * de forma atómica ([AtomicInstall]) y solo lo entrega si el SHA-256 del
 * archivo copiado coincide con el declarado ([ModelIntegrity]). Cachea por
 * clave para no repetir I/O; todo corre en `Dispatchers.IO`.
 */
@Singleton
public class AssetPronunciationClipLibrary
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val dispatchers: DispatcherProvider,
    ) : PronunciationClipLibrary {
        private val mutex = Mutex()
        private val cached = mutableMapOf<String, File>()
        private var manifest: List<PronunciationClip>? = null

        override suspend fun clipFor(key: String): File? =
            withContext(dispatchers.io) {
                cached[key]?.takeIf { file -> file.isFile }?.let { file -> return@withContext file }
                mutex.withLock {
                    cached[key]?.takeIf { file -> file.isFile }?.let { file -> return@withLock file }
                    val clip = manifest().firstOrNull { entry -> entry.key == key } ?: return@withLock null
                    install(clip)?.also { file -> cached[key] = file }
                }
            }

        private fun manifest(): List<PronunciationClip> = manifest ?: readManifest().also { entries -> manifest = entries }

        private fun readManifest(): List<PronunciationClip> =
            try {
                context.assets.open(MANIFEST_ASSET).use { stream ->
                    parsePronunciationManifest(stream.readBytes().decodeToString())
                }
            } catch (_: IOException) {
                emptyList()
            }

        /** Copia y publica el clip; `null` si el asset falta o el hash no coincide. */
        private fun install(clip: PronunciationClip): File? {
            val fileName = clipFileName(clip)
            val targetDir = File(File(context.cacheDir, CACHE_DIR), directoryName(clip))
            val target = File(targetDir, fileName)
            if (hashMatches(target, clip.sha256)) return target
            val installed =
                AtomicInstall.install(
                    stagingDir = File(targetDir.parentFile, "${targetDir.name}$STAGING_SUFFIX"),
                    targetDir = targetDir,
                    copy = { staging ->
                        staging.mkdirs()
                        context.assets.open(clip.assetPath).use { input ->
                            File(staging, fileName).outputStream().use { output -> input.copyTo(output) }
                        }
                    },
                    verify = { staging -> hashMatches(File(staging, fileName), clip.sha256) },
                )
            return installed?.let { dir -> File(dir, fileName) }
        }

        private fun hashMatches(
            file: File,
            expected: String,
        ): Boolean = file.isFile && ModelIntegrity.sha256Hex(file).equals(expected, ignoreCase = true)

        private fun directoryName(clip: PronunciationClip): String =
            // `<clave saneada>-<sha>`: dos claves que sanean igual (o un clip
            // actualizado) no comparten archivo cacheado.
            "${sanitize(clip.key)}-${clip.sha256.take(HASH_PREFIX).lowercase()}"

        private fun clipFileName(clip: PronunciationClip): String = sanitize(clip.assetPath.substringAfterLast('/')).ifEmpty { "clip.opus" }

        private fun sanitize(value: String): String = value.replace(UNSAFE_CHARS, "_").take(MAX_NAME)
    }

/**
 * [ClipPlayer] sobre [MediaPlayer] para los clips Opus locales. [play]
 * prepara el archivo en IO y suspende hasta el final del clip; [stop] corta y
 * libera el reproductor activo, y la suspensión retorna como una locución
 * cortada por el TTS. Las llamadas se protegen con un lock porque [stop]
 * puede venir de otro hilo que el callback de finalización.
 */
@Singleton
public class MediaPlayerClipPlayer
    @Inject
    constructor(
        private val dispatchers: DispatcherProvider,
    ) : ClipPlayer {
        private val lock = Any()
        private var active: ActiveClip? = null

        override suspend fun play(file: File) {
            stop()
            val media = MediaPlayer()
            try {
                withContext(dispatchers.io) {
                    media.setDataSource(file.absolutePath)
                    media.prepare()
                }
                suspendCancellableCoroutine { continuation ->
                    val clip = ActiveClip(media, continuation)
                    media.setOnCompletionListener { clip.finish() }
                    media.setOnErrorListener { _, what, extra ->
                        clip.finish(IllegalStateException("MediaPlayer error $what/$extra"))
                        true
                    }
                    continuation.invokeOnCancellation { release(media) }
                    synchronized(lock) { active = clip }
                    media.start()
                }
            } finally {
                synchronized(lock) {
                    if (active?.media === media) active = null
                }
                release(media)
            }
        }

        override fun stop() {
            val current = synchronized(lock) { active.also { active = null } } ?: return
            release(current.media)
            current.finish()
        }

        private fun release(media: MediaPlayer) {
            runCatching { media.stop() }
            runCatching { media.release() }
        }

        /**
         * Clip en curso: [finish] gana una sola vez (final, error o [stop]) para
         * no reanudar la suspensión dos veces.
         */
        private class ActiveClip(
            val media: MediaPlayer,
            val continuation: CancellableContinuation<Unit>,
        ) {
            private val finished = AtomicBoolean(false)

            fun finish(error: Throwable? = null) {
                if (!finished.compareAndSet(false, true)) return
                if (error == null) continuation.resume(Unit) else continuation.resumeWithException(error)
            }
        }
    }

private const val MANIFEST_ASSET: String = "pronunciations/manifest.json"
private const val MANIFEST_VERSION: Int = 1
private const val CACHE_DIR: String = "pronunciations"
private const val STAGING_SUFFIX: String = ".staging"
private const val HASH_PREFIX: Int = 16
private const val MAX_NAME: Int = 80
private val UNSAFE_CHARS: Regex = Regex("[^A-Za-z0-9._-]")
