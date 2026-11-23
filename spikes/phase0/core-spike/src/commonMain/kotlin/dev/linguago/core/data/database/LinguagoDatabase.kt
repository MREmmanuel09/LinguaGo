package dev.linguago.core.data.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

/**
 * Copia KMP del esquema v5 de producción para el spike de Fase 0.
 *
 * Mantiene el mismo paquete y nombre de clase que `core-data` para poder
 * reutilizar los JSON exportados en `schemas/` y validar la migración v4→v5
 * con `MigrationTestHelper`.
 */
@Database(
    entities = [
        StreakProgressEntity::class,
        LessonProgressEntity::class,
        WordProgressEntity::class,
        HeartsProgressEntity::class,
        DailyActivityEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
@ConstructedBy(LinguagoDatabaseConstructor::class)
public abstract class LinguagoDatabase : RoomDatabase() {
    public abstract fun streakProgressDao(): StreakProgressDao

    public abstract fun lessonProgressDao(): LessonProgressDao

    public abstract fun wordProgressDao(): WordProgressDao

    public abstract fun heartsProgressDao(): HeartsProgressDao

    public abstract fun dailyActivityDao(): DailyActivityDao
}

/** Room genera el `actual` para cada target. */
@Suppress("KotlinNoActualForExpect")
public expect object LinguagoDatabaseConstructor : RoomDatabaseConstructor<LinguagoDatabase> {
    override fun initialize(): LinguagoDatabase
}
