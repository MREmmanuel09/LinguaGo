package dev.linguago.core.domain.coursepack

import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.Result
import dev.linguago.core.domain.model.CefrLevel
import dev.linguago.core.domain.model.GlossaryEntry
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Contrato estricto del manifiesto de paquete: identidad, esquema, unidades y
 * glosario. Un JSON inválido nunca debe llegar a la UI como excepción.
 */
class CoursePackManifestTest {
    @Test
    fun `parsea un manifiesto valido`() {
        val manifest = successValue(CoursePackJson.parseManifest(JSON_VALIDO))

        assertEquals("pack_it_support_networking", manifest.packId)
        assertEquals("it_support_networking_b1", manifest.courseId)
        assertEquals(CefrLevel.B1, manifest.level)
        assertEquals(1, manifest.version)
        assertEquals(listOf("switch"), manifest.glossaryEntries.map { entry -> entry.term })
    }

    @Test
    fun `rechaza esquema no soportado`() {
        assertInvalid(CoursePackJson.parseManifest(JSON_VALIDO.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2")))
    }

    @Test
    fun `rechaza pack id con formato invalido`() {
        assertInvalid(
            CoursePackJson.parseManifest(
                JSON_VALIDO.replace("pack_it_support_networking", "Pack Invalido"),
            ),
        )
    }

    @Test
    fun `rechaza course id con formato invalido`() {
        assertInvalid(
            CoursePackJson.parseManifest(
                JSON_VALIDO.replace("it_support_networking_b1", "Demo"),
            ),
        )
    }

    @Test
    fun `rechaza titulo vacio`() {
        assertInvalid(
            CoursePackJson.parseManifest(
                JSON_VALIDO.replace("Inglés Técnico: Soporte TI y Redes", "   "),
            ),
        )
    }

    @Test
    fun `rechaza version no positiva`() {
        assertInvalid(CoursePackJson.parseManifest(JSON_VALIDO.replace("\"version\": 1", "\"version\": 0")))
    }

    @Test
    fun `rechaza level cefr desconocido`() {
        assertInvalid(CoursePackJson.parseManifest(JSON_VALIDO.replace("\"level\": \"B1\"", "\"level\": \"Z9\"")))
    }

    @Test
    fun `rechaza units con ids duplicados`() {
        val json =
            JSON_VALIDO.replace(
                "\"units\": []",
                """
                "units": [
                  {"id": "u1", "title": "Uno", "lessons": []},
                  {"id": "u1", "title": "Dos", "lessons": []}
                ]
                """.trimIndent(),
            )
        assertInvalid(CoursePackJson.parseManifest(json))
    }

    @Test
    fun `rechaza glosario sin traducciones`() {
        assertInvalid(
            CoursePackJson.parseManifest(
                JSON_VALIDO.replace(
                    """{ "term": "switch", "translations": ["conmutador"] }""",
                    """{ "term": "switch", "translations": [] }""",
                ),
            ),
        )
    }

    @Test
    fun `fusiona glosarios normalizando claves y sin duplicar traducciones`() {
        val primero = manifiesto(glossary = listOf(GlossaryEntry("Switch", listOf("conmutador"))))
        val segundo =
            manifiesto(
                packId = "pack_demo_dos",
                glossary =
                    listOf(
                        GlossaryEntry("switch", listOf("interruptor", "conmutador")),
                        GlossaryEntry("router", listOf("enrutador")),
                    ),
            )

        val merged = CoursePackGlossary.merge(listOf(primero, segundo))

        assertEquals(listOf("conmutador", "interruptor"), merged["switch"])
        assertEquals(listOf("enrutador"), merged["router"])
    }

    private fun manifiesto(
        packId: String = "pack_demo_uno",
        glossary: List<GlossaryEntry> = emptyList(),
    ): CoursePackManifest =
        CoursePackManifest(
            packId = packId,
            courseId = "demo_curso_b1",
            title = "Paquete demo",
            level = CefrLevel.B1,
            version = 1,
            glossaryEntries = glossary,
        )

    private fun assertInvalid(result: Result<CoursePackManifest>) {
        assertEquals(Result.error(LinguaError.InvalidContent), result)
    }

    private fun <T> successValue(result: Result<T>): T =
        when (result) {
            is Result.Success -> result.value
            is Result.Error -> error("esperaba éxito, fue ${result.error}")
        }

    private companion object {
        val JSON_VALIDO: String =
            """
            {
              "schemaVersion": 1,
              "packId": "pack_it_support_networking",
              "courseId": "it_support_networking_b1",
              "title": "Inglés Técnico: Soporte TI y Redes",
              "level": "B1",
              "version": 1,
              "units": [],
              "glossaryEntries": [ { "term": "switch", "translations": ["conmutador"] } ]
            }
            """.trimIndent()
    }
}
