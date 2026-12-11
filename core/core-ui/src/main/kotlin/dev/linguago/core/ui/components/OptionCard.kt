package dev.linguago.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.linguago.core.ui.feedback.FeedbackCue
import dev.linguago.core.ui.feedback.LocalInteractionFeedback
import dev.linguago.core.ui.theme.LinguaMotion
import dev.linguago.core.ui.theme.LinguaTokens
import dev.linguago.core.ui.theme.linguaExtendedColors
import dev.linguago.core.ui.util.rememberAnimationsEnabled

/**
 * Tarjeta de opción (RFC §7.2, ADR-031): cuerpo con borde inferior 3D de 4 dp,
 * bisel de luz y radio 12dp; al presionarse se hunde sobre el borde. Al
 * seleccionarse cambia a primario con una transición breve. Tras calificar
 * muestra en verde la correcta y en coral la elegida incorrecta (ADR-028).
 * Semántica de RadioButton para TalkBack (invariante I8).
 */
@Composable
fun OptionCard(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    status: OptionStatus = OptionStatus.NEUTRAL,
    translations: List<String>? = null,
) {
    val colors = MaterialTheme.colorScheme
    val extended = linguaExtendedColors()
    val feedback = LocalInteractionFeedback.current
    val animations = rememberAnimationsEnabled()
    val backgroundTarget =
        when (status) {
            OptionStatus.CORRECT -> LinguaTokens.Accent.copy(alpha = 0.12f)
            OptionStatus.INCORRECT -> LinguaTokens.Destructive.copy(alpha = 0.12f)
            OptionStatus.NEUTRAL -> if (selected) colors.primary.copy(alpha = 0.06f) else Color.Transparent
        }
    val borderTarget =
        when (status) {
            OptionStatus.CORRECT -> LinguaTokens.Accent
            OptionStatus.INCORRECT -> LinguaTokens.Destructive
            OptionStatus.NEUTRAL -> if (selected) colors.primary else colors.outline
        }
    val edgeTarget =
        when (status) {
            OptionStatus.CORRECT -> LinguaTokens.Accent.copy(alpha = 0.62f)
            OptionStatus.INCORRECT -> LinguaTokens.Destructive.copy(alpha = 0.62f)
            OptionStatus.NEUTRAL -> if (selected) colors.primaryContainer else colors.outline.copy(alpha = 0.55f)
        }
    val contentTarget =
        when (status) {
            // Tintas sobre color: texto e icono de estado en AA (ADR-037).
            OptionStatus.CORRECT -> extended.accentInk
            OptionStatus.INCORRECT -> extended.destructiveInk
            OptionStatus.NEUTRAL -> if (selected) extended.primaryInk else colors.onSurface
        }
    val background by animateColorAsState(
        targetValue = backgroundTarget,
        animationSpec = if (animations) tween(durationMillis = 180) else snap(),
        label = "optionBackground",
    )
    val borderColor by animateColorAsState(
        targetValue = borderTarget,
        animationSpec = if (animations) tween(durationMillis = 180) else snap(),
        label = "optionBorder",
    )
    val edgeColor by animateColorAsState(
        targetValue = edgeTarget,
        animationSpec = if (animations) tween(durationMillis = 180) else snap(),
        label = "optionEdge",
    )
    val contentColor by animateColorAsState(
        targetValue = contentTarget,
        animationSpec = if (animations) tween(durationMillis = 180) else snap(),
        label = "optionContent",
    )
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    var showTranslation by remember { mutableStateOf(false) }
    LaunchedEffect(text, translations) {
        pressed = false
        showTranslation = false
    }
    val press by animateFloatAsState(
        targetValue = if (pressed && animations) 1f else 0f,
        animationSpec = if (animations) LinguaMotion.SpringBouncy else snap(),
        label = "optionPress",
    )
    val shape = RoundedCornerShape(LinguaTokens.RADIUS_CARD_DP.dp)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(bottom = LinguaTokens.PRESS_DEPTH_DP.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .offset(y = LinguaTokens.PRESS_DEPTH_DP.dp)
                    .clip(shape)
                    .background(edgeColor),
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .offset(y = (press * LinguaTokens.PRESS_DEPTH_DP).dp)
                    .clip(shape)
                    // Superficie opaca antes del tinte de estado (V-01): evita
                    // que el borde 3D se transparente a través del cuerpo.
                    .background(colors.surface)
                    .background(background)
                    .topHighlight()
                    .border(2.dp, borderColor, shape)
                    .pointerInput(enabled, translations) {
                        detectTapGestures(
                            onPress = {
                                if (enabled) {
                                    pressed = true
                                    tryAwaitRelease()
                                    pressed = false
                                }
                            },
                            onLongPress = {
                                if (enabled && translations != null) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showTranslation = true
                                }
                            },
                            onTap = {
                                if (enabled) {
                                    showTranslation = false
                                    feedback.play(FeedbackCue.SELECT)
                                    onClick()
                                }
                            },
                        )
                    }.semantics(mergeDescendants = true) {
                        role = Role.RadioButton
                        this.selected = selected
                        if (enabled) {
                            onClick(label = if (selected) "Elegir" else "Seleccionar") {
                                feedback.play(FeedbackCue.SELECT)
                                onClick()
                                true
                            }
                        } else {
                            disabled()
                        }
                        if (status != OptionStatus.NEUTRAL) {
                            stateDescription =
                                if (status == OptionStatus.CORRECT) "Respuesta correcta" else "Respuesta incorrecta"
                        }
                        if (translations != null) {
                            customActions =
                                listOf(
                                    CustomAccessibilityAction("Ver traducciones") {
                                        showTranslation = true
                                        true
                                    },
                                )
                        }
                    }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
            }
            Text(
                text = text,
                color = contentColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (status != OptionStatus.NEUTRAL) {
                Spacer(Modifier.weight(1f))
                Image(
                    painter =
                        painterResource(
                            if (status == OptionStatus.CORRECT) LinguaIcons.CheckRes else LinguaIcons.CloseRes,
                        ),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    colorFilter = ColorFilter.tint(contentColor),
                )
            }
        }
        if (translations != null) {
            TranslationTooltip(
                translations = translations,
                visible = showTranslation,
                onDismiss = { showTranslation = false },
                dismissible = true,
            )
        }
    }
}
