package com.streamforge.core.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "provider_health")
data class ProviderHealthEntity(
    @PrimaryKey val providerId: String,
    @ColumnInfo(defaultValue = "0") val successCount: Int = 0,
    @ColumnInfo(defaultValue = "0") val failureCount: Int = 0,
    @ColumnInfo(defaultValue = "0") val consecutiveFailures: Int = 0,
    @ColumnInfo(defaultValue = "0") val lastLatencyMs: Long = 0,
    @ColumnInfo(defaultValue = "0") val lastSuccessAt: Long = 0,
    @ColumnInfo(defaultValue = "0") val lastFailureAt: Long = 0,
    val lastError: String? = null,
)

