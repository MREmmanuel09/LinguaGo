package dev.linguago.core.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.linguago.core.ui.theme.linguaExtendedColors

/**
 * Token ya resuelto de [GlossedText]: subrango `[start, end)` de su texto.
 * La resolución (frases, lemas, variantes) la hace quien llama; aquí solo
 * se pinta y se mapea el toque al token que lo contiene.
 */
public data class GlossedToken(
    public val text: String,
    public val start: Int,
    public val end: Int,
    public val pronunciationLabel: String? = null,
    public val pronunciationKey: String? = null,
    /** Traducciones de los demás sentidos candidatos; vacío si no hay más. */
    public val alternatives: List<String> = emptyList(),
)

/** Información de glosario de un [GlossedToken] tocado: audio y burbuja. */
public data class WordGlossaryInfo(
    public val term: String,
    public val translations: List<String>,
    public val pronunciationLabel: String? = null,
    public val alternatives: List<String> = emptyList(),
    public val pronunciationKey: String? = null,
)

/** Aviso cuando el token tocado no tiene entrada en el glosario. */
private const val NO_TRANSLATION = "Sin traducción en el glosario"

/**
 * Texto con glosario preciso por token y audio al tocar (estilo Duolingo).
 *
 * Un tap sobre la palabra contenida en un [tokens] la resalta, muestra su
 * [TranslationTooltip] anclado y reproduce el audio vía [onPlayAudio] con la
 * [WordGlossaryInfo] de [infoFor]; si no hay información muestra el aviso
 * [NO_TRANSLATION] (la interacción nunca queda muda). Para TalkBack expone
 * las acciones «Escuchar palabra» (con info) y «Ver traducciones» (diálogo).
 */
@Composable
public fun GlossedText(
    text: String,
    tokens: List<GlossedToken>,
    infoFor: (GlossedToken) -> WordGlossaryInfo?,
    onPlayAudio: (WordGlossaryInfo) -> Unit = {},
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    var selected by remember(text) { mutableStateOf<GlossedToken?>(null) }
    var tooltip by remember(text) { mutableStateOf<GlossedTooltipState?>(null) }
    var showDialog by remember(text) { mutableStateOf(false) }
    val currentInfoFor by rememberUpdatedState(infoFor)
    val currentOnPlayAudio by rememberUpdatedState(onPlayAudio)
    val highlight = linguaExtendedColors().semanticCyan.copy(alpha = 0.22f)
    val entries =
        remember(text, tokens, infoFor) {
            tokens
                .mapNotNull { token -> infoFor(token)?.let { info -> token.text to info } }
        }

    val annotated =
        remember(text, tokens, selected, highlight) {
            buildAnnotatedString {
                append(text)
                selected?.let { token ->
                    val from = token.start.coerceIn(0, text.length)
                    val to = token.end.coerceIn(from, text.length)
                    if (to > from) addStyle(SpanStyle(background = highlight), from, to)
                }
            }
        }

    Box(modifier = modifier) {
        Text(
            text = annotated,
            style = style,
            color = color,
            onTextLayout = { result -> layout = result },
            modifier =
                Modifier
                    .pointerInput(text, tokens) {
                        detectTapGestures(
                            onTap = { position ->
                                val result = layout ?: return@detectTapGestures
                                val offset = result.getOffsetForPosition(position)
                                val token =
                                    tokens.firstOrNull { candidate ->
                                        offset in candidate.start until candidate.end
                                    } ?: return@detectTapGestures
                                selected = token
                                val info = currentInfoFor(token)
                                val pronunciationKey = info?.pronunciationKey ?: token.pronunciationKey
                                val boxOffset =
                                    offset.coerceIn(0, (text.length - 1).coerceAtLeast(0))
                                val box = result.getBoundingBox(boxOffset)
                                tooltip =
                                    GlossedTooltipState(
                                        term = info?.term ?: token.text,
                                        translations =
                                            info?.translations?.takeIf { it.isNotEmpty() }
                                                ?: listOf(NO_TRANSLATION),
                                        pronunciationLabel =
                                            info?.pronunciationLabel ?: token.pronunciationLabel,
                                        pronunciationKey = pronunciationKey,
                                        alternatives = info?.alternatives ?: emptyList(),
                                        info = info,
                                        x = box.left.toInt(),
                                        y = box.top.toInt(),
                                        width = box.width.toInt(),
                                    )
                                if (info != null) {
                                    currentOnPlayAudio(info.withPronunciationKey(pronunciationKey))
                                }
                            },
                        )
                    }.semantics {
                        val actions = mutableListOf<CustomAccessibilityAction>()
                        if (entries.isNotEmpty()) {
                            actions +=
                                CustomAccessibilityAction("Ver traducciones") {
                                    showDialog = true
                                    true
                                }
                        }
                        if (tokens.any { token -> currentInfoFor(token) != null }) {
                            actions +=
                                CustomAccessibilityAction("Escuchar palabra") {
                                    val entry =
                                        tokens.firstNotNullOfOrNull { token ->
                                            currentInfoFor(token)?.let { info ->
                                                info.withPronunciationKey(
                                                    info.pronunciationKey ?: token.pronunciationKey,
                                                )
                                            }
                                        }
                                    if (entry == null) {
                                        false
                                    } else {
                                        currentOnPlayAudio(entry)
                                        true
                                    }
                                }
                        }
                        if (actions.isNotEmpty()) customActions = actions
                    },
        )
        tooltip?.let { state ->
            TranslationTooltip(
                translations = state.translations,
                visible = true,
                onDismiss = { tooltip = null },
                term = state.term,
                anchorOffset = IntOffset(state.x, state.y),
                anchorWidth = state.width,
                dismissible = true,
                pronunciationLabel = state.pronunciationLabel,
                onPlayAudio =
                    state.info?.let { info ->
                        { currentOnPlayAudio(info.withPronunciationKey(state.pronunciationKey)) }
                    },
                alternatives = state.alternatives,
            )
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(text = "Traducciones") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    entries.forEach { (word, info) ->
                        Text(
                            text = "$word: ${info.translations.joinToString(" · ")}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) { Text(text = "Cerrar") }
            },
            modifier = Modifier.padding(8.dp),
        )
    }
}

private data class GlossedTooltipState(
    val term: String,
    val translations: List<String>,
    val pronunciationLabel: String?,
    val pronunciationKey: String?,
    val alternatives: List<String>,
    val info: WordGlossaryInfo?,
    val x: Int,
    val y: Int,
    val width: Int,
)

/**
 * Copia [WordGlossaryInfo] con la clave resuelta (la del glosario manda sobre
 * la del token) solo cuando aporta una clave nueva.
 */
private fun WordGlossaryInfo.withPronunciationKey(key: String?): WordGlossaryInfo =
    if (key == null || key == pronunciationKey) this else copy(pronunciationKey = key)
