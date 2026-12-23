package dev.linguago.core.domain.lexicon

import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.Result
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Archivo de lecturas japonesas anotadas: espejo JSON del asset
 * `lexicon/<courseId>-readings.json`, generado a partir de los textos reales
 * del curso. Cada texto aparece una sola vez y sus tokens llevan offsets en
 * unidades UTF-16 sobre ese mismo texto.
 */
@Serializable
public data class JapaneseReadingsFile(
    /** Versión del formato del archivo. */
    public val version: Int,
    /** Idioma de las lecturas (p. ej. `ja`). */
    public val language: String,
    /** Herramienta que generó el archivo, si el asset la declara. */
    public val generator: String? = null,
    /** Lecturas forzadas por superficie (p. ej. `何` → `なに`) aplicadas al generar. */
    public val overrides: Map<String, String> = emptyMap(),
    /** Textos anotados del curso, deduplicados por [JapaneseAnnotatedText.text]. */
    public val texts: List<JapaneseAnnotatedText>,
)

/** Un texto anotado con sus tokens japoneses en orden de aparición. */
@Serializable
public data class JapaneseAnnotatedText(
    /** Texto original tal como aparece en el contenido. */
    public val text: String,
    /** Tokens del texto, ordenados y sin solapes; sin espacios ni símbolos. */
    public val tokens: List<JapaneseAnnotatedToken>,
)

/** Token anotado de un texto japonés, con offsets UTF-16 sobre su texto. */
@Serializable
public data class JapaneseAnnotatedToken(
    /** Superficie del token tal como aparece en el texto. */
    public val surface: String,
    /** Offset inicial inclusivo sobre el texto anotado. */
    public val start: Int,
    /** Offset final exclusivo sobre el texto anotado. */
    public val end: Int,
    /** Lectura en kana del token, si el generador la conoce. */
    public val reading: String? = null,
    /** Lema del token (p. ej. `低い` para la superficie `低く`). */
    public val lemma: String? = null,
    /** Categoría gramatical editorial (p. ej. `名詞`). */
    public val pos: String? = null,
    /** Romanización Hepburn de la lectura (p. ej. `gakusei`), si se conoce. */
    public val romaji: String? = null,
)

/**
 * Lecturas japonesas consultables por texto exacto.
 *
 * Construye un mapa privado texto → tokens a partir de [JapaneseReadingsFile].
 * Si un texto se repite en el archivo, gana la primera anotación para que una
 * entrada posterior no cambie en silencio los offsets ya publicados.
 */
public class JapaneseReadings(
    file: JapaneseReadingsFile,
) {
    private val tokensByText: Map<String, List<JapaneseAnnotatedToken>> =
        file.texts
            .distinctBy { annotated -> annotated.text }
            .associate { annotated -> annotated.text to annotated.tokens.toList() }

    /** Tokens anotados de [text], o `null` si el texto no está anotado. */
    public fun tokensFor(text: String): List<JapaneseAnnotatedToken>? = tokensByText[text]
}

/**
 * Decodificación JSON de las lecturas japonesas.
 *
 * Los errores de formato se devuelven como [Result] con
 * [LinguaError.InvalidContent], nunca como excepción a través de la frontera
 * (I7); por eso aquí [Result] es el del repo (`dev.linguago.core.common`), no
 * `kotlin.Result`. El JSON es estricto: claves desconocidas o tipos
 * incorrectos fallan antes de publicar lecturas incompletas.
 */
public object JapaneseReadingsJson {
    /** JSON estricto del contrato: claves desconocidas o tipos incorrectos fallan. */
    public val json: Json = Json

    /** Decodifica [raw]; [LinguaError.InvalidContent] si no cumple el contrato. */
    public fun parse(raw: String): Result<JapaneseReadings> =
        try {
            val file = json.decodeFromString(JapaneseReadingsFile.serializer(), raw)
            Result.success(JapaneseReadings(file))
        } catch (error: SerializationException) {
            Result.error(LinguaError.InvalidContent)
        } catch (error: IllegalArgumentException) {
            Result.error(LinguaError.InvalidContent)
        }
}
