package com.streamforge.core.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.streamforge.core.db.dao.ProviderHealthDao
import com.streamforge.core.db.dao.WatchProgressDao
import com.streamforge.core.db.entity.ProviderHealthEntity
import com.streamforge.core.db.entity.WatchProgressEntity

@Database(
    entities = [WatchProgressEntity::class, ProviderHealthEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class StreamForgeDatabase : RoomDatabase() {
    abstract fun watchProgressDao(): WatchProgressDao
    abstract fun providerHealthDao(): ProviderHealthDao
}

