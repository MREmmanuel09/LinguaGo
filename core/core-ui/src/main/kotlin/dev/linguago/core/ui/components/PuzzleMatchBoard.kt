package dev.linguago.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.linguago.core.domain.glossary.LessonGlossary
import dev.linguago.core.ui.feedback.FeedbackCue
import dev.linguago.core.ui.feedback.LocalInteractionFeedback
import dev.linguago.core.ui.theme.LinguaMotion
import dev.linguago.core.ui.theme.LinguaTokens
import dev.linguago.core.ui.theme.linguaExtendedColors
import dev.linguago.core.ui.util.rememberAnimationsEnabled
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Emparejamiento tipo rompecabezas (ADR-029): las piezas izquierdas tienen una
 * ranura genérica y las derechas una pestaña del mismo color. Se puede tocar
 * o arrastrar; cada par se valida en el instante en que se une. Los aciertos
 * quedan bloqueados en verde y los fallos ([wrongPair]) se sacuden en rojo
 * durante el flash antes de deseleccionarse. No usa colores por pareja para
 * no dar pistas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun PuzzleMatchBoard(
    pairs: List<PuzzlePairUi>,
    shuffledRights: List<Int>,
    selectedLeft: Int?,
    matched: Map<Int, Int>,
    onSelectLeft: (Int) -> Unit,
    onMatchRight: (Int) -> Unit,
    modifier: Modifier = Modifier,
    instructions: String? = null,
    enabled: Boolean = true,
    selectedRight: Int? = null,
    wrongPair: Pair<Int, Int>? = null,
    result: Boolean? = null,
    onUnpair: (Int) -> Unit = {},
    lockMatchedPairs: Boolean = true,
    glossary: Map<String, List<String>> = emptyMap(),
) {
    fun translationsFor(word: String): List<String>? =
        if (glossary.isEmpty()) null else LessonGlossary.lookupPhrase(glossary, word) ?: listOf(NO_TRANSLATION)
    val colors = MaterialTheme.colorScheme
    val extended = linguaExtendedColors()
    val feedback = LocalInteractionFeedback.current
    val haptics = LocalHapticFeedback.current
    val leftCoords = remember { mutableMapOf<Int, LayoutCoordinates>() }
    val drag = remember(pairs) { PuzzleDragState() }
    val freeRights = shuffledRights.filterNot { right -> matched.containsValue(right) }
    val animations = rememberAnimationsEnabled()
    val dragScale by animateFloatAsState(
        targetValue = if (drag.draggingRight != null && animations) 1.06f else 1f,
        animationSpec = LinguaMotion.SpringSnappy,
        label = "puzzleDragScale",
    )

    // Refuerzo háptico: pulso corto al resolver un par y doble pulso en el fallo.
    LaunchedEffect(matched.size) {
        if (matched.isNotEmpty()) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    LaunchedEffect(wrongPair) {
        if (wrongPair != null) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            delay(HAPTIC_GAP_MILLIS)
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = instructions ?: "Une cada frase con su equivalente",
            style = MaterialTheme.typography.titleLarge,
            color = colors.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = "Piezas del rompecabezas",
            style = MaterialTheme.typography.labelLarge,
            color = extended.primaryInk,
        )

        pairs.forEachIndexed { left, pair ->
            val right = matched[left]
            if (right != null) {
                val rightPair = pairs.getOrNull(right)
                val wrong = !lockMatchedPairs && result == false && left != right
                val status =
                    when {
                        lockMatchedPairs -> OptionStatus.CORRECT
                        result == null -> OptionStatus.NEUTRAL
                        wrong -> OptionStatus.INCORRECT
                        else -> OptionStatus.CORRECT
                    }
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    horizontalArrangement = if (wrong) Arrangement.spacedBy(8.dp) else Arrangement.spacedBy(0.dp),
                ) {
                    PuzzlePiece(
                        label = pair.left,
                        edge = PuzzleEdge.SOCKET,
                        status = status,
                        selected = false,
                        enabled = enabled && !lockMatchedPairs && result == null,
                        onClick = { onUnpair(left) },
                        translations = translationsFor(pair.left),
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                    )
                    if (rightPair != null) {
                        PuzzlePiece(
                            label = rightPair.right,
                            edge = PuzzleEdge.TAB,
                            status = status,
                            selected = false,
                            enabled = enabled && !lockMatchedPairs && result == null,
                            onClick = { onUnpair(left) },
                            badge = rightPair.rightBadge,
                            detail = rightPair.rightDetail,
                            translations = translationsFor(rightPair.right),
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .offset(x = if (wrong) 0.dp else -PUZZLE_TAB_DP),
                        )
                    }
                }
            } else {
                val wrong = wrongPair?.first == left
                PuzzlePiece(
                    label = pair.left,
                    edge = PuzzleEdge.SOCKET,
                    status = if (wrong) OptionStatus.INCORRECT else OptionStatus.NEUTRAL,
                    selected = selectedLeft == left,
                    enabled = enabled,
                    onClick = {
                        feedback.play(FeedbackCue.SELECT)
                        onSelectLeft(left)
                    },
                    translations = translationsFor(pair.left),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .shake(if (wrong) wrongPair else null)
                            .onGloballyPositioned { coordinates -> leftCoords[left] = coordinates },
                )
            }
        }

        if (freeRights.isNotEmpty()) {
            Text(
                text = "Piezas disponibles",
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                freeRights.forEach { right ->
                    val pair = pairs.getOrNull(right) ?: return@forEach
                    val dragging = drag.draggingRight == right
                    val wrong = wrongPair?.second == right
                    Box(
                        modifier =
                            Modifier
                                .widthIn(min = 96.dp, max = 240.dp)
                                .zIndex(if (dragging) 1f else 0f)
                                .shake(if (wrong) wrongPair else null)
                                .graphicsLayer {
                                    if (dragging) {
                                        translationX = drag.offset.value.x
                                        translationY = drag.offset.value.y
                                        scaleX = dragScale
                                        scaleY = dragScale
                                    }
                                }.onGloballyPositioned { coordinates -> drag.rightCoords[right] = coordinates }
                                .pointerInput(right, enabled, matched) {
                                    if (!enabled) return@pointerInput
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val coordinates = drag.rightCoords[right]
                                            drag.draggingRight = right
                                            drag.offset.value = Offset.Zero
                                            drag.pointerGlobal =
                                                (coordinates?.positionInWindow() ?: Offset.Zero) + start
                                            drag.hoveredLeft = null
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            drag.offset.value += dragAmount
                                            drag.pointerGlobal += dragAmount
                                            val hovered =
                                                leftCoords.entries
                                                    .firstOrNull { (left, coordinates) ->
                                                        !matched.containsKey(left) &&
                                                            coordinates.boundsInWindow().contains(drag.pointerGlobal)
                                                    }?.key
                                            if (hovered != drag.hoveredLeft) drag.hoveredLeft = hovered
                                        },
                                        onDragEnd = {
                                            val target = drag.hoveredLeft
                                            if (target != null && !matched.containsKey(target)) {
                                                onSelectLeft(target)
                                                onMatchRight(right)
                                            }
                                            drag.reset()
                                        },
                                        onDragCancel = { drag.reset() },
                                    )
                                },
                    ) {
                        PuzzlePiece(
                            label = pair.right,
                            edge = PuzzleEdge.TAB,
                            status = if (wrong) OptionStatus.INCORRECT else OptionStatus.NEUTRAL,
                            selected = selectedRight == right,
                            enabled = enabled,
                            onClick = { onMatchRight(right) },
                            badge = pair.rightBadge,
                            detail = pair.rightDetail,
                            translations = translationsFor(pair.right),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sacudida horizontal breve cuando cambia [trigger] (par fallado). Con
 * animaciones reducidas del sistema no se mueve (I8).
 */
@Composable
private fun Modifier.shake(trigger: Any?): Modifier {
    val animations = rememberAnimationsEnabled()
    val offsetX = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger == null || !animations) return@LaunchedEffect
        offsetX.snapTo(0f)
        repeat(SHAKE_REPEATS) {
            offsetX.animateTo(SHAKE_AMPLITUDE_DP, tween(durationMillis = SHAKE_STEP_MILLIS))
            offsetX.animateTo(-SHAKE_AMPLITUDE_DP, tween(durationMillis = SHAKE_STEP_MILLIS))
        }
        offsetX.animateTo(0f, tween(durationMillis = SHAKE_STEP_MILLIS))
    }
    return this.offset { IntOffset(offsetX.value.roundToInt(), 0) }
}

private enum class PuzzleEdge {
    SOCKET,
    TAB,
}

private val PUZZLE_TAB_DP = 12.dp
private const val NO_TRANSLATION = "Sin traducción en el glosario"
private const val SHAKE_REPEATS = 2
private const val SHAKE_AMPLITUDE_DP = 8f
private const val SHAKE_STEP_MILLIS = 45
private const val HAPTIC_GAP_MILLIS = 90L

private class PuzzlePieceShape(
    private val edge: PuzzleEdge,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val tab = with(density) { PUZZLE_TAB_DP.toPx() }
        val radius = tab * 0.8f
        // Esquinas exteriores redondeadas (V-06): la pieza encaja en la
        // estética Feather 12dp sin perder el encaje tipo rompecabezas.
        val corner = with(density) { 12.dp.toPx() }.coerceAtMost(size.height / 2f)
        val path = Path()
        when (edge) {
            PuzzleEdge.SOCKET -> {
                path.moveTo(corner, 0f)
                path.lineTo(size.width - corner, 0f)
                path.quadraticTo(size.width, 0f, size.width, corner)
                path.lineTo(size.width, size.height / 2f - radius)
                path.cubicTo(
                    size.width - tab,
                    size.height / 2f - radius,
                    size.width - tab,
                    size.height / 2f + radius,
                    size.width,
                    size.height / 2f + radius,
                )
                path.lineTo(size.width, size.height - corner)
                path.quadraticTo(size.width, size.height, size.width - corner, size.height)
                path.lineTo(corner, size.height)
                path.quadraticTo(0f, size.height, 0f, size.height - corner)
                path.lineTo(0f, corner)
                path.quadraticTo(0f, 0f, corner, 0f)
                path.close()
            }
            PuzzleEdge.TAB -> {
                path.moveTo(tab + corner, 0f)
                path.lineTo(size.width - corner, 0f)
                path.quadraticTo(size.width, 0f, size.width, corner)
                path.lineTo(size.width, size.height - corner)
                path.quadraticTo(size.width, size.height, size.width - corner, size.height)
                path.lineTo(tab + corner, size.height)
                path.quadraticTo(tab, size.height, tab, size.height - corner)
                path.lineTo(tab, size.height / 2f + radius)
                path.cubicTo(
                    0f,
                    size.height / 2f + radius,
                    0f,
                    size.height / 2f - radius,
                    tab,
                    size.height / 2f - radius,
                )
                path.lineTo(tab, corner)
                path.quadraticTo(tab, 0f, tab + corner, 0f)
                path.close()
            }
        }
        return Outline.Generic(path)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PuzzlePiece(
    label: String,
    edge: PuzzleEdge,
    status: OptionStatus,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    detail: String? = null,
    hovered: Boolean = false,
    translations: List<String>? = null,
) {
    val haptics = LocalHapticFeedback.current
    var showTranslation by remember(label) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val extended = linguaExtendedColors()
    val shape = remember(edge) { PuzzlePieceShape(edge) }
    val background =
        when (status) {
            OptionStatus.CORRECT -> LinguaTokens.Accent.copy(alpha = 0.12f)
            OptionStatus.INCORRECT -> LinguaTokens.Destructive.copy(alpha = 0.12f)
            OptionStatus.NEUTRAL ->
                if (selected || hovered) {
                    colors.primary.copy(alpha = 0.08f)
                } else {
                    colors.surface
                }
        }
    val border =
        when (status) {
            OptionStatus.CORRECT -> LinguaTokens.Accent
            OptionStatus.INCORRECT -> LinguaTokens.Destructive
            OptionStatus.NEUTRAL -> if (selected || hovered) colors.primary else colors.outline
        }
    val state =
        when {
            status == OptionStatus.CORRECT -> "Pareja correcta"
            status == OptionStatus.INCORRECT -> "Pareja incorrecta"
            selected -> "Seleccionada"
            else -> "Sin seleccionar"
        }
    val horizontalPadding = PUZZLE_TAB_DP + 6.dp
    val contentColor =
        when (status) {
            OptionStatus.CORRECT -> extended.accentInk
            OptionStatus.INCORRECT -> extended.destructiveInk
            OptionStatus.NEUTRAL -> colors.onSurface
        }

    Column(
        modifier =
            modifier
                .heightIn(min = 64.dp)
                .clip(shape)
                .background(background)
                .border(2.dp, border, shape)
                .combinedClickable(
                    enabled = enabled,
                    onClick = onClick,
                    onLongClick = {
                        if (translations != null) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            showTranslation = true
                        }
                    },
                ).semantics(mergeDescendants = true) {
                    role = Role.Button
                    this.selected = selected
                    stateDescription = state
                }.padding(
                    start = if (edge == PuzzleEdge.TAB) horizontalPadding else 12.dp,
                    end = if (edge == PuzzleEdge.SOCKET) horizontalPadding else 12.dp,
                    top = 10.dp,
                    bottom = 10.dp,
                ),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            if (status != OptionStatus.NEUTRAL) {
                Image(
                    painter =
                        painterResource(
                            if (status == OptionStatus.CORRECT) LinguaIcons.CheckRes else LinguaIcons.CloseRes,
                        ),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    colorFilter = ColorFilter.tint(contentColor),
                )
            }
        }
        badge?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = extended.primaryInk,
                textAlign = TextAlign.Center,
            )
        }
        detail?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (translations != null) {
            TranslationTooltip(
                translations = translations,
                visible = showTranslation,
                onDismiss = { showTranslation = false },
                term = label,
                dismissible = true,
            )
        }
    }
}

private class PuzzleDragState {
    var draggingRight: Int? by mutableStateOf(null)
    var hoveredLeft: Int? by mutableStateOf(null)
    val offset = mutableStateOf(Offset.Zero)
    var pointerGlobal: Offset = Offset.Zero
    val rightCoords = mutableMapOf<Int, LayoutCoordinates>()

    fun reset() {
        draggingRight = null
        hoveredLeft = null
        offset.value = Offset.Zero
    }
}
