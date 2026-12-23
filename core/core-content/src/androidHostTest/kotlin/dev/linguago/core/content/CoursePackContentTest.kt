package dev.linguago.core.content

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Contrato del paquete modular de especialización profesional empaquetado como
 * recurso global de la app (`app/src/main/assets/packs`, ADR-083): se lee el
 * JSON real y se valida contra DTOs LOCALES del test
 * (no depende de que exista aún `CoursePackManifest` en producción). El
 * mapeo es estricto: cualquier clave desconocida o faltante, tipo incorrecto
 * o campo vacío hace fallar el test (mismo contrato que
 * `ignoreUnknownKeys=false`), igual que la regla de distractores de los
 * MultipleChoice.
 */
public class CoursePackContentTest {
    private val json =
        Json {
            ignoreUnknownKeys = false
            isLenient = false
        }

    @Test
    public fun `el pack de soporte TI respeta el formato y el glosario`() {
        val pack = parsePack(readPackAsset())

        assertEquals(1, pack.schemaVersion)
        assertEquals("pack_it_support_networking", pack.packId)
        assertEquals("it_support_networking_b1", pack.courseId)
        assertEquals("B1", pack.level)
        assertEquals(1, pack.version)
        assertEquals("El pack debe declarar 2 unidades", 2, pack.units.size)

        assertTrue("Cada unidad necesita al menos una lección", pack.units.all { unit -> unit.lessons.isNotEmpty() })
        val lessons = pack.units.flatMap { unit -> unit.lessons }
        assertTrue("Cada lección del pack debe ser B1", lessons.all { lesson -> lesson.cefrLevel == "B1" })

        val exercises = lessons.flatMap { lesson -> lesson.exercises }
        assertTrue("El pack debe tener ejercicios", exercises.isNotEmpty())
        val exerciseIds = exercises.map { exercise -> exercise.id }
        assertEquals(
            "Ids de ejercicio duplicados: ${exerciseIds.groupBy { it }.filterValues { it.size > 1 }.keys}",
            exerciseIds.size,
            exerciseIds.distinct().size,
        )
        assertTrue("Todos los ids de ejercicio deben empezar por it-", exerciseIds.all { id -> id.startsWith("it-") })

        pack.units.forEach { unit ->
            val unitTypes =
                unit.lessons
                    .flatMap { lesson -> lesson.exercises }
                    .map { exercise -> exercise.type }
                    .toSet()
            REQUIRED_UNIT_TYPES.forEach { type ->
                assertTrue("La unidad ${unit.id} no incluye un ejercicio $type", type in unitTypes)
            }
        }

        assertNoBlankFields(pack)
        assertExerciseShapes(exercises)
        assertGlossary(pack.glossaryEntries)
    }

    @Test
    public fun `cada MultipleChoice usa distractores de la misma categoria y longitud`() {
        val pack = parsePack(readPackAsset())
        val multipleChoices =
            pack.units
                .flatMap { unit -> unit.lessons }
                .flatMap { lesson -> lesson.exercises }
                .filter { exercise -> exercise.type == "MultipleChoice" }
        assertTrue("El pack debe incluir ejercicios MultipleChoice", multipleChoices.isNotEmpty())

        multipleChoices.forEach { exercise ->
            val correctIndex = exercise.correctIndex
            assertTrue("${exercise.id} no declara correctIndex", correctIndex != null)
            if (correctIndex == null) return@forEach
            val options = exercise.options
            assertTrue("${exercise.id} necesita al menos 2 opciones", options.size >= 2)
            assertEquals("${exercise.id} tiene opciones repetidas", options.size, options.distinct().size)
            assertTrue("${exercise.id} tiene correctIndex fuera de rango", correctIndex in options.indices)

            val correct = options[correctIndex]
            options.forEachIndexed { index, option ->
                if (index == correctIndex) return@forEachIndexed
                assertTrue(
                    "${exercise.id}: '$option' no comparte categoría con '$correct'",
                    sameCategory(correct, option),
                )
                assertTrue(
                    "${exercise.id}: '$option' no respeta el margen de longitud de '$correct'",
                    isComparableLength(correct, option),
                )
            }
        }
    }

