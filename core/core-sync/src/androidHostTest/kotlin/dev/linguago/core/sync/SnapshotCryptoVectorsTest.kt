@file:OptIn(dev.whyoleg.cryptography.DelicateCryptographyApi::class)

package dev.linguago.core.sync

import dev.whyoleg.cryptography.BinarySize.Companion.bits
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.algorithms.AES
import dev.whyoleg.cryptography.algorithms.PBKDF2
import dev.whyoleg.cryptography.algorithms.SHA256
import kotlinx.coroutines.test.runTest
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/**
 * Vectores de las primitivas del envelope v2 (ADR-062): la implementación
 * KMP se contrasta contra JCE, que es la referencia en Android/JVM. Si el
 * proveedor cambia de comportamiento, estos tests lo detectan.
 */
public class SnapshotCryptoVectorsTest {
    private val provider = CryptographyProvider.Default

    @Test
    public fun aesGcmMatchesJce() =
        runTest {
            val key = ByteArray(32) { index -> (index * 7 + 3).toByte() }
            val iv = ByteArray(12) { index -> (index + 1).toByte() }
            val aad = "linguago-envelope".encodeToByteArray()
            val plaintext = "snapshot de progreso cifrado".encodeToByteArray()

            val jce = jceSeal(key, iv, aad, plaintext)
            val kmp =
                provider
                    .get(AES.GCM)
                    .keyDecoder()
                    .decodeFromByteArray(AES.Key.Format.RAW, key)
                    .cipher()
                    .encryptWithIv(iv, plaintext, aad)

            assertEquals(jce.toHex(), kmp.toHex())
            assertContentEquals(
                plaintext,
                provider
                    .get(AES.GCM)
                    .keyDecoder()
                    .decodeFromByteArray(AES.Key.Format.RAW, key)
                    .cipher()
                    .decryptWithIv(iv, jce, aad),
            )
        }

    @Test
    public fun pbkdf2MatchesJce() =
        runTest {
            val password = "frase de recuperacion".encodeToByteArray()
            val salt = ByteArray(16) { index -> (index * 11 + 5).toByte() }
            val iterations = 2_000
            val expected = jcePbkdf2(password, salt, iterations, 32)
            val kmp =
                provider
                    .get(PBKDF2)
                    .secretDerivation(
                        digest = SHA256,
                        iterations = iterations,
                        outputSize = 256.bits,
                        salt = salt,
                    ).deriveSecretToByteArray(password)
            assertEquals(expected.toHex(), kmp.toHex())
        }

    @Test
    public fun aadIsCanonicalAndStable() {
        val envelope =
            SnapshotEnvelope(
                kdf = SnapshotEnvelope.KDF,
                iterations = 600_000,
                salt = "c2FsdA==",
                wrapIv = "aXYtd3JhcA==",
                wrappedDek = "ZGVr",
                dataIv = "aXYtZGF0YQ==",
                data = "ZGF0YQ==",
            )
        assertEquals(
            "LGSNAP|2|PBKDF2-HMAC-SHA256|600000|c2FsdA==|aXYtd3JhcA==",
            envelope.wrapAad().decodeToString(),
        )
        assertEquals("LGSNAP|2|aXYtZGF0YQ==", envelope.dataAad().decodeToString())
    }

    private fun jceSeal(
        key: ByteArray,
        iv: ByteArray,
        aad: ByteArray,
        plaintext: ByteArray,
    ): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        cipher.updateAAD(aad)
        return cipher.doFinal(plaintext)
    }

    private fun jcePbkdf2(
        password: ByteArray,
        salt: ByteArray,
        iterations: Int,
        bytes: Int,
    ): ByteArray {
        val spec = PBEKeySpec(password.decodeToString().toCharArray(), salt, iterations, bytes * 8)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun ByteArray.toHex(): String = joinToString("") { byte -> "%02x".format(byte) }
}
