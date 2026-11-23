package dev.linguago.core.data.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Spike Fase 0: valida en JVM que la migración v4→v5 conserva el progreso y
 * coincide con el schema v5 exportado. En iOS queda pendiente de un host
 * macOS; en Android requiere dispositivo/emulador o Robolectric.
 */
class RoomMigrationKmpTest {

    private val driver = BundledSQLiteDriver()

    @Test
    fun migration4To5PreservesProgress() = runTest {
        val databaseFile = Files.createTempFile("linguago-migration-", ".db")
        databaseFile.toFile().deleteOnExit()

        val helper =
            MigrationTestHelper(
                schemaDirectoryPath = Path.of("schemas"),
                databasePath = databaseFile,
                driver = driver,
                databaseClass = LinguagoDatabase::class,
            )

        val v4 = helper.createDatabase(4)
        v4.execSQL(
            "INSERT INTO streak_progress (id, current, longest, lastDateEpochDay, totalXp) " +
                "VALUES (1, 6, 9, 20345, 480)",
        )
        v4.execSQL(
            "INSERT INTO lesson_progress " +
                "(lessonId, completed, xp, attempts, speakingAttempts, speakingBestWpm, speakingLastScore) " +
                "VALUES ('lesson-1', 1, 30, 2, 5, 88.5, 0.8)",
        )
        v4.execSQL(
            "INSERT INTO lesson_progress " +
                "(lessonId, completed, xp, attempts, speakingAttempts, speakingBestWpm, speakingLastScore) " +
                "VALUES ('lesson-2', 0, 0, 1, 0, 0, 0)",
        )
        v4.execSQL(
            "INSERT INTO word_progress " +
                "(word, courseId, translation, reviewCount, lastReviewEpochMillis, " +
                "nextReviewEpochMillis, stability, difficulty, errorCount, lastErrorType) " +
                "VALUES ('hola', 'en', 'hello', 9, 1000, 2000, 2.5, 3.5, 2, 'grammar')",
        )
        v4.execSQL(
            "INSERT INTO hearts_progress (id, hearts, lastRegenEpochSecond) VALUES (1, 7, 999)",
        )
        v4.close()

        val v5 = helper.runMigrationsAndValidate(5, listOf(DatabaseMigrations.MIGRATION_4_5))
        try {
            assertEquals(2, v5.scalarLong("SELECT COUNT(*) FROM lesson_progress"))
            assertEquals(1, v5.scalarLong("SELECT COUNT(*) FROM word_progress"))
            assertEquals(1, v5.scalarLong("SELECT COUNT(*) FROM hearts_progress"))

            assertEquals(
                0,
                v5.scalarLong("SELECT speakingPassedAttempts FROM lesson_progress WHERE lessonId = 'lesson-1'"),
            )
            assertEquals(
                0,
                v5.scalarLong("SELECT bestScorePercent FROM lesson_progress WHERE lessonId = 'lesson-1'"),
            )
            assertNull(
                v5.scalarText("SELECT culturalNote FROM word_progress WHERE word = 'hola' AND courseId = 'en'"),
            )

            assertEquals(1, v5.scalarLong("SELECT COUNT(*) FROM daily_activity"))
            assertEquals(
                20345,
                v5.scalarLong("SELECT epochDay FROM daily_activity"),
            )
            assertEquals(480, v5.scalarLong("SELECT xpEarned FROM daily_activity"))
            assertEquals(
                1,
                v5.scalarLong("SELECT lessonsCompleted FROM daily_activity"),
            )
            assertEquals(
                9,
                v5.scalarLong("SELECT reviewsCompleted FROM daily_activity"),
            )
        } finally {
            v5.close()
        }
    }
}

private fun SQLiteConnection.scalarLong(sql: String): Long =
    prepare(sql).use { statement ->
        check(statement.step()) { "Query returned no rows: $sql" }
        statement.getLong(0)
    }

private fun SQLiteConnection.scalarText(sql: String): String? =
    prepare(sql).use { statement ->
        check(statement.step()) { "Query returned no rows: $sql" }
        if (statement.isNull(0)) null else statement.getText(0)
    }
