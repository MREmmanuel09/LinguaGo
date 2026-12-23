package dev.linguago.core.domain.lexicon

import kotlinx.serialization.Serializable

/**
 * Entrada léxica precisa: un lema con sus sentidos y sus formas superficiales
 * cerradas. A diferencia del glosario legado, ninguna forma se infiere por
 * heurísticas de sufijos: solo resuelve lo declarado explícitamente aquí.
 */
@Serializable
public data class LexiconEntry(
    /** Identidad estable de la entrada (p. ej. `house_n`). */
    public val id: String,
    /** Idioma de la entrada, código ISO-639 o subtag primario (p. ej. `en`, `ja`). */
    public val language: String,
    /** Lema canónico tal como se declara en el léxico (p. ej. `house`). */
    public val lemma: String,
    /** Categoría gramatical opcional (p. ej. `noun`, `verb`). */
    public val partOfSpeech: String? = null,
    /** Sentidos de la entrada, en el orden editorial del léxico. */
    public val senses: List<LexSense>,
    /** Formas superficiales cerradas del lema (p. ej. `houses` para `house`). */
    public val forms: List<WordForm> = emptyList(),
    /** Marca editorial de unidad multi-palabra; el índice también detecta los espacios. */
    public val multiWord: Boolean = false,
)

/** Sentido concreto de una [LexiconEntry], con sus traducciones cerradas. */
@Serializable
public data class LexSense(
    /** Identidad estable del sentido dentro de su entrada. */
    public val id: String,
    /** Traducciones del sentido en el idioma de lectura, en orden editorial. */
    public val translations: List<String>,
    /** Contexto editorial de uso opcional (p. ej. `finanzas`). */
    public val context: String? = null,
    /** Registro de uso opcional (p. ej. `formal`, `informal`). */
    public val register: String? = null,
)

/** Forma superficial de un lema y su información opcional de pronunciación. */
@Serializable
public data class WordForm(
    /** Superficie tal como aparece en el texto (p. ej. `houses`, `学生`). */
    public val surface: String,
    /** Clave de voz o modelo de pronunciación asociada a esta forma. */
    public val pronunciationKey: String? = null,
    /** Transcripción IPA de esta forma, si el asiento la declara. */
    public val ipa: String? = null,
    /** Lectura de esta forma (p. ej. kana para un kanji japonés). */
    public val reading: String? = null,
    /** Romanización de esta forma (p. ej. romaji para una forma japonesa). */
    public val romaji: String? = null,
)

/** Estado de resolución de un token frente al léxico. */
public enum class TokenStatus {
    /** Coincidencia exacta con un sentido seleccionado sin ambigüedad pendiente. */
    RESOLVED,

    /** Coincidencia exacta con más de un sentido posible y sin preferencia aplicada. */
    AMBIGUOUS,

    /** Sin coincidencia en el léxico para el idioma pedido. */
    UNKNOWN,
}

/**
 * Token resuelto de [ResolvedGlossaryText].
 *
 * [alternatives] es la única desviación aditiva sobre el contrato v1: recoge,
 * aplanadas y sin duplicados, las traducciones de los demás sentidos
 * candidatos (incluidos los de una entrada elegida por preferencia), para que
 * la interfaz pueda mostrar u ofrecer el resto sin perder información. Se
 * declara al final con valor por defecto para no desplazar a [status].
 */
public data class GlossaryToken(
    /** Texto original del token tal como aparece en la fuente. */
    public val text: String,
    /** Offset inicial en [ResolvedGlossaryText.source], inclusivo. */
    public val start: Int,
    /** Offset final en [ResolvedGlossaryText.source], exclusivo. */
    public val end: Int,
    /** Entrada léxica casada, o `null` si el token es desconocido. */
    public val entryId: String? = null,
    /** Sentido seleccionado, o `null` si el token es desconocido. */
    public val senseId: String? = null,
    /** Clave de pronunciación heredada de la [WordForm] casada. */
    public val pronunciationKey: String? = null,
    /** IPA heredado de la [WordForm] casada. */
    public val ipa: String? = null,
    /** Lectura heredada de la [WordForm] casada. */
    public val reading: String? = null,
    /** Romanización heredada de la [WordForm] casada. */
    public val romaji: String? = null,
    /** Traducciones del sentido seleccionado; vacío si es desconocido. */
    public val translations: List<String> = emptyList(),
    /** Estado de la resolución de este token. */
    public val status: TokenStatus,
    /** Traducciones de los demás sentidos candidatos; vacío si no hay más. */
    public val alternatives: List<String> = emptyList(),
)

/** Texto fuente troceado y resuelto token a token contra un [LexiconIndex]. */
public data class ResolvedGlossaryText(
    /** Texto original sobre el que se resolvió. */
    public val source: String,
    /** Tokens en orden de aparición, con offsets sobre [source]. */
    public val tokens: List<GlossaryToken>,
)

/** Span textual producido por [WordTokenizer], aún sin resolver contra el léxico. */
public data class TokenSpan(
    /** Texto del span, tal como aparece en la fuente. */
    public val text: String,
    /** Offset inicial inclusivo. */
    public val start: Int,
    /** Offset final exclusivo. */
    public val end: Int,
)

/**
 * Archivo léxico completo de un idioma: espejo JSON directo de las entradas
 * del dominio, con los campos camelCase del contrato v1.
 */
@Serializable
public data class LexiconFile(
    /** Idioma del archivo, código ISO-639 o subtag primario (p. ej. `en`). */
    public val language: String,
    /** Entradas léxicas del archivo, en orden editorial. */
    public val entries: List<LexiconEntry>,
)
