package dev.linguago.feature.lesson

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComboRulesTest {
    @Test
    fun `suma en acierto y reinicia en error`() {
        assertEquals(1, ComboRules.next(current = 0, isCorrect = true))
        assertEquals(3, ComboRules.next(current = 2, isCorrect = true))
        assertEquals(0, ComboRules.next(current = 5, isCorrect = false))
    }

    @Test
    fun `recupera corazon en cada multiplo de cuatro`() {
        assertTrue(ComboRules.shouldRecoverHeart(newStreak = 4, currentHearts = 5, maxHearts = 10))
        assertTrue(ComboRules.shouldRecoverHeart(newStreak = 8, currentHearts = 5, maxHearts = 10))
    }

    @Test
    fun `no recupera si no es multiplo de cuatro`() {
        assertFalse(ComboRules.shouldRecoverHeart(newStreak = 3, currentHearts = 5, maxHearts = 10))
        assertFalse(ComboRules.shouldRecoverHeart(newStreak = 6, currentHearts = 5, maxHearts = 10))
        assertFalse(ComboRules.shouldRecoverHeart(newStreak = 7, currentHearts = 5, maxHearts = 10))
    }

    @Test
    fun `no recupera con el tanque lleno`() {
        assertFalse(ComboRules.shouldRecoverHeart(newStreak = 4, currentHearts = 10, maxHearts = 10))
        assertFalse(ComboRules.shouldRecoverHeart(newStreak = 8, currentHearts = 12, maxHearts = 10))
    }

    @Test
    fun `no recupera con racha cero`() {
        assertFalse(ComboRules.shouldRecoverHeart(newStreak = 0, currentHearts = 5, maxHearts = 10))
    }
}
