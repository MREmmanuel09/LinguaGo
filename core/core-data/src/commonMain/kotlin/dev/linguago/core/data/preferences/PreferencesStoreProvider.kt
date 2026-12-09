package dev.linguago.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

/**
 * Fábrica de DataStores de preferencias por nombre (DataStore KMP, ADR-064).
 * Cada plataforma resuelve la ruta del archivo - Android
 * `filesDir/datastore`, iOS Application Support - conservando el nombre para
 * no perder los datos existentes al actualizar.
 */
public interface PreferencesStoreProvider {
    /** Devuelve (o crea) el DataStore de preferencias llamado [name]. */
    public fun create(name: String): DataStore<Preferences>
}
