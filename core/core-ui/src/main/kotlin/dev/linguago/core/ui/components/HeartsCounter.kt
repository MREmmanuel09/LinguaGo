package dev.linguago.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.linguago.core.domain.hearts.HEARTS_MAX
import dev.linguago.core.domain.model.ThemeMode
import dev.linguago.core.ui.theme.LinguaMotion
import dev.linguago.core.ui.theme.LinguaTheme
import dev.linguago.core.ui.theme.linguaExtendedColors
import dev.linguago.core.ui.util.rememberAnimationsEnabled
import kotlinx.coroutines.delay

/**
 * HUD de vidas numérico (ADR-037): píldora `❤ 8/10` que sustituye a la fila
 * de diez corazones para saturar menos la cabecera de lección, home y
 * repaso. Conserva la semántica única “N de max vidas” para TalkBack y el
 * latido seco al cambiar el contador (ADR-026/ADR-027); sin animaciones del
 * sistema no hay movimiento (I8).
 *
 * [recoveredPulse] es un token efímero: cada incremento (recuperación de vida
 * por racha) pulsa el corazón y muestra un badge temporal `+1 ❤️`.
 */
@Composable
public fun HeartsCounter(
    hearts: Int,
    modifier: Modifier = Modifier,
    max: Int = HEARTS_MAX,
    recoveredPulse: Int = 0,
) {
    val extended = linguaExtendedColors()
    val animations = rememberAnimationsEnabled()
    val clamped = hearts.coerceIn(0, max)
    val beat = remember { Animatable(1f) }
    val recovery = remember { Animatable(1f) }
    var showRecoveryBadge by remember { mutableStateOf(false) }

    LaunchedEffect(clamped, animations) {
        if (!animations) return@LaunchedEffect
        beat.snapTo(1f)
        beat.animateTo(targetValue = 0.82f, animationSpec = tween(durationMillis = 90))
        beat.animateTo(targetValue = 1f, animationSpec = LinguaMotion.SpringSnappy)
    }

    // Último pulso ya animado: evita repetir el badge al recomponer o rotar.
    var lastRecoveredPulse by rememberSaveable { mutableStateOf(recoveredPulse) }
    LaunchedEffect(recoveredPulse) {
        if (recoveredPulse <= 0 || recoveredPulse == lastRecoveredPulse) return@LaunchedEffect
        lastRecoveredPulse = recoveredPulse
        showRecoveryBadge = true
        if (animations) {
            recovery.snapTo(1.45f)
            recovery.animateTo(targetValue = 1f, animationSpec = LinguaMotion.SpringBouncy)
        }
        delay(RECOVERY_BADGE_MILLIS)
        showRecoveryBadge = false
    }

    Row(
        modifier =
            modifier
                .semantics(mergeDescendants = true) {
                    contentDescription = "$clamped de $max vidas"
                }.padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(LinguaIcons.HeartRes),
            contentDescription = null,
            tint = if (clamped > 0) extended.semanticCoral else extended.heartEmpty,
            modifier =
                Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        scaleX = beat.value * recovery.value
                        scaleY = beat.value * recovery.value
                    },
        )
        Text(
            text = "$clamped/$max",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (showRecoveryBadge) {
            Text(
                text = "+1 ❤️",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = extended.semanticCoral,
            )
        }
    }
}

/** Tiempo que el badge `+1 ❤️` permanece visible tras recuperar una vida. */
private const val RECOVERY_BADGE_MILLIS = 1_600L

@Preview(name = "Vidas claro", showBackground = true)
@Composable
private fun HeartsCounterPreview() {
    LinguaTheme {
        HeartsCounter(hearts = 7)
    }
}

@Preview(name = "Vidas oscuro", showBackground = true)
@Composable
private fun HeartsCounterDarkPreview() {
    LinguaTheme(themeMode = ThemeMode.DARK) {
        HeartsCounter(hearts = 3)
    }
}
