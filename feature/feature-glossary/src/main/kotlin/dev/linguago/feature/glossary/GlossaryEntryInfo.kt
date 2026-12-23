package dev.linguago.feature.glossary

import dev.linguago.core.domain.lexicon.LexiconEntry
import dev.linguago.core.domain.lexicon.WordForm

/**
 * Proyección de una [LexiconEntry] a lo que la tarjeta del glosario muestra y
 * pronuncia: formas relevantes, etiqueta de pronunciación y petición de voz.
 * Sin estado ni dependencias de Android, para probarse en JVM.
 */
internal object GlossaryEntryInfo {
    /** Formas distintas del lema, para no repetir el encabezado en la tarjeta. */
    fun forms(entry: LexiconEntry): List<String> {
        val lemmaKey = GlossaryFiltering.searchKey(entry.lemma)
        return entry.forms
            .map { form -> form.surface }
            .filter { surface -> surface.isNotBlank() }
            .filter { surface -> GlossaryFiltering.searchKey(surface) != lemmaKey }
            .distinct()
    }

    /** `true` si alguna forma declara clave de voz o clip offline. */
    fun hasPronunciationKey(entry: LexiconEntry): Boolean = entry.forms.any { form -> !form.pronunciationKey.isNullOrBlank() }

    /** Etiqueta de pronunciación: IPA de cualquier forma, luego lectura, luego romaji. */
    fun pronunciationLabel(entry: LexiconEntry): String? =
        entry.forms.firstNotNullOfOrNull { form -> form.ipa?.takeIf { it.isNotBlank() } }
            ?: entry.forms.firstNotNullOfOrNull { form -> form.reading?.takeIf { it.isNotBlank() } }
            ?: entry.forms.firstNotNullOfOrNull { form -> form.romaji?.takeIf { it.isNotBlank() } }

    /** Texto a pronunciar: la forma del lema si existe, o el lema canónico. */
    fun spokenText(entry: LexiconEntry): String = spokenForm(entry)?.surface?.takeIf { it.isNotBlank() } ?: entry.lemma

    /** Clave de voz heredada de la forma hablada, si la declara. */
    fun pronunciationKey(entry: LexiconEntry): String? = spokenForm(entry)?.pronunciationKey?.takeIf { it.isNotBlank() }

    /**
     * Forma que representa la entrada al pronunciarla: prioriza la que casa
     * con el lema y tiene clave de voz; si no, cualquiera con clave; si no,
     * la del lema; y como último recurso la primera declarada.
     */
    private fun spokenForm(entry: LexiconEntry): WordForm? {
        val lemmaKey = GlossaryFiltering.searchKey(entry.lemma)
        return entry.forms.firstOrNull { form ->
            GlossaryFiltering.searchKey(form.surface) == lemmaKey && !form.pronunciationKey.isNullOrBlank()
        } ?: entry.forms.firstOrNull { form -> !form.pronunciationKey.isNullOrBlank() }
            ?: entry.forms.firstOrNull { form -> GlossaryFiltering.searchKey(form.surface) == lemmaKey }
            ?: entry.forms.firstOrNull()
    }
}
