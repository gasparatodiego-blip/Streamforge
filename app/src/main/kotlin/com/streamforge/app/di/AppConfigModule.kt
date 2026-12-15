package com.streamforge.app.di

import com.streamforge.app.BuildConfig
import com.streamforge.core.network.ApiConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppConfigModule {
    @Provides
    @Singleton
    fun provideApiConfig(): ApiConfig = ApiConfig(
        tmdbApiKey = BuildConfig.TMDB_API_KEY,
        tmdbReadToken = BuildConfig.TMDB_READ_TOKEN,
        debug = BuildConfig.DEBUG,
    )
}

