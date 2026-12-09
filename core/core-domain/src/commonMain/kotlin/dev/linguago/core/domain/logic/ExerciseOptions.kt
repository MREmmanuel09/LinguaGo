package dev.linguago.core.domain.logic

import dev.linguago.core.domain.model.Exercise
import kotlin.random.Random

/**
 * Aleatoriza el orden de las opciones de un ejercicio sin cambiar cuál es la
 * respuesta correcta: los tipos con `correctIndex` recalculan el índice tras
 * barajar, y los que guardan la respuesta por valor (kana, kanji, partícula,
 * cloze) solo reordenan su lista. Así el grader y la UI siguen funcionando
 * igual y el sesgo del contenido (la correcta casi siempre primero) no se
 * traslada al aprendiz.
 *
 * Los tipos sin opciones se devuelven intactos.
 */
public fun Exercise.withShuffledOptions(random: Random = Random.Default): Exercise =
    when (this) {
        is Exercise.MultipleChoice -> {
            val (shuffled, index) = options.shuffledWithCorrect(correctIndex, random)
            copy(options = shuffled, correctIndex = index)
        }
        is Exercise.ListenChoose -> {
            val (shuffled, index) = options.shuffledWithCorrect(correctIndex, random)
            copy(options = shuffled, correctIndex = index)
        }
        is Exercise.AudioOnlyPrompt -> {
            val (shuffled, index) = options.shuffledWithCorrect(correctIndex, random)
            copy(options = shuffled, correctIndex = index)
        }
        is Exercise.KanaChoose -> copy(romajiOptions = romajiOptions.shuffled(random))
        is Exercise.KanjiReading -> copy(readingOptions = readingOptions.shuffled(random))
        is Exercise.ParticleFill -> copy(particles = particles.shuffled(random))
        is Exercise.ClozeDragDrop ->
            copy(
                blanks =
                    blanks.map { blank ->
                        blank.copy(options = blank.options.shuffled(random))
                    },
            )
        else -> this
    }

/**
 * Baraja [this] y devuelve la lista nueva junto con la posición que ocupa
 * [correctIndex] en ella. Si el índice no es válido (contenido ya inválido),
 * devuelve la lista intacta para no empeorar el error.
 */
private fun <T> List<T>.shuffledWithCorrect(
    correctIndex: Int,
    random: Random,
): Pair<List<T>, Int> {
    if (correctIndex !in indices) return this to correctIndex
    val order = indices.shuffled(random)
    return order.map { index -> this[index] } to order.indexOf(correctIndex)
}
