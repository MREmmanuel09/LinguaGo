package dev.linguago.core.data.repository

import java.io.File

/**
 * Almacenamiento Android de los paquetes importados: `filesDir/course_packs`
 * (ADR-080). Sin base de datos: los paquetes son archivos JSON privados.
 */
public class CoursePackFileStoreImpl(
    private val directory: File,
) : CoursePackFileStore {
    override fun listPackFiles(): List<String> =
        directory
            .listFiles { file -> file.isFile && file.name.endsWith(JSON_SUFFIX) }
            ?.map { file -> file.name }
            ?.sorted()
            .orEmpty()

    override fun readPackFile(fileName: String): String? {
        val file = File(directory, fileName)
        return if (file.isFile) file.readText(Charsets.UTF_8) else null
    }

    override fun writePackFile(
        fileName: String,
        content: String,
    ): Boolean =
        runCatching {
            directory.mkdirs()
            File(directory, fileName).writeText(content, Charsets.UTF_8)
            true
        }.getOrDefault(false)

    private companion object {
        const val JSON_SUFFIX = ".json"
    }
}
