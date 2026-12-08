package dev.linguago.core.common

/**
 * Anotaciones de inyección portables (transición a KMP, ADR-060/ADR-064).
 * En JVM/Android son typealiases de `javax.inject` para que Hilt siga
 * funcionando sin cambios; en iOS son stubs inertes que Koin ignora.
 */
public expect annotation class Inject()

/** Anotación de singleton portable (ver [Inject]). */
public expect annotation class Singleton()
