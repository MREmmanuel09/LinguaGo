package dev.linguago.core.content

/**
 * Acceso a los assets de cursos empaquetados (I1: offline-first — todo el
 * contenido vive empaquetado en la app). Abstraction multiplataforma sobre el
 * directorio `courses/<courseId>/` que resuelven los assets: Android sobre el
 * `AssetManager` y iOS sobre el `NSBundle` (ADR-064).
 */
public expect class AssetReader {
    /**
     * Ids de cursos empaquetados (orden estable). Devuelve lista vacía si el
     * directorio raíz no tiene cursos.
     */
    public fun listCourseIds(): List<String>

    /** Texto crudo de un asset; devuelve `null` si el asset no existe. */
    public fun readText(path: String): String?
}
