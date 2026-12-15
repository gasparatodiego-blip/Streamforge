package com.streamforge.core.player.pipeline

import com.streamforge.core.db.dao.ProviderHealthDao
import com.streamforge.provider.api.StreamCandidate
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import javax.inject.Inject
import javax.inject.Singleton

data class SourceHealth(
    val consecutiveFailures: Int = 0,
    val lastLatencyMs: Long = 0,
    val lastFailureAt: Long = 0,
    val successCount: Int = 0,
    val failureCount: Int = 0,
)

interface HealthStore {
    suspend fun snapshot(): Map<String, SourceHealth>
    suspend fun recordSuccess(key: String, latencyMs: Long)
    suspend fun recordFailure(key: String, reason: String)
}

/** Chiave di salute: provider + host. Link dello stesso provider su server diversi hanno salute separata. */
fun StreamCandidate.healthKey(): String = "$providerId@${url.toHttpUrlOrNull()?.host ?: "?"}"

/** Usa la tabella provider_health già presente nello schema v2: la colonna providerId contiene la healthKey. */
@Singleton
class RoomHealthStore @Inject constructor(
    private val dao: ProviderHealthDao,
) : HealthStore {

    override suspend fun snapshot(): Map<String, SourceHealth> =
        dao.getAll().associate {
            it.providerId to SourceHealth(
                consecutiveFailures = it.consecutiveFailures,
                lastLatencyMs = it.lastLatencyMs,
                lastFailureAt = it.lastFailureAt,
                successCount = it.successCount,
                failureCount = it.failureCount,
            )
        }

    override suspend fun recordSuccess(key: String, latencyMs: Long) =
        dao.recordSuccess(key, latencyMs, System.currentTimeMillis())

    override suspend fun recordFailure(key: String, reason: String) =
        dao.recordFailure(key, reason, System.currentTimeMillis())
}
