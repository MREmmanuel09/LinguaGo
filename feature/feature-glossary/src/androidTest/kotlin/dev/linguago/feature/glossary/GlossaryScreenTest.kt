package dev.linguago.feature.glossary

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.linguago.core.domain.lexicon.LexSense
import dev.linguago.core.domain.lexicon.LexiconEntry
import dev.linguago.core.domain.model.Language
import dev.linguago.core.ui.theme.LinguaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tests instrumentados del contenido stateless del glosario: estados de
 * carga/vacío, búsqueda, chips de inicial y botón de sonido accesible.
 */
@RunWith(AndroidJUnit4::class)
class GlossaryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun ready_muestra_lemas_y_traducciones_de_cada_entrada() {
        setContent(state = readyState())

        compose.onNodeWithText("house").assertIsDisplayed()
        compose.onNodeWithText("casa").assertIsDisplayed()
        compose.onNodeWithText("book").assertIsDisplayed()
        compose.onNodeWithText("libro").assertIsDisplayed()
    }

    @Test
    fun escribir_en_la_busqueda_invoca_onQueryChange_con_el_texto() {
        val queries = mutableListOf<String>()
        setContent(state = readyState(), onQueryChange = queries::add)

        compose.onNodeWithTag(SEARCH_FIELD_TAG).performTextInput("casa")

        assertEquals(listOf("casa"), queries)
    }

    @Test
    fun pulsar_un_chip_de_inicial_invoca_onInitialSelected() {
        val initials = mutableListOf<String>()
        setContent(state = readyState(), onInitialSelected = initials::add)

        compose
            .onNodeWithContentDescription("Filtrar por inicial H")
            .performScrollTo()
            .performClick()

        assertEquals(listOf("H"), initials)
    }

    @Test
    fun el_boton_de_sonido_es_accesible_e_invoca_onPlay_con_su_entrada() {
        val played = mutableListOf<LexiconEntry>()
        setContent(state = readyState(), onPlay = played::add)

        compose
            .onNodeWithContentDescription("Escuchar pronunciación de book")
            .assertIsDisplayed()
            .performClick()

        assertEquals(listOf(bookEntry), played)
    }

    @Test
    fun no_course_muestra_su_mensaje() {
        setContent(state = GlossaryUiState(status = GlossaryStatus.NO_COURSE))

        compose.onNodeWithText("Sin curso activo").assertIsDisplayed()
    }

    @Test
    fun no_lexicon_muestra_su_mensaje() {
        setContent(state = GlossaryUiState(status = GlossaryStatus.NO_LEXICON))

        compose.onNodeWithText("Léxico no disponible").assertIsDisplayed()
    }

    @Test
    fun loading_muestra_el_indicador() {
        setContent(state = GlossaryUiState(status = GlossaryStatus.LOADING))

        compose.onNodeWithTag(LOADING_TAG).assertExists()
    }

    private fun setContent(
        state: GlossaryUiState,
        onBack: () -> Unit = {},
        onQueryChange: (String) -> Unit = {},
        onInitialSelected: (String) -> Unit = {},
        onOnlyWithPronunciationChange: (Boolean) -> Unit = {},
        onPartOfSpeechSelected: (String) -> Unit = {},
        onPlay: (LexiconEntry) -> Unit = {},
    ) {
        compose.setContent {
            LinguaTheme {
                GlossaryContent(
                    uiState = state,
                    onBack = onBack,
                    onQueryChange = onQueryChange,
                    onInitialSelected = onInitialSelected,
                    onOnlyWithPronunciationChange = onOnlyWithPronunciationChange,
                    onPartOfSpeechSelected = onPartOfSpeechSelected,
                    onPlay = onPlay,
                )
            }
        }
    }

    private fun readyState(): GlossaryUiState =
        GlossaryUiState(
            status = GlossaryStatus.READY,
            courseId = "en",
            language = Language.ENGLISH,
            facets = GlossaryFacets(initials = listOf("B", "H")),
            entries = listOf(houseEntry, bookEntry),
            totalEntries = 2,
        )

    private companion object {
        const val SEARCH_FIELD_TAG = "glossary_search_field"
        const val LOADING_TAG = "glossary_loading"

        val houseEntry =
            LexiconEntry(
                id = "en-house",
                language = "en",
                lemma = "house",
                partOfSpeech = "noun",
                senses = listOf(LexSense(id = "en-house-s1", translations = listOf("casa"))),
            )

        val bookEntry =
            LexiconEntry(
                id = "en-book",
                language = "en",
                lemma = "book",
                partOfSpeech = "verb",
                senses = listOf(LexSense(id = "en-book-s1", translations = listOf("libro"))),
            )
    }
}
