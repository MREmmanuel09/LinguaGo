package dev.linguago.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import dev.linguago.app.di.sharedModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

/** Root Hilt de la aplicación (RFC §2.3: DI global). */
@HiltAndroidApp
public class LinguaGoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Koin convive con Hilt durante la migración a KMP (Fase 1, ADR-060).
        startKoin {
            androidContext(this@LinguaGoApplication)
            modules(sharedModule)
        }
    }
}
