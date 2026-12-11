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

/** `true` mientras el motor prepara modelos o nativos. */
public val EngineReadiness.isWarmingUp: Boolean
    get() = this is EngineReadiness.Loading
