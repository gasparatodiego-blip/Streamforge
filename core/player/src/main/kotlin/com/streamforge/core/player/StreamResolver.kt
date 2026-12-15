package com.streamforge.core.player

import android.util.Log
import com.streamforge.provider.api.MediaQuery
import com.streamforge.provider.api.StreamCandidate
import com.streamforge.provider.api.StreamFormat
import com.streamforge.provider.api.StreamProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pipeline minima (fase 3): interroga i provider in parallelo con timeout, scarta DASH
 * (modulo non incluso), deduplica per URL, ordina per qualità dichiarata.
 * Fase 5: ranking con health tracking, validazione HEAD/range, penalità per provider lenti.
 */
@Singleton
class StreamResolver @Inject constructor(
    private val providers: Set<@JvmSuppressWildcards StreamProvider>,
) {
    suspend fun resolve(query: MediaQuery): List<StreamCandidate> = coroutineScope {
        providers
            .filter { it.supports(query) }
            .map { provider ->
                async { withTimeoutOrNull(PROVIDER_TIMEOUT_MS) { runProvider(provider, query) }.orEmpty() }
            }
            .awaitAll()
            .flatten()
            .filter { it.format != StreamFormat.DASH }
            .distinctBy { it.url }
            .sortedByDescending { it.quality.height }
    }

    private suspend fun runProvider(provider: StreamProvider, query: MediaQuery): List<StreamCandidate> = try {
        provider.resolve(query)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "${provider.id} fallito: ${e.message}")
        emptyList()
    }

    private companion object {
        const val TAG = "StreamResolver"
        const val PROVIDER_TIMEOUT_MS = 20_000L
    }
}
