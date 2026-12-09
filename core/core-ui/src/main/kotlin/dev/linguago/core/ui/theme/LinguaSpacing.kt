package dev.linguago.core.ui.theme

/**
 * Escala de espaciado de LinguaGo (ADR-066): múltiplos de 4 dp para dar ritmo
 * consistente a paddings, gaps y márgenes. Sustituye los dp sueltos cuando se
 * toque cada componente; no cambia valores existentes por sí misma.
 */
public object LinguaSpacing {
    /** 4 dp: separación entre elementos muy relacionados. */
    public const val XS_DP: Int = 4

    /** 8 dp: gap por defecto entre chips o iconos y texto. */
    public const val S_DP: Int = 8

    /** 12 dp: padding interno compacto. */
    public const val M_DP: Int = 12

    /** 16 dp: padding estándar de tarjetas y pantallas. */
    public const val L_DP: Int = 16

    /** 24 dp: separación entre bloques. */
    public const val XL_DP: Int = 24

    /** 32 dp: márgenes de sección. */
    public const val XXL_DP: Int = 32

    /** 48 dp: objetivo táctil mínimo (I8) y grandes separaciones. */
    public const val XXXL_DP: Int = 48
}
