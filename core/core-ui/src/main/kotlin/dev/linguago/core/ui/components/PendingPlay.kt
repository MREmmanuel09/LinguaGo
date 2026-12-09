package dev.linguago.core.ui.components

/**
 * Cola de reproducción mientras el motor de voz carga: si la solicitud llega
 * en `Loading` queda pendiente y se consume una sola vez al pasar a listo,
 * de modo que pulsar Play nunca se pierde ni se reproduce dos veces.
 */
internal class PendingPlay {
    /** `true` si hay una reproducción esperando al motor. */
    var pending: Boolean = false
        private set

    /** Registra una solicitud; devuelve `true` si puede reproducirse ya. */
    fun request(ready: Boolean): Boolean {
        if (ready) return true
        pending = true
        return false
    }

    /** Consume la solicitud pendiente cuando cambia la disponibilidad. */
    fun onReadinessChanged(ready: Boolean): Boolean {
        if (!ready || !pending) return false
        pending = false
        return true
    }
}
