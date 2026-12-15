package com.streamforge.core.db.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.streamforge.core.db.MIGRATION_1_2
import com.streamforge.core.db.StreamForgeDatabase
import com.streamforge.core.db.dao.ProviderHealthDao
import com.streamforge.core.db.dao.UserLinkDao
import com.streamforge.core.db.dao.WatchProgressDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DbModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): StreamForgeDatabase =
        Room.databaseBuilder(context, StreamForgeDatabase::class.java, "streamforge.db")
            .addMigrations(MIGRATION_1_2)
            .build()

    @Provides
    @Singleton
    fun provideWatchProgressDao(db: StreamForgeDatabase): WatchProgressDao = db.watchProgressDao()

    @Provides
    @Singleton
    fun provideProviderHealthDao(db: StreamForgeDatabase): ProviderHealthDao = db.providerHealthDao()

    @Provides
    fun provideUserLinkDao(db: StreamForgeDatabase): UserLinkDao = db.userLinkDao()

    @Provides
    @Singleton
    fun provideSettingsStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }
}

