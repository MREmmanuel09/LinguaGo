package dev.linguago.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.linguago.core.ui.feedback.FeedbackCue
import dev.linguago.core.ui.feedback.LocalInteractionFeedback
import dev.linguago.core.ui.theme.LinguaTheme
import dev.linguago.core.ui.theme.LinguaTokens
import dev.linguago.core.ui.theme.linguaExtendedColors

/**
 * Reproductor de audio de la lección, el repaso y la nivelación
 * (ADR-037/ADR-038): botón circular de reproducción con diana ≥48dp, onda de
 * voz y conmutador de velocidad en píldora `[1x | 0.75x | 0.50x]`. Las
 * velocidades lentas solo aparecen si el llamador ofrece [onPlayAtSpeed]. No
 * hay barra de progreso ni seek: el contrato `TtsEngine.speak` sintetiza en
 * streaming, sin duración ni posición.
 *
 * [loading] indica que el motor de voz aún se está preparando: el botón
 * muestra un spinner compacto y la pulsación se encola ([PendingPlay]) hasta
 * que el motor quede listo; el resto de la pantalla nunca se bloquea. Cambiar
 * de velocidad solo actualiza el multiplicador en memoria.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun AudioPlayerCard(
    title: String,
    playing: Boolean,
    enabled: Boolean,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayAtSpeed: ((Float) -> Unit)? = null,
    loading: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val extended = linguaExtendedColors()
    val feedback = LocalInteractionFeedback.current
    var selectedSpeed by remember { mutableStateOf(AudioSpeed.NORMAL) }
    val pendingPlay = remember { PendingPlay() }
    val background = colors.surfaceVariant
    val playEnabled = enabled || loading
    val play: () -> Unit = {
        if (selectedSpeed == AudioSpeed.NORMAL || onPlayAtSpeed == null) {
            onPlay()
        } else {
            onPlayAtSpeed(selectedSpeed.multiplier)
        }
    }
    // Al quedar listo el motor, arranca la reproducción que quedó encolada.
    LaunchedEffect(loading) {
        if (pendingPlay.onReadinessChanged(ready = !loading)) play()
    }
    // Progreso estimado de la reproducción (el TTS sintetiza en streaming sin
    // duración): avanza en lineal según la longitud del texto y vuelve a 0 al
    // terminar, dejando la onda en reposo limpio.
    val estimatedMillis =
        remember(title) {
            (title.length * MILLIS_PER_CHARACTER)
                .coerceIn(MIN_ESTIMATED_MILLIS, MAX_ESTIMATED_MILLIS)
                .toInt()
        }
    val playbackProgress = remember { Animatable(0f) }
    LaunchedEffect(playing, estimatedMillis) {
        if (playing) {
            playbackProgress.snapTo(0f)
            playbackProgress.animateTo(1f, tween(durationMillis = estimatedMillis, easing = LinearEasing))
        } else {
            playbackProgress.snapTo(0f)
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(LinguaTokens.RADIUS_CARD_DP.dp))
                .background(background)
                .border(1.dp, extended.tanEdge, RoundedCornerShape(LinguaTokens.RADIUS_CARD_DP.dp))
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (playEnabled) colors.primary else colors.outlineVariant),
            ) {
                IconButton(
                    onClick = {
                        feedback.play(FeedbackCue.TAP)
                        if (pendingPlay.request(ready = !loading)) play()
                    },
                    enabled = playEnabled,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier =
                                Modifier
                                    .size(18.dp)
                                    .semantics { contentDescription = "Preparando voz, se reproducirá al estar lista" },
                            strokeWidth = 2.dp,
                            color = if (playEnabled) colors.onPrimary else colors.onSurfaceVariant,
                        )
                    } else {
                        Icon(
                            painter = painterResource(LinguaIcons.PlayRes),
                            contentDescription = "Reproducir audio",
                            tint = if (playEnabled) colors.onPrimary else colors.onSurfaceVariant,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (enabled) colors.onBackground else colors.onSurfaceVariant,
                    )
                }
                if (enabled) {
                    VoiceWaveIndicator(active = playing, bars = 20, progress = playbackProgress.value)
                }
            }
        }
        if (onPlayAtSpeed != null && enabled) {
            FlowRow(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(LinguaTokens.RADIUS_PILL_DP.dp))
                        .background(colors.surface)
                        .border(1.dp, extended.tanEdge, RoundedCornerShape(LinguaTokens.RADIUS_PILL_DP.dp))
                        .padding(2.dp)
                        .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                AudioSpeed.entries.forEach { speed ->
                    SpeedSegment(
                        label = speed.label,
                        selected = selectedSpeed == speed,
                        onSelect = { selectedSpeed = speed },
                    )
                }
            }
        }
    }
}

/** Estimación de duración de la reproducción a partir de la longitud del texto. */
private const val MILLIS_PER_CHARACTER = 65
private const val MIN_ESTIMATED_MILLIS = 1_500
private const val MAX_ESTIMATED_MILLIS = 12_000

/** Velocidades de reproducción ofrecidas por la tarjeta de audio. */
private enum class AudioSpeed(
    val label: String,
    val multiplier: Float,
) {
    NORMAL("1x", 1.0f),
    SLOW("0.75x", 0.75f),
    VERY_SLOW("0.50x", 0.50f),
}

@Composable
private fun SpeedSegment(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = linguaExtendedColors()
    val feedback = LocalInteractionFeedback.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) colors.onSurface else colors.onSurfaceVariant,
        modifier =
            Modifier
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(LinguaTokens.RADIUS_PILL_DP.dp))
                .background(if (selected) extended.tan else Color.Transparent)
                .selectable(
                    selected = selected,
                    role = Role.RadioButton,
                    onClick = {
                        feedback.play(FeedbackCue.TAP)
                        onSelect()
                    },
                ).padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

@Preview(name = "Audio con velocidad", showBackground = true)
@Composable
private fun AudioPlayerCardPreview() {
    LinguaTheme {
        AudioPlayerCard(
            title = "Although the deadline is tight, we can deliver on Friday.",
            playing = false,
            enabled = true,
            onPlay = {},
            onPlayAtSpeed = {},
        )
    }
}

@Preview(name = "Audio sin voz", showBackground = true)
@Composable
private fun AudioPlayerCardDisabledPreview() {
    LinguaTheme {
        AudioPlayerCard(
            title = "Voz no disponible en este dispositivo",
            playing = false,
            enabled = false,
            onPlay = {},
        )
    }
}
