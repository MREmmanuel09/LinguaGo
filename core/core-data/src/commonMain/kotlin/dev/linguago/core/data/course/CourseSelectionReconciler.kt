package dev.linguago.core.data.course

/**
 * Selección efectiva tras cruzar la preferencia persistida con el contenido
 * instalado (ADR-083): [courseId] es la elección resultante y [changed]
 * indica si debe volver a persistirse.
 */
public data class CourseSelection(
    public val courseId: String?,
    public val changed: Boolean,
)

/**
 * Regla pura de reconciliación del curso activo (ADR-083). El catálogo llega
 * en el orden estable de `AssetReader.listCourseIds()` (alfabético), de modo
 * que el reemplazo por defecto es determinista.
 *
 * - Si el id seleccionado está disponible, se conserva (el orden no importa).
 * - Si no está y hay cursos, se elige el primero disponible.
 * - Si no hay cursos, se limpia la selección.
 * - Un id nulo se respeta: la app abre onboarding y el usuario elige.
 */
public object CourseSelectionReconciler {
    /** Cruza [selectedCourseId] con [availableCourseIds] sin tocar el almacenamiento. */
    public fun reconcile(
        selectedCourseId: String?,
        availableCourseIds: List<String>,
    ): CourseSelection {
        if (selectedCourseId != null && selectedCourseId in availableCourseIds) {
            return CourseSelection(courseId = selectedCourseId, changed = false)
        }
        if (selectedCourseId == null) {
            return CourseSelection(courseId = null, changed = false)
        }
        val replacement = availableCourseIds.firstOrNull()
        return CourseSelection(courseId = replacement, changed = true)
    }
}
