package dev.linguago.core.content

import dev.linguago.core.common.DispatcherProvider
import dev.linguago.core.common.Inject
import dev.linguago.core.common.Result
import dev.linguago.core.common.Singleton
import dev.linguago.core.domain.lexicon.LexiconIndex
import dev.linguago.core.domain.lexicon.LexiconJson
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Léxico preciso de un curso (I1: offline-first, empaquetado como asset).
 *
 * La lección pide el índice por `courseId` y degrada al glosario legado si no
 * hay léxico o no se puede decodificar; por eso la API devuelve `null` en vez
 * de un error: la ausencia de léxico no invalida la lección.
 */
public interface LexiconRepository {
    /** Índice del curso [courseId], o `null` si no hay asset válido. */
    public suspend fun indexFor(courseId: String): LexiconIndex?
}

/**
 * Implementación sobre los assets empaquetados: lee
 * `lexicon/<courseId>.json` y, solo si no existe, el piloto
 * `lexicon/<courseId>-pilot.json`. El parseo es estricto
 * ([LexiconJson.index]) y el índice queda cacheado en memoria por curso para
 * no releer el asset en cada lección.
 */
@Singleton
public class AssetLexiconRepository
    @Inject
    constructor(
        private val assets: AssetReader,
        private val dispatchers: DispatcherProvider,
    ) : LexiconRepository {
        private val mutex = Mutex()
        private val cache = mutableMapOf<String, LexiconIndex>()

        override suspend fun indexFor(courseId: String): LexiconIndex? =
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

        /** Primer asset existente y decodificable de [courseId]; `null` si ninguno. */
        private fun load(courseId: String): LexiconIndex? {
            for (path in assetPaths(courseId)) {
                val raw = assets.readText(path) ?: continue
                return when (val parsed = LexiconJson.index(raw)) {
                    is Result.Success -> parsed.value
                    // Contrato incumplido: se degrada al glosario legado en
                    // lugar de intentar el piloto con otro contenido.
                    is Result.Error -> null
                }
            }
            return null
        }

        private fun assetPaths(courseId: String): List<String> =
            listOf(
                "$LEXICON_ROOT/$courseId.json",
                "$LEXICON_ROOT/$courseId$PILOT_SUFFIX.json",
            )

        private companion object {
            private const val LEXICON_ROOT = "lexicon"
            private const val PILOT_SUFFIX = "-pilot"
        }
    }
