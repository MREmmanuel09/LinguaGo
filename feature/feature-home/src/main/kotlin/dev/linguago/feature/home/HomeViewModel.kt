package dev.linguago.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.linguago.core.common.Result
import dev.linguago.core.domain.hearts.HEARTS_MAX
import dev.linguago.core.domain.model.Course
import dev.linguago.core.domain.model.CourseId
import dev.linguago.core.domain.model.Language
import dev.linguago.core.domain.model.LessonProgress
import dev.linguago.core.domain.model.XP_PER_CHEST
import dev.linguago.core.domain.repository.HeartsRepository
import dev.linguago.core.domain.repository.ProgressRepository
import dev.linguago.core.domain.repository.ReviewRepository
import dev.linguago.core.domain.repository.SettingsRepository
import dev.linguago.core.domain.usecase.GetAvailableCoursesUseCase
import dev.linguago.core.domain.usecase.LoadCourseUseCase
import dev.linguago.core.ui.components.CourseSwitchOption
import dev.linguago.core.ui.components.path.PathNodeState
import dev.linguago.feature.home.path.PathItem
import dev.linguago.feature.home.path.buildPathItems
import dev.linguago.feature.home.path.xpLevelFor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Tarjeta visual de una unidad con su avance (x de y lecciones). */
data class UnitTile(
    val unitId: String,
    val title: String,
    val completed: Int,
    val total: Int,
    val nextLessonId: String?,
)

/** Estado observado de la ruta de aprendizaje. */
data class HomeUiState(
    val loading: Boolean = true,
    val hasCourse: Boolean = false,
    val courseId: String? = null,
    val streakDays: Int = 0,
    val totalXp: Int = 0,
    val dueReviews: Int = 0,
    val courseTitle: String? = null,
    val units: List<UnitTile> = emptyList(),
    val pathItems: List<PathItem> = emptyList(),
    val hearts: Int = HEARTS_MAX,
    val gems: Int = 0,
    val level: Int = 1,
    val xpIntoLevel: Float = 0f,
    val courses: List<CourseSwitchOption> = emptyList(),
    val coursesLoaded: Boolean = false,
    val chestReward: ChestRewardUi? = null,
)

/** Resultado de abrir un cofre de unidad (ADR-048). */
data class ChestRewardUi(
    val unitId: String,
    val unitTitle: String,
    val xpEarned: Int,
    val alreadyOpened: Boolean,
)

/**
 * Home reactiva (RFC §2.2): observa racha y progreso (Room) y carga el
 * curso seleccionado (assets, I1). Se reconstruye sola cuando el usuario
 * cambia de curso o completa lecciones.
 */
