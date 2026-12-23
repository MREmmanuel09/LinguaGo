package dev.linguago.core.domain.lexicon

import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.Result
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Decodificación JSON del léxico preciso (contrato v1).
 *
 * Los errores de formato se devuelven como [Result] con
 * [LinguaError.InvalidContent], nunca como excepción a través de la frontera
 * (I7); por eso aquí [Result] es el del repo (`dev.linguago.core.common`),
 * no `kotlin.Result`. El JSON es estricto: claves desconocidas o tipos
 * incorrectos fallan ruidoso antes de indexar nada.
 */
public object LexiconJson {
    /** JSON estricto del contrato v1: claves desconocidas o tipos incorrectos fallan. */
    public val json: Json = Json

    /** Decodifica un [LexiconFile] desde [raw]; [LinguaError.InvalidContent] si no cumple el contrato. */
    public fun parse(raw: String): Result<LexiconFile> =
        try {
            Result.success(json.decodeFromString(LexiconFile.serializer(), raw))
        } catch (error: SerializationException) {
            Result.error(LinguaError.InvalidContent)
        } catch (error: IllegalArgumentException) {
            Result.error(LinguaError.InvalidContent)
        }

    /** Decodifica [raw] y construye su [LexiconIndex] en un solo paso. */
    public fun index(raw: String): Result<LexiconIndex> =
        when (val parsed = parse(raw)) {
            is Result.Success -> Result.success(LexiconIndex(parsed.value.entries))
            is Result.Error -> parsed
        }
}
