package dev.linguago.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.linguago.core.ui.theme.linguaExtendedColors
import dev.linguago.core.ui.util.rememberAnimationsEnabled
import kotlin.math.PI
import kotlin.math.sin

/**
 * Onda de voz del prototipo «Warm Cream & Teal» (ADR-055): barras redondeadas
 * que pulsan mientras hay reproducción TTS o escucha activa.
 *
 * - [progress] (0..1) colorea las barras ya reproducidas en `primary` y el
 *   resto en `outlineVariant`, para seguir el audio de un vistazo.
 * - [level] (0..1) es el RMS suavizado de la captura del micrófono: con
 *   `animateFloatAsState` la altura responde sin saltos bruscos.
 *
 * Con reduced motion muestra una forma estática; nunca es la única señal de
 * estado (I8).
 */
@Composable
public fun VoiceWaveIndicator(
    active: Boolean,
    modifier: Modifier = Modifier,
    bars: Int = 12,
    progress: Float = 0f,
    level: Float? = null,
    contentDescription: String = if (active) "Reproduciendo audio" else "Audio inactivo",
) {
    val animations = rememberAnimationsEnabled()
    // Nivel RMS suavizado: con `level` no nulo (micrófono) la altura responde
    // a la voz en tiempo real; con nulo (reproducción TTS) manda la onda.
    val smoothedLevel by animateFloatAsState(
        targetValue = (level ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = LEVEL_SMOOTHING_MILLIS),
        label = "voiceLevel",
    )
    val transition = rememberInfiniteTransition(label = "voiceWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
            ),
        label = "voiceWavePhase",
    )
    val playedColor = linguaExtendedColors().semanticCyan
    val pendingColor = MaterialTheme.colorScheme.outlineVariant
    val playedFraction = progress.coerceIn(0f, 1f)

    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(28.dp)
                .semantics { this.contentDescription = contentDescription },
    ) {
        val count = bars.coerceAtLeast(1)
        val slot = size.width / count
        val barWidth = (slot * 0.5f).coerceAtLeast(1f)
        val minHeight = 3.dp.toPx()
        val maxHeight = size.height
        val centerY = size.height / 2f
        for (index in 0 until count) {
            val wave =
                when {
                    !active -> 0.12f
                    !animations -> 0.35f + 0.35f * (index % 3) / 2f
                    else -> 0.3f + 0.4f * ((sin(phase + index * 0.7f) + 1f) / 2f)
                }
            val amplitude =
                if (level != null) {
                    // La voz modula todas las barras conservando la forma de onda.
                    (MIN_LEVEL_SCALE + (1f - MIN_LEVEL_SCALE) * smoothedLevel) * (0.5f + 0.5f * wave)
                } else {
                    wave
                }
            val barHeight = minHeight + amplitude.coerceIn(0f, 1f) * (maxHeight - minHeight)
            val played = (index + 1f) / count <= playedFraction
            val x = index * slot + (slot - barWidth) / 2f
            drawRoundRect(
                color = if (played) playedColor else pendingColor,
                topLeft = Offset(x, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

private const val LEVEL_SMOOTHING_MILLIS = 120
private const val MIN_LEVEL_SCALE = 0.15f
