package dev.linguago.core.content

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.linguago.core.common.Inject
import dev.linguago.core.common.Singleton
import java.io.IOException

/**
 * Implementación Android del acceso a assets (I1): resuelve sobre el
 * `AssetManager` del contexto de aplicación. Cada curso vive en su módulo
 * `content` y solo se empaqueta el del flavor (ADR-083); los recursos
 * globales (packs, lecturas guiadas) vienen de `app/src/main/assets`.
 */
@Singleton
public actual class AssetReader
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        public actual fun listCourseIds(): List<String> =
            try {
                context.assets
                    .list(COURSE_ROOT)
                    .orEmpty()
                    .filter { it.isNotBlank() }
                    .sorted()
            } catch (e: IOException) {
                emptyList()
            }

        public actual fun readText(path: String): String? =
            try {
                context.assets.open(path).use { stream -> stream.readBytes().decodeToString() }
            } catch (e: IOException) {
                null
            }

        private companion object {
            private const val COURSE_ROOT = "courses"
        }
    }
