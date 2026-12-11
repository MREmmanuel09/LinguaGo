package dev.linguago.core.data.repository

import dev.linguago.core.common.DispatcherProvider
import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.Result
import dev.linguago.core.domain.coursepack.CoursePackJson
import dev.linguago.core.domain.coursepack.CoursePackManifest
import dev.linguago.core.domain.model.CefrLevel
import dev.linguago.core.domain.model.GlossaryEntry
import dev.linguago.core.domain.model.ThemeMode
import dev.linguago.core.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comportamiento del repositorio de paquetes con almacenamiento en memoria y
 * un `AssetReader` fake: descubrimiento, importación con control de versión,
 * rechazo de inválidos y fusión del glosario de los paquetes activos.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CoursePackRepositoryImplTest {
    @Test
    fun `descubre paquetes embebidos e importados`() =
        runTest {
            val store = InMemoryCoursePackFileStore()
            store.files["pack_imported_dos.json"] =
                packJson(packId = "pack_imported_dos", courseId = "curso_importado_b1")
            val repository =
                repository(
                    assets =
                        mapOf(
                            "packs/index.json" to """["pack_embedded_uno.json"]""",
                            "packs/pack_embedded_uno.json" to
                                packJson(packId = "pack_embedded_uno", courseId = "curso_embebido_b1"),
                        ),
                    store = store,
                    dispatcher = UnconfinedTestDispatcher(testScheduler),
                )

            val packs = successValue(repository.listInstalledPacks())

            assertEquals(listOf("pack_embedded_uno", "pack_imported_dos"), packs.map { pack -> pack.packId })
        }

    @Test
    fun `importa un paquete valido y reemplaza versiones iguales o mayores`() =
        runTest {
            val store = InMemoryCoursePackFileStore()
            val repository = repository(store = store, dispatcher = UnconfinedTestDispatcher(testScheduler))
            val version1 =
                packJson(version = 1, glossary = listOf(GlossaryEntry("switch", listOf("conmutador"))))

            successValue(repository.importPack(version1))
            assertEquals(version1, store.files["pack_demo_uno.json"])

            val version2 =
                packJson(version = 2, glossary = listOf(GlossaryEntry("switch", listOf("interruptor"))))
            successValue(repository.importPack(version2))
            assertEquals(version2, store.files["pack_demo_uno.json"])

            val sameVersion =
                packJson(version = 2, glossary = listOf(GlossaryEntry("router", listOf("enrutador"))))
            successValue(repository.importPack(sameVersion))
            assertEquals(sameVersion, store.files["pack_demo_uno.json"])
        }

    @Test
    fun `rechaza una version menor que la instalada`() =
        runTest {
            val store = InMemoryCoursePackFileStore()
            val instalada = packJson(version = 3)
            store.files["pack_demo_uno.json"] = instalada
            val repository = repository(store = store, dispatcher = UnconfinedTestDispatcher(testScheduler))

            val result = repository.importPack(packJson(version = 2))

            assertInvalid(result)
            assertEquals(instalada, store.files["pack_demo_uno.json"])
        }

    @Test
    fun `rechaza un manifiesto invalido y no escribe nada`() =
        runTest {
            val store = InMemoryCoursePackFileStore()
            val repository = repository(store = store, dispatcher = UnconfinedTestDispatcher(testScheduler))

            assertInvalid(repository.importPack("""{"packId": "invalido"}"""))
            assertTrue(store.files.isEmpty())
        }

    @Test
    fun `fusiona el glosario de los paquetes activos`() =
        runTest {
            val store = InMemoryCoursePackFileStore()
            store.files["pack_a_uno.json"] =
                packJson(
                    packId = "pack_a_uno",
                    courseId = "curso_a_b1",
                    glossary = listOf(GlossaryEntry("switch", listOf("conmutador"))),
                )
            store.files["pack_b_dos.json"] =
                packJson(
                    packId = "pack_b_dos",
                    courseId = "curso_b_b1",
                    glossary =
                        listOf(
                            GlossaryEntry("Switch", listOf("interruptor", "conmutador")),
                            GlossaryEntry("router", listOf("enrutador")),
                        ),
                )
            val settings = FakeSettingsRepository()
            settings.updateActiveCoursePackIds(setOf("pack_a_uno", "pack_b_dos"))
            val repository =
                repository(
                    store = store,
                    settings = settings,
                    dispatcher = UnconfinedTestDispatcher(testScheduler),
                )

            val glossary = successValue(repository.activeGlossary())

            assertEquals(listOf("conmutador", "interruptor"), glossary["switch"])
            assertEquals(listOf("enrutador"), glossary["router"])
        }

    @Test
    fun `ignora el glosario de los paquetes inactivos`() =
        runTest {
            val store = InMemoryCoursePackFileStore()
            store.files["pack_a_uno.json"] =
                packJson(
                    packId = "pack_a_uno",
                    courseId = "curso_a_b1",
                    glossary = listOf(GlossaryEntry("switch", listOf("conmutador"))),
                )
            store.files["pack_b_dos.json"] =
                packJson(
                    packId = "pack_b_dos",
                    courseId = "curso_b_b1",
                    glossary = listOf(GlossaryEntry("router", listOf("enrutador"))),
                )
            val settings = FakeSettingsRepository()
            settings.updateActiveCoursePackIds(setOf("pack_a_uno"))
            val repository =
                repository(
                    store = store,
                    settings = settings,
                    dispatcher = UnconfinedTestDispatcher(testScheduler),
                )

            val glossary = successValue(repository.activeGlossary())

            assertEquals(setOf("switch"), glossary.keys)
        }

    @Test
    fun `persiste los pack ids activos`() =
        runTest {
            val settings = FakeSettingsRepository()
            val repository =
                repository(settings = settings, dispatcher = UnconfinedTestDispatcher(testScheduler))

            successValue(repository.setActivePacks(setOf("pack_a_uno", " ", "pack_b_dos")))

            assertEquals(setOf("pack_a_uno", "pack_b_dos"), settings.activeCoursePackIds.first())
        }

    private fun repository(
        assets: Map<String, String> = emptyMap(),
        store: InMemoryCoursePackFileStore = InMemoryCoursePackFileStore(),
        settings: FakeSettingsRepository = FakeSettingsRepository(),
        dispatcher: CoroutineDispatcher = UnconfinedTestDispatcher(),
    ): CoursePackRepositoryImpl =
        CoursePackRepositoryImpl(
            assets = FakeAssetSource(assets),
            files = store,
            settings = settings,
            dispatchers = TestDispatcherProvider(dispatcher),
        )

    private fun packJson(
        packId: String = "pack_demo_uno",
        courseId: String = "demo_curso_b1",
        version: Int = 1,
        glossary: List<GlossaryEntry> = listOf(GlossaryEntry("switch", listOf("conmutador"))),
    ): String =
        CoursePackJson.json.encodeToString(
            CoursePackManifest.serializer(),
            CoursePackManifest(
                packId = packId,
                courseId = courseId,
                title = "Paquete demo",
                level = CefrLevel.B1,
                version = version,
                glossaryEntries = glossary,
            ),
        )

    private fun assertInvalid(result: Result<*>) {
        assertEquals(Result.error(LinguaError.InvalidContent), result)
    }

    private fun <T> successValue(result: Result<T>): T =
        when (result) {
            is Result.Success -> result.value
            is Result.Error -> error("esperaba éxito, fue ${result.error}")
        }
}

