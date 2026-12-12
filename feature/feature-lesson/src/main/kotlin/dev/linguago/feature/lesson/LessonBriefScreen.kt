package dev.linguago.feature.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.linguago.core.ui.components.LinguaCard3D
import dev.linguago.core.ui.components.PrimaryButton3D
import dev.linguago.core.ui.feedback.FeedbackCue
import dev.linguago.core.ui.feedback.LocalInteractionFeedback
import dev.linguago.core.ui.theme.LinguaTheme

/**
 * Micro-clase previa a los ejercicios (ADR-028): gramática/reglas de la
 * lección y mecánicas de los tipos de ejercicio presentes. Es saltable y no
 * consume vidas ni XP; se puede reabrir con "Guía".
 */
@Composable
fun LessonBriefScreen(
    brief: LessonBriefUi,
    startLabel: String,
    onStart: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    onReadGuided: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val feedback = LocalInteractionFeedback.current

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Antes de empezar",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onBackground,
                modifier =
                    Modifier
                        .weight(1f)
                        .semantics { heading() },
            )
            if (onReadGuided != null) {
                TextButton(
                    onClick = {
                        feedback.play(FeedbackCue.TAP)
                        onReadGuided()
                    },
                ) {
                    Text(text = "Lectura")
                }
            }
            TextButton(
                onClick = {
                    feedback.play(FeedbackCue.TAP)
                    onExit()
                },
            ) {
                Text(text = "Salir")
            }
        }

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = brief.title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "Micro-clase de gramática y reglas",
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
            )

            if (brief.goals.isNotEmpty()) {
                SectionTitle("Objetivos")
                LinguaCard3D {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        brief.goals.forEach { goal ->
                            Text(
                                text = "• $goal",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }

            if (brief.sections.isNotEmpty()) {
                SectionTitle("Reglas y ejemplos")
                brief.sections.forEach { section ->
                    LessonBriefSectionCard(section = section, focus = brief.focus)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        PrimaryButton3D(
            text = startLabel,
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.semantics { heading() },
    )
}

/** Ejemplos cortos visibles por tarjeta de regla. */
private const val MAX_EXAMPLES = 2

/**
 * Tarjeta de regla de alto contraste (ADR-068): título + insignias de enfoque
 * gramatical, explicación legible y ejemplos numerados con la estructura en
 * inglés destacada sobre su traducción.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonBriefSectionCard(
    section: LessonBriefSectionUi,
    focus: List<String>,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, shape)
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = section.heading,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
        )
        if (focus.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                focus.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSecondaryContainer,
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.secondaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
        Text(
            text = section.body,
            style =
                MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                ),
            color = colors.onSurface,
        )
        if (section.examples.isNotEmpty()) {
            HorizontalDivider(color = colors.outlineVariant)
            // Regla y ejemplo juntos: máximo dos ejemplos para escanear de un vistazo.
            section.examples.take(MAX_EXAMPLES).forEachIndexed { index, example ->
                ExampleRow(index = index, example = example)
            }
        }
    }
}

/** Ejemplo numerado: inglés en negrita/primario y español como traducción. */
@Composable
private fun ExampleRow(
    index: Int,
    example: LessonBriefExampleUi,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceContainer)
                .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = "Ejemplo ${index + 1}",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
        Text(
            text = example.target,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = colors.primary,
        )
        Text(
            text = example.source,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        example.note?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LessonBriefScreenPreview() {
    LinguaTheme {
        LessonBriefScreen(
            brief =
                LessonBriefUi(
                    title = "Saludos y cortesía",
                    goals = listOf("Reconocer saludos básicos.", "Distinguir una despedida."),
                    sections =
                        listOf(
                            LessonBriefSectionUi(
                                heading = "Saludos",
                                body = "'Hello' es neutro; 'Good morning' se usa por la mañana.",
                                examples =
                                    listOf(
                                        LessonBriefExampleUi(
                                            source = "Buenas tardes",
                                            target = "Good afternoon",
                                            note = "Después del mediodía.",
                                        ),
                                    ),
                            ),
                        ),
                ),
            startLabel = "Empezar lección",
            onStart = {},
            onExit = {},
        )
    }
}
