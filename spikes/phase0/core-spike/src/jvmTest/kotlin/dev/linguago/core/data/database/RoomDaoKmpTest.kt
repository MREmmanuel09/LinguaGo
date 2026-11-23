package dev.linguago.core.data.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Spike Fase 0: comprueba que Room KMP genera los DAOs y que el driver
 * bundled funciona en un test de host JVM.
 *
 * En Android no se puede reutilizar este builder sin `Context`: Room mantiene
 * la API Android antigua y el builder KMP sin contexto no existe en ese
 * target. La validación Android real requiere test instrumentado.
 */
class RoomDaoKmpTest {

    @Test
    fun daosRoundTrip() = runTest {
        val db =
            Room.inMemoryDatabaseBuilder<LinguagoDatabase>()
                .setDriver(BundledSQLiteDriver())
                .build()
        try {
            db.streakProgressDao().upsert(
                StreakProgressEntity(
                    id = 1,
                    current = 3,
                    longest = 5,
                    lastDateEpochDay = 20_000,
                    totalXp = 120,
                ),
            )
            db.wordProgressDao().upsert(
                WordProgressEntity(
                    word = "hola",
                    courseId = "en",
                    translation = "hello",
                    reviewCount = 4,
                    lastReviewEpochMillis = 1_000,
                    nextReviewEpochMillis = 2_000,
                    stability = 1.5f,
                    difficulty = 4.2f,
                    errorCount = 1,
                    lastErrorType = "grammar",
                    culturalNote = "Saludo básico",
                ),
            )

            val streak = db.streakProgressDao().load()
            assertNotNull(streak)
            assertEquals(3, streak.current)
            assertEquals(3, db.streakProgressDao().observe().first()?.current)

            val word = db.wordProgressDao().load(courseId = "en", word = "hola")
            assertNotNull(word)
            assertEquals(4, word.reviewCount)
            assertEquals("Saludo básico", word.culturalNote)
        } finally {
            db.close()
        }
    }
}
