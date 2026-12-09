@file:OptIn(
    dev.whyoleg.cryptography.DelicateCryptographyApi::class,
    kotlin.ExperimentalStdlibApi::class,
)

package dev.linguago.core.sync

import dev.linguago.core.common.CryptoService
import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.Result
import dev.whyoleg.cryptography.BinarySize.Companion.bits
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.algorithms.AES
import dev.whyoleg.cryptography.algorithms.PBKDF2
import dev.whyoleg.cryptography.algorithms.SHA256
import dev.whyoleg.cryptography.random.CryptographyRandom
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64

/**
 * Cifrado del respaldo con envelope v2 (ADR-062): DEK aleatoria por respaldo,
 * AES-GCM-256 para el snapshot y PBKDF2-HMAC-SHA256 sobre el secreto de
 * recuperación para envolver la DEK. La DEK también puede envolverse con la
 * clave del dispositivo (Keystore/Keychain) para restaurar sin pedir el
 * secreto en el mismo dispositivo.
 *
 * Las primitivas vienen de `cryptography-kotlin` (JCA en Android/JVM,
 * CryptoKit/CommonCrypto en Apple): no se implementa criptografía a mano.
 */
public class SnapshotCrypto
    internal constructor(
        provider: CryptographyProvider,
        private val randomBytes: (Int) -> ByteArray,
    ) {
        /** Constructor de producción: proveedor óptimo por plataforma y azar del sistema. */
        public constructor() : this(
            provider = CryptographyProvider.Default,
            randomBytes = { size -> CryptographyRandom.nextBytes(size) },
        )

        private val aesGcm = provider.get(AES.GCM)
        private val pbkdf2 = provider.get(PBKDF2)
        private val json =
            Json {
                encodeDefaults = true
                ignoreUnknownKeys = false
            }

        /**
         * Cifra [snapshot] con una DEK nueva y la envuelve con la KEK del
         * secreto (y con [deviceCrypto] si se pasa). Devuelve el envelope v2
         * serializado en UTF-8.
         */
        public suspend fun encrypt(
            snapshot: ByteArray,
            secret: String,
            deviceCrypto: CryptoService? = null,
            iterations: Int = SnapshotEnvelope.DEFAULT_ITERATIONS,
        ): Result<ByteArray> =
            try {
                require(secret.isNotBlank())
                require(iterations in 1..SnapshotEnvelope.MAX_ITERATIONS)
                val salt = randomBytes(SnapshotEnvelope.SALT_BYTES)
                val wrapIv = randomBytes(SnapshotEnvelope.IV_BYTES)
                val dataIv = randomBytes(SnapshotEnvelope.IV_BYTES)
                val dek = randomBytes(SnapshotEnvelope.DEK_BYTES)
                val kek = deriveKek(secret, salt, iterations)
                val wrappedDek =
                    aesGcm
                        .keyDecoder()
                        .decodeFromByteArray(AES.Key.Format.RAW, kek)
                        .cipher()
                        .encryptWithIv(wrapIv, dek, wrapAad(SnapshotEnvelope.KDF, iterations, salt.base64(), wrapIv.base64()))
                val data =
                    aesGcm
                        .keyDecoder()
                        .decodeFromByteArray(AES.Key.Format.RAW, dek)
                        .cipher()
                        .encryptWithIv(dataIv, snapshot, dataAad(dataIv.base64()))
                val envelope =
                    SnapshotEnvelope(
                        kdf = SnapshotEnvelope.KDF,
                        iterations = iterations,
                        salt = salt.base64(),
                        wrapIv = wrapIv.base64(),
                        wrappedDek = wrappedDek.base64(),
                        deviceWrappedDek = deviceCrypto?.encrypt(dek)?.base64(),
                        dataIv = dataIv.base64(),
                        data = data.base64(),
                    )
                Result.success(json.encodeToString(SnapshotEnvelope.serializer(), envelope).encodeToByteArray())
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.error(LinguaError.Unknown)
            }

        /**
         * Descifra un envelope v2 con el secreto de recuperación (o con la
         * clave del dispositivo si [deviceCrypto] está disponible). Devuelve
         * `InvalidContent` si el formato no valida o el tag no cuadra.
         */
        public suspend fun decrypt(
            payload: ByteArray,
            secret: String,
            deviceCrypto: CryptoService? = null,
        ): Result<ByteArray> {
            val envelope =
                try {
                    json.decodeFromString(SnapshotEnvelope.serializer(), payload.decodeToString())
                } catch (error: Exception) {
                    return Result.error(LinguaError.InvalidContent)
                }
            return try {
                validate(envelope)
                val dek = unwrapDek(envelope, secret, deviceCrypto)
                if (dek == null) {
                    Result.error(LinguaError.InvalidContent)
                } else {
                    val cipher =
                        aesGcm
                            .keyDecoder()
                            .decodeFromByteArray(AES.Key.Format.RAW, dek)
                            .cipher()
                    Result.success(
                        cipher.decryptWithIv(
                            envelope.dataIv.base64ToArray(),
                            envelope.data.base64ToArray(),
                            envelope.dataAad(),
                        ),
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.error(LinguaError.InvalidContent)
            }
        }

        /**
         * Re-envuelve la DEK con un secreto nuevo sin re-cifrar el snapshot
         * (ADR-062 §2): el ciphertext del dato queda igual y solo cambia el
         * envoltorio. Exige el secreto viejo (o la clave del dispositivo).
         */
        public suspend fun rewrap(
            payload: ByteArray,
            oldSecret: String,
            newSecret: String,
            deviceCrypto: CryptoService? = null,
        ): Result<ByteArray> {
            val envelope =
                try {
                    json.decodeFromString(SnapshotEnvelope.serializer(), payload.decodeToString())
                } catch (error: Exception) {
                    return Result.error(LinguaError.InvalidContent)
                }
            return try {
                require(newSecret.isNotBlank())
                validate(envelope)
                val dek = unwrapDek(envelope, oldSecret, deviceCrypto)
                if (dek == null) {
                    Result.error(LinguaError.InvalidContent)
                } else {
                    val salt = randomBytes(SnapshotEnvelope.SALT_BYTES)
                    val wrapIv = randomBytes(SnapshotEnvelope.IV_BYTES)
                    val kek = deriveKek(newSecret, salt, envelope.iterations)
                    val wrappedDek =
                        aesGcm
                            .keyDecoder()
                            .decodeFromByteArray(AES.Key.Format.RAW, kek)
                            .cipher()
                            .encryptWithIv(
                                wrapIv,
                                dek,
                                wrapAad(envelope.kdf, envelope.iterations, salt.base64(), wrapIv.base64()),
                            )
                    val rewrapped =
                        envelope.copy(
                            salt = salt.base64(),
                            wrapIv = wrapIv.base64(),
                            wrappedDek = wrappedDek.base64(),
                        )
                    Result.success(json.encodeToString(SnapshotEnvelope.serializer(), rewrapped).encodeToByteArray())
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.error(LinguaError.Unknown)
            }
        }

        /**
         * Migra un respaldo v1 (cifrado con la clave del dispositivo) a v2:
         * descifra con [deviceCrypto], cifra con el secreto y conserva el
         * mismo snapshot.
         */
        public suspend fun migrateFromLegacy(
            legacyPayload: ByteArray,
            secret: String,
            deviceCrypto: CryptoService,
            iterations: Int = SnapshotEnvelope.DEFAULT_ITERATIONS,
        ): Result<ByteArray> =
            when (val snapshot = deviceCrypto.decrypt(legacyPayload)) {
                null -> Result.error(LinguaError.InvalidContent)
                else -> encrypt(snapshot, secret, deviceCrypto, iterations)
            }

        /** Deriva la KEK (256 bits) del secreto con la sal e iteraciones dadas. */
        private suspend fun deriveKek(
            secret: String,
            salt: ByteArray,
            iterations: Int,
        ): ByteArray =
            pbkdf2
                .secretDerivation(
                    digest = SHA256,
                    iterations = iterations,
                    outputSize = SnapshotEnvelope.KEK_BITS.bits,
                    salt = salt,
                ).deriveSecretToByteArray(secret.encodeToByteArray())

        /**
         * Recupera la DEK: primero intenta la clave del dispositivo (sin pedir
         * el secreto) y, si falla o no existe, usa el secreto de recuperación.
         */
        private suspend fun unwrapDek(
            envelope: SnapshotEnvelope,
            secret: String,
            deviceCrypto: CryptoService?,
        ): ByteArray? {
            envelope.deviceWrappedDek?.let { wrapped ->
                deviceCrypto?.decrypt(wrapped.base64ToArray())?.let { return it }
            }
            val kek = deriveKek(secret, envelope.salt.base64ToArray(), envelope.iterations)
            return try {
                aesGcm
                    .keyDecoder()
                    .decodeFromByteArray(AES.Key.Format.RAW, kek)
                    .cipher()
                    .decryptWithIv(
                        envelope.wrapIv.base64ToArray(),
                        envelope.wrappedDek.base64ToArray(),
                        envelope.wrapAad(),
                    )
            } catch (error: Exception) {
                null
            }
        }

        /** Valida magia, versión, KDF y tamaños antes de tocar criptografía. */
        private fun validate(envelope: SnapshotEnvelope) {
            require(envelope.magic == SnapshotEnvelope.MAGIC)
            require(envelope.version == SnapshotEnvelope.VERSION)
            require(envelope.kdf == SnapshotEnvelope.KDF)
            require(envelope.iterations in 1..SnapshotEnvelope.MAX_ITERATIONS)
            require(envelope.salt.base64ToArray().size == SnapshotEnvelope.SALT_BYTES)
            require(envelope.wrapIv.base64ToArray().size == SnapshotEnvelope.IV_BYTES)
            require(envelope.dataIv.base64ToArray().size == SnapshotEnvelope.IV_BYTES)
        }

        private fun ByteArray.base64(): String = Base64.encode(this)

        private fun String.base64ToArray(): ByteArray = Base64.decode(this)
    }
