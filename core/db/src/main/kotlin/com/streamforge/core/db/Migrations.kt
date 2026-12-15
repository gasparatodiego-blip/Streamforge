package com.streamforge.core.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** v1 -> v2: aggiunge user_links. Migrazione esplicita: non serve lo schema 1.json in CI. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `user_links` (" +
                "`tmdbId` INTEGER NOT NULL, " +
                "`mediaType` TEXT NOT NULL, " +
                "`season` INTEGER NOT NULL, " +
                "`episode` INTEGER NOT NULL, " +
                "`url` TEXT NOT NULL, " +
                "`format` TEXT NOT NULL, " +
                "`label` TEXT, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`tmdbId`, `mediaType`, `season`, `episode`))",
        )
    }
}
