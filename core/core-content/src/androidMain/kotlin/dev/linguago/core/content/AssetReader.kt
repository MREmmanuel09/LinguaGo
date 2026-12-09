package dev.linguago.core.content

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.linguago.core.common.Inject
import dev.linguago.core.common.Singleton
import java.io.IOException

/**
 * Implementación Android del acceso a assets (I1): resuelve sobre el
 * `AssetManager` del contexto de aplicación. Los assets viven en los módulos
 * `content` y se empaquetan en el APK de la app.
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