    private fun readPackAsset(): String {
        // Los packs son recursos globales de la app (ADR-083), no del curso.
        val path = File(contentRoot().parentFile, "app/src/main/assets/packs/$PACK_FILE")
        assertTrue("Falta el asset del pack: ${path.path}", path.exists())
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

    private fun assertNoBlankFields(pack: PackDto) {
        assertTrue("packId vacío", pack.packId.isNotBlank())
        assertTrue("courseId vacío", pack.courseId.isNotBlank())
        assertTrue("title vacío", pack.title.isNotBlank())
        assertTrue("level vacío", pack.level.isNotBlank())
        pack.units.forEach { unit ->
            assertTrue("Unidad sin id", unit.id.isNotBlank())
            assertTrue("Unidad sin título", unit.title.isNotBlank())
            unit.lessons.forEach { lesson ->
                assertTrue("Lección sin id", lesson.id.isNotBlank())
                assertTrue("Lección sin título", lesson.title.isNotBlank())
                assertTrue("Lección ${lesson.id} sin cefrLevel", lesson.cefrLevel.isNotBlank())
                lesson.scenario?.let { scenario ->
                    assertTrue("Lección ${lesson.id} con scenario vacío", scenario.isNotBlank())
                }
                lesson.canDo?.let { canDo ->
                    assertTrue("Lección ${lesson.id} con canDo vacío", canDo.isNotBlank())
                }
            }
        }
        pack.glossaryEntries.forEach { entry ->
            assertTrue("Entrada de glosario sin término", entry.term.isNotBlank())
            assertTrue("Entrada '${entry.term}' sin traducciones", entry.translations.isNotEmpty())
            entry.translations.forEach { translation ->
                assertTrue("Traducción vacía en '${entry.term}'", translation.isNotBlank())
            }
        }
    }

    private fun assertExerciseShapes(exercises: List<PackExerciseDto>) {
        exercises.forEach { exercise ->
            assertTrue("Ejercicio sin id", exercise.id.isNotBlank())
            assertTrue("Ejercicio ${exercise.id} de tipo desconocido: ${exercise.type}", exercise.type in EXERCISE_TYPES)
            exercise.feedbackOnError?.let { feedback ->
                assertTrue("${exercise.id} con feedbackOnError vacío", feedback.explanation.isNotBlank())
                feedback.type?.let { type ->
                    assertTrue("${exercise.id} con tipo de error desconocido: $type", type in FEEDBACK_TYPES)
                }
            }
            exercise.feedbackOnSuccess?.let { feedback ->
                assertTrue("${exercise.id} con feedbackOnSuccess vacío", feedback.explanation.isNotBlank())
            }
            when (exercise.type) {
                "MultipleChoice" -> {
                    assertTrue("${exercise.id} sin pregunta", !exercise.question.isNullOrBlank())
                    assertTrue("${exercise.id} sin opciones", exercise.options.isNotEmpty())
                    exercise.options.forEach { option ->
                        assertTrue("${exercise.id} con opción vacía", option.isNotBlank())
                    }
                    assertTrue("${exercise.id} sin correctIndex", exercise.correctIndex != null)
                }
                "OrderWords" -> {
                    assertTrue("${exercise.id} sin tokens", exercise.tokens.isNotEmpty())
                    exercise.sourcePhrase?.let { sourcePhrase ->
                        assertTrue("${exercise.id} con sourcePhrase vacía", sourcePhrase.isNotBlank())
                    }
                    assertEquals(
                        "${exercise.id} con tokens y respuesta de distinto tamaño",
                        exercise.tokens.size,
                        exercise.answerTokens.size,
                    )
                    (exercise.tokens + exercise.answerTokens).forEach { token ->
                        assertTrue("${exercise.id} con token vacío", token.isNotBlank())
                    }
                }
                "MatchPairs" -> {
                    assertTrue("${exercise.id} sin parejas", exercise.pairs.isNotEmpty())
                    exercise.pairs.forEach { pair ->
                        assertTrue("${exercise.id} con pareja izquierda vacía", pair.left.isNotBlank())
                        assertTrue("${exercise.id} con pareja derecha vacía", pair.right.isNotBlank())
                    }
                }
                "ListenType" -> {
                    assertTrue("${exercise.id} sin transcription", !exercise.transcription.isNullOrBlank())
                    assertTrue("${exercise.id} sin audioText", !exercise.audioText.isNullOrBlank())
                }
            }
        }
    }

    private fun assertGlossary(entries: List<PackGlossaryEntryDto>) {
        assertTrue(
            "El glosario debe tener al menos $MIN_GLOSSARY_ENTRIES términos (tiene ${entries.size})",
            entries.size >= MIN_GLOSSARY_ENTRIES,
        )
        val terms = entries.map { entry -> entry.term.lowercase() }
        assertEquals("Términos de glosario duplicados", terms.size, terms.distinct().size)
    }

    private fun sameCategory(
        correct: String,
        distractor: String,
    ): Boolean {
        val correctWords = words(correct)
        val distractorWords = words(distractor)
        if (correctWords.isEmpty() || distractorWords.isEmpty()) return false
        if ((correctWords.size == 1) != (distractorWords.size == 1)) return false
        if (correct.first().isUpperCase() != distractor.first().isUpperCase()) return false
        return terminalPunctuation(correct) == terminalPunctuation(distractor)
    }

    private fun isComparableLength(
        correct: String,
        distractor: String,
    ): Boolean {
        val correctWords = words(correct).size
        val distractorWords = words(distractor).size
        if (correctWords <= SHORT_ANSWER_WORDS) return distractorWords in 1..MAX_WORDS_FOR_SHORT_ANSWER
        return withinMargin(distractorWords, correctWords) && withinMargin(distractor.length, correct.length)
    }

    private fun withinMargin(
        value: Int,
        reference: Int,
    ): Boolean {
        val floor = reference * (1 - LENGTH_MARGIN)
        val ceil = reference * (1 + LENGTH_MARGIN)
        return value.toDouble() >= floor && value.toDouble() <= ceil
    }

    private fun words(text: String): List<String> = text.trim().split(WHITESPACE).filter { word -> word.isNotBlank() }

    private fun terminalPunctuation(text: String): Char? = text.trim().lastOrNull()?.takeIf { char -> char in TERMINAL_PUNCTUATION }

    private fun parsePack(raw: String): PackDto {
        val root = json.parseToJsonElement(raw).jsonObject
        root.assertKeys("pack", ROOT_KEYS)
        return PackDto(
            schemaVersion = root.int("schemaVersion"),
            packId = root.string("packId"),
            courseId = root.string("courseId"),
            title = root.string("title"),
            level = root.string("level"),
            version = root.int("version"),
            units = root.array("units").mapIndexed { index, element -> parseUnit(element, index) },
            glossaryEntries =
                root.array("glossaryEntries").mapIndexed { index, element ->
                    parseGlossaryEntry(element, index)
                },
        )
    }

    private fun parseUnit(
        element: JsonElement,
        index: Int,
    ): PackUnitDto {
        val where = "units[$index]"
        val unit = element.asObject(where)
        unit.assertKeys(where, UNIT_KEYS)
        return PackUnitDto(
            id = unit.string("id"),
            title = unit.string("title"),
            lessons =
                unit.array("lessons").mapIndexed { lessonIndex, lesson ->
                    parseLesson(lesson, where, lessonIndex)
                },
        )
    }

    private fun parseLesson(
        element: JsonElement,
        unitWhere: String,
        index: Int,
    ): PackLessonDto {
        val where = "$unitWhere.lessons[$index]"
        val lesson = element.asObject(where)
        lesson.assertKeys(where, LESSON_KEYS)
        return PackLessonDto(
            id = lesson.string("id"),
            title = lesson.string("title"),
            cefrLevel = lesson.string("cefrLevel"),
            scenario = lesson.optionalString("scenario"),
            canDo = lesson.optionalString("canDo"),
            exercises =
                lesson.array("exercises").mapIndexed { exerciseIndex, exercise ->
                    parseExercise(exercise, where, exerciseIndex)
                },
        )
    }

    private fun parseExercise(
        element: JsonElement,
        lessonWhere: String,
        index: Int,
    ): PackExerciseDto {
        val where = "$lessonWhere.exercises[$index]"
        val exercise = element.asObject(where)
        val type = exercise.string("type")
        val expectedKeys = EXERCISE_KEYS[type]
        checkNotNull(expectedKeys) { "$where usa un tipo desconocido: $type" }
        exercise.assertKeys(where, expectedKeys)
        return PackExerciseDto(
            type = type,
            id = exercise.string("id"),
            question = exercise.optionalString("question"),
            options = exercise.stringList("options"),
            correctIndex = exercise.optionalInt("correctIndex"),
            pairs =
                exercise.objectList("pairs").mapIndexed { pairIndex, pair ->
                    parsePair(pair, "$where.pairs[$pairIndex]")
                },
            tokens = exercise.stringList("tokens"),
            answerTokens = exercise.stringList("answerTokens"),
            sourcePhrase = exercise.optionalString("sourcePhrase"),
            transcription = exercise.optionalString("transcription"),
            audioText = exercise.optionalString("audioText"),
            feedbackOnError =
                exercise.optionalObject("feedbackOnError")?.let { feedback ->
                    parseFeedback(feedback, "$where.feedbackOnError", ERROR_FEEDBACK_KEYS)
                },
            feedbackOnSuccess =
                exercise.optionalObject("feedbackOnSuccess")?.let { feedback ->
                    parseFeedback(feedback, "$where.feedbackOnSuccess", SUCCESS_FEEDBACK_KEYS)
                },
        )
    }

    private fun parsePair(
        pair: JsonObject,
        where: String,
    ): PackPairDto {
        pair.assertKeys(where, PAIR_KEYS)
        return PackPairDto(left = pair.string("left"), right = pair.string("right"))
    }

    private fun parseFeedback(
        feedback: JsonObject,
        where: String,
        expectedKeys: Set<String>,
    ): PackFeedbackDto {
        feedback.assertKeys(where, expectedKeys)
        return PackFeedbackDto(
            type = feedback.optionalString("type"),
            explanation = feedback.string("explanation"),
        )
    }

    private fun parseGlossaryEntry(
        element: JsonElement,
        index: Int,
    ): PackGlossaryEntryDto {
        val where = "glossaryEntries[$index]"
        val entry = element.asObject(where)
        entry.assertKeys(where, GLOSSARY_KEYS)
        return PackGlossaryEntryDto(
            term = entry.string("term"),
            translations = entry.stringList("translations"),
        )
    }

    private fun JsonObject.assertKeys(
        where: String,
        expected: Set<String>,
    ) {
        assertEquals("Claves inesperadas o faltantes en $where", expected, keys)
    }

    private fun JsonObject.string(name: String): String {
        val element = getValue(name)
        return element.asString(name)
    }

    private fun JsonObject.optionalString(name: String): String? {
        val element = this[name] ?: return null
        return element.asString(name)
    }

    private fun JsonObject.int(name: String): Int = checkNotNull(optionalInt(name)) { "$name es obligatorio" }

    private fun JsonObject.optionalInt(name: String): Int? {
        val element = this[name] ?: return null
        check(element is JsonPrimitive) { "$name debe ser un entero" }
        val value = element.intOrNull
        checkNotNull(value) { "$name debe ser un entero" }
        return value
    }

    private fun JsonObject.array(name: String): JsonArray {
        val element = getValue(name)
        check(element is JsonArray) { "$name debe ser un array" }
        return element
    }

    private fun JsonObject.stringList(name: String): List<String> {
        val element = this[name] ?: return emptyList()
        check(element is JsonArray) { "$name debe ser un array" }
        return element.mapIndexed { index, item -> item.asString("$name[$index]") }
    }

    private fun JsonObject.objectList(name: String): List<JsonObject> {
        val element = this[name] ?: return emptyList()
        check(element is JsonArray) { "$name debe ser un array" }
        return element.mapIndexed { index, item -> item.asObject("$name[$index]") }
    }

    private fun JsonObject.optionalObject(name: String): JsonObject? {
        val element = this[name] ?: return null
        check(element is JsonObject) { "$name debe ser un objeto" }
        return element
    }

    private fun JsonElement.asObject(where: String): JsonObject {
        val element = this
        check(element is JsonObject) { "$where debe ser un objeto JSON" }
        return element
    }

    private fun JsonElement.asString(where: String): String {
        val element = this
        check(element is JsonPrimitive) { "$where debe ser texto" }
        check(element.isString) { "$where debe ser texto" }
        return element.content
    }

    private data class PackDto(
        val schemaVersion: Int,
        val packId: String,
        val courseId: String,
        val title: String,
        val level: String,
        val version: Int,
        val units: List<PackUnitDto>,
        val glossaryEntries: List<PackGlossaryEntryDto>,
    )

    private data class PackUnitDto(
        val id: String,
        val title: String,
        val lessons: List<PackLessonDto>,
    )

    private data class PackLessonDto(
        val id: String,
        val title: String,
        val cefrLevel: String,
        val scenario: String?,
        val canDo: String?,
        val exercises: List<PackExerciseDto>,
    )

    private data class PackExerciseDto(
        val type: String,
        val id: String,
        val question: String?,
        val options: List<String>,
        val correctIndex: Int?,
        val pairs: List<PackPairDto>,
        val tokens: List<String>,
        val answerTokens: List<String>,
        val sourcePhrase: String?,
        val transcription: String?,
        val audioText: String?,
        val feedbackOnError: PackFeedbackDto?,
        val feedbackOnSuccess: PackFeedbackDto?,
    )

    private data class PackPairDto(
        val left: String,
        val right: String,
    )

    private data class PackFeedbackDto(
        val type: String?,
        val explanation: String,
    )

    private data class PackGlossaryEntryDto(
        val term: String,
        val translations: List<String>,
    )

    private companion object {
        private const val PACK_FILE = "pack_it_support_networking.json"
        private const val SEARCH_DEPTH_UP = 4
        private const val MIN_GLOSSARY_ENTRIES = 15
        private const val LENGTH_MARGIN = 0.30
        private const val SHORT_ANSWER_WORDS = 2
        private const val MAX_WORDS_FOR_SHORT_ANSWER = 3
        private const val TERMINAL_PUNCTUATION = ".?!:"
        private val WHITESPACE = Regex("\\s+")

        private val ROOT_KEYS =
            setOf(
                "schemaVersion",
                "packId",
                "courseId",
                "title",
                "level",
                "version",
                "units",
                "glossaryEntries",
            )
        private val UNIT_KEYS = setOf("id", "title", "lessons")
        private val LESSON_KEYS = setOf("id", "title", "cefrLevel", "scenario", "canDo", "exercises")
        private val EXERCISE_COMMON_KEYS = setOf("type", "id", "feedbackOnError", "feedbackOnSuccess")
        private val EXERCISE_KEYS =
            mapOf(
                "MultipleChoice" to EXERCISE_COMMON_KEYS + setOf("question", "options", "correctIndex"),
                "OrderWords" to EXERCISE_COMMON_KEYS + setOf("sourcePhrase", "tokens", "answerTokens"),
                "MatchPairs" to EXERCISE_COMMON_KEYS + setOf("pairs"),
                "ListenType" to EXERCISE_COMMON_KEYS + setOf("transcription", "audioText"),
            )
        private val EXERCISE_TYPES = EXERCISE_KEYS.keys
        private val REQUIRED_UNIT_TYPES = setOf("MultipleChoice", "OrderWords", "MatchPairs", "ListenType")
        private val FEEDBACK_TYPES =
            setOf(
                "grammar",
                "vocabulary",
                "spelling",
                "pronunciation",
                "word_order",
                "register",
                "comprehension",
            )
        private val ERROR_FEEDBACK_KEYS = setOf("type", "explanation")
        private val SUCCESS_FEEDBACK_KEYS = setOf("explanation")
        private val PAIR_KEYS = setOf("left", "right")
        private val GLOSSARY_KEYS = setOf("term", "translations")
    }
}
