package dev.linguago.core.data.preferences

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import dev.linguago.core.common.Inject
import dev.linguago.core.common.Singleton
import dev.linguago.core.domain.model.ThemeMode
import dev.linguago.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import okio.IOException

/**
 * Preferencias del usuario sobre DataStore (ADR-005). Son transitorias en
 * alcance: NO almacenan progreso (eso es Room, I4).
 */
@Singleton
public class SettingsRepositoryImpl
    @Inject
    constructor(
        stores: PreferencesStoreProvider,
    ) : SettingsRepository {
        private val dataStore = stores.create(STORE_NAME)

        override val selectedCourseId: Flow<String?> =
            dataStore.data
                .catch { e -> emit(recoveryPreferences(e)) }
                .map { preferences -> preferences[PrefKeys.SELECTED_COURSE_ID] }

        override val themeMode: Flow<ThemeMode> =
            dataStore.data
                .catch { e -> emit(recoveryPreferences(e)) }
                .map { preferences -> decodeThemeMode(preferences[PrefKeys.THEME_MODE]) }

        override val soundEffectsEnabled: Flow<Boolean> =
            dataStore.data
                .catch { e -> emit(recoveryPreferences(e)) }
                .map { preferences -> preferences[PrefKeys.SOUND_EFFECTS_ENABLED] ?: true }

        override val hapticsEnabled: Flow<Boolean> =
            dataStore.data
                .catch { e -> emit(recoveryPreferences(e)) }
                .map { preferences -> preferences[PrefKeys.HAPTICS_ENABLED] ?: true }

        override val openedChestIds: Flow<Set<String>> =
            dataStore.data
                .catch { e -> emit(recoveryPreferences(e)) }
                .map { preferences -> preferences[PrefKeys.OPENED_CHEST_IDS].orEmpty() }

        override val activeCoursePackIds: Flow<Set<String>> =
            dataStore.data
                .catch { e -> emit(recoveryPreferences(e)) }
                .map { preferences -> preferences[PrefKeys.ACTIVE_COURSE_PACK_IDS].orEmpty() }

        override suspend fun updateSelectedCourse(courseId: String?) {
            dataStore.edit { preferences ->
                if (courseId == null) {
                    preferences.remove(PrefKeys.SELECTED_COURSE_ID)
                } else {
                    preferences[PrefKeys.SELECTED_COURSE_ID] = courseId
                }
            }
        }

        override suspend fun updateActiveCoursePackIds(packIds: Set<String>) {
            dataStore.edit { preferences ->
                preferences[PrefKeys.ACTIVE_COURSE_PACK_IDS] = packIds
            }
        }

        override suspend fun updateThemeMode(mode: ThemeMode) {
            dataStore.edit { preferences ->
                preferences[PrefKeys.THEME_MODE] = mode.name
            }
        }

        override suspend fun updateSoundEffectsEnabled(enabled: Boolean) {
            dataStore.edit { preferences ->
                preferences[PrefKeys.SOUND_EFFECTS_ENABLED] = enabled
            }
        }

        override suspend fun updateHapticsEnabled(enabled: Boolean) {
            dataStore.edit { preferences ->
                preferences[PrefKeys.HAPTICS_ENABLED] = enabled
            }
        }

        override suspend fun markChestOpened(unitId: String) {
            dataStore.edit { preferences ->
                val current = preferences[PrefKeys.OPENED_CHEST_IDS].orEmpty()
                preferences[PrefKeys.OPENED_CHEST_IDS] = current + unitId
            }
        }

        private fun recoveryPreferences(throwable: Throwable): Preferences =
            if (throwable is IOException) emptyPreferences() else throw throwable

        private fun decodeThemeMode(value: String?): ThemeMode =
            value?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } } ?: ThemeMode.SYSTEM

        private object PrefKeys {
            val SELECTED_COURSE_ID = stringPreferencesKey("selected_course_id")
            val ACTIVE_COURSE_PACK_IDS = stringSetPreferencesKey("active_course_pack_ids")
            val THEME_MODE = stringPreferencesKey("theme_mode")
            val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
            val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
            val OPENED_CHEST_IDS = stringSetPreferencesKey("opened_chest_ids")
        }

        private companion object {
            const val STORE_NAME = "linguago_user_preferences"
        }
    }
