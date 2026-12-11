package dev.linguago.core.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * DAO de la racha y del XP total. Todas las escrituras son REPLACE sobre el
 * registro singleton: el progreso solo se acumula, nunca se resta (I4).
 */
@Dao
public interface StreakProgressDao {
    @Query("SELECT * FROM streak_progress WHERE id = 1")
    public suspend fun load(): StreakProgressEntity?

    @Query("SELECT * FROM streak_progress WHERE id = 1")
    public fun observe(): Flow<StreakProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsert(entity: StreakProgressEntity)
}

/** DAO del progreso por lección. */
@Dao
public interface LessonProgressDao {
    @Query("SELECT * FROM lesson_progress ORDER BY lessonId ASC")
    public fun observeAll(): Flow<List<LessonProgressEntity>>

    /** Lectura puntual de todas las filas (snapshots de sync, ADR-013). */
    @Query("SELECT * FROM lesson_progress ORDER BY lessonId ASC")
    public suspend fun snapshotAll(): List<LessonProgressEntity>

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId")
    public suspend fun load(lessonId: String): LessonProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsert(entity: LessonProgressEntity)

    /** Lote atómico para restauraciones y nivelación (una sola transacción). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsertAll(entities: List<LessonProgressEntity>)
}

/** DAO del repaso espaciado (WordProgress FSRS, ADR-016). */
@Dao
public interface WordProgressDao {
    @Query("SELECT * FROM word_progress WHERE courseId = :courseId")
    public fun observeAll(courseId: String): Flow<List<WordProgressEntity>>

    @Query("SELECT * FROM word_progress WHERE courseId = :courseId ORDER BY nextReviewEpochMillis ASC")
    public suspend fun loadAll(courseId: String): List<WordProgressEntity>

    /** Vencidas en SQL (con LIMIT): evita materializar todo el mazo. */
    @Query(
        "SELECT * FROM word_progress WHERE courseId = :courseId AND nextReviewEpochMillis <= :nowMillis " +
            "ORDER BY nextReviewEpochMillis ASC LIMIT :limit",
    )
    public suspend fun loadDue(
        courseId: String,
        nowMillis: Long,
        limit: Int,
    ): List<WordProgressEntity>

    /** Recuento de vencidas hecho en SQL en vez de en memoria. */
    @Query(
        "SELECT COUNT(*) FROM word_progress WHERE courseId = :courseId AND nextReviewEpochMillis <= :nowMillis",
    )
    public fun observeDueCount(
        courseId: String,
        nowMillis: Long,
    ): Flow<Int>

    @Query("SELECT COUNT(*) FROM word_progress WHERE courseId = :courseId")
    public fun observeTotalCount(courseId: String): Flow<Int>

    /** Lectura puntual de todo el mazo para snapshots (ADR-050). */
    @Query("SELECT * FROM word_progress ORDER BY courseId ASC, word ASC")
    public suspend fun snapshotAll(): List<WordProgressEntity>

    @Query("SELECT * FROM word_progress WHERE courseId = :courseId AND word = :word")
    public suspend fun load(
        courseId: String,
        word: String,
    ): WordProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsert(entity: WordProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsertAll(entities: List<WordProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    public suspend fun insertAll(entities: List<WordProgressEntity>)
}

/** DAO de actividad diaria local (Room v5, ADR-050). */
@Dao
public interface DailyActivityDao {
    @Query("SELECT * FROM daily_activity WHERE epochDay >= :sinceEpochDay ORDER BY epochDay ASC")
    public fun observeSince(sinceEpochDay: Long): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE epochDay = :epochDay")
    public suspend fun load(epochDay: Long): DailyActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsert(entity: DailyActivityEntity)
}

/**
 * DAO de vidas (ADR-025). Registro singleton con escrituras REPLACE: el
 * repositorio aplica la regeneración por epoch antes de escribir.
 */
@Dao
public interface HeartsProgressDao {
    @Query("SELECT * FROM hearts_progress WHERE id = 1")
    public suspend fun load(): HeartsProgressEntity?

    @Query("SELECT * FROM hearts_progress WHERE id = 1")
    public fun observe(): Flow<HeartsProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsert(entity: HeartsProgressEntity)
}
