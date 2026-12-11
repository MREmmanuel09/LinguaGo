package dev.linguago.core.ui.components

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.linguago.core.domain.glossary.LessonGlossary
import dev.linguago.core.domain.logic.ClozePassageParser
import dev.linguago.core.domain.logic.ClozeSegment
import dev.linguago.core.ui.feedback.FeedbackCue
import dev.linguago.core.ui.feedback.LocalInteractionFeedback
import dev.linguago.core.ui.feedback.feedbackClickable
import dev.linguago.core.ui.theme.LinguaMotion
import dev.linguago.core.ui.theme.LinguaTheme
import dev.linguago.core.ui.util.rememberAnimationsEnabled

/**
 * Tablero de cloze con arrastre (F2.3): el pasaje se pinta con `FlowRow` y
 * los huecos aceptan opciones arrastradas o colocadas por toque. El modo
 * táctil de equivalencia 1:1 es el camino natural con TalkBack. Durante el
 * arrastre no hay recomposiciones por frame: el delta del gesto solo se lee
 * en la fase de `graphicsLayer`, la colisión usa `LayoutCoordinates` y la
 * única recomposición es el resaltado del hueco objetivo (I8, I3). El pasaje
 * usa `WordGlossaryText` para consultar traducciones con long-press (ADR-040).
 *
 * Siempre hay un único hueco activo ([activeBlankIndex]): el toque en una
 * ficha lo rellena y avanza al siguiente vacío; el toque en un hueco lleno lo
 * libera y lo deja activo. El drag & drop reutiliza el mismo estado para no
 * dejar resaltados huérfanos.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun ClozeDragDropBoard(
    segments: List<ClozeSegment>,
    options: List<String>,
    filled: Map<String, String>,
    onAssign: (blankId: String, option: String) -> Unit,
    onClearBlank: (blankId: String) -> Unit,
    modifier: Modifier = Modifier,
    touchExplorationOverride: Boolean? = null,
    enabled: Boolean = true,
    glossary: Map<String, List<String>> = emptyMap(),
) {
    val colors = MaterialTheme.colorScheme
    val tapMode = touchExplorationOverride ?: rememberTouchExplorationEnabled()
    val drag = remember(segments) { ClozeDragState() }
    val blankIds =
        remember(segments) {
            segments.filterIsInstance<ClozeSegment.BlankReference>().map { it.id }
        }
    val blankNumbers = remember(blankIds) { blankIds.withIndex().associate { (index, id) -> id to index + 1 } }
    val inlineItems = remember(segments) { segments.toInlineItems() }
    var activeBlankIndex by remember(blankIds) { mutableIntStateOf(firstEmptyBlankIndex(blankIds, filled)) }
    // Re-sincroniza tras cada cambio de `filled` (tap, drag o limpieza externa):
    // el hueco activo siempre apunta a uno vacío mientras queden huecos.
    LaunchedEffect(blankIds, filled) {
        activeBlankIndex = normalizeActiveBlank(blankIds, filled, activeBlankIndex)
    }
    val freeOptions = options.distinct().filterNot { option -> option in filled.values }

    fun assignToActiveBlank(option: String) {
        val target =
            blankIds.getOrNull(activeBlankIndex)?.takeIf { filled[it] == null }
                ?: blankIds.firstOrNull { filled[it] == null }
                ?: return
        onAssign(target, option)
        activeBlankIndex = normalizeActiveBlank(blankIds, filled + (target to option), activeBlankIndex)
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // La frase se pinta como un único flujo continuo: palabras y huecos
        // son ítems inline del mismo FlowRow, así el texto envuelve de forma
        // natural y el hueco nunca deja un pronombre huérfano en otra línea.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            inlineItems.forEach { item ->
                when (item) {
                    is ClozeInline.Word ->
                        WordGlossaryText(
                            text = item.text,
                            glossary = glossary,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onBackground,
                        )
                    is ClozeInline.Blank ->
                        ClozeBlankSlot(
                            number = blankNumbers[item.id] ?: 0,
                            option = filled[item.id],
                            // Durante el arrastre manda el hueco bajo el puntero:
                            // un único resaltado fuerte en todo momento.
                            active = blankNumbers[item.id]?.minus(1) == activeBlankIndex && drag.dragging == null,
                            isTarget = drag.target == item.id,
                            enabled = enabled,
                            register = { coordinates -> drag.blankCoords[item.id] = coordinates },
                            onClick = {
                                if (filled[item.id] != null) onClearBlank(item.id)
                                blankNumbers[item.id]?.let { activeBlankIndex = it - 1 }
                            },
                        )
                }
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            freeOptions.forEach { option ->
                ClozeOptionChip(
                    option = option,
                    dragging = drag.dragging == option,
                    enabled = enabled,
                    drag = drag,
                    translations =
                        LessonGlossary.lookupPhrase(glossary, option)
                            ?: listOf("Sin traducción en el glosario"),
                    register = { coordinates -> drag.optionCoords[option] = coordinates },
                    onTap = { assignToActiveBlank(option) },
                    onAssigned = { blankId, dropped ->
                        onAssign(blankId, dropped)
                        activeBlankIndex =
                            normalizeActiveBlank(blankIds, filled + (blankId to dropped), activeBlankIndex)
                    },
                )
            }
        }
        Text(
            text = if (tapMode) "Toca una palabra: se coloca en el hueco activo" else "Arrastra las palabras a los huecos",
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurfaceVariant,
        )
    }
}

/** Ítem inline del pasaje: palabra de texto o hueco interactivo. */
private sealed interface ClozeInline {
    data class Word(
        val text: String,
    ) : ClozeInline

