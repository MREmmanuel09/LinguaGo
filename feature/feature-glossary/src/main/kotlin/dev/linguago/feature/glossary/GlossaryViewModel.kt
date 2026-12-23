package dev.linguago.feature.glossary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.linguago.core.audio.WordPronunciationPlayer
import dev.linguago.core.audio.WordPronunciationRequest
import dev.linguago.core.common.Result
import dev.linguago.core.content.LexiconRepository
import dev.linguago.core.domain.lexicon.LexiconEntry
import dev.linguago.core.domain.model.CourseId
import dev.linguago.core.domain.model.Language
import dev.linguago.core.domain.repository.SettingsRepository
import dev.linguago.core.domain.usecase.LoadCourseUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Estado de carga del glosario, incluidos los vacíos que no son error. */
public enum class GlossaryStatus {
    /** Resolviendo curso activo y léxico. */
    LOADING,

    /** Léxico disponible para consultar. */
    READY,

    /** No hay curso activo (onboarding pendiente o curso deseleccionado). */
    NO_COURSE,

    /** El curso activo no empaqueta léxico válido; la app sigue funcionando. */
    NO_LEXICON,
}

/**
 * Estado inmutable del glosario: datos de origen, filtros activos, facetas y
 * resultado ya filtrado.
 */
public data class GlossaryUiState(
    val status: GlossaryStatus = GlossaryStatus.LOADING,
    /** Curso activo observado, o `null` si no hay ninguno. */
    val courseId: String? = null,
    /** Idioma meta del curso, para pronunciar y etiquetar el léxico. */
    val language: Language? = null,
    val filters: GlossaryFilters = GlossaryFilters(),
    val facets: GlossaryFacets = GlossaryFacets(),
    /** Entradas visibles tras aplicar [filters]. */
    val entries: List<LexiconEntry> = emptyList(),
    /** Total de entradas del léxico, para el contador «x de y». */
    val totalEntries: Int = 0,
)

/**
 * Glosario consultable del curso activo, 100 % local (I1). Observa el curso
 * seleccionado, carga su [LexiconRepository.indexFor] y expone búsqueda y
 * filtros puros sobre el índice.
 */
@HiltViewModel
public class GlossaryViewModel
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
        private val loadCourseUseCase: LoadCourseUseCase,
        private val lexiconRepository: LexiconRepository,
        private val wordPronunciationPlayer: WordPronunciationPlayer,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(GlossaryUiState())
        public val uiState: StateFlow<GlossaryUiState> = _uiState.asStateFlow()

        private var allEntries: List<LexiconEntry> = emptyList()

        init {
            viewModelScope.launch {
                settingsRepository.selectedCourseId.collect { courseId -> loadCourse(courseId) }
            }
        }

        /** Actualiza el texto de búsqueda y refiltra. */
        public fun onQueryChange(query: String) {
            updateFilters { filters -> filters.copy(query = query) }
        }

        /** Alterna la inicial seleccionada: pulsar la activa la quita. */
        public fun onInitialSelected(initial: String) {
            updateFilters { filters -> filters.copy(initial = if (filters.initial == initial) null else initial) }
        }

        /** Activa o desactiva el filtro «con pronunciación». */
        public fun onOnlyWithPronunciationChange(enabled: Boolean) {
            updateFilters { filters -> filters.copy(onlyWithPronunciation = enabled) }
        }

        /** Alterna la categoría gramatical: pulsar la activa la quita. */
        public fun onPartOfSpeechSelected(partOfSpeech: String) {
            updateFilters { filters -> filters.copy(partOfSpeech = if (filters.partOfSpeech == partOfSpeech) null else partOfSpeech) }
        }

        /**
         * Pronuncia [entry] con el idioma del curso y su clave de voz. La
         * reproducción vive en [viewModelScope]: se cancela al salir de la
         * pantalla en lugar de seguir sonando.
         */
        public fun play(entry: LexiconEntry) {
            val language = _uiState.value.language ?: return
            val text = GlossaryEntryInfo.spokenText(entry)
            if (text.isBlank()) return
            viewModelScope.launch {
                wordPronunciationPlayer.play(
                    WordPronunciationRequest(
                        language = language,
                        text = text,
                        pronunciationKey = GlossaryEntryInfo.pronunciationKey(entry),
                    ),
                )
            }
        }

        override fun onCleared() {
            wordPronunciationPlayer.stop()
        }

        private fun updateFilters(transform: (GlossaryFilters) -> GlossaryFilters) {
            _uiState.update { state -> state.copy(filters = transform(state.filters)) }
            publishEntries()
        }

        /** Carga curso e índice de [courseId]; nunca lanza por contenido ausente. */
        private suspend fun loadCourse(courseId: String?) {
            if (courseId == null) {
                allEntries = emptyList()
                _uiState.value = GlossaryUiState(status = GlossaryStatus.NO_COURSE)
                return
            }
            _uiState.update { state ->
                state.copy(
                    status = GlossaryStatus.LOADING,
                    courseId = courseId,
                    language = null,
                    entries = emptyList(),
                    totalEntries = 0,
                    facets = GlossaryFacets(),
                    filters = GlossaryFilters(),
                )
            }
            val course =
                when (val result = loadCourseUseCase(CourseId(courseId))) {
                    is Result.Success -> result.value
                    is Result.Error -> null
                }
            if (course == null) {
                allEntries = emptyList()
                _uiState.update { state -> state.copy(status = GlossaryStatus.NO_COURSE) }
                return
            }
            val index = lexiconFor(courseId)
            if (index == null) {
                allEntries = emptyList()
                _uiState.update { state ->
                    state.copy(status = GlossaryStatus.NO_LEXICON, language = course.toLanguage)
                }
                return
            }
            allEntries = index.entries
            _uiState.update { state ->
                state.copy(
                    status = GlossaryStatus.READY,
                    language = course.toLanguage,
                    facets = GlossaryFiltering.facets(index.entries),
                )
            }
            publishEntries()
        }

        /** Índice del curso degradando a `null` si la fuente falla. */
        private suspend fun lexiconFor(courseId: String) =
            try {
                lexiconRepository.indexFor(courseId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                null
            }

        private fun publishEntries() {
            _uiState.update { state ->
                state.copy(
                    entries = GlossaryFiltering.filter(allEntries, state.filters),
                    totalEntries = allEntries.size,
                )
            }
        }
    }
