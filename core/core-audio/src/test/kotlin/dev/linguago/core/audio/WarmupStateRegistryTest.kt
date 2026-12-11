package dev.linguago.core.audio

import dev.linguago.core.domain.model.Language
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class WarmupStateRegistryTest {
    @Test
    fun `parte en Idle y queda Ready tras el warmup`() {
        val registry = WarmupStateRegistry()

        assertEquals(EngineReadiness.Idle, registry.readinessOf(Language.ENGLISH).value)

        runBlocking {
            registry.warmUpOnce(Language.ENGLISH) {
                registry.readinessOf(Language.ENGLISH).value = EngineReadiness.Ready
            }
        }

        assertTrue(registry.isReady(Language.ENGLISH))
        assertEquals(EngineReadiness.Ready, registry.readinessOf(Language.ENGLISH).value)
    }

    @Test
    fun `warmups concurrentes del mismo idioma ejecutan el bloque una sola vez`() {
        val registry = WarmupStateRegistry()
        val executions = AtomicInteger(0)

        runBlocking {
            List(CONCURRENT_WARMUPS) {
                launch(Dispatchers.Default) {
                    registry.warmUpOnce(Language.ENGLISH) {
                        executions.incrementAndGet()
                        delay(SLOW_BLOCK_MILLIS)
                        registry.readinessOf(Language.ENGLISH).value = EngineReadiness.Ready
                    }
                }
            }.joinAll()
        }

        assertEquals(1, executions.get())
        assertTrue(registry.isReady(Language.ENGLISH))
    }

    @Test
    fun `idiomas distintos no comparten estado ni lock`() {
        val registry = WarmupStateRegistry()

        registry.readinessOf(Language.ENGLISH).value = EngineReadiness.Ready

        assertTrue(registry.isReady(Language.ENGLISH))
        assertFalse(registry.isReady(Language.JAPANESE))
        assertEquals(EngineReadiness.Idle, registry.readinessOf(Language.JAPANESE).value)
    }

    @Test
    fun `Degraded no se considera ready y permite reintentar`() {
        val registry = WarmupStateRegistry()
        val executions = AtomicInteger(0)

        runBlocking {
            repeat(2) {
                registry.warmUpOnce(Language.FRENCH) {
                    executions.incrementAndGet()
                    registry.readinessOf(Language.FRENCH).value = EngineReadiness.Error("sin modelo")
                }
            }
        }

        assertEquals(2, executions.get())
        assertFalse(registry.isReady(Language.FRENCH))
    }

    @Test
    fun `publish mantiene sincronizadas ambas vistas y reset vuelve a Idle`() {
        val registry = WarmupStateRegistry()
        assertEquals(EngineReadiness.Idle, registry.readinessOf(Language.ENGLISH).value)

        registry.publish(Language.ENGLISH, EngineReadiness.Loading)
        assertEquals(EngineReadiness.Loading, registry.readinessOf(Language.ENGLISH).value)

        registry.publish(Language.ENGLISH, EngineReadiness.Ready)
        assertEquals(EngineReadiness.Ready, registry.readinessOf(Language.ENGLISH).value)

        registry.publish(Language.ENGLISH, EngineReadiness.Error("sin modelo"))
        assertEquals(EngineReadiness.Error("sin modelo"), registry.readinessOf(Language.ENGLISH).value)

        registry.reset(Language.ENGLISH)
        assertEquals(EngineReadiness.Idle, registry.readinessOf(Language.ENGLISH).value)
        assertEquals(EngineReadiness.Idle, registry.readinessOf(Language.ENGLISH).value)
    }

    private companion object {
        const val CONCURRENT_WARMUPS = 8
        const val SLOW_BLOCK_MILLIS = 50L
    }
}
