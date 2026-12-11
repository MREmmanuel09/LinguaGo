package dev.linguago.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.linguago.core.domain.logic.FreeSpeakingFeedback
import dev.linguago.core.domain.logic.FreeSpeakingVerdict
import dev.linguago.core.ui.feedback.FeedbackCue
import dev.linguago.core.ui.feedback.LocalInteractionFeedback
import dev.linguago.core.ui.feedback.feedbackClickable
import dev.linguago.core.ui.theme.LinguaTheme
import dev.linguago.core.ui.theme.LinguaTokens
import dev.linguago.core.ui.theme.linguaExtendedColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Producción oral libre B2 (F2.5, ADR-019): grabación con visualizador de
 * energía RMS en vivo y palabras clave detectadas, paso de revisión con
 * respuesta modelo (TTS), desglose heurístico determinista y autoevaluación
 * de tres niveles por criterio. Nunca bloquea: sin STT se puede saltar (I3).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun FreeSpeakingPanel(
    prompt: String,
    speechAvailable: Boolean,
    recording: Boolean,
    waveform: List<Float>,
    liveKeywords: List<String>,
    partialTranscript: String,
    transcript: String?,
    durationMillis: Long,
    feedback: FreeSpeakingFeedback?,
    detectedGrammarLabels: List<String>,
    modelAnswer: String,
    criteria: List<String>,
    selfAssessment: Map<Int, Int>,
    audioAvailable: Boolean,
    enabled: Boolean = true,
    glossary: Map<String, List<String>> = emptyMap(),
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRate: (criterion: Int, level: Int) -> Unit,
    onRestartRecording: () -> Unit = {},
    minExpectedWords: Int = 0,
    onPlayModel: () -> Unit,
    onSkip: () -> Unit,
    writtenMode: Boolean = false,
    canSpeak: Boolean = true,
    writtenText: String = "",
    onWrittenTextChange: (String) -> Unit = {},
    onWrittenModeChange: (Boolean) -> Unit = {},
    onSubmitWritten: () -> Unit = {},
    startedAtMillis: Long = 0L,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Producción oral",
            style = MaterialTheme.typography.titleLarge,
            color = colors.onBackground,
        )
        InputModeSelector(
            writtenMode = writtenMode,
            canSpeak = canSpeak,
            enabled = enabled && !recording && transcript == null,
            onChange = onWrittenModeChange,
        )
        DialoguePromptBubble(
            prompt = prompt,
            glossary = glossary,
        )
        when {
            recording ->
                RecordingSection(
                    waveform = waveform,
                    liveKeywords = liveKeywords,
                    partialTranscript = partialTranscript,
                    startedAtMillis = startedAtMillis,
                    onStop = onStop,
                )
            transcript != null ->
                ReviewSection(
                    transcript = transcript,
                    durationMillis = durationMillis,
                    feedback = feedback,
                    detectedGrammarLabels = detectedGrammarLabels,
                    modelAnswer = modelAnswer,
                    glossary = glossary,
                    criteria = criteria,
                    selfAssessment = selfAssessment,
                    audioAvailable = audioAvailable,
                    enabled = enabled,
                    onRate = onRate,
                    onPlayModel = onPlayModel,
                    onRestartRecording = onRestartRecording,
                    minExpectedWords = minExpectedWords,
                    written = writtenMode,
                )
            else ->
                ReadySection(
                    speechAvailable = speechAvailable,
                    enabled = enabled,
                    writtenMode = writtenMode,
                    writtenText = writtenText,
                    onWrittenTextChange = onWrittenTextChange,
                    onSubmitWritten = onSubmitWritten,
                    onStart = onStart,
                    onSkip = onSkip,
                )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordingSection(
    waveform: List<Float>,
    liveKeywords: List<String>,
    partialTranscript: String,
    startedAtMillis: Long,
    onStop: () -> Unit,
) {
    RecordingChronometer(startedAtMillis = startedAtMillis)
    VoiceWaveIndicator(
        active = true,
        bars = 24,
        // RMS vivo de SpeechCapture: 0f explícito (silencio) también modula.
        level = waveform.lastOrNull() ?: 0f,
        contentDescription = "Nivel de voz capturado por el micrófono",
        modifier = Modifier.fillMaxWidth().height(48.dp),
    )
    if (liveKeywords.isNotEmpty()) {
        Text(
            text = "Ideas clave detectadas",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            liveKeywords.forEach { term -> KeywordChip(term) }
        }
    }
    if (partialTranscript.isNotBlank()) {
        Text(
            text = "Vamos escuchando: \"$partialTranscript\"",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    PrimaryButton3D(
        text = "Detener grabación",
        onClick = onStop,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ReviewSection(
    transcript: String,
    durationMillis: Long,
    feedback: FreeSpeakingFeedback?,
    detectedGrammarLabels: List<String>,
    modelAnswer: String,
    glossary: Map<String, List<String>>,
    criteria: List<String>,
    selfAssessment: Map<Int, Int>,
    audioAvailable: Boolean,
    enabled: Boolean,
    onRate: (criterion: Int, level: Int) -> Unit,
    onPlayModel: () -> Unit,
    onRestartRecording: () -> Unit,
    minExpectedWords: Int,
    written: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val feedbackPlayer = LocalInteractionFeedback.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(LinguaTokens.RADIUS_CARD_DP.dp))
                .background(colors.surfaceVariant)
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = if (written) "Tu respuesta" else "Lo que entendimos",
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurfaceVariant,
        )
        Text(
            text = transcript.ifBlank { "No detectamos voz. Puedes intentarlo de nuevo." },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurface,
        )
        if (!written) {
            Text(
                text = "Duración: ${(durationMillis / 1000.0).roundToInt()} s",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
    val missingKeyIdeas = feedback != null && feedback.coveredClusters < feedback.totalClusters
    val tooFewWords = feedback != null && minExpectedWords > 0 && feedback.tokenCount < minExpectedWords
    // «Tu resultado» queda justo encima de la autoevaluación para no perder de
    // vista las métricas mientras se marca cada criterio.
    if (feedback != null) {
        HeuristicBreakdown(feedback = feedback, detectedGrammarLabels = detectedGrammarLabels, written = written)
    }
    if (missingKeyIdeas || tooFewWords) {
        Text(
            text =
                if (missingKeyIdeas) {
                    "Sugerencia: menciona por qué vale la pena o pon un ejemplo para sumar otra idea clave."
                } else {
                    "Sugerencia: amplía tu respuesta con una razón más (mínimo $minExpectedWords palabras)."
                },
            style = MaterialTheme.typography.bodySmall,
            color = linguaExtendedColors().warningInk,
        )
        PrimaryButton3D(
            text = if (written) "Editar respuesta" else "Reintentar grabación",
            onClick = onRestartRecording,
            modifier = Modifier.fillMaxWidth(),
            iconRes = if (written) LinguaIcons.EditRes else null,
        )
    } else if (feedback != null) {
        TextButton(
            onClick = onRestartRecording,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = if (written) "Editar respuesta" else "Reintentar grabación")
        }
    }
    if (criteria.isNotEmpty()) {
        SelfAssessment(
            criteria = criteria,
            selfAssessment = selfAssessment,
            enabled = enabled,
            onRate = onRate,
            maxYes = if (missingKeyIdeas || tooFewWords) feedback.coveredClusters else criteria.size,
            written = written,
        )
    }
    CollapsibleModelAnswer(
        modelAnswer = modelAnswer,
        glossary = glossary,
        audioAvailable = audioAvailable,
        onPlayModel = onPlayModel,
    )
}

/**
 * Respuesta modelo plegada por defecto (ADR-071): el audio del modelo sigue
 * accesible en la cabecera y el texto se despliega bajo demanda.
 */
@Composable
private fun CollapsibleModelAnswer(
    modelAnswer: String,
    glossary: Map<String, List<String>>,
    audioAvailable: Boolean,
    onPlayModel: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val feedbackPlayer = LocalInteractionFeedback.current
    val shape = RoundedCornerShape(LinguaTokens.RADIUS_CARD_DP.dp)
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(1.dp, colors.outlineVariant, shape)
                .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = {
                    feedbackPlayer.play(FeedbackCue.TAP)
                    expanded = !expanded
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(text = if (expanded) "Ocultar respuesta modelo ▴" else "Ver respuesta modelo ▾")
            }
            TextButton(
                onClick = {
                    feedbackPlayer.play(FeedbackCue.TAP)
                    onPlayModel()
                },
                enabled = audioAvailable,
            ) {
                Text(text = "Escuchar modelo")
            }
        }
        if (expanded) {
            WordGlossaryText(
                text = modelAnswer,
                glossary = glossary,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
    }
}

@Composable
private fun ReadySection(
    speechAvailable: Boolean,
    enabled: Boolean,
    writtenMode: Boolean,
    writtenText: String,
    onWrittenTextChange: (String) -> Unit,
    onSubmitWritten: () -> Unit,
    onStart: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val feedback = LocalInteractionFeedback.current
    if (writtenMode) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
        OutlinedTextField(
            value = writtenText,
            onValueChange = onWrittenTextChange,
            label = { Text(text = "Tu respuesta escrita") },
            placeholder = {
                Text(text = "Escribe al menos 6 palabras: qué pasó, por qué y qué recomendarías…")
            },
            minLines = 4,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        )
        Text(
            text = "${wordCount(writtenText)} palabras",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            B1_CONNECTORS.forEach { connector ->
                ConnectorChip(
                    label = connector,
                    enabled = enabled,
                    onClick = {
                        val current = writtenText.trim()
                        onWrittenTextChange(if (current.isEmpty()) connector else "$current $connector")
                    },
                )
            }
        }
        PrimaryButton3D(
            text = "Comprobar",
            onClick = onSubmitWritten,
            enabled = enabled && writtenText.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            onClick = {
                feedback.play(FeedbackCue.TAP)
                onSkip()
            },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "Omitir ejercicio")
        }
        return
    }
    Text(
        text =
            if (speechAvailable) {
                "Toca para grabar tu respuesta. Al terminar verás el desglose y la respuesta modelo."
            } else {
                "Reconocimiento de voz no disponible en este dispositivo."
            },
        style = MaterialTheme.typography.bodyMedium,
        color = colors.onSurfaceVariant,
    )
    PrimaryButton3D(
        text = "Grabar respuesta",
        onClick = onStart,
        enabled = speechAvailable && enabled,
        modifier = Modifier.fillMaxWidth(),
    )
    TextButton(
        onClick = {
            feedback.play(FeedbackCue.TAP)
            onSkip()
        },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = "No puedo hablar ahora")
    }
}

/**
 * Selector segmentado Hablar | Escribir (ADR-071): elige la entrada de la
 * producción oral; «Hablar» se deshabilita sin micrófono o con voz silenciada.
 */
@Composable
private fun InputModeSelector(
    writtenMode: Boolean,
    canSpeak: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        InputModeOption(
            label = "Hablar",
            selected = !writtenMode,
            enabled = enabled && canSpeak,
            onClick = { onChange(false) },
            modifier = Modifier.weight(1f),
        )
        InputModeOption(
            label = "Escribir",
            selected = writtenMode,
            enabled = enabled,
            onClick = { onChange(true) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun InputModeOption(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val feedback = LocalInteractionFeedback.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier =
            modifier
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) colors.primary else Color.Transparent)
                .feedbackClickable(FeedbackCue.TAP, enabled = enabled, onClick = onClick)
                .semantics {
                    role = Role.RadioButton
                    this.selected = selected
                }.padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

/** Chip de conector B1: inserta el arranque de frase en la respuesta escrita. */
@Composable
private fun ConnectorChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val feedback = LocalInteractionFeedback.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = colors.onSecondaryContainer,
        modifier =
            Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.secondaryContainer)
                .feedbackClickable(FeedbackCue.TAP, enabled = enabled, onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

private fun wordCount(text: String): Int = text.trim().split(WHITESPACE).count { word -> word.isNotBlank() }

private val WHITESPACE = Regex("\\s+")

/** Arranques B1 sugeridos para la respuesta escrita (ADR-071). */
private val B1_CONNECTORS =
    listOf(
        "In my opinion...",
        "What I liked most...",
        "I would recommend it because...",
    )

/**
 * Cronómetro de la toma larga (ADR-070): `mm:ss / 03:00` en tiempo real,
 * acotado al tope de seguridad de 3 minutos.
 */
@Composable
private fun RecordingChronometer(startedAtMillis: Long) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMillis) {
        while (true) {
            now = System.currentTimeMillis()
            delay(CHRONOMETER_TICK_MILLIS)
        }
    }
    val elapsed = (now - startedAtMillis).coerceIn(0L, LONG_FORM_MAX_MILLIS)
    Text(
        text = "${formatClock(elapsed)} / ${formatClock(LONG_FORM_MAX_MILLIS)}",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

private fun formatClock(millis: Long): String {
    val seconds = millis / 1_000
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}

/** Tope de seguridad de la toma larga (3 minutos, ADR-070). */
private const val LONG_FORM_MAX_MILLIS = 180_000L
private const val CHRONOMETER_TICK_MILLIS = 500L

@Composable
private fun KeywordChip(term: String) {
    Text(
        text = term,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier =
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.tertiaryContainer)
                .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun HeuristicBreakdown(
    feedback: FreeSpeakingFeedback,
    detectedGrammarLabels: List<String>,
    written: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(LinguaTokens.RADIUS_CARD_DP.dp))
                .background(colors.secondaryContainer)
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "Tu resultado",
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSecondaryContainer,
        )
        if (!written && (feedback.tokenCount == 0 || feedback.coveredClusters == 0)) {
            Text(
                text = "No te hemos entendido. Inténtalo de nuevo leyendo la frase completa.",
                style = MaterialTheme.typography.bodyMedium,
                color = linguaExtendedColors().destructiveInk,
            )
        }
        if (feedback.tokenCount > 0) {
            BreakdownRow(label = "Palabras", value = feedback.tokenCount.toString())
            BreakdownRow(label = "Ideas clave", value = "${feedback.coveredClusters}/${feedback.totalClusters}")
            BreakdownRow(
                label = "Gramática detectada",
                value = if (detectedGrammarLabels.isEmpty()) "Ninguna" else detectedGrammarLabels.joinToString(", "),
            )
            if (!written) {
                BreakdownRow(label = "Ritmo", value = "${feedback.wpm.roundToInt()} palabras/min")
            }
        }
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    value: String,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                contentDescription = "$label: $value"
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun SelfAssessment(
    criteria: List<String>,
    selfAssessment: Map<Int, Int>,
    enabled: Boolean,
    onRate: (criterion: Int, level: Int) -> Unit,
    maxYes: Int,
    written: Boolean,
) {
    val yesLevel = LEVEL_LABELS.lastIndex
    val yesCount = selfAssessment.values.count { level -> level == yesLevel }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Autoevaluación",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text =
                if (maxYes < criteria.size) {
                    "Marca cómo te salió cada criterio. " +
                        if (written) {
                            "Según tu respuesta, como máximo $maxYes puede(n) ser «Sí»."
                        } else {
                            "Según el audio, como máximo $maxYes puede(n) ser «Sí»."
                        }
                } else {
                    "Marca cómo te salió cada criterio."
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        criteria.forEachIndexed { index, criterion ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${index + 1}. $criterion",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LEVEL_LABELS.forEachIndexed { level, label ->
                        val blockedByAudio =
                            level == yesLevel && selfAssessment[index] != yesLevel && yesCount >= maxYes
                        LevelChip(
                            label = label,
                            selected = selfAssessment[index] == level,
                            enabled = enabled && !blockedByAudio,
                            description = "Criterio ${index + 1}: $label",
                            onClick = { onRate(index, level) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        color = if (selected) colors.onPrimary else colors.onSurface,
        textAlign = TextAlign.Center,
        modifier =
            modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) colors.primary else Color.Transparent)
                .border(2.dp, if (selected) colors.primary else colors.outline, RoundedCornerShape(8.dp))
                .feedbackClickable(FeedbackCue.SELECT, enabled = enabled, onClick = onClick)
                .semantics {
                    role = Role.RadioButton
                    this.selected = selected
                    contentDescription = description
                }.padding(horizontal = 8.dp, vertical = 14.dp),
    )
}

private val LEVEL_LABELS = listOf("Aún no", "Casi", "Sí")

@Preview(showBackground = true)
@Composable
private fun FreeSpeakingPanelPreview() {
    LinguaTheme {
        FreeSpeakingPanel(
            prompt = "Describe una decisión difícil que hayas tomado.",
            speechAvailable = true,
            recording = false,
            waveform = emptyList(),
            liveKeywords = emptyList(),
            partialTranscript = "",
            transcript = "Last year I decided to change jobs because I wanted to grow.",
            durationMillis = 12_400,
            feedback =
                FreeSpeakingFeedback(
                    passes = true,
                    tokenCount = 14,
                    coveredClusters = 2,
                    totalClusters = 2,
                    detectedGrammarRefs = emptyList(),
                    wpm = 108.0,
                    verdict = FreeSpeakingVerdict.Pass,
                ),
            detectedGrammarLabels = listOf("Conditionals"),
            modelAnswer = "Last year I made a difficult decision: I changed jobs to keep growing.",
            criteria =
                listOf(
                    "Hablé sin leer y con fluidez",
                    "Usé el vocabulario de la lección",
                    "Conecté mis ideas con ejemplos",
                ),
            selfAssessment = mapOf(0 to 2, 1 to 1),
            audioAvailable = true,
            onStart = {},
            onStop = {},
            onRate = { _, _ -> },
            onPlayModel = {},
            onSkip = {},
        )
    }
}