    data class Blank(
        val id: String,
    ) : ClozeInline
}

/** Aplana el pasaje en ítems inline conservando el orden de la oración. */
private fun List<ClozeSegment>.toInlineItems(): List<ClozeInline> =
    flatMap { segment ->
        when (segment) {
            is ClozeSegment.Text ->
                segment.value
                    .split(WHITESPACE)
                    .filter { word -> word.isNotBlank() }
                    .map { word -> ClozeInline.Word(word) }
            is ClozeSegment.BlankReference -> listOf(ClozeInline.Blank(segment.id))
        }
    }

/** Altura compacta del hueco para no romper la línea de texto. */
private const val BLANK_HEIGHT_DP = 36

private val WHITESPACE = Regex("\\s+")

/** Estados efímeros del gesto de arrastre; sin lógica de negocio. */
private class ClozeDragState {
    /** Opción en arrastre; `null` fuera del gesto (observada por la UI). */
    var dragging: String? by mutableStateOf(null)

    /** Hueco bajo el puntero (observado para el resaltado). */
    var target: String? by mutableStateOf(null)

    /** Delta acumulado, leído solo en `graphicsLayer`. */
    val dragOffset = mutableStateOf(Offset.Zero)

    /** Posición global del puntero; mutable solo en callbacks del gesto. */
    var pointerGlobal: Offset = Offset.Zero

    /** Registro de coordenadas de huecos y opciones. */
    val blankCoords = mutableMapOf<String, LayoutCoordinates>()
    val optionCoords = mutableMapOf<String, LayoutCoordinates>()

    fun reset() {
        dragging = null
        target = null
        dragOffset.value = Offset.Zero
        pointerGlobal = Offset.Zero
    }
}

/**
 * Hueco del pasaje: muestra la opción colocada o un espacio vacío. Tap en
 * un hueco lleno lo libera; tap en uno vacío lo deja como activo, donde caerá
 * la próxima ficha.
 */
@Composable
private fun ClozeBlankSlot(
    number: Int,
    option: String?,
    active: Boolean,
    isTarget: Boolean,
    enabled: Boolean,
    register: (LayoutCoordinates) -> Unit,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    val highlighted = active || isTarget
    val description =
        buildString {
            append("Hueco $number")
            if (active) append(", activo")
            if (option == null) append(", vacío") else append(": $option")
        }
    Box(
        modifier =
            Modifier
                .onGloballyPositioned { coordinates -> register(coordinates) }
                .widthIn(min = 48.dp)
                .heightIn(min = BLANK_HEIGHT_DP.dp)
                .clip(shape)
                .border(
                    width = if (highlighted) 2.dp else 1.dp,
                    color = if (highlighted) colors.primary else colors.outline,
                    shape = shape,
                ).background(
                    when {
                        option != null -> colors.secondaryContainer
                        highlighted -> colors.primary.copy(alpha = 0.16f)
                        else -> colors.surfaceVariant
                    },
                ).feedbackClickable(FeedbackCue.SELECT, enabled = enabled, onClick = onClick)
                .semantics {
                    role = Role.Button
                    selected = active
                    contentDescription = description
                }.padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = option ?: "____",
            style = MaterialTheme.typography.bodyLarge,
            color = if (option == null) colors.onSurfaceVariant else colors.onSecondaryContainer,
        )
    }
}

