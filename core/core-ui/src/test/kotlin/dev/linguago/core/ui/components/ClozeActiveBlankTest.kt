package dev.linguago.core.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** Estado del hueco activo del tablero de cloze (tap y drag comparten lógica). */
class ClozeActiveBlankTest {
    private val blanks = listOf("b1", "b2", "b3")

    @Test
    fun sin_huecos_llenos_el_activo_es_el_primero() {
        assertEquals(0, firstEmptyBlankIndex(blanks, emptyMap()))
    }

    @Test
    fun al_inicializar_salta_los_huecos_ya_llenos() {
        assertEquals(1, firstEmptyBlankIndex(blanks, mapOf("b1" to "hola")))
        assertEquals(2, firstEmptyBlankIndex(blanks, mapOf("b1" to "hola", "b2" to "mundo")))
    }

    @Test
    fun si_todos_estan_llenos_se_queda_en_el_primero() {
        val filled = mapOf("b1" to "a", "b2" to "b", "b3" to "c")
        assertEquals(0, firstEmptyBlankIndex(blanks, filled))
    }

    @Test
    fun el_activo_se_conserva_mientras_siga_vacio() {
        assertEquals(1, normalizeActiveBlank(blanks, emptyMap(), 1))
    }

    @Test
    fun al_llenarse_el_activo_pasa_al_siguiente_vacio() {
        assertEquals(1, normalizeActiveBlank(blanks, mapOf("b1" to "x"), 0))
        assertEquals(2, normalizeActiveBlank(blanks, mapOf("b1" to "x", "b2" to "y"), 0))
    }

    @Test
    fun sin_vacios_por_delante_vuelve_al_anterior_vacio() {
        assertEquals(0, normalizeActiveBlank(blanks, mapOf("b2" to "x", "b3" to "y"), 2))
    }

    @Test
    fun sin_huecos_vacios_conserva_el_indice_acotado() {
        val filled = mapOf("b1" to "a", "b2" to "b", "b3" to "c")
        assertEquals(1, normalizeActiveBlank(blanks, filled, 1))
        assertEquals(2, normalizeActiveBlank(blanks, filled, 99))
    }

    @Test
    fun lista_vacia_devuelve_cero() {
        assertEquals(0, firstEmptyBlankIndex(emptyList(), emptyMap()))
        assertEquals(0, normalizeActiveBlank(emptyList(), emptyMap(), 5))
    }
}
