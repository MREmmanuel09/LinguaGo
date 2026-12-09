package dev.linguago.app.di

import dagger.MapKey

/**
 * Clave del mapa de proveedores cloud (Strategy, ADR-011): varias fuentes
 * registran implementaciones (`google_drive`, `dev_local`) y el selector
 * elige la primera vinculada. Vive en el composition root porque el mapa lo
 * construye Dagger/Hilt; core-sync solo expone el contrato.
 */
@MapKey
public annotation class CloudProviderKey(
    val value: String,
)
