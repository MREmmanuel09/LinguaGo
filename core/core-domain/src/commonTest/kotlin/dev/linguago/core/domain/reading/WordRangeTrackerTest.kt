package dev.linguago.core.domain.reading

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Seguimiento palabra por palabra: rangos reales y respaldo temporal. */
public class WordRangeTrackerTest {
    private val text = "Don't wait, we're leaving at noon!"
    private val words = GuidedReadingExercise.tokenize(text)

    @Test
    public fun `tokeniza conservando contracciones y rangos`() {
        assertEquals(listOf("Don't", "wait", "we're", "leaving", "at", "noon"), words.map { it.text })
        words.forEach { word ->
            assertEquals(word.text, text.substring(word.start, word.end))
        }
    }

    @Test
    public fun `onRangeStart mapea el rango pronunciado a su palabra`() {
        val tracker = WordRangeTracker(words)
        val leaving = words.first { it.text == "leaving" }

        assertEquals(3, tracker.onRangeStart(leaving.start, leaving.end))
        assertTrue(tracker.hasRangeEvents)
    }

    @Test
    public fun `un rango que cae en la puntuacion usa la palabra mas cercana`() {
        val tracker = WordRangeTracker(words)
        val comma = text.indexOf(',')

        assertEquals(1, tracker.onRangeStart(comma, comma + 1))
    }

    @Test
    public fun `el fallback temporal avanza proporcionalmente al tiempo y la velocidad`() {
        val tracker = WordRangeTracker(words)

        assertEquals(0, tracker.onTick(elapsedMillis = 0, speed = 1f))
        val half = tracker.onTick(elapsedMillis = 3_000, speed = 1f)
        val slower = tracker.onTick(elapsedMillis = 3_000, speed = 0.5f)

        assertTrue(half in words.indices)
        assertTrue(slower <= half, "A menor velocidad debe ir más atrasado")
    }

    @Test
    public fun `el fallback se apaga cuando llegan rangos reales`() {
        val tracker = WordRangeTracker(words)
        tracker.onTick(elapsedMillis = 0, speed = 1f)
        val noon = words.last()

        tracker.onRangeStart(noon.start, noon.end)
        val afterTick = tracker.onTick(elapsedMillis = 60_000, speed = 1f)

        assertEquals(words.lastIndex, afterTick)
        assertTrue(tracker.hasRangeEvents)
    }

    @Test
    public fun `reset vuelve al inicio`() {
        val tracker = WordRangeTracker(words)
        tracker.onRangeStart(words[2].start, words[2].end)

        tracker.reset()

        assertEquals(-1, tracker.activeWordIndex)
        assertFalse(tracker.hasRangeEvents)
    }
}
