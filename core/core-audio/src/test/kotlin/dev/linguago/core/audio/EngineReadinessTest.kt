package dev.linguago.core.audio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineReadinessTest {
    @Test
    fun `solo Loading se considera en preparacion`() {
        assertTrue(EngineReadiness.Loading.isWarmingUp)
        assertFalse(EngineReadiness.Idle.isWarmingUp)
        assertFalse(EngineReadiness.Ready.isWarmingUp)
        assertFalse(EngineReadiness.Error("sin modelo").isWarmingUp)
    }
}
