package dev.linguago.core.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cola de Play mientras el motor de voz carga (AudioPlayerCard). */
class PendingPlayTest {
    @Test
    fun con_el_motor_listo_reproduce_de_inmediato() {
        val queue = PendingPlay()

        assertTrue(queue.request(ready = true))
        assertFalse(queue.pending)
    }

    @Test
    fun mientras_carga_la_solicitud_queda_encolada() {
        val queue = PendingPlay()

        assertFalse(queue.request(ready = false))
        assertTrue(queue.pending)
        assertFalse(queue.onReadinessChanged(ready = false))
        assertTrue(queue.pending)
    }

    @Test
    fun al_pasar_a_listo_dispara_una_sola_vez() {
        val queue = PendingPlay()
        queue.request(ready = false)

        assertTrue(queue.onReadinessChanged(ready = true))
        assertFalse(queue.onReadinessChanged(ready = true))
        assertFalse(queue.pending)
    }
}
