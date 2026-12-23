package dev.linguago.core.data.course

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Reglas de reconciliación del curso activo (ADR-083). */
class CourseSelectionReconcilerTest {
    @Test
    fun `un id disponible se conserva aunque cambie el orden`() {
        val selection =
            CourseSelectionReconciler.reconcile(
                selectedCourseId = "es-pt",
                availableCourseIds = listOf("es-en", "es-fr", "es-pt"),
            )

        assertEquals("es-pt", selection.courseId)
        assertFalse(selection.changed)
    }

    @Test
    fun `un id ausente se reemplaza por el primero disponible`() {
        val selection =
            CourseSelectionReconciler.reconcile(
                selectedCourseId = "es-ja",
                availableCourseIds = listOf("es-en", "es-pt"),
            )

        assertEquals("es-en", selection.courseId)
        assertTrue(selection.changed)
    }

    @Test
    fun `sin cursos se limpia la selección`() {
        val selection =
            CourseSelectionReconciler.reconcile(
                selectedCourseId = "es-ja",
                availableCourseIds = emptyList(),
            )

        assertNull(selection.courseId)
        assertTrue(selection.changed)
    }

    @Test
    fun `sin cursos ni selección no hay nada que persistir`() {
        val selection =
            CourseSelectionReconciler.reconcile(
                selectedCourseId = null,
                availableCourseIds = emptyList(),
            )

        assertNull(selection.courseId)
        assertFalse(selection.changed)
    }

    @Test
    fun `sin selección se respeta el onboarding aunque haya cursos`() {
        val selection =
            CourseSelectionReconciler.reconcile(
                selectedCourseId = null,
                availableCourseIds = listOf("es-en"),
            )

        assertNull(selection.courseId)
        assertFalse(selection.changed)
    }

    @Test
    fun `el reemplazo depende del orden recibido`() {
        val selection =
            CourseSelectionReconciler.reconcile(
                selectedCourseId = "es-ja",
                availableCourseIds = listOf("es-fr", "es-en"),
            )

        assertEquals("es-fr", selection.courseId)
        assertTrue(selection.changed)
    }
}
