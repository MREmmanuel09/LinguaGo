package dev.linguago.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.linguago.core.common.Inject
import dev.linguago.core.common.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Implementación Android de la fábrica de DataStore: conserva la ruta
 * histórica `filesDir/datastore/<nombre>.preferences_pb` que usaba el
 * delegate `preferencesDataStore`, así la actualización no pierde ajustes
 * ni gemas. Una sola instancia por nombre (DataStore no admite dos sobre el
 * mismo archivo).
 */
@Singleton
public class AndroidPreferencesStoreProvider
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : PreferencesStoreProvider {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val stores = ConcurrentHashMap<String, DataStore<Preferences>>()

        override fun create(name: String): DataStore<Preferences> {
            stores[name]?.let { return it }
            val created =
                PreferenceDataStoreFactory.create(scope = scope) {
                    File(context.filesDir, "datastore")
                        .apply { mkdirs() }
                        .resolve("$name.preferences_pb")
                }
            // putIfAbsent con valor no nulo (nunca getOrPut { null }, AGENTS §8).
            return stores.putIfAbsent(name, created) ?: created
        }
    }
