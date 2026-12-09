package dev.linguago.core.sync

import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.NoOpCryptoService
import dev.linguago.core.common.Result
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Envelope v2 del respaldo (ADR-062): round-trip, manipulación y re-envoltura. */
public class SnapshotCryptoTest {
    private val secret = "caballo bateria grapa correcta"
    private val newSecret = "nueva frase de recuperacion"
    private val snapshot = """{"schema":5,"streak":{"current":3,"best":9}}""".encodeToByteArray()
    private val iterations = 1_000
    private val json = Json { encodeDefaults = true }

    private fun crypto(): SnapshotCrypto = SnapshotCrypto()

    private fun <T> Result<T>.value(): T = (this as Result.Success<T>).value

    private suspend fun encrypt(
        secretValue: String = secret,
        device: NoOpCryptoService? = null,
    ): ByteArray = crypto().encrypt(snapshot, secretValue, device, iterations).value()

    @Test
    public fun roundTripWithSecret() =
        runTest {
            val envelope = encrypt()
            assertContentEquals(snapshot, crypto().decrypt(envelope, secret).value())
        }

    @Test
    public fun wrongSecretIsRejected() =
        runTest {
            val envelope = encrypt()
            assertEquals(LinguaError.InvalidContent, (crypto().decrypt(envelope, "otra frase")).errorOf())
        }

    @Test
    public fun corruptedDataIsRejected() =
        runTest {
            val envelope = decryptEnvelope(encrypt())
            val corrupted = envelope.copy(data = envelope.data.dropLast(4) + "AAAA")
            assertEquals(
                LinguaError.InvalidContent,
                crypto().decrypt(encode(corrupted), secret).errorOf(),
            )
        }

    @Test
    public fun tamperedMetadataIsRejected() =
        runTest {
            val envelope = decryptEnvelope(encrypt())
            val tampered = envelope.copy(iterations = envelope.iterations + 1)
            assertEquals(
                LinguaError.InvalidContent,
                crypto().decrypt(encode(tampered), secret).errorOf(),
            )
        }

    @Test
    public fun futureVersionIsRejected() =
        runTest {
            val envelope = decryptEnvelope(encrypt())
            val future = envelope.copy(version = SnapshotEnvelope.VERSION + 1)
            assertEquals(
                LinguaError.InvalidContent,
                crypto().decrypt(encode(future), secret).errorOf(),
            )
        }

    @Test
    public fun legacyPlainSnapshotIsRejected() =
        runTest {
            assertEquals(
                LinguaError.InvalidContent,
                crypto().decrypt(snapshot, secret).errorOf(),
            )
        }

    @Test
    public fun deviceKeyRestoresWithoutSecret() =
        runTest {
            val device = NoOpCryptoService()
            val envelope = encrypt(device = device)
            assertContentEquals(snapshot, crypto().decrypt(envelope, "secreto equivocado", device).value())
        }

    @Test
    public fun deviceKeyFallsBackToSecret() =
        runTest {
            val envelope = encrypt(device = NoOpCryptoService())
            // Sin la clave del dispositivo, el secreto sigue restaurando.
            assertContentEquals(snapshot, crypto().decrypt(envelope, secret).value())
        }

    @Test
    public fun rewrapChangesSecretWithoutReEncryptingData() =
        runTest {
            val envelope = encrypt()
            val rewrapped = crypto().rewrap(envelope, secret, newSecret).value()
            val before = decryptEnvelope(envelope)
            val after = decryptEnvelope(rewrapped)
            // El dato cifrado no cambia; solo el envoltorio de la DEK.
            assertEquals(before.data, after.data)
            assertEquals(before.dataIv, after.dataIv)
            assertTrue(before.wrappedDek != after.wrappedDek)
            assertEquals(LinguaError.InvalidContent, crypto().decrypt(rewrapped, secret).errorOf())
            assertContentEquals(snapshot, crypto().decrypt(rewrapped, newSecret).value())
        }

    @Test
    public fun migratesLegacyDeviceBackupToV2() =
        runTest {
            val device = NoOpCryptoService()
            val legacy = device.encrypt(snapshot)
            val migrated = crypto().migrateFromLegacy(legacy, secret, device, iterations).value()
            assertContentEquals(snapshot, crypto().decrypt(migrated, secret).value())
        }

    private fun encode(envelope: SnapshotEnvelope): ByteArray =
        json.encodeToString(SnapshotEnvelope.serializer(), envelope).encodeToByteArray()

    private fun decryptEnvelope(payload: ByteArray): SnapshotEnvelope =
        json.decodeFromString(SnapshotEnvelope.serializer(), payload.decodeToString())

    private fun <T> Result<T>.errorOf(): LinguaError = (this as Result.Error).error
}
