package dev.linguago.core.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class EngineReadinessTest {
    @Test
    fun `Idle se proyecta a Idle`() {
        assertEquals(EngineReadiness.Idle, AudioEngineState.Idle.toEngineReadiness())
    }

    @Test
    fun `las fases de preparacion se proyectan a Loading`() {
        assertEquals(EngineReadiness.Loading, AudioEngineState.Verifying.toEngineReadiness())
        assertEquals(EngineReadiness.Loading, AudioEngineState.Extracting.toEngineReadiness())
        assertEquals(EngineReadiness.Loading, AudioEngineState.Loading.toEngineReadiness())
    }

    @Test
    fun `Ready se proyecta a Ready`() {
        assertEquals(EngineReadiness.Ready, AudioEngineState.Ready.toEngineReadiness())
    }

    @Test
    fun `Degraded se proyecta a Error con su motivo`() {
        assertEquals(
            EngineReadiness.Error("sin modelo"),
            AudioEngineState.Degraded("sin modelo").toEngineReadiness(),
        )
    }
}
