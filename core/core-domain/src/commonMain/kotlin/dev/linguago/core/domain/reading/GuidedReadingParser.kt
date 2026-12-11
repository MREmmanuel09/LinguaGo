package dev.linguago.core.domain.reading

import dev.linguago.core.domain.model.CefrLevel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Parser estricto del JSON de lecturas guiadas (`assets/readings/`). Valida
 * campos obligatorios, nivel CEFR, 2–3 preguntas por lectura y el índice de la
 * respuesta correcta; cualquier incumplimiento devuelve error.
 */
public object GuidedReadingParser {
    private val json =
        Json {
            ignoreUnknownKeys = false
            isLenient = false
        }

    public sealed interface ParseResult {
        public data class Success(
            val readings: List<GuidedReadingExercise>,
        ) : ParseResult

        public data class Failure(
            val reason: String,
        ) : ParseResult
    }

    public fun parse(raw: String): ParseResult =
        try {
            val file = json.decodeFromString(GuidedReadingFileDto.serializer(), raw)
            val readings = file.readings.mapIndexed { index, dto -> dto.toDomain(index) }
            ParseResult.Success(readings)
        } catch (error: IllegalArgumentException) {
            ParseResult.Failure("JSON de lectura inválido: ${error.message}")
        }

    @Serializable
    private data class GuidedReadingFileDto(
        @SerialName("version") val version: Int,
        @SerialName("readings") val readings: List<GuidedReadingDto>,
    )

    @Serializable
    private data class GuidedReadingDto(
        @SerialName("id") val id: String,
        @SerialName("title") val title: String,
        @SerialName("level") val level: String,
        @SerialName("text") val text: String,
        @SerialName("questions") val questions: List<QuestionDto>,
    )

    @Serializable
    private data class QuestionDto(
        @SerialName("prompt") val prompt: String,
        @SerialName("options") val options: List<String>,
        @SerialName("correctIndex") val correctIndex: Int,
    )

    private fun GuidedReadingDto.toDomain(index: Int): GuidedReadingExercise {
        require(id.isNotBlank()) { "reading[$index] sin id" }
        require(title.isNotBlank()) { "reading[$index] sin título" }
        require(text.isNotBlank()) { "reading[$index] sin texto" }
        require(questions.size in MIN_QUESTIONS..MAX_QUESTIONS) {
            "reading[$index] debe tener $MIN_QUESTIONS–$MAX_QUESTIONS preguntas"
        }
        val parsedQuestions =
            questions.mapIndexed { qIndex, question ->
                require(question.prompt.isNotBlank()) { "reading[$index].questions[$qIndex] sin enunciado" }
                require(question.options.size >= MIN_OPTIONS) {
                    "reading[$index].questions[$qIndex] necesita $MIN_OPTIONS opciones"
                }
                require(question.options.all { option -> option.isNotBlank() }) {
                    "reading[$index].questions[$qIndex] tiene opciones vacías"
                }
                require(question.correctIndex in question.options.indices) {
                    "reading[$index].questions[$qIndex] correctIndex fuera de rango"
                }
                GuidedReadingQuestion(
                    prompt = question.prompt,
                    options = question.options.toList(),
                    correctIndex = question.correctIndex,
                )
            }
        return GuidedReadingExercise.create(
            id = id,
            title = title,
            cefrLevel = CefrLevel.valueOf(level.uppercase()),
            text = text,
            questions = parsedQuestions,
        )
    }

    private const val MIN_QUESTIONS = 2
    private const val MAX_QUESTIONS = 3
    private const val MIN_OPTIONS = 2
}
