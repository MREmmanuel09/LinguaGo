package dev.linguago.core.domain.placement

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Calidad de distractores del examen de nivelación (ADR-075). */
public class PlacementDistractorRulesTest {
    @Test
    public fun `una respuesta corta no admite oraciones largas`() {
        val correct = "was cheering"

        assertTrue(PlacementDistractorRules.isValidDistractor(correct, "were waiting"))
        assertTrue(PlacementDistractorRules.isValidDistractor(correct, "the crowd cheered"))
        assertFalse(
            PlacementDistractorRules.isValidDistractor(
                correct,
                "Despite the rain, the concert continued with the most energetic performance I have ever seen.",
            ),
        )
    }

    @Test
    public fun `una respuesta larga exige longitud comparable`() {
        val correct = "I used to go to concerts"

        assertTrue(
            PlacementDistractorRules.isValidDistractor(
                correct,
                "We went to see the band",
            ),
        )
        assertFalse(PlacementDistractorRules.isValidDistractor(correct, "She sang."))
        assertFalse(
            PlacementDistractorRules.isValidDistractor(
                correct,
                "The crowd was cheering while the band played the encore and everyone sang along until the doors opened.",
            ),
        )
    }

    @Test
    public fun `no admite varias oraciones si la correcta es una`() {
        val correct = "The encore was the best part of the night"

        assertFalse(
            PlacementDistractorRules.isValidDistractor(
                correct,
                "The band played. The crowd sang. The night ended late",
            ),
        )
    }

    @Test
    public fun `rechaza vacios y la propia respuesta`() {
        assertFalse(PlacementDistractorRules.isValidDistractor("was cheering", ""))
        assertFalse(PlacementDistractorRules.isValidDistractor("was cheering", "   "))
        assertFalse(PlacementDistractorRules.isValidDistractor("was cheering", "Was cheering."))
    }
}
