package dev.linguago.core.content

import dev.linguago.core.common.Result
import dev.linguago.core.domain.coursepack.CoursePackGlossary
import dev.linguago.core.domain.coursepack.CoursePackJson
import dev.linguago.core.domain.glossary.LessonGlossary
import dev.linguago.core.domain.reading.GuidedReadingParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Ensamblaje de la Oleada 2: el paquete temático y las lecturas guiadas se
 * cargan desde assets y el glosario del pack resuelve términos técnicos.
 */
public class Wave2AssemblyContentTest {
    @Test
    public fun `el pack y las lecturas se cargan desde assets`() {
        val manifest = CoursePackJson.parseManifest(read(PACK_PATH))

        assertTrue("El pack no valida: $manifest", manifest is Result.Success)
        val pack = (manifest as Result.Success).value
        assertEquals("pack_it_support_networking", pack.packId)
        assertTrue(pack.units.isNotEmpty())
        assertTrue(pack.glossaryEntries.size >= 15)

        val readings = GuidedReadingParser.parse(read(READINGS_PATH))

        assertTrue("Las lecturas no parsean: $readings", readings is GuidedReadingParser.ParseResult.Success)
        assertEquals(3, (readings as GuidedReadingParser.ParseResult.Success).readings.size)
    }

    @Test
    public fun `el glosario del pack resuelve terminos tecnicos`() {
        val pack =
            (CoursePackJson.parseManifest(read(PACK_PATH)) as Result.Success).value
        val glossary = CoursePackGlossary.merge(listOf(pack))

        val resolved = LessonGlossary.lookup(glossary, "switches")

        assertNotNull("«switches» debe resolverse por el glosario técnico", resolved)
        assertTrue(resolved!!.isNotEmpty())
    }

    private fun read(relative: String): String {
        // Packs y lecturas son recursos globales de la app (ADR-083).
        val path = File(contentRoot().parentFile, relative)
        assertTrue("Falta el asset: ${path.path}", path.exists())
        return path.readText()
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
        private const val PACK_PATH = "app/src/main/assets/packs/pack_it_support_networking.json"
        private const val READINGS_PATH = "app/src/main/assets/readings/guided_readings.json"
        private const val SEARCH_DEPTH_UP = 4
    }
}
