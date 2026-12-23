package dev.linguago.feature.glossary

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.linguago.core.domain.lexicon.LexSense
import dev.linguago.core.domain.lexicon.LexiconEntry
import dev.linguago.core.domain.lexicon.WordForm
import dev.linguago.core.domain.model.Language
import dev.linguago.core.ui.components.LinguaCard3D
import dev.linguago.core.ui.components.LinguaIcons
import dev.linguago.core.ui.components.LinguaTopBar
import dev.linguago.core.ui.theme.LinguaTheme

/**
 * Glosario consultable del curso activo: busca en el idioma meta y en español,
 * filtra por inicial/pronunciación/categoría y pronuncia cada entrada con el
 * reproductor inyectado. Se abre desde el perfil y vuelve con la flecha.
 */
@Composable
fun GlossaryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GlossaryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    GlossaryContent(
        uiState = uiState,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onInitialSelected = viewModel::onInitialSelected,
        onOnlyWithPronunciationChange = viewModel::onOnlyWithPronunciationChange,
        onPartOfSpeechSelected = viewModel::onPartOfSpeechSelected,
        onPlay = viewModel::play,
        modifier = modifier,
    )
}

/**
 * Contenido sin ViewModel: estados de carga/vacío y la lista consultable.
 * Público para los tests instrumentados, que inyectan el estado y observan
 * los callbacks sin levantar Hilt.
 */
@Composable
public fun GlossaryContent(
    uiState: GlossaryUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onInitialSelected: (String) -> Unit,
    onOnlyWithPronunciationChange: (Boolean) -> Unit,
    onPartOfSpeechSelected: (String) -> Unit,
    onPlay: (LexiconEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background)
                .imePadding(),
    ) {
        LinguaTopBar(
            title = "Glosario",
            onBack = onBack,
            subtitle = uiState.language?.let { language -> "Léxico del curso · ${languageLabel(language)}" },
        )
        when (uiState.status) {
            GlossaryStatus.LOADING -> GlossaryLoading(modifier = Modifier.weight(1f))
            GlossaryStatus.NO_COURSE ->
                GlossaryEmptyState(
                    title = "Sin curso activo",
                    message = "Elige un curso para consultar su glosario.",
                    modifier = Modifier.weight(1f),
                )
            GlossaryStatus.NO_LEXICON ->
                GlossaryEmptyState(
                    title = "Léxico no disponible",
                    message = "Este curso todavía no incluye un léxico empaquetado. El resto de la app funciona igual.",
                    modifier = Modifier.weight(1f),
                )
            GlossaryStatus.READY ->
                GlossaryReady(
                    uiState = uiState,
                    onQueryChange = onQueryChange,
                    onInitialSelected = onInitialSelected,
                    onOnlyWithPronunciationChange = onOnlyWithPronunciationChange,
                    onPartOfSpeechSelected = onPartOfSpeechSelected,
                    onPlay = onPlay,
                    modifier = Modifier.weight(1f),
                )
        }
    }
}

