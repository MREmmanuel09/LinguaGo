package dev.linguago.spike.core

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Resultado mínimo del spike: una fecha de vencimiento calculada en el
 * calendario local, sin `java.time` ni APIs de Android.
 */
public data class ReviewWindow(
    val dueAt: Instant,
    val daysUntilDue: Int,
)

/**
 * Calcula cuándo vence una tarjeta y cuántos días locales faltan.
 *
 * @param now instante de referencia.
 * @param intervalDays días de intervalo; debe ser no negativo.
 * @param zone zona horaria del usuario.
 */
public fun reviewWindow(
    now: Instant,
    intervalDays: Int,
    zone: TimeZone = TimeZone.UTC,
): ReviewWindow {
    require(intervalDays >= 0) { "intervalDays must be >= 0" }
    val dueAt = now.plus(intervalDays, DateTimeUnit.DAY, zone)
    val today = now.toLocalDateTime(zone).date
    val dueDate = dueAt.toLocalDateTime(zone).date
    return ReviewWindow(
        dueAt = dueAt,
        daysUntilDue = today.daysUntil(dueDate),
    )
}
