package dev.linguago.core.sync

import dev.linguago.core.common.Result

/**
 * Contrato de proveedor cloud (RFC §6.1): Google Drive (`appDataFolder`) y
 * OneDrive (`appfolder`) son implementaciones intercambiables vía Strategy.
 * La app funciona 100% offline incluso si ninguno está conectado (I1, I2).
 */
public interface CloudProvider {
    /** Identificador humano del proveedor (`google_drive`, `onedrive`). */
    public val id: String

    /** Indica si existe una sesión vinculada con este proveedor. */
    public fun isLinked(): Boolean

    /** Descarga el snapshot cifrado remoto si existe. */
    public suspend fun fetchSnapshot(): Result<ByteArray>

    /** Sube el snapshot cifrado local. */
    public suspend fun pushSnapshot(payload: ByteArray): Result<Unit>
}
