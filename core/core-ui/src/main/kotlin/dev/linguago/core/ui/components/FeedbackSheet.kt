package dev.linguago.core.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.linguago.core.ui.theme.LinguaMotion
import dev.linguago.core.ui.theme.LinguaTheme
import dev.linguago.core.ui.theme.linguaExtendedColors
import dev.linguago.core.ui.util.rememberAnimationsEnabled

/**
 * Sheet de feedback de ejercicios (ADR-055/ADR-067): el estado se distingue
 * por color antes que por texto. Acierto: superficie esmeralda, borde superior
 * verde de 2 dp e icono de check con escala de entrada. Error: superficie
 * carmesí, borde rojo, y explicación y respuesta esperada visibles de una vez
 * con una única acción «Continuar». Nunca bloquea el avance (I3) y se anuncia
 * como live region (I8).
 */
@Composable
public fun FeedbackSheet(
    isCorrect: Boolean,
    message: String,
    modifier: Modifier = Modifier,
    skipped: Boolean = false,
    nearMiss: Boolean = false,
    diagnostic: String? = null,
    idiom: String? = null,
    culturalNote: String? = null,
    successExplanation: String? = null,
    correctAnswer: String? = null,
    glossary: Map<String, List<String>> = emptyMap(),
    retryAvailable: Boolean = false,
    onRetry: () -> Unit = {},
    onContinue: () -> Unit,
) {
    val extended = linguaExtendedColors()
    val animations = rememberAnimationsEnabled()
    val surface =
        when {
            skipped -> extended.sheetWarm
            isCorrect -> extended.feedbackSuccessSurface
            else -> extended.feedbackErrorSurface
        }
    val edge = if (isCorrect) extended.feedbackSuccessEdge else extended.feedbackErrorEdge
    val title =
        when {
            skipped -> "Ejercicio omitido"
            isCorrect -> "¡Correcto!"
            nearMiss -> "Casi lo tienes"
            else -> "Revisa la respuesta"
        }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val iconScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.6f,
        animationSpec = if (animations) LinguaMotion.SpringBouncy else snap(),
        label = "feedbackIconScale",
    )

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(surface)
                .verticalScroll(rememberScrollState())
                .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        if (!skipped) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(edge),
            )
        }
        Column(
            modifier =
                Modifier
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!skipped) {
                    Image(
                        painter =
                            painterResource(
                                if (isCorrect) LinguaIcons.CheckRes else LinguaIcons.CloseRes,
                            ),
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        colorFilter = ColorFilter.tint(edge),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = extended.sheetTitleInk,
                    modifier = Modifier.weight(1f),
                )
            }
            if (skipped) {
                Text(
                    text = message.ifBlank { "Puedes continuar sin penalización." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            } else {
                successExplanation?.let { explanation ->
                    Text(
                        text = explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                diagnostic?.let { explanation ->
                    Text(
                        text = explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                correctAnswer?.let { answer ->
                    WordGlossaryText(
                        text = "Respuesta correcta: $answer",
                        glossary = glossary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                culturalNote?.let { note ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (idiom != null) "Modismo: $idiom" else "Nota cultural",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
            PrimaryButton3D(
                text = "Continuar",
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
            // Máximo dos controles: continuar y, si el ejercicio admite un
            // segundo intento sin otra penalización (ADR-030), reintentar.
            if (retryAvailable) {
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(text = "Reintentar")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FeedbackSheetIncorrectPreview() {
    LinguaTheme {
        FeedbackSheet(
            isCorrect = false,
            message = "Revisa la respuesta",
            correctAnswer = "It's seven o'clock",
            diagnostic = "Usa It's para la hora y o'clock para la hora en punto.",
            onContinue = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FeedbackSheetCorrectPreview() {
    LinguaTheme {
        FeedbackSheet(
            isCorrect = true,
            message = "¡Correcto!",
            successExplanation = "La frase conserva el orden y el significado.",
            onContinue = {},
        )
    }
}
