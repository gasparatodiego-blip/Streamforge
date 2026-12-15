package com.streamforge.core.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import com.streamforge.core.db.entity.ProviderHealthEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ProviderHealthDao {

    @Query("SELECT * FROM provider_health")
    abstract fun observeAll(): Flow<List<ProviderHealthEntity>>

    @Query("SELECT * FROM provider_health")
    abstract suspend fun getAll(): List<ProviderHealthEntity>

    @Query("INSERT OR IGNORE INTO provider_health(providerId) VALUES(:id)")
    abstract suspend fun ensure(id: String)

    @Query(
        "UPDATE provider_health SET successCount = successCount + 1, consecutiveFailures = 0, " +
            "lastLatencyMs = :latencyMs, lastSuccessAt = :now WHERE providerId = :id",
    )
    abstract suspend fun markSuccess(id: String, latencyMs: Long, now: Long)

    @Query(
        "UPDATE provider_health SET failureCount = failureCount + 1, " +
            "consecutiveFailures = consecutiveFailures + 1, lastFailureAt = :now, lastError = :error " +
            "WHERE providerId = :id",
    )
    abstract suspend fun markFailure(id: String, error: String?, now: Long)

    @Transaction
    open suspend fun recordSuccess(id: String, latencyMs: Long, now: Long) {
        ensure(id)
        markSuccess(id, latencyMs, now)
    }

    @Transaction
    open suspend fun recordFailure(id: String, error: String?, now: Long) {
        ensure(id)
        markFailure(id, error?.take(300), now)
    }
}

