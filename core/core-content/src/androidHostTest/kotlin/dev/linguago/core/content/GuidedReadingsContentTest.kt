package dev.linguago.core.content

import dev.linguago.core.domain.model.CefrLevel
import dev.linguago.core.domain.placement.PlacementDistractorRules
import dev.linguago.core.domain.reading.GuidedReadingParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Valida las lecturas guiadas empaquetadas: JSON estricto, niveles A1/A2/B1,
 * 2–3 preguntas por lectura y distractores dentro de la misma categoría y
 * longitud que la respuesta correcta (ADR-075).
 */
public class GuidedReadingsContentTest {
    @Test
    public fun `las tres lecturas parsean y sus distractores son validos`() {
        // Las lecturas guiadas son recursos globales de la app (ADR-083).
        val path = File(contentRoot().parentFile, "app/src/main/assets/readings/guided_readings.json")
        assertTrue("Falta el asset de lecturas: ${path.path}", path.exists())

        val result = GuidedReadingParser.parse(path.readText())

        assertTrue("Las lecturas no parsean: $result", result is GuidedReadingParser.ParseResult.Success)
        val readings = (result as GuidedReadingParser.ParseResult.Success).readings
        assertEquals(3, readings.size)
        assertEquals(listOf(CefrLevel.A1, CefrLevel.A2, CefrLevel.B1), readings.map { reading -> reading.cefrLevel })
        readings.forEach { reading ->
            assertTrue("Sin palabras: ${reading.id}", reading.words.isNotEmpty())
            assertTrue("Preguntas fuera de rango: ${reading.id}", reading.questions.size in 2..3)
            reading.questions.forEach { question ->
                val correct = question.options[question.correctIndex]
                question.options.forEach { option ->
                    if (option != correct) {
                        assertTrue(
                            "Distractor inválido en ${reading.id}: '$option' para '$correct'",
                            PlacementDistractorRules.isValidDistractor(correct, option),
                        )
                    }
                }
            }
        }
    }

    private fun contentRoot(): File {
        System.getProperty("linguago.content.dir")?.let { explicit -> return File(explicit) }
        val userDir = System.getProperty("user.dir") ?: error("No hay user.dir en ambiente de test")
        var dir = File(userDir)
        var depth = 0
        while (depth < SEARCH_DEPTH_UP) {
            val candidate = File(dir, "content")
            if (candidate.isDirectory) return candidate
            dir = dir.parentFile ?: break
            depth++
        }
        error("No se ubicó el directorio content desde $userDir")
    }

    private companion object {
        private const val SEARCH_DEPTH_UP = 4
    }
}
