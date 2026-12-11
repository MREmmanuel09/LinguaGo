package dev.linguago.core.domain.repository

import dev.linguago.core.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/**
 * Contrato de preferencias del usuario (RFC §3.1, DataStore — ADR-005).
 * La implementación vive en core-data; el dominio solo expone lenguaje
 * de negocio sobre el estado almacenado.
 */
public interface SettingsRepository {
    /** Id del curso activo del usuario, o null si aún no selecciona ninguno. */
    public val selectedCourseId: Flow<String?>

    /** Modo de tema visual preferido. */
    public val themeMode: Flow<ThemeMode>

    /** `true` si el usuario quiere efectos de sonido (ADR-027). */
    public val soundEffectsEnabled: Flow<Boolean>

    /** `true` si el usuario quiere feedback háptico (ADR-027). */
    public val hapticsEnabled: Flow<Boolean>

    /** Unidades cuyo cofre ya se abrió y bonificó (ADR-048). */
    public val openedChestIds: Flow<Set<String>>

    /** Ids de los paquetes temáticos activos (glosario modular). */
    public val activeCoursePackIds: Flow<Set<String>>

    /** Guarda el curso activo (null deselecciona, regresando al onboarding). */
    public suspend fun updateSelectedCourse(courseId: String?)

    /** Guarda los paquetes temáticos activos; vacío desactiva el glosario extra. */
    public suspend fun updateActiveCoursePackIds(packIds: Set<String>)

    /** Guarda el modo de tema visual. */
    public suspend fun updateThemeMode(mode: ThemeMode)

    /** Activa o desactiva los efectos de sonido. */
    public suspend fun updateSoundEffectsEnabled(enabled: Boolean)

    /** Activa o desactiva el feedback háptico. */
    public suspend fun updateHapticsEnabled(enabled: Boolean)

    /** Marca un cofre como reclamado para no volver a bonificarlo (ADR-048). */
    public suspend fun markChestOpened(unitId: String)
}
