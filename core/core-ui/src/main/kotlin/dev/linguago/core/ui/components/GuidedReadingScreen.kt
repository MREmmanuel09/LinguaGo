package dev.linguago.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.linguago.core.domain.glossary.LessonGlossary
import dev.linguago.core.domain.reading.GuidedReadingQuestion
import dev.linguago.core.domain.reading.GuidedReadingWord
import dev.linguago.core.ui.feedback.FeedbackCue
import dev.linguago.core.ui.feedback.LocalInteractionFeedback
import dev.linguago.core.ui.feedback.feedbackClickable
import dev.linguago.core.ui.theme.LinguaSpacing
import dev.linguago.core.ui.theme.LinguaTheme
import dev.linguago.core.ui.theme.linguaExtendedColors

/** Velocidades admitidas por la lectura guiada. */
public val GuidedReadingSpeeds: List<Float> = listOf(1f, 0.75f, 0.5f)

/**
 * Estado inmutable de la Lectura Guiada Sincronizada: texto, palabra activa,
 * reproducción, velocidad, preguntas respondidas y glosario de apoyo.
 */
@Immutable
public data class GuidedReadingUiState(
    public val title: String = "",
    public val text: String = "",
    public val words: List<GuidedReadingWord> = emptyList(),
    public val activeWordIndex: Int = -1,
    public val playing: Boolean = false,
    public val speed: Float = 1f,
    public val questions: List<GuidedReadingQuestion> = emptyList(),
    public val answers: Map<Int, Int> = emptyMap(),
    public val glossary: Map<String, List<String>> = emptyMap(),
)

/**
 * Lectura Guiada Sincronizada (ADR-079): resalta la palabra que se pronuncia,
 * permite tap o long-press en cualquier palabra (pausa el TTS y abre la
 * burbuja de [LessonGlossary]; el tap además avisa por [onWordTap]) y muestra
 * las preguntas de comprensión con el estilo de opciones de la app. Sin red:
 * el audio lo pone el `TextToSpeech` local.
 */
