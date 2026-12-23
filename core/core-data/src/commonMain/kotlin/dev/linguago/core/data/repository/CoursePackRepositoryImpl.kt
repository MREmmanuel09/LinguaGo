package dev.linguago.core.data.repository

import dev.linguago.core.common.DispatcherProvider
import dev.linguago.core.common.Inject
import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.Result
import dev.linguago.core.common.Singleton
import dev.linguago.core.common.flatMap
import dev.linguago.core.common.map
import dev.linguago.core.domain.coursepack.CoursePackGlossary
import dev.linguago.core.domain.coursepack.CoursePackJson
import dev.linguago.core.domain.coursepack.CoursePackManifest
import dev.linguago.core.domain.coursepack.CoursePackRepository
import dev.linguago.core.domain.reading.GuidedReadingExercise
import dev.linguago.core.domain.reading.GuidedReadingParser
import dev.linguago.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Puerto de lectura de los paquetes embebidos. En Android se satisface con
 * `AssetReader::readText` de `core-content`: el índice `packs/index.json`
 * enumera los manifiestos disponibles bajo `assets/packs/`, así no hace falta
 * listar directorios de assets. `packs/` y `readings/` son recursos globales de
 * la app (`app/src/main/assets`), no del curso, para que todos los flavors
 * conserven los paquetes y lecturas guiadas (ADR-083).
 */
public fun interface CoursePackAssetSource {
    /** Texto del asset en [path], o `null` si no existe. */
    public fun readText(path: String): String?
}

/**
 * Puerto de almacenamiento de los paquetes importados. En Android se resuelve
 * sobre `filesDir/course_packs` con `@ApplicationContext`; los tests usan una
 * implementación en memoria.
 */
public interface CoursePackFileStore {
    /** Nombres de archivo instalados (sin rutas). */
    public fun listPackFiles(): List<String>

    /** Contenido del paquete [fileName], o `null` si no existe. */
    public fun readPackFile(fileName: String): String?

    /** Escribe (reemplaza) el paquete [fileName]; `false` si falla el IO. */
    public fun writePackFile(
        fileName: String,
        content: String,
    ): Boolean
}

/**
 * Repositorio de paquetes temáticos: descubre los embebidos en assets y los
 * importados en almacenamiento privado, valida cada manifiesto y expone el
 * glosario fusionado de los paquetes activos. Los errores cruzan la frontera
 * como [Result]/[LinguaError] (I7) y nunca toca el curso general ni su
 * progreso (I4).
 */
@Singleton
public class CoursePackRepositoryImpl
    @Inject
    constructor(
        private val assets: CoursePackAssetSource,
        private val files: CoursePackFileStore,
        private val settings: SettingsRepository,
        private val dispatchers: DispatcherProvider,
    ) : CoursePackRepository {
        override fun observeActivePackIds(): Flow<Set<String>> = settings.activeCoursePackIds

        override suspend fun listInstalledPacks(): Result<List<CoursePackManifest>> =
            withContext(dispatchers.io) {
                loadEmbeddedPacks().flatMap { embedded ->
                    loadImportedPacks().map { imported -> mergeByPackId(embedded, imported) }
                }
            }

        override suspend fun importPack(jsonText: String): Result<CoursePackManifest> =
            withContext(dispatchers.io) {
                CoursePackJson.parseManifest(jsonText).flatMap { manifest ->
                    val fileName = packFileName(manifest.packId)
                    val installed = readInstalledPack(fileName)
                    when {
                        installed != null && manifest.version < installed.version ->
                            Result.error(LinguaError.InvalidContent)
                        files.writePackFile(fileName, jsonText) -> Result.success(manifest)
                        else -> Result.error(LinguaError.Unknown)
                    }
                }
            }

        override suspend fun guidedReadings(): Result<List<GuidedReadingExercise>> =
            withContext(dispatchers.io) {
                val raw =
                    assets.readText(GUIDED_READINGS_PATH)
                        ?: return@withContext Result.success(emptyList())
                when (val parsed = GuidedReadingParser.parse(raw)) {
                    is GuidedReadingParser.ParseResult.Success -> Result.success(parsed.readings)
                    is GuidedReadingParser.ParseResult.Failure -> Result.error(LinguaError.InvalidContent)
                }
            }

        override suspend fun setActivePacks(packIds: Set<String>): Result<kotlin.Unit> {
            settings.updateActiveCoursePackIds(packIds.filter { packId -> packId.isNotBlank() }.toSet())
            return Result.success(kotlin.Unit)
        }

        override suspend fun activeGlossary(): Result<Map<String, List<String>>> =
            listInstalledPacks().map { packs ->
                val activeIds = settings.activeCoursePackIds.first()
                CoursePackGlossary.merge(packs.filter { pack -> pack.packId in activeIds })
            }

        private fun loadEmbeddedPacks(): Result<List<CoursePackManifest>> {
            val index = assets.readText(CoursePackJson.PACKS_INDEX_PATH) ?: return Result.success(emptyList())
            return CoursePackJson.parseIndex(index).flatMap { fileNames ->
                val manifests = mutableListOf<CoursePackManifest>()
                for (fileName in fileNames) {
                    val text =
                        assets.readText("$PACKS_DIR/$fileName")
                            ?: return@flatMap Result.error(LinguaError.NotFound)
                    when (val parsed = CoursePackJson.parseManifest(text)) {
                        is Result.Error -> return@flatMap parsed
                        is Result.Success -> manifests += parsed.value
                    }
                }
                Result.success(manifests)
            }
        }

        private fun loadImportedPacks(): Result<List<CoursePackManifest>> {
            val manifests = mutableListOf<CoursePackManifest>()
            for (fileName in files.listPackFiles().sorted()) {
                val text = files.readPackFile(fileName) ?: return Result.error(LinguaError.NotFound)
                when (val parsed = CoursePackJson.parseManifest(text)) {
                    is Result.Error -> return parsed
                    is Result.Success -> manifests += parsed.value
                }
            }
            return Result.success(manifests)
        }

        private fun readInstalledPack(fileName: String): CoursePackManifest? =
            files.readPackFile(fileName)?.let { stored ->
                when (val parsed = CoursePackJson.parseManifest(stored)) {
                    is Result.Success -> parsed.value
                    is Result.Error -> null
                }
            }

        private fun mergeByPackId(
            embedded: List<CoursePackManifest>,
            imported: List<CoursePackManifest>,
        ): List<CoursePackManifest> {
            val merged = LinkedHashMap<String, CoursePackManifest>()
            embedded.forEach { pack -> merged[pack.packId] = pack }
            // Ante el mismo packId gana la versión mayor; en empate, el importado.
            imported.forEach { pack ->
                val current = merged[pack.packId]
                if (current == null || pack.version >= current.version) merged[pack.packId] = pack
            }
            return merged.values.sortedBy { pack -> pack.packId }
        }

        private fun packFileName(packId: String): String = "$packId$PACK_EXTENSION"

        private companion object {
            private const val GUIDED_READINGS_PATH = "readings/guided_readings.json"
            const val PACKS_DIR = "packs"
            const val PACK_EXTENSION = ".json"
        }
    }
