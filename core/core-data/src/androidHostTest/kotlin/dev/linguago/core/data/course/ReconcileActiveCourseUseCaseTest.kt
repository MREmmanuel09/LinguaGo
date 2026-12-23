package dev.linguago.core.data.course

import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.Result
import dev.linguago.core.domain.model.CourseId
import dev.linguago.core.domain.model.CourseSummary
import dev.linguago.core.domain.model.Language
import dev.linguago.core.domain.model.ThemeMode
import dev.linguago.core.domain.repository.SettingsRepository
import dev.linguago.core.domain.usecase.GetAvailableCoursesUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Persistencia y lectura del curso activo durante el arranque (ADR-083). */
class ReconcileActiveCourseUseCaseTest {
    @Test
    fun `persiste el primer curso cuando la selección no está instalada`() =
        runTest {
            val settings = FakeSettingsRepository(selected = "es-ja")
            val useCase = ReconcileActiveCourseUseCaseImpl(settings, availableCourses("es-en", "es-pt"))

            val active = useCase()

            assertEquals("es-en", active)
            assertEquals("es-en", settings.selectedCourseId.value)
            assertEquals(1, settings.writes)
        }

    @Test
    fun `conserva la selección válida sin volver a escribirla`() =
        runTest {
            val settings = FakeSettingsRepository(selected = "es-pt")
            val useCase = ReconcileActiveCourseUseCaseImpl(settings, availableCourses("es-en", "es-pt"))

            val active = useCase()

            assertEquals("es-pt", active)
            assertEquals("es-pt", settings.selectedCourseId.value)
            assertEquals(0, settings.writes)
        }

    @Test
    fun `sin contenido limpia la selección`() =
        runTest {
            val settings = FakeSettingsRepository(selected = "es-ja")
            val useCase = ReconcileActiveCourseUseCaseImpl(settings, availableCourses())

            val active = useCase()

            assertNull(active)
            assertNull(settings.selectedCourseId.value)
            assertEquals(1, settings.writes)
        }

    @Test
    fun `sin selección previa no escribe y deja paso al onboarding`() =
        runTest {
            val settings = FakeSettingsRepository(selected = null)
            val useCase = ReconcileActiveCourseUseCaseImpl(settings, availableCourses("es-en"))

            val active = useCase()

            assertNull(active)
            assertNull(settings.selectedCourseId.value)
            assertEquals(0, settings.writes)
        }

    @Test
    fun `un catálogo ilegible se trata como contenido ausente`() =
        runTest {
            val settings = FakeSettingsRepository(selected = "es-ja")
            val useCase =
                ReconcileActiveCourseUseCaseImpl(
                    settings,
                    object : GetAvailableCoursesUseCase {
                        override suspend operator fun invoke(): Result<List<CourseSummary>> = Result.error(LinguaError.NotFound)
                    },
                )

            val active = useCase()

            assertNull(active)
            assertNull(settings.selectedCourseId.value)
            assertEquals(1, settings.writes)
        }

    private fun availableCourses(vararg ids: String): GetAvailableCoursesUseCase =
        object : GetAvailableCoursesUseCase {
            override suspend operator fun invoke(): Result<List<CourseSummary>> =
                Result.success(
                    ids.map { id ->
                        CourseSummary(
                            id = CourseId(id),
                            fromLanguage = Language.SPANISH,
                            toLanguage = Language.fromIsoCode(id.substringAfterLast('-')) ?: Language.ENGLISH,
                            title = id,
                        )
                    },
                )
        }
}

private class FakeSettingsRepository(
    selected: String?,
) : SettingsRepository {
    override val selectedCourseId = MutableStateFlow(selected)
    override val themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    override val soundEffectsEnabled = MutableStateFlow(true)
    override val hapticsEnabled = MutableStateFlow(true)
    override val openedChestIds: Flow<Set<String>> = MutableStateFlow<Set<String>>(emptySet())
    override val activeCoursePackIds: Flow<Set<String>> = MutableStateFlow<Set<String>>(emptySet())

    var writes: Int = 0
        private set

    override suspend fun updateSelectedCourse(courseId: String?) {
        writes++
        selectedCourseId.value = courseId
    }

    override suspend fun updateActiveCoursePackIds(packIds: Set<String>) = Unit

    override suspend fun updateThemeMode(mode: ThemeMode) = Unit

    override suspend fun updateSoundEffectsEnabled(enabled: Boolean) = Unit

    override suspend fun updateHapticsEnabled(enabled: Boolean) = Unit

    override suspend fun markChestOpened(unitId: String) = Unit
}
