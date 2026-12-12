package dev.linguago.core.domain.coursepack

import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.Result
import dev.linguago.core.domain.glossary.LessonGlossary
import dev.linguago.core.domain.model.CefrLevel
import dev.linguago.core.domain.model.GlossaryEntry
import dev.linguago.core.domain.model.Unit
import dev.linguago.core.domain.reading.GuidedReadingExercise
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Manifiesto de un paquete temático de curso: agrupa unidades de contenido y
 * un glosario propio para activarlos de forma modular sin tocar el curso
 * general ni su progreso. El contrato JSON es el mismo que el de
 * `levels[].units[]` de `course.json`, más los campos de identidad del paquete.
 */
@Serializable
public data class CoursePackManifest(
    /** Versión del esquema del manifiesto; la única soportada hoy es 1. */
    public val schemaVersion: Int = 1,
    /** Identidad estable del paquete (`snake_case`, p. ej. `pack_it_support_networking`). */
    public val packId: String,
    /** Curso al que pertenece el paquete (`snake_case`/`kebab-case`, p. ej. `it_support_networking_b1`). */
    public val courseId: String,
    /** Título visible del paquete. */
    public val title: String,
    /** Nivel CEFR declarado para el paquete completo. */
    public val level: CefrLevel,
    /** Versión del contenido; al importar solo se acepta igual o superior a la instalada. */
    public val version: Int,
    /** Unidades temáticas con el mismo formato que las de `course.json`. */
    public val units: List<Unit> = emptyList(),
    /** Glosario propio del paquete, expuesto cuando el paquete está activo. */
    public val glossaryEntries: List<GlossaryEntry> = emptyList(),
)

/**
 * Contrato de acceso a los paquetes de curso instalados (embebidos en assets e
 * importados por el usuario). Las implementaciones viven en `core-data`; la UI
 * solo consume [Result] y nunca excepciones (I7).
 */
public interface CoursePackRepository {
    /** Ids de los paquetes activos, persistidos en preferencias. */
    public fun observeActivePackIds(): Flow<Set<String>>

    /** Paquetes disponibles: embebidos más importados, ordenados por `packId`. */
    public suspend fun listInstalledPacks(): Result<List<CoursePackManifest>>

    /**
     * Valida e importa un manifiesto desde JSON. Reemplaza el paquete si la
     * versión es igual o mayor y rechaza versiones anteriores a la instalada.
     */
    public suspend fun importPack(jsonText: String): Result<CoursePackManifest>

    /** Persiste los `packId` activos; un conjunto vacío desactiva el glosario extra. */
    public suspend fun setActivePacks(packIds: Set<String>): Result<kotlin.Unit>

    /** Lecturas guiadas empaquetadas (`assets/readings/guided_readings.json`). */
    public suspend fun guidedReadings(): Result<List<GuidedReadingExercise>>

    /** Glosario fusionado de los paquetes activos (término normalizado → traducciones). */
    public suspend fun activeGlossary(): Result<Map<String, List<String>>>
}

/**
 * Validación estricta de un [CoursePackManifest] antes de usarlo o escribirlo.
 * Cualquier incumplimiento se comunica como [LinguaError.InvalidContent] para
 * que la capa superior muestre un error de contenido y no una excepción.
 */
public object CoursePackValidator {
    /** Versión de esquema que entiende esta app. */
    public const val SUPPORTED_SCHEMA_VERSION: Int = 1

    /** Formato de `packId`: minúsculas `snake_case` con al menos dos segmentos. */
    public val PACK_ID_PATTERN: Regex = Regex("^[a-z][a-z0-9]*(?:_[a-z0-9]+)+$")

    /** Formato de `courseId`: minúsculas con separadores `_` o `-` y al menos dos segmentos. */
    public val COURSE_ID_PATTERN: Regex = Regex("^[a-z][a-z0-9]*(?:[-_][a-z0-9]+)+$")

