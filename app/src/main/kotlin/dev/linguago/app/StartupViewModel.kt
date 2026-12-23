package dev.linguago.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.linguago.core.data.course.ReconcileActiveCourseUseCase
import dev.linguago.core.domain.model.ThemeMode
import dev.linguago.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Fotografía del arranque: preferencias del primer frame y curso activo ya
 * reconciliado con el contenido empaquetado (ADR-083).
 */
data class StartupUiState(
    val themeMode: ThemeMode,
    val startCourseId: String?,
    val soundEffectsEnabled: Boolean,
    val hapticsEnabled: Boolean,
)

/**
 * Prepara el destino inicial antes de montar el NavHost (B-07/ADR-083): evita
 * enrutar a Home con un curso que esta variante no empaqueta y deja el
 * onboarding cuando no hay ningún curso instalado. [uiState] es `null` hasta
 * que se completa la primera lectura.
 */
@HiltViewModel
class StartupViewModel
    @Inject
    constructor(
        settingsRepository: SettingsRepository,
        reconcileActiveCourse: ReconcileActiveCourseUseCase,
    ) : ViewModel() {
        private val reconciledCourseId = MutableStateFlow<ReconciledCourse?>(null)

        val uiState: StateFlow<StartupUiState?> =
            combine(
                settingsRepository.themeMode,
                settingsRepository.soundEffectsEnabled,
                settingsRepository.hapticsEnabled,
                reconciledCourseId,
            ) { themeMode, soundEffectsEnabled, hapticsEnabled, reconciled ->
                reconciled?.let {
                    StartupUiState(
                        themeMode = themeMode,
                        startCourseId = it.courseId,
                        soundEffectsEnabled = soundEffectsEnabled,
                        hapticsEnabled = hapticsEnabled,
                    )
                }
            }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        init {
            viewModelScope.launch {
                reconciledCourseId.value = ReconciledCourse(reconcileActiveCourse())
            }
        }

        private data class ReconciledCourse(
            val courseId: String?,
        )
    }
