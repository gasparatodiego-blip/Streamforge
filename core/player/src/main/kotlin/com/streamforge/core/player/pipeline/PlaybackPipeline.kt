package com.streamforge.core.player.pipeline

import com.streamforge.core.player.StreamResolver
import com.streamforge.provider.api.MediaQuery
import com.streamforge.provider.api.StreamCandidate
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

/** Provider -> candidati deduplicati -> ordinati per salute e qualità. La verifica avviene poi in SourceSelector. */
@Singleton
class PlaybackPipeline @Inject constructor(
    private val resolver: StreamResolver,
    private val health: HealthStore,
) {
    suspend fun rankedCandidates(query: MediaQuery, maxHeight: Int): List<StreamCandidate> {
        val candidates = resolver.resolve(query)
        if (candidates.size < 2) return candidates
        val snapshot = try {
            health.snapshot()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyMap()
        }
        return CandidateRanker.rank(candidates, snapshot, maxHeight, System.currentTimeMillis())
    }
}
