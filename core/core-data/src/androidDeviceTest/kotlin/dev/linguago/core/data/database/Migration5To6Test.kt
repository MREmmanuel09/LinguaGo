package dev.linguago.core.data.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regresión bloqueante de v6: una base v5 poblada conserva sus tarjetas y la
 * migración crea el índice `(courseId, nextReviewEpochMillis)` sobre
 * `word_progress` sin tocar los datos.
 */
@RunWith(AndroidJUnit4::class)
public class Migration5To6Test {
    @get:Rule
    public val helper: MigrationTestHelper =
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            LinguagoDatabase::class.java,
        )

    @Test
    public fun migracion_5_6_preserva_tarjetas_y_crea_indice() {
        helper.createDatabase(DB_V5, 5).use { db ->
            db.execSQL(
                "INSERT INTO word_progress " +
                    "(word, courseId, translation, reviewCount, lastReviewEpochMillis, " +
                    "nextReviewEpochMillis, stability, difficulty, errorCount, lastErrorType, culturalNote) " +
                    "VALUES ('hola', 'es-en', 'hello', 3, 1000, 2000, 2.5, 4.0, 2, 'grammar', 'Saludo informal')",
            )
            db.execSQL(
                "INSERT INTO word_progress " +
                    "(word, courseId, translation, reviewCount, lastReviewEpochMillis, " +
                    "nextReviewEpochMillis, stability, difficulty, errorCount, lastErrorType, culturalNote) " +
                    "VALUES ('hola', 'es-pt', 'olá', 1, 1100, 2100, 3.5, 3.0, 0, NULL, NULL)",
            )
        }

        helper.runMigrationsAndValidate(DB_V5, 6, true, DatabaseMigrations.MIGRATION_5_6).use { db ->
            db.query("SELECT COUNT(*) FROM word_progress").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(2, cursor.getInt(0))
            }
            db
                .query(
                    "SELECT translation, reviewCount, nextReviewEpochMillis, culturalNote " +
                        "FROM word_progress WHERE word = 'hola' AND courseId = 'es-en'",
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("hello", cursor.getString(0))
                    assertEquals(3, cursor.getInt(1))
                    assertEquals(2000L, cursor.getLong(2))
                    assertEquals("Saludo informal", cursor.getString(3))
                }
            db
                .query(
                    "SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'word_progress'",
                ).use { cursor ->
                    val indices =
                        buildSet {
                            while (cursor.moveToNext()) add(cursor.getString(0))
                        }
                    assertTrue(INDICE_PROXIMA_REVISION in indices)
                }
            db.query("PRAGMA index_info(`$INDICE_PROXIMA_REVISION`)").use { cursor ->
                val columnas =
                    buildList {
                        while (cursor.moveToNext()) add(cursor.getString(2))
                    }
                assertEquals(listOf("courseId", "nextReviewEpochMillis"), columnas)
            }
        }
    }

    private companion object {
        private const val DB_V5 = "migration-v0_3_0-v5.db"
        private const val INDICE_PROXIMA_REVISION =
            "index_word_progress_courseId_nextReviewEpochMillis"
    }
}