/** Cabecera de búsqueda/filtros fija y lista lazy de entradas. */
@Composable
private fun GlossaryReady(
    uiState: GlossaryUiState,
    onQueryChange: (String) -> Unit,
    onInitialSelected: (String) -> Unit,
    onOnlyWithPronunciationChange: (Boolean) -> Unit,
    onPartOfSpeechSelected: (String) -> Unit,
    onPlay: (LexiconEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
    ) {
        OutlinedTextField(
            value = uiState.filters.query,
            onValueChange = onQueryChange,
            label = { Text("Buscar palabra o traducción") },
            placeholder = { Text("p. ej. casa o house") },
            singleLine = true,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("glossary_search_field"),
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = uiState.filters.onlyWithPronunciation,
                onClick = { onOnlyWithPronunciationChange(!uiState.filters.onlyWithPronunciation) },
                label = { Text("Con pronunciación") },
            )
            uiState.facets.partsOfSpeech.forEach { partOfSpeech ->
                FilterChip(
                    selected = uiState.filters.partOfSpeech == partOfSpeech,
                    onClick = { onPartOfSpeechSelected(partOfSpeech) },
                    label = { Text(partOfSpeech) },
                )
            }
        }
        if (uiState.facets.initials.isNotEmpty()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                uiState.facets.initials.forEach { initial ->
                    FilterChip(
                        selected = uiState.filters.initial == initial,
                        onClick = { onInitialSelected(initial) },
                        label = { Text(initial) },
                        modifier = Modifier.semantics { contentDescription = "Filtrar por inicial $initial" },
                    )
                }
            }
        }
        Text(
            text = "${uiState.entries.size} de ${uiState.totalEntries} entradas",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        if (uiState.entries.isEmpty()) {
            GlossaryEmptyState(
                title = "Sin resultados",
                message =
                    if (uiState.totalEntries == 0) {
                        "El léxico de este curso no tiene entradas."
                    } else {
                        "Prueba con otra búsqueda o quita los filtros activos."
                    },
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items = uiState.entries, key = { entry -> entry.id }) { entry ->
                    GlossaryEntryCard(entry = entry, onPlay = onPlay)
                }
            }
        }
    }
}

/** Tarjeta de una entrada: lema, sentidos, formas, pronunciación y sonido. */
@Composable
private fun GlossaryEntryCard(
    entry: LexiconEntry,
    onPlay: (LexiconEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val forms = GlossaryEntryInfo.forms(entry)
    val pronunciation = GlossaryEntryInfo.pronunciationLabel(entry)
    LinguaCard3D(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = entry.lemma,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                entry.partOfSpeech?.takeIf { it.isNotBlank() }?.let { partOfSpeech ->
                    Text(
                        text = partOfSpeech,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                entry.senses.forEach { sense ->
                    val translations = sense.translations.filter { it.isNotBlank() }
                    if (translations.isNotEmpty()) {
                        Text(
                            text = translations.joinToString(separator = " · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                        )
                    }
                    val detail =
                        listOfNotNull(
                            sense.context?.takeIf { it.isNotBlank() },
                            sense.register?.takeIf { it.isNotBlank() },
                        ).joinToString(separator = " · ")
                    if (detail.isNotEmpty()) {
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                if (forms.isNotEmpty()) {
                    Text(
                        text = "Formas: ${forms.joinToString(separator = " · ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                pronunciation?.let { label ->
                    Text(
                        text = "Pronunciación: $label",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = { onPlay(entry) }) {
                Image(
                    painter = painterResource(LinguaIcons.PlayRes),
                    contentDescription = "Escuchar pronunciación de ${entry.lemma}",
                    modifier = Modifier.size(24.dp),
                    colorFilter = ColorFilter.tint(colors.primary),
                )
            }
        }
    }
}

/** Estado vacío centrado con título de encabezado y explicación breve. */
@Composable
private fun GlossaryEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Carga del curso y su léxico desde assets locales. */
@Composable
private fun GlossaryLoading(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = colors.primary,
                modifier = Modifier.testTag("glossary_loading"),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Cargando léxico…",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** Nombre legible del idioma meta; el curso siempre parte del español. */
private fun languageLabel(language: Language): String =
    when (language) {
        Language.SPANISH -> "Español"
        Language.ENGLISH -> "Inglés"
        Language.PORTUGUESE -> "Portugués"
        Language.FRENCH -> "Francés"
        Language.JAPANESE -> "Japonés"
    }

@Preview(showBackground = true)
@Composable
private fun GlossaryEntryCardPreview() {
    LinguaTheme {
        GlossaryEntryCard(
            entry =
                LexiconEntry(
                    id = "en-house",
                    language = "en",
                    lemma = "house",
                    senses = listOf(LexSense(id = "en-house-s1", translations = listOf("casa"))),
                    forms = listOf(WordForm(surface = "houses", pronunciationKey = "en/houses")),
                ),
            onPlay = {},
        )
    }
}