    /** Valida identidad, esquema, unidades y glosario; devuelve el manifiesto si es válido. */
    public fun validate(manifest: CoursePackManifest): Result<CoursePackManifest> {
        if (manifest.schemaVersion != SUPPORTED_SCHEMA_VERSION) return invalid()
        if (!PACK_ID_PATTERN.matches(manifest.packId)) return invalid()
        if (!COURSE_ID_PATTERN.matches(manifest.courseId)) return invalid()
        if (manifest.title.isBlank()) return invalid()
        if (manifest.version < 1) return invalid()
        if (manifest.units.any { unit -> unit.id.value.isBlank() }) return invalid()
        if (manifest.units
                .map { unit -> unit.id }
                .distinct()
                .size != manifest.units.size
        ) {
            return invalid()
        }
        for (entry in manifest.glossaryEntries) {
            if (entry.term.isBlank()) return invalid()
            if (entry.translations.isEmpty() || entry.translations.any { translation -> translation.isBlank() }) {
                return invalid()
            }
        }
        return Result.success(manifest)
    }

    private fun invalid(): Result<Nothing> = Result.error(LinguaError.InvalidContent)
}

/**
 * Decodificación JSON de los paquetes de curso. Los errores de formato o de
 * validación se devuelven como [Result], nunca como excepción (I7).
 */
public object CoursePackJson {
    /** JSON estricto: claves desconocidas o tipos incorrectos fallan ruidoso. */
    public val json: Json = Json

    /** Ruta del índice de paquetes embebidos dentro de los assets. */
    public const val PACKS_INDEX_PATH: String = "packs/index.json"

    /** Nombre de archivo admitido para un paquete: sin rutas ni separadores. */
    public val PACK_FILE_NAME_PATTERN: Regex = Regex("^[A-Za-z0-9][A-Za-z0-9._-]*\\.json$")

    /** Decodifica y valida un manifiesto; [LinguaError.InvalidContent] si no cumple el contrato. */
    public fun parseManifest(text: String): Result<CoursePackManifest> =
        try {
            CoursePackValidator.validate(json.decodeFromString(CoursePackManifest.serializer(), text))
        } catch (error: SerializationException) {
            invalid()
        } catch (error: IllegalArgumentException) {
            invalid()
        }

    /** Decodifica el índice de assets (`["pack_x.json", ...]`) y valida cada nombre. */
    public fun parseIndex(text: String): Result<List<String>> =
        try {
            val names = json.decodeFromString<List<String>>(text)
            val invalidName = names.firstOrNull { name -> !PACK_FILE_NAME_PATTERN.matches(name) }
            if (invalidName == null) Result.success(names.distinct()) else invalid()
        } catch (error: SerializationException) {
            invalid()
        } catch (error: IllegalArgumentException) {
            invalid()
        }

    private fun invalid(): Result<Nothing> = Result.error(LinguaError.InvalidContent)
}

/**
 * Fusión de los glosarios de varios paquetes en un único mapa compatible con
 * el lookup de [LessonGlossary] (clave normalizada, traducciones sin duplicados
 * y conservando el orden de aparición).
 */
public object CoursePackGlossary {
    /** Fusiona `glossaryEntries` de [packs] en un mapa término normalizado → traducciones. */
    public fun merge(packs: List<CoursePackManifest>): Map<String, List<String>> {
        val merged = LinkedHashMap<String, MutableList<String>>()
        packs.forEach { pack ->
            pack.glossaryEntries.forEach { entry ->
                val key = LessonGlossary.normalize(entry.term)
                if (key.isNotEmpty()) {
                    val translations = merged.getOrPut(key) { mutableListOf() }
                    entry.translations.forEach { translation ->
                        val value = translation.trim()
                        if (value.isNotEmpty() && translations.none { it.equals(value, ignoreCase = true) }) {
                            translations += value
                        }
                    }
                }
            }
        }
        return merged.mapValues { (_, translations) -> translations.toList() }
    }
}
