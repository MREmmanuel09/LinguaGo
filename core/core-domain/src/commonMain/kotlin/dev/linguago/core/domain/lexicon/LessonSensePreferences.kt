package dev.linguago.core.domain.lexicon

import dev.linguago.core.domain.model.Lesson

/**
 * Preferencias de sentido derivadas del glosario curado de una lección.
 *
 * Es una heurística cerrada: solo propone una preferencia cuando la traducción
 * normalizada de un sentido del léxico coincide exactamente con alguna
 * traducción normalizada del glosario de la lección. Nunca inventa sentidos ni
 * usa sufijos o parecidos difusos.
 */
public object LessonSensePreferences {
    /**
     * Mapa id de entrada → id de sentido preferido para [lesson] sobre [index].
     *
     * Para cada entrada del glosario busca candidatos por término normalizado
     * en formas, lemas y superficies multi-palabra; si un sentido casa con
     * alguna traducción de la lección se registra el par. Cuando una misma
     * entrada tiene varios sentidos candidatos gana el primero en el orden de
     * búsqueda (formas, lemas y multi-palabra), de modo que la salida es
     * determinista. Las entradas del glosario sin coincidencia no aportan
     * preferencia.
     */
    public fun preferredSenseIds(
        lesson: Lesson,
        index: LexiconIndex,
    ): Map<String, String> {
        val preferred = mutableMapOf<String, String>()
        lesson.glossary.forEach { glossaryEntry ->
            val lessonTranslations =
                glossaryEntry.translations
                    .map { translation -> LexiconText.normalizeSurface(translation) }
                    .filter { translation -> translation.isNotEmpty() }
                    .toSet()
            if (lessonTranslations.isEmpty()) return@forEach
            val key = LexiconText.normalizeSurface(glossaryEntry.term)
            if (key.isEmpty()) return@forEach
            val candidates =
                index.formsBySurface[key].orEmpty() +
                    index.lemmaBySurface[key].orEmpty() +
                    index.multiWordBySurface[key].orEmpty()
            candidates.forEach { candidate ->
                val matches =
                    candidate.sense.translations.any { translation ->
                        LexiconText.normalizeSurface(translation) in lessonTranslations
                    }
                if (matches && preferred[candidate.entry.id] == null) {
                    preferred[candidate.entry.id] = candidate.sense.id
                }
            }
        }
        return preferred
    }
}
