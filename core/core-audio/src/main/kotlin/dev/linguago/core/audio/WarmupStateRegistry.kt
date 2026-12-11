package dev.linguago.core.audio

import dev.linguago.core.domain.model.Language
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/**
 * Estado de warmup por idioma compartido por los motores audio (ADR-020):
 * un `StateFlow<EngineReadiness>` observable desde Compose y un Mutex por
 * idioma que serializa la inicialización nativa. [warmUpOnce] ejecuta el
 * bloque una sola vez por racha: quien llega segundo espera el lock y sale
 * al ver el idioma ya en [EngineReadiness.Ready].
 *
 * [EngineReadiness] (Idle/Loading/Ready/Error) es el único modelo de estado:
 * la UI lo observa para encolar acciones mientras carga.
 */
internal class WarmupStateRegistry {
    private val states = ConcurrentHashMap<Language, MutableStateFlow<EngineReadiness>>()
    private val locks = ConcurrentHashMap<Language, Mutex>()

    /** Disponibilidad del idioma; creada (Idle) la primera vez que se consulta. */
    fun readinessOf(language: Language): MutableStateFlow<EngineReadiness> =
        states.computeIfAbsent(language) { MutableStateFlow(EngineReadiness.Idle) }

    /** Publica la disponibilidad del motor para el idioma. */
    fun publish(
        language: Language,
        state: EngineReadiness,
    ) {
        readinessOf(language).value = state
    }

    /** `true` si el idioma ya quedó listo tras un warmup previo. */
    fun isReady(language: Language): Boolean = readinessOf(language).value is EngineReadiness.Ready

    /** Vuelve a [EngineReadiness.Idle] tras liberar el recurso nativo. */
    fun reset(language: Language) {
        publish(language, EngineReadiness.Idle)
    }

    /** Ejecuta [block] bajo el lock del idioma salvo que ya esté listo. */
    suspend fun warmUpOnce(
        language: Language,
        block: suspend () -> Unit,
    ) {
        if (isReady(language)) return
        locks.computeIfAbsent(language) { Mutex() }.withLock {
            if (isReady(language)) return@withLock
            block()
        }
    }
}
