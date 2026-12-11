package dev.linguago.app.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.linguago.core.content.AssetReader
import dev.linguago.core.data.repository.CoursePackAssetSource
import dev.linguago.core.data.repository.CoursePackFileStore
import dev.linguago.core.data.repository.CoursePackFileStoreImpl
import dev.linguago.core.data.repository.CoursePackRepositoryImpl
import dev.linguago.core.domain.coursepack.CoursePackRepository
import java.io.File
import javax.inject.Singleton

/**
 * Wiring de los paquetes temáticos (ADR-080): el adaptador de assets reutiliza
 * el [AssetReader] existente y los paquetes importados viven en
 * `filesDir/course_packs`. El curso general y su progreso no se tocan.
 */
@Module
@InstallIn(SingletonComponent::class)
public object CoursePackProvidersModule {
    @Provides
    @Singleton
    public fun providesCoursePackAssetSource(assetReader: AssetReader): CoursePackAssetSource =
        CoursePackAssetSource { path -> assetReader.readText(path) }

    @Provides
    @Singleton
    public fun providesCoursePackFileStore(
        @ApplicationContext context: Context,
    ): CoursePackFileStore = CoursePackFileStoreImpl(File(context.filesDir, "course_packs"))
}

@Module
@InstallIn(SingletonComponent::class)
public abstract class CoursePackModule {
    @Binds
    public abstract fun bindsCoursePackRepository(impl: CoursePackRepositoryImpl): CoursePackRepository
}