@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        private val loadCourseUseCase: LoadCourseUseCase,
        private val getAvailableCoursesUseCase: GetAvailableCoursesUseCase,
        private val progressRepository: ProgressRepository,
        private val heartsRepository: HeartsRepository,
        private val settingsRepository: SettingsRepository,
        private val reviewRepository: ReviewRepository,
    ) : ViewModel() {
        private val course = MutableStateFlow<Course?>(null)
        private val loading = MutableStateFlow(true)
        private val dueCount = MutableStateFlow(0)
        private val courses = MutableStateFlow<List<CourseSwitchOption>>(emptyList())
        private val coursesLoaded = MutableStateFlow(false)
        private val openedChests = MutableStateFlow<Set<String>>(emptySet())
        private val claimedChests = mutableSetOf<String>()
        private val chestReward = MutableStateFlow<ChestRewardUi?>(null)
        private var dueJob: Job? = null

        private val courseState =
            combine(
                combine(
                    combine(
                        progressRepository.observeStreak(),
                        heartsRepository.observe(),
                        progressRepository.observeGems(),
                    ) { streak, hearts, gems ->
                        Triple(streak, hearts, gems)
                    },
                    progressRepository.observeLessonProgress(),
                ) { stats, lessonProgress ->
                    stats to lessonProgress
                },
                loading,
                course,
            ) { (stats, lessonProgress), isLoading, courseValue ->
                val (streak, hearts, gems) = stats
                val xp = xpLevelFor(streak.totalXp)
                HomeUiState(
                    loading = isLoading,
                    hasCourse = courseValue != null,
                    courseId = courseValue?.id?.value,
                    streakDays = streak.current,
                    totalXp = streak.totalXp,
                    courseTitle = courseValue?.let { title(it) },
                    units = courseValue?.let { value -> buildTiles(value, lessonProgress) } ?: emptyList(),
                    pathItems = courseValue?.let { value -> buildPathItems(value, lessonProgress) } ?: emptyList(),
                    hearts = hearts.hearts,
                    gems = gems,
                    level = xp.level,
                    xpIntoLevel = xp.progressToNext,
                )
            }

        val uiState: StateFlow<HomeUiState> =
            combine(courseState, dueCount, courses, chestReward, coursesLoaded) { base, dueReviews, available, reward, loaded ->
                base.copy(
                    dueReviews = dueReviews,
                    courses = available,
                    coursesLoaded = loaded,
                    chestReward = reward,
                )
            }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

        init {
            viewModelScope.launch {
                settingsRepository.selectedCourseId.collect { courseId ->
                    observeReviews(courseId)
                    if (courseId != null) {
                        loadCourse(courseId)
                    } else {
                        course.value = null
                        loading.value = false
                    }
                }
            }
            viewModelScope.launch {
                settingsRepository.openedChestIds.collect { ids -> openedChests.value = ids }
            }
            viewModelScope.launch {
                when (val result = getAvailableCoursesUseCase()) {
                    is Result.Success ->
                        courses.value =
                            result.value.map { summary ->
                                CourseSwitchOption(
                                    id = summary.id.value,
                                    title = summary.title,
                                    subtitle =
                                        "${languageName(summary.fromLanguage)} → " +
                                            languageName(summary.toLanguage),
                                )
                            }
                    is Result.Error -> Unit
                }
                coursesLoaded.value = true
            }
        }

        /** Cambia el curso activo sin pasar por onboarding (ADR-048). */
        fun switchCourse(courseId: String) {
            viewModelScope.launch {
                chestReward.value = null
                settingsRepository.updateSelectedCourse(courseId)
            }
        }

        /**
         * Abre el cofre de una unidad completada y otorga [XP_PER_CHEST] una
         * sola vez; si ya estaba reclamado, informa sin volver a sumar.
         */
        fun claimChest(
            unitId: String,
            unitTitle: String,
        ) {
            val chest =
                uiState.value.pathItems
                    .filterIsInstance<PathItem.Node>()
                    .firstOrNull { item -> item.node.id == "chest:$unitId" }
            if (chest?.node?.state != PathNodeState.CHEST) return
            val alreadyOpened = unitId in openedChests.value
            val claimedNow = unitId in claimedChests
            if (!ChestClaimRules.shouldAward(chest.node.state, alreadyOpened, claimedNow)) {
                if (alreadyOpened || claimedNow) {
                    chestReward.value = ChestRewardUi(unitId, unitTitle, xpEarned = 0, alreadyOpened = true)
                }
                return
            }
            claimedChests += unitId
            viewModelScope.launch {
                when (progressRepository.addXp(XP_PER_CHEST)) {
                    is Result.Success -> {
                        settingsRepository.markChestOpened(unitId)
                        chestReward.value = ChestRewardUi(unitId, unitTitle, XP_PER_CHEST, false)
                    }
                    is Result.Error -> {
                        claimedChests -= unitId
                    }
                }
            }
        }

        /** Cierra la hoja de recompensa del cofre. */
        fun dismissChest() {
            chestReward.value = null
        }

        private fun observeReviews(courseId: String?) {
            dueJob?.cancel()
            if (courseId == null) {
                dueCount.value = 0
                return
            }
            dueJob =
                viewModelScope.launch {
                    reviewRepository.observeDueCount(CourseId(courseId)).collect { due ->
                        dueCount.value = due
                    }
                }
        }

        private suspend fun loadCourse(courseId: String) {
            loading.value = true
            course.value =
                when (val result = loadCourseUseCase(CourseId(courseId))) {
                    is Result.Success -> result.value
                    is Result.Error -> null
                }
            loading.value = false
        }
    }

private fun title(course: Course): String = "${languageName(course.fromLanguage)} → ${languageName(course.toLanguage)}"

private fun languageName(language: Language): String = LANGUAGE_NAMES[language.isoCode] ?: language.isoCode

/** Avance por unidad sobre el conjunto de lecciones completadas. */
private fun buildTiles(
    course: Course,
    lessonProgress: List<LessonProgress>,
): List<UnitTile> {
    val completedIds =
        lessonProgress
            .filter { progress -> progress.completed }
            .map { progress -> progress.lessonId.value }
            .toSet()
    return course.levels
        .flatMap { it.units }
        .map { unit ->
            val lessons = unit.lessons
            val completed = lessons.count { lesson -> lesson.id.value in completedIds }
            val nextLessonId =
                (lessons.firstOrNull { lesson -> lesson.id.value !in completedIds } ?: lessons.firstOrNull())
                    ?.id
                    ?.value
            UnitTile(
                unitId = unit.id.value,
                title = unit.title,
                completed = completed,
                total = lessons.size,
                nextLessonId = nextLessonId,
            )
        }
}

private val LANGUAGE_NAMES =
    mapOf(
        "es" to "Español",
        "en" to "Inglés",
        "pt" to "Portugués",
        "fr" to "Francés",
        "ja" to "Japonés",
    )
