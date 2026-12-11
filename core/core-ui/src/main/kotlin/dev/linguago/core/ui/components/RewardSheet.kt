package dev.linguago.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.linguago.core.domain.model.DEFAULT_DAILY_XP_GOAL
import dev.linguago.core.ui.theme.LinguaTheme
import dev.linguago.core.ui.theme.LinguaTokens
import dev.linguago.core.ui.theme.linguaExtendedColors
import dev.linguago.core.ui.util.rememberAnimationsEnabled
import kotlin.math.roundToInt

/**
 * Modal de cierre (ADR-026): XP con contador animado, confeti y salida
 * inmediata al camino cuando la lección se aprueba. Con [passed] en `false`
 * muestra un estado ámbar de «buen intento» con la precisión obtenida y
 * ofrece reintentar la lección o volver al camino. Sin esperas ni pasos
 * obligatorios (I3).
 */
@Composable
fun RewardSheet(
    xpEarned: Int,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    correct: Int? = null,
    incorrect: Int? = null,
    percentage: Int? = null,
    passed: Boolean = true,
    onRetry: (() -> Unit)? = null,
    streakDays: Int = 0,
    dailyXp: Int? = null,
    dailyXpGoal: Int = DEFAULT_DAILY_XP_GOAL,
    dueReviewCount: Int = 0,
    maxStreak: Int = 0,
    reviewWords: List<String> = emptyList(),
) {
    val animations = rememberAnimationsEnabled()
    val counter = remember { Animatable(0f) }

    // Al continuar (o reintentar), el sheet se desmonta primero y solo después
    // se dispara el callback: así no queda pintado sobre el mapa durante la
    // transición de vuelta a Home.
    var visible by remember { mutableStateOf(true) }
    var retryRequested by remember { mutableStateOf(false) }
    LaunchedEffect(visible, retryRequested) {
        if (!visible) {
            if (retryRequested) onRetry?.invoke() else onContinue()
        }
    }
    if (!visible) return

    LaunchedEffect(xpEarned, animations) {
        val target = xpEarned.coerceAtLeast(0).toFloat()
        if (!animations) {
            counter.snapTo(target)
            return@LaunchedEffect
        }
        counter.snapTo(0f)
        counter.animateTo(target, animationSpec = tween(durationMillis = 900))
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        ConfettiBurst(playKey = 1, modifier = Modifier.fillMaxSize())
        LinguaCard3D(modifier = Modifier.padding(24.dp)) {
            LumiMascot(
                size = 44.dp,
                mood = if (passed) LumiMood.HAPPY else LumiMood.ENCOURAGING,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (passed) "¡Lección completada!" else "¡Buen intento!",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            if (passed) {
                Text(
                    text = "+${counter.value.roundToInt()} XP",
                    style = MaterialTheme.typography.headlineLarge,
                    color = linguaExtendedColors().semanticGold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                NotPassedSummary()
            }
            Spacer(Modifier.height(8.dp))
            if (percentage != null) {
                SummaryMetrics(
                    percentage = percentage,
                    maxStreak = maxStreak,
                    correct = correct,
                    incorrect = incorrect,
                )
                Spacer(Modifier.height(12.dp))
            }
            if (passed && reviewWords.isNotEmpty()) {
                ReviewWordsCard(words = reviewWords)
                Spacer(Modifier.height(12.dp))
            }
            if (passed && dailyXp != null) {
                DailyHabitBlock(
                    streakDays = streakDays,
                    dailyXp = dailyXp,
                    dailyGoal = dailyXpGoal,
                )
                Spacer(Modifier.height(12.dp))
            }
            if (passed && dueReviewCount > 0) {
                ReviewDuePill(count = dueReviewCount)
                Spacer(Modifier.height(12.dp))
            }
            Text(
                text =
                    if (passed) {
                        "Cada acierto te acerca al siguiente nivel."
                    } else {
                        "Corrige los errores y vuelve a intentarlo."
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton3D(
                text = if (passed) "Volver al camino" else "Reintentar lección",
                onClick = {
                    if (!passed && onRetry != null) retryRequested = true
                    visible = false
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (!passed) {
                TextButton(
                    onClick = { visible = false },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = "Volver al camino")
                }
            }
        }
    }
}

/**
 * Bucle de hábito del cierre (ADR-068): racha vigente y progreso animado hacia
 * la meta diaria de XP, con celebración al alcanzarla.
 */
@Composable
private fun DailyHabitBlock(
    streakDays: Int,
    dailyXp: Int,
    dailyGoal: Int,
) {
    val colors = MaterialTheme.colorScheme
    val extended = linguaExtendedColors()
    val goal = dailyGoal.coerceAtLeast(1)
    val fraction = (dailyXp.toFloat() / goal).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 600),
        label = "dailyGoalProgress",
    )
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceVariant)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Image(
                painter = painterResource(LinguaIcons.FlameRes),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                colorFilter = ColorFilter.tint(LinguaTokens.Warning),
            )
            Text(
                text = if (streakDays == 1) "1 día de racha" else "$streakDays días de racha",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
        }
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
            color = colors.primary,
            trackColor = colors.outlineVariant,
        )
        Text(
            text = "Meta diaria: $dailyXp / $goal XP",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        if (dailyXp >= goal) {
            Text(
                text = "¡Meta diaria completada!",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = extended.accentInk,
            )
        }
    }
}

/** Pill sutil que conecta el cierre con el hábito de repaso diario. */
@Composable
private fun ReviewDuePill(count: Int) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = if (count == 1) "Tienes 1 tarjeta lista para repasar" else "Tienes $count tarjetas listas para repasar",
        style = MaterialTheme.typography.labelLarge,
        color = colors.onSecondaryContainer,
        textAlign = TextAlign.Center,
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(colors.secondaryContainer)
                .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

/** Estado ámbar de lección no aprobada: umbral mínimo para aprobar. */
@Composable
private fun NotPassedSummary() {
    val extended = linguaExtendedColors()
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(extended.chestGold.copy(alpha = 0.18f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = "Necesitas 70% para aprobar",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = extended.warningInk,
            textAlign = TextAlign.Center,
        )
    }
}

/** Métricas principales del cierre: precisión, racha máxima y aciertos. */
@Composable
private fun SummaryMetrics(
    percentage: Int?,
    maxStreak: Int,
    correct: Int?,
    incorrect: Int?,
) {
    val extended = linguaExtendedColors()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MetricCard(
            label = "Precisión",
            value = percentage?.let { value -> "$value %" } ?: "—",
            color = extended.semanticMint,
            modifier = Modifier.weight(1f),
        )
        MetricCard(
            label = "Racha máx.",
            value = maxStreak.toString(),
            color = extended.semanticGold,
            modifier = Modifier.weight(1f),
        )
        MetricCard(
            label = "Aciertos",
            value = (correct ?: 0).toString(),
            color = extended.semanticMint,
            modifier = Modifier.weight(1f),
        )
    }
    if (incorrect != null) {
        Text(
            text = "Errores u omisiones: $incorrect",
            style = MaterialTheme.typography.labelSmall,
            color = extended.semanticCoral,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Palabras de la sesión que quedaron programadas en el repaso espaciado. */
@Composable
private fun ReviewWordsCard(words: List<String>) {
    val colors = MaterialTheme.colorScheme
    val extended = linguaExtendedColors()
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceVariant)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Image(
                painter = painterResource(LinguaIcons.CardsRes),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                colorFilter = ColorFilter.tint(extended.semanticCyan),
            )
            Text(
                text = "Programado para repaso",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
        }
        Text(
            text = words.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RewardSheetPreview() {
    LinguaTheme {
        RewardSheet(xpEarned = 80, correct = 8, incorrect = 2, percentage = 80, onContinue = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun RewardSheetNotPassedPreview() {
    LinguaTheme {
        RewardSheet(
            xpEarned = 0,
            correct = 1,
            incorrect = 8,
            percentage = 56,
            passed = false,
            onContinue = {},
            onRetry = {},
        )
    }
}