@Composable
public fun GuidedReadingScreen(
    state: GuidedReadingUiState,
    onPlayPause: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPauseForGlossary: () -> Unit,
    onQuestionAnswer: (question: Int, option: Int) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    /** Palabra tocada con tap (además del long-press, que no avisa). */
    onWordTap: (String) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val extended = linguaExtendedColors()
    val feedback = LocalInteractionFeedback.current
    val haptics = LocalHapticFeedback.current
    var layout by remember(state.text) { mutableStateOf<TextLayoutResult?>(null) }
    var tooltip by remember(state.text) { mutableStateOf<GlossaryTooltip?>(null) }
    val highlight = extended.semanticCyan.copy(alpha = 0.22f)
    val currentOnWordTap by rememberUpdatedState(onWordTap)

    fun handleWordAt(
        position: Offset,
        isLongPress: Boolean = false,
    ) {
        val result = layout ?: return
        val offset = result.getOffsetForPosition(position)
        val index = wordIndexAt(state.words, offset) ?: return
        val word = state.words[index]
        val translations =
            LessonGlossary.lookupPhrase(state.glossary, word.text)
                ?: listOf("Sin traducción en el glosario")
        if (isLongPress) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (state.playing) onPauseForGlossary()
        if (!isLongPress) currentOnWordTap(word.text)
        val box = result.getBoundingBox(offset)
        tooltip =
            GlossaryTooltip(
                term = word.text,
                translations = translations,
                x = box.left.toInt(),
                y = box.top.toInt(),
                width = box.width.toInt(),
            )
    }

    val annotated =
        remember(state.text, state.words, state.activeWordIndex, highlight) {
            buildAnnotatedString {
                append(state.text)
                state.words.getOrNull(state.activeWordIndex)?.let { word ->
                    addStyle(
                        SpanStyle(background = highlight, fontWeight = FontWeight.Bold),
                        word.start,
                        word.end,
                    )
                }
            }
        }

    Column(
        modifier = modifier.fillMaxWidth().padding(LinguaSpacing.L_DP.dp),
        verticalArrangement = Arrangement.spacedBy(LinguaSpacing.M_DP.dp),
    ) {
        Text(
            text = state.title,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LinguaSpacing.S_DP.dp),
        ) {
            AudioPill(
                label = if (state.playing) "⏸ Pausar" else "▶ Escuchar",
                selected = state.playing,
                onClick = {
                    feedback.play(FeedbackCue.TAP)
                    onPlayPause()
                },
            )
            GuidedReadingSpeeds.forEach { speed ->
                AudioPill(
                    label = speedLabel(speed),
                    selected = state.speed == speed,
                    onClick = {
                        feedback.play(FeedbackCue.TAP)
                        onSpeedChange(speed)
                    },
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = annotated,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onBackground,
                onTextLayout = { result -> layout = result },
                modifier =
                    Modifier.pointerInput(state.words, state.glossary) {
                        detectTapGestures(
                            onTap = { position -> handleWordAt(position) },
                            onLongPress = { position ->
                                handleWordAt(position, isLongPress = true)
                            },
                        )
                    },
            )
            tooltip?.let { current ->
                TranslationTooltip(
                    translations = current.translations,
                    term = current.term,
                    visible = true,
                    onDismiss = { tooltip = null },
                    anchorOffset = IntOffset(current.x, current.y),
                    anchorWidth = current.width,
                    dismissible = true,
                )
            }
        }
        if (state.questions.isNotEmpty()) {
            Text(
                text = "Comprensión lectora",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            state.questions.forEachIndexed { questionIndex, question ->
                OptionCardShell {
                    Text(
                        text = "${questionIndex + 1}. ${question.prompt}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(LinguaSpacing.XS_DP.dp))
                    question.options.forEachIndexed { optionIndex, option ->
                        OptionCard(
                            text = option,
                            selected = state.answers[questionIndex] == optionIndex,
                            onClick = { onQuestionAnswer(questionIndex, optionIndex) },
                            translations = LessonGlossary.lookupPhrase(state.glossary, option),
                        )
                    }
                }
            }
        }
        PrimaryButton3D(
            text = "Continuar",
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Tarjeta contenedora de una pregunta con el fondo de superficie del tema. */
@Composable
private fun OptionCardShell(content: @Composable () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .padding(LinguaSpacing.M_DP.dp),
        verticalArrangement = Arrangement.spacedBy(LinguaSpacing.XS_DP.dp),
    ) {
        content()
    }
}

/** Píldora de control de audio o velocidad. */
@Composable
private fun AudioPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = linguaExtendedColors()
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier =
            Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) extended.semanticCyan else colors.surfaceVariant)
                .feedbackClickable(FeedbackCue.TAP, onClick = onClick)
                .padding(horizontal = LinguaSpacing.M_DP.dp, vertical = LinguaSpacing.S_DP.dp),
    )
}

private fun speedLabel(speed: Float): String =
    when (speed) {
        0.75f -> "0.75x"
        0.5f -> "0.50x"
        else -> "1x"
    }

/** Índice de la palabra que contiene [offset] o la anterior más cercana. */
private fun wordIndexAt(
    words: List<GuidedReadingWord>,
    offset: Int,
): Int? {
    if (words.isEmpty()) return null
    val containing = words.indexOfFirst { word -> offset in word.start until word.end }
    if (containing >= 0) return containing
    return words.indexOfLast { word -> word.start <= offset }.takeIf { it >= 0 } ?: 0
}

private data class GlossaryTooltip(
    val term: String,
    val translations: List<String>,
    val x: Int,
    val y: Int,
    val width: Int,
)

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun GuidedReadingScreenPreview() {
    LinguaTheme {
        GuidedReadingScreen(
            state =
                GuidedReadingUiState(
                    title = "Mi rutina",
                    text = "I wake up at seven. I don't work on Sunday.",
                    words =
                        dev.linguago.core.domain.reading.GuidedReadingExercise.tokenize(
                            "I wake up at seven. I don't work on Sunday.",
                        ),
                    activeWordIndex = 3,
                    playing = true,
                    questions =
                        listOf(
                            GuidedReadingQuestion(
                                prompt = "¿A qué hora me levanto?",
                                options = listOf("A las siete", "A las ocho"),
                                correctIndex = 0,
                            ),
                        ),
                    glossary = mapOf("wake" to listOf("despertarse"), "work" to listOf("trabajar")),
                ),
            onPlayPause = {},
            onSpeedChange = {},
            onPauseForGlossary = {},
            onQuestionAnswer = { _, _ -> },
            onContinue = {},
        )
    }
}
