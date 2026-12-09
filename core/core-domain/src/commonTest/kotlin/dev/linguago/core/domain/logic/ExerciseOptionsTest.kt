package dev.linguago.core.domain.logic

import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.model.ExerciseId
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Aleatorización de opciones (sesgo del contenido): respuesta y orden. */
public class ExerciseOptionsTest {
    private fun id(value: String): ExerciseId = ExerciseId(value)

    private fun multipleChoice(): Exercise.MultipleChoice =
        Exercise.MultipleChoice(
            id = id("mc"),
            question = "¿Cómo se dice hola?",
            options = listOf("Hello", "Bye", "Thanks"),
            correctIndex = 0,
        )

    @Test
    public fun multipleChoiceKeepsTheSameCorrectAnswer() {
        val original = multipleChoice()
        val correct = original.options[original.correctIndex]
        repeat(200) { seed ->
            val shuffled = original.withShuffledOptions(Random(seed)) as Exercise.MultipleChoice
            assertEquals(original.options.toSet(), shuffled.options.toSet())
            assertEquals(correct, shuffled.options[shuffled.correctIndex])
        }
    }

    @Test
    public fun multipleChoiceSpreadsTheCorrectAnswerAcrossPositions() {
        val original = multipleChoice()
        val counts = IntArray(original.options.size)
        repeat(600) { seed ->
            val shuffled = original.withShuffledOptions(Random(seed)) as Exercise.MultipleChoice
            counts[shuffled.correctIndex]++
        }
        // Con 600 intentos y 3 posiciones, cada una debería rondar 200.
        assertTrue(counts.all { count -> count > 100 }, "distribución sesgada: ${counts.toList()}")
    }

    @Test
    public fun listenChooseKeepsTheSameCorrectAnswer() {
        val original =
            Exercise.ListenChoose(
                id = id("lc"),
                options = listOf("uno", "dos", "tres"),
                correctIndex = 2,
                audioText = "three",
            )
        val correct = original.options[original.correctIndex]
        repeat(100) { seed ->
            val shuffled = original.withShuffledOptions(Random(seed)) as Exercise.ListenChoose
            assertEquals(correct, shuffled.options[shuffled.correctIndex])
            assertEquals(original.audioText, shuffled.audioText)
        }
    }

    @Test
    public fun audioOnlyPromptKeepsTheSameCorrectAnswer() {
        val original =
            Exercise.AudioOnlyPrompt(
                id = id("ao"),
                audioText = "I can't bring the deadline forward.",
                options = listOf("A discount", "A phased delivery"),
                correctIndex = 0,
            )
        val correct = original.options[original.correctIndex]
        repeat(100) { seed ->
            val shuffled = original.withShuffledOptions(Random(seed)) as Exercise.AudioOnlyPrompt
            assertEquals(correct, shuffled.options[shuffled.correctIndex])
        }
    }

    @Test
    public fun kanaKanjiAndParticleOptionsAreShuffledByValue() {
        val kana = Exercise.KanaChoose(id = id("k"), kana = "あ", romajiOptions = listOf("a", "e", "o"), correctRomaji = "a")
        val kanji = Exercise.KanjiReading(id = id("kj"), kanji = "山", readingOptions = listOf("yama", "kawa"), correctReading = "yama")
        val particle =
            Exercise.ParticleFill(
                id = id("p"),
                sentenceTemplate = "わたし{{}}がくせい",
                particles = listOf("は", "が", "を"),
                correctParticle = "は",
            )
        val orders = HashSet<List<String>>()
        repeat(50) { seed ->
            val random = Random(seed)
            val shuffledKana = kana.withShuffledOptions(random) as Exercise.KanaChoose
            val shuffledKanji = kanji.withShuffledOptions(random) as Exercise.KanjiReading
            val shuffledParticle = particle.withShuffledOptions(random) as Exercise.ParticleFill
            assertEquals(kana.romajiOptions.toSet(), shuffledKana.romajiOptions.toSet())
            assertEquals(kanji.readingOptions.toSet(), shuffledKanji.readingOptions.toSet())
            assertEquals(particle.particles.toSet(), shuffledParticle.particles.toSet())
            orders += shuffledKana.romajiOptions
        }
        // Con 50 semillas no debería repetirse siempre el mismo orden.
        assertTrue(orders.size > 1, "las opciones no se aleatorizan")
    }

    @Test
    public fun clozeBlanksKeepEveryAnswerAmongTheirOptions() {
        val original =
            Exercise.ClozeDragDrop(
                id = id("cz"),
                passage = "I {{a}} it and {{b}} it.",
                blanks =
                    listOf(
                        Exercise.ClozeBlank(id = "a", answer = "read", options = listOf("read", "red")),
                        Exercise.ClozeBlank(id = "b", answer = "wrote", options = listOf("wrote", "rot")),
                    ),
            )
        repeat(50) { seed ->
            val shuffled = original.withShuffledOptions(Random(seed)) as Exercise.ClozeDragDrop
            shuffled.blanks.zip(original.blanks).forEach { (new, old) ->
                assertEquals(old.options.toSet(), new.options.toSet())
                assertTrue(old.answer in new.options)
            }
        }
    }

    @Test
    public fun exercisesWithoutOptionsAreUntouched() {
        val dictation = Exercise.ListenType(id = id("lt"), transcription = "hola", audioText = "hola")
        assertEquals(dictation, dictation.withShuffledOptions(Random(1)))
    }
}
