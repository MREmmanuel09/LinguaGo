package dev.linguago.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.linguago.core.content.AssetJapaneseReadingsRepository
import dev.linguago.core.content.AssetLexiconRepository
import dev.linguago.core.content.CourseRepositoryImpl
import dev.linguago.core.content.GetAvailableCoursesUseCaseImpl
import dev.linguago.core.content.JapaneseReadingsRepository
import dev.linguago.core.content.LexiconRepository
import dev.linguago.core.content.LoadCourseUseCaseImpl
import dev.linguago.core.content.StartLessonUseCaseImpl
import dev.linguago.core.domain.repository.CourseRepository
import dev.linguago.core.domain.usecase.GetAvailableCoursesUseCase
import dev.linguago.core.domain.usecase.LoadCourseUseCase
import dev.linguago.core.domain.usecase.StartLessonUseCase

/**
 * Módulo Hilt de content: publica las implementaciones solo dentro de sus
 * interfaces de dominio (ADR-005/ADR-009). El acceso a los assets se resuelve
 * por la inyección del implementante `AssetReader` (actual Android); los use
 * cases de progreso (Submit/Complete/UpdateStreak) los publica core-data en su
 * propio módulo.
 */
@Module
@InstallIn(SingletonComponent::class)
public abstract class ContentModule {
    @Binds
    public abstract fun bindsCourseRepository(impl: CourseRepositoryImpl): CourseRepository

    @Binds
    public abstract fun bindsLoadCourseUseCase(impl: LoadCourseUseCaseImpl): LoadCourseUseCase

    @Binds
    public abstract fun bindsGetAvailableCoursesUseCase(impl: GetAvailableCoursesUseCaseImpl): GetAvailableCoursesUseCase

    @Binds
    public abstract fun bindsStartLessonUseCase(impl: StartLessonUseCaseImpl): StartLessonUseCase

    @Binds
    public abstract fun bindsLexiconRepository(impl: AssetLexiconRepository): LexiconRepository

    @Binds
    public abstract fun bindsJapaneseReadingsRepository(impl: AssetJapaneseReadingsRepository): JapaneseReadingsRepository
}
