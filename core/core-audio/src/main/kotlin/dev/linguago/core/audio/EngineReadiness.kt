package dev.linguago.core.audio

/**
 * Disponibilidad de un motor audio en cuatro estados, pensada para la UI:
 * [Idle] aún no se pidió warmup, [Loading] mientras se verifican/cargan
 * modelos y nativos, [Ready] usable y [Error] sin motor (la app degrada, I3).
 */
public sealed interface EngineReadiness {
    /** Warmup no solicitado todavía. */
    public data object Idle : EngineReadiness

    /** Cargando modelos o inicializando JNI/ONNX; la UI puede encolar acciones. */
    public data object Loading : EngineReadiness

    /** Motor listo para usarse sin I/O adicional. */
    public data object Ready : EngineReadiness

    /** Sin motor utilizable para el idioma; [reason] explica el motivo. */
    public data class Error(
        public val reason: String,
    ) : EngineReadiness
}

/** Proyecta la máquina de estados del warmup sobre la disponibilidad de la UI. */
public fun AudioEngineState.toEngineReadiness(): EngineReadiness =
    when (this) {
        AudioEngineState.Idle -> EngineReadiness.Idle
        AudioEngineState.Verifying,
        AudioEngineState.Extracting,
        AudioEngineState.Loading,
        -> EngineReadiness.Loading
        AudioEngineState.Ready -> EngineReadiness.Ready
        is AudioEngineState.Degraded -> EngineReadiness.Error(reason)
    }
