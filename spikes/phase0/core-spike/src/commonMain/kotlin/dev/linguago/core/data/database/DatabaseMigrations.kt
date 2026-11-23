package dev.linguago.core.data.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Migración v4→v5 portada a la API KMP de Room (`SQLiteConnection`), sin
 * `SupportSQLiteDatabase`. El SQL es idéntico al de producción: defaults en
 * columnas nuevas y seed de `daily_activity` desde la racha existente (I4).
 */
public object DatabaseMigrations {
    public val MIGRATION_4_5: Migration =
        object : Migration(4, 5) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "ALTER TABLE `lesson_progress` ADD COLUMN `speakingPassedAttempts` INTEGER NOT NULL DEFAULT 0",
                )
                connection.execSQL(
                    "ALTER TABLE `lesson_progress` ADD COLUMN `bestScorePercent` INTEGER NOT NULL DEFAULT 0",
                )
                connection.execSQL(
                    "ALTER TABLE `lesson_progress` ADD COLUMN `lastScorePercent` INTEGER NOT NULL DEFAULT 0",
                )
                connection.execSQL(
                    "ALTER TABLE `word_progress` ADD COLUMN `culturalNote` TEXT",
                )
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS `daily_activity` (" +
                        "`epochDay` INTEGER NOT NULL, " +
                        "`xpEarned` INTEGER NOT NULL, " +
                        "`lessonsCompleted` INTEGER NOT NULL, " +
                        "`reviewsCompleted` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`epochDay`))",
                )
                connection.execSQL(
                    "INSERT OR IGNORE INTO `daily_activity` " +
                        "(`epochDay`, `xpEarned`, `lessonsCompleted`, `reviewsCompleted`) " +
                        "SELECT lastDateEpochDay, totalXp, " +
                        "(SELECT COUNT(*) FROM lesson_progress WHERE completed = 1), " +
                        "(SELECT COALESCE(SUM(reviewCount), 0) FROM word_progress) " +
                        "FROM streak_progress WHERE id = 1 AND current > 0",
                )
            }
        }
}
