package dev.linguago.core.data.course

import dev.linguago.core.common.Inject
import dev.linguago.core.common.Result
import dev.linguago.core.common.Singleton
import dev.linguago.core.domain.repository.SettingsRepository
import dev.linguago.core.domain.usecase.GetAvailableCoursesUseCase
import kotlinx.coroutines.flow.first

/**
 * Contrato de arranque que cruza el curso persistido con los cursos
 * empaquetados antes de componer la navegación (ADR-083).
 */
public interface ReconcileActiveCourseUseCase {
    /**
     * Devuelve el curso activo válido, el primero disponible como reemplazo o
     * `null` si no hay contenido instalado. Persiste el cambio solo cuando la
     * selección previa deja de ser válida; nunca toca el progreso (I4).
     */
    public suspend operator fun invoke(): String?
}

/**
 * Implementación de ADR-083 sobre [SettingsRepository] y
 * [GetAvailableCoursesUseCase]. La regla pura vive en
 * [CourseSelectionReconciler]; aquí solo se leen las fuentes y se persiste el
 * resultado.
 */
@Singleton
public class ReconcileActiveCourseUseCaseImpl
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
        private val getAvailableCoursesUseCase: GetAvailableCoursesUseCase,
    ) : ReconcileActiveCourseUseCase {
        override suspend operator fun invoke(): String? {
            val availableCourseIds =
                when (val result = getAvailableCoursesUseCase()) {
                    is Result.Success -> result.value.map { summary -> summary.id.value }
                    is Result.Error -> emptyList()
                }
            val selection =
                CourseSelectionReconciler.reconcile(
                    selectedCourseId = settingsRepository.selectedCourseId.first(),
                    availableCourseIds = availableCourseIds,
                )
            if (selection.changed) {
                settingsRepository.updateSelectedCourse(selection.courseId)
            }
            return selection.courseId
        }
    }
