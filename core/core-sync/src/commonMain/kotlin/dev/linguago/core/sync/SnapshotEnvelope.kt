package dev.linguago.core.sync

import kotlinx.serialization.Serializable

/**
 * Envelope v2 del respaldo en nube (ADR-062): el snapshot no se cifra
 * directamente con la clave del dispositivo, sino con una DEK aleatoria que
 * se envuelve con una clave derivada del secreto de recuperación del usuario
 * (PBKDF2-HMAC-SHA256) y, opcionalmente, también con la clave del
 * dispositivo. Así el respaldo se puede restaurar tras reinstalar o en otra
 * plataforma sin perder el progreso (I4).
 *
 * Todos los campos binarios van en Base64. La autenticación AEAD liga cada
 * ciphertext a su contexto: [wrapAad] cubre los parámetros del KDF y el IV de
 * la DEK; [dataAad] cubre el IV del snapshot. Cambiar cualquier metadato
 * invalida el tag correspondiente.
 */
@Serializable
public data class SnapshotEnvelope(
    public val magic: String = SnapshotEnvelope.MAGIC,
    public val version: Int = SnapshotEnvelope.VERSION,
    /** Nombre del KDF usado para derivar la KEK. */
    public val kdf: String,
    /** Iteraciones del KDF (versionadas en el formato). */
    public val iterations: Int,
    /** Sal aleatoria del KDF (Base64, [SALT_BYTES]). */
    public val salt: String,
    /** IV del envoltorio de la DEK (Base64, [IV_BYTES]). */
    public val wrapIv: String,
    /** DEK envuelta con el secreto de recuperación (Base64, cifrado + tag). */
    public val wrappedDek: String,
    /** DEK envuelta con la clave del dispositivo (Base64, opcional). */
    public val deviceWrappedDek: String? = null,
    /** IV del cifrado del snapshot (Base64, [IV_BYTES]). */
    public val dataIv: String,
    /** Snapshot cifrado (Base64, cifrado + tag). */
    public val data: String,
) {
    public companion object {
        /** Magia del formato; un payload ajeno nunca se interpreta como respaldo. */
        public const val MAGIC: String = "LGSNAP"

        /** Versión del envelope (ADR-062). */
        public const val VERSION: Int = 2

        /** KDF del envelope. */
        public const val KDF: String = "PBKDF2-HMAC-SHA256"

        /** Iteraciones por defecto (OWASP 2026 para PBKDF2-SHA256, ADR-062). */
        public const val DEFAULT_ITERATIONS: Int = 600_000

        /** Tope defensivo al leer un envelope (evita un KDF abusivo). */
        public const val MAX_ITERATIONS: Int = 10_000_000

        /** Bytes de la sal del KDF. */
        public const val SALT_BYTES: Int = 16

        /** Bytes del IV de AES-GCM (96 bits, recomendado por NIST SP 800-38D). */
        public const val IV_BYTES: Int = 12

        /** Bytes de la DEK (AES-256). */
        public const val DEK_BYTES: Int = 32

        /** Longitud de la KEK derivada (AES-256). */
        public const val KEK_BITS: Int = 256
    }
}

/** AAD del envoltorio de la DEK: liga KDF, parámetros e IV al tag. */
internal fun SnapshotEnvelope.wrapAad(): ByteArray = wrapAad(kdf, iterations, salt, wrapIv)

/** AAD del cifrado del snapshot: liga el IV del dato al tag. */
internal fun SnapshotEnvelope.dataAad(): ByteArray = dataAad(dataIv)

/** Construye la AAD del envoltorio de la DEK (formato canónico con `|`). */
internal fun wrapAad(
    kdf: String,
    iterations: Int,
    salt: String,
    wrapIv: String,
): ByteArray = "${SnapshotEnvelope.MAGIC}|${SnapshotEnvelope.VERSION}|$kdf|$iterations|$salt|$wrapIv".encodeToByteArray()

/** Construye la AAD del cifrado del snapshot. */
internal fun dataAad(dataIv: String): ByteArray = "${SnapshotEnvelope.MAGIC}|${SnapshotEnvelope.VERSION}|$dataIv".encodeToByteArray()