private class FakeAssetSource(
    private val assets: Map<String, String>,
) : CoursePackAssetSource {
    override fun readText(path: String): String? = assets[path]
}

private class InMemoryCoursePackFileStore : CoursePackFileStore {
    val files: MutableMap<String, String> = linkedMapOf()

    override fun listPackFiles(): List<String> = files.keys.toList()

    override fun readPackFile(fileName: String): String? = files[fileName]

    override fun writePackFile(
        fileName: String,
        content: String,
    ): Boolean {
        files[fileName] = content
        return true
    }
}

private class FakeSettingsRepository : SettingsRepository {
    private val selectedCourse = MutableStateFlow<String?>(null)
    private val activePacks = MutableStateFlow<Set<String>>(emptySet())
    private val theme = MutableStateFlow(ThemeMode.SYSTEM)
    private val sound = MutableStateFlow(true)
    private val haptics = MutableStateFlow(true)
    private val chests = MutableStateFlow<Set<String>>(emptySet())

    override val selectedCourseId: Flow<String?> = selectedCourse
    override val activeCoursePackIds: Flow<Set<String>> = activePacks
    override val themeMode: Flow<ThemeMode> = theme
    override val soundEffectsEnabled: Flow<Boolean> = sound
    override val hapticsEnabled: Flow<Boolean> = haptics
    override val openedChestIds: Flow<Set<String>> = chests

    override suspend fun updateSelectedCourse(courseId: String?) {
        selectedCourse.value = courseId
    }

    override suspend fun updateActiveCoursePackIds(packIds: Set<String>) {
        activePacks.value = packIds
    }

    override suspend fun updateThemeMode(mode: ThemeMode) {
        theme.value = mode
    }

    override suspend fun updateSoundEffectsEnabled(enabled: Boolean) {
        sound.value = enabled
    }

    override suspend fun updateHapticsEnabled(enabled: Boolean) {
        haptics.value = enabled
    }

    override suspend fun markChestOpened(unitId: String) {
        chests.value = chests.value + unitId
    }
}

private class TestDispatcherProvider(
    private val dispatcher: CoroutineDispatcher,
) : DispatcherProvider {
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
    override val main: CoroutineDispatcher = dispatcher
}
