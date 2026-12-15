package com.streamforge.core.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.streamforge.core.db.dao.ProviderHealthDao
import com.streamforge.core.db.dao.UserLinkDao
import com.streamforge.core.db.dao.WatchProgressDao
import com.streamforge.core.db.entity.ProviderHealthEntity
import com.streamforge.core.db.entity.UserLinkEntity
import com.streamforge.core.db.entity.WatchProgressEntity

@Database(
    entities = [WatchProgressEntity::class, ProviderHealthEntity::class, UserLinkEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class StreamForgeDatabase : RoomDatabase() {
    abstract fun watchProgressDao(): WatchProgressDao
    abstract fun providerHealthDao(): ProviderHealthDao
    abstract fun userLinkDao(): UserLinkDao
}