/** Chip arrastrable: tap lo coloca en el hueco activo; arrastre lo lleva a otro. */
@Composable
private fun ClozeOptionChip(
    option: String,
    dragging: Boolean,
    enabled: Boolean,
    translations: List<String>,
    drag: ClozeDragState,
    register: (LayoutCoordinates) -> Unit,
    onTap: () -> Unit,
    onAssigned: (blankId: String, option: String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val feedback = LocalInteractionFeedback.current
    val haptics = LocalHapticFeedback.current
    var showTranslation by remember(option) { mutableStateOf(false) }
    val animations = rememberAnimationsEnabled()
    val scale by animateFloatAsState(
        targetValue = if (dragging && animations) 1.06f else 1f,
        animationSpec = LinguaMotion.SpringSnappy,
        label = "clozeDragScale",
    )
    Box {
        Text(
            text = option,
            style = MaterialTheme.typography.bodyMedium,
            color = if (dragging) colors.onPrimary else colors.onSurface,
            modifier =
                Modifier
                    .onGloballyPositioned { coordinates -> register(coordinates) }
                    .zIndex(if (dragging) 1f else 0f)
                    .graphicsLayer {
                        if (dragging) {
                            translationX = drag.dragOffset.value.x
                            translationY = drag.dragOffset.value.y
                        }
                        scaleX = scale
                        scaleY = scale
                    }.clip(RoundedCornerShape(12.dp))
                    .background(if (dragging) colors.primary else colors.surface)
                    .combinedClickable(
                        enabled = enabled,
                        onClick = {
                            feedback.play(FeedbackCue.SELECT)
                            showTranslation = false
                            onTap()
                        },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            showTranslation = true
                        },
                    ).semantics {
                        role = Role.Button
                    }.padding(horizontal = 12.dp, vertical = 14.dp)
                    .pointerInput(option, enabled) {
                        if (!enabled) return@pointerInput
                        detectDragGestures(
                            onDragStart = { start ->
                                val coordinates = drag.optionCoords[option]
                                drag.dragging = option
                                drag.dragOffset.value = Offset.Zero
                                drag.pointerGlobal = (coordinates?.positionInWindow() ?: Offset.Zero) + start
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                drag.dragOffset.value += dragAmount
                                drag.pointerGlobal += dragAmount
                                val hit =
                                    drag.blankCoords.entries.firstOrNull { (_, coordinates) ->
                                        coordinates.boundsInWindow().contains(drag.pointerGlobal)
                                    }
                                val targetId = hit?.key
                                if (targetId != drag.target) drag.target = targetId
                            },
                            onDragEnd = {
                                val targetId = drag.target
                                if (targetId != null && drag.dragging == option) onAssigned(targetId, option)
                                drag.reset()
                            },
                            onDragCancel = { drag.reset() },
                        )
                    },
        )
        TranslationTooltip(
            translations = translations,
            visible = showTranslation,
            onDismiss = { showTranslation = false },
            term = option,
            dismissible = true,
        )
    }
}

/**
 * `true` cuando TalkBack (exploración por toque) está activo: es la señal
 * para preferir el modo de toque frente al arrastre libre.
 */
@Composable
private fun rememberTouchExplorationEnabled(): Boolean {
    val context = LocalContext.current
    val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    val enabled = remember { mutableStateOf(manager.isTouchExplorationEnabled) }
    DisposableEffect(manager) {
        val listener =
            AccessibilityManager.TouchExplorationStateChangeListener { active ->
                enabled.value = active
            }
        manager.addTouchExplorationStateChangeListener(listener)
        onDispose { manager.removeTouchExplorationStateChangeListener(listener) }
    }
    return enabled.value
}

/** Índice del primer hueco vacío; `0` si no hay huecos o todos están llenos. */
internal fun firstEmptyBlankIndex(
    blankIds: List<String>,
    filled: Map<String, String>,
): Int = blankIds.indexOfFirst { filled[it] == null }.coerceAtLeast(0)

/**
 * Reubica el hueco activo tras un cambio en [filled]: conserva el actual si
 * sigue vacío y, si no, salta al siguiente vacío (o al anterior si no queda
 * ninguno por delante). Sin huecos vacíos conserva el índice acotado.
 */
internal fun normalizeActiveBlank(
    blankIds: List<String>,
    filled: Map<String, String>,
    active: Int,
): Int {
    if (blankIds.isEmpty()) return 0
    val current = active.coerceIn(0, blankIds.lastIndex)
    if (filled[blankIds[current]] == null) return current
    val forward = (current + 1 until blankIds.size).firstOrNull { filled[blankIds[it]] == null }
    if (forward != null) return forward
    return (current - 1 downTo 0).firstOrNull { filled[blankIds[it]] == null } ?: current
}

@Preview(showBackground = true)
@Composable
private fun ClozeDragDropBoardPreview() {
    LinguaTheme {
        ClozeDragDropBoard(
            segments = ClozePassageParser.parse("Deberíamos {{hueco}} la reunión."),
            options = listOf("reschedule", "cancel"),
            filled = emptyMap(),
            onAssign = { _, _ -> },
            onClearBlank = {},
        )
    }
}
