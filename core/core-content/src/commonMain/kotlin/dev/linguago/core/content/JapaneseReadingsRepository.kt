package dev.linguago.core.content

import dev.linguago.core.common.DispatcherProvider
import dev.linguago.core.common.Inject
import dev.linguago.core.common.Result
import dev.linguago.core.common.Singleton
import dev.linguago.core.domain.lexicon.JapaneseReadings
import dev.linguago.core.domain.lexicon.JapaneseReadingsJson
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Lecturas japonesas anotadas de un curso (I1: offline-first, empaquetadas
 * como asset).
 *
 * La lección pide las lecturas por `courseId` y degrada a la ruta ávida si no
 * hay asset o no se puede decodificar; por eso la API devuelve `null` en vez
 * de un error: la ausencia de lecturas no invalida la lección.
 */
public interface JapaneseReadingsRepository {
    /** Lecturas del curso [courseId], o `null` si no hay asset válido. */
    public suspend fun readingsFor(courseId: String): JapaneseReadings?
}

/**
 * Implementación sobre los assets empaquetados: lee
 * `lexicon/<courseId>-readings.json` con [JapaneseReadingsJson] y cachea en
 * memoria el resultado por curso para no releer el asset en cada lección.
 */
@Singleton
public class AssetJapaneseReadingsRepository
    @Inject
    constructor(
        private val assets: AssetReader,
        private val dispatchers: DispatcherProvider,
    ) : JapaneseReadingsRepository {
        private val mutex = Mutex()
        private val cache = mutableMapOf<String, JapaneseReadings>()

        override suspend fun readingsFor(courseId: String): JapaneseReadings? =
            mutex.withLock {
                val cached = cache[courseId]
                if (cached != null) {
                    cached
                } else {
                    val loaded = withContext(dispatchers.io) { load(courseId) }
                    if (loaded != null) cache[courseId] = loaded
                    loaded
                }
            }

        /** Asset de lecturas de [courseId]; `null` si falta o no decodifica. */
        private fun load(courseId: String): JapaneseReadings? {
            val raw = assets.readText("$LEXICON_ROOT/$courseId$READINGS_SUFFIX.json") ?: return null
            return when (val parsed = JapaneseReadingsJson.parse(raw)) {
                is Result.Success -> parsed.value
                is Result.Error -> null
            }
        }

        private companion object {
            private const val LEXICON_ROOT = "lexicon"
            private const val READINGS_SUFFIX = "-readings"
        }
    }
