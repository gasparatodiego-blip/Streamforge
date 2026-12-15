package com.streamforge.core.player.pipeline

import com.streamforge.provider.api.StreamCandidate
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

data class Selection(val index: Int, val latencyMs: Long, val supportsRange: Boolean)

/**
 * Prova i candidati in ordine da startIndex, verifica ciascuno con il probe e registra la salute.
 * Restituisce il primo raggiungibile, o null se nessuno lo è.
 */
@Singleton
class SourceSelector @Inject constructor(
    private val checker: CandidateChecker,
    private val health: HealthStore,
) {
    suspend fun selectFrom(candidates: List<StreamCandidate>, startIndex: Int): Selection? {
        for (i in startIndex.coerceAtLeast(0) until candidates.size) {
            val candidate = candidates[i]
            when (val result = checker.check(candidate)) {
                is ProbeResult.Ok -> {
                    safely { health.recordSuccess(candidate.healthKey(), result.latencyMs) }
                    return Selection(i, result.latencyMs, result.supportsRange)
                }
                is ProbeResult.Failed -> safely { health.recordFailure(candidate.healthKey(), result.reason) }
            }
        }
        return null
    }

    /** Errore durante la riproduzione (dopo un probe riuscito): conta come fallimento della sorgente. */
    suspend fun reportPlaybackFailure(candidate: StreamCandidate, reason: String) {
        safely { health.recordFailure(candidate.healthKey(), reason) }
    }

    /** La salute è informativa: un errore di Room non deve bloccare la riproduzione. */
    private suspend fun safely(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // ignorato di proposito
        }
    }
}
