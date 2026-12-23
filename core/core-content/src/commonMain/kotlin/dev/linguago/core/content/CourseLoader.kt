package dev.linguago.core.content

import dev.linguago.core.common.DispatcherProvider
import dev.linguago.core.common.Inject
import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.Result
import dev.linguago.core.common.Singleton
import dev.linguago.core.domain.model.Course
import dev.linguago.core.domain.model.CourseId
import dev.linguago.core.domain.model.CourseSummary
import kotlinx.coroutines.withContext

/**
 * Acceso físico a los assets de cursos (I1: offline-first — todo el
 * contenido vive empaquetado en la app). Delega en [AssetReader] la
 * resolución del directorio `courses/<courseId>/` y la lectura del JSON; la
 * primera lectura es IO y las siguientes son de memoria. Los errores cruzan
 * capas como [Result]/[LinguaError], no como excepciones (I7), y el contenido
 * defectuoso se detecta en la carga (InvalidContent), nunca durante la sesión
 * del usuario (I4).
 */
@Singleton
public class CourseLoader
    @Inject
    constructor(
        private val assets: AssetReader,
        private val dispatchers: DispatcherProvider,
    ) {
        @Volatile
        private var cachedManifests: Map<String, CourseSummary>? = null

        private val courseCache = mutableMapOf<String, Result<Course>>()

        /**
         * Manifests ligeros de todos los cursos empaquetados (orden estable).
         * Un directorio sin manifest legible o con id incoherente se omite
         * (ADR-083): una variante mal empaquetada no oculta los cursos
         * válidos. Si no queda ninguno, devuelve [LinguaError.NotFound].
         */
        public suspend fun listManifests(): Result<Map<String, CourseSummary>> {
            cachedManifests?.let { manifests -> return Result.success(manifests) }
            return withContext(dispatchers.io) {
                val dirs = assets.listCourseIds()
                val manifests = LinkedHashMap<String, CourseSummary>()
                for (dir in dirs) {
                    val text = assets.readText(manifestPath(dir))
                    val manifest = text?.let { raw -> CourseJson.parseManifest(raw) }
                    if (manifest != null && manifest.id.value == dir) {
                        manifests[dir] = manifest
                    }
                }
                if (manifests.isEmpty()) {
                    return@withContext Result.error(LinguaError.NotFound)
                }
                val snapshot = manifests.toMap()
                cachedManifests = snapshot
                Result.success(snapshot)
            }
        }

        /** Manifest de un curso concreto. */
        public suspend fun loadManifest(courseId: String): Result<CourseSummary> =
            when (val manifests = listManifests()) {
                is Result.Error -> manifests
                is Result.Success ->
                    when (val manifest = manifests.value[courseId]) {
                        null -> Result.error(LinguaError.NotFound)
                        else -> Result.success(manifest)
                    }
            }

        /** Curso completo decodificado, validado y cacheado por courseId. */
        public suspend fun loadCourse(courseId: CourseId): Result<Course> {
            courseCache[courseId.value]?.let { cached -> return cached }
            return withContext(dispatchers.io) {
                val text = assets.readText(coursePath(courseId.value)) ?: return@withContext Result.error(LinguaError.NotFound)
                val parsed = CourseJson.parseCourse(text)
                val verified =
                    when {
                        parsed == null -> Result.error(LinguaError.InvalidContent)
                        parsed.id != courseId -> Result.error(LinguaError.InvalidContent)
                        else ->
                            when (CourseValidator.validate(parsed)) {
                                is CourseValidation.Invalid -> Result.error(LinguaError.InvalidContent)
                                CourseValidation.Valid -> Result.success(parsed)
                            }
                    }
                courseCache[courseId.value] = verified
                verified
            }
        }

        private fun manifestPath(courseId: String): String = "$COURSE_ROOT/$courseId/$MANIFEST_FILE"

        private fun coursePath(courseId: String): String = "$COURSE_ROOT/$courseId/$COURSE_FILE"

        public companion object {
            private const val COURSE_ROOT = "courses"

            private const val MANIFEST_FILE = "manifest.json"

            private const val COURSE_FILE = "course.json"
        }
    }
