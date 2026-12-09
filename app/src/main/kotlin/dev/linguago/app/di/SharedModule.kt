package dev.linguago.app.di

import android.content.Context
import dev.linguago.core.data.preferences.AndroidPreferencesStoreProvider
import dev.linguago.core.data.preferences.GemsStore
import dev.linguago.core.data.preferences.PreferencesStoreProvider
import dev.linguago.core.data.preferences.SettingsRepositoryImpl
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Módulo Koin compartido de la migración a KMP (Fase 1, ADR-060/ADR-064): aquí se
 * registran los módulos `core` a medida que dejan de depender de Hilt. Mientras
 * Hilt siga siendo el grafo principal en Android, estos bindings solo exponen
 * el puente para las piezas que ya viven en módulos KMP (DataStore del core-data).
 */
public val sharedModule: Module =
    module {
        single<PreferencesStoreProvider> { AndroidPreferencesStoreProvider(get<Context>()) }
        single { GemsStore(get()) }
        single { SettingsRepositoryImpl(get()) }
    }
