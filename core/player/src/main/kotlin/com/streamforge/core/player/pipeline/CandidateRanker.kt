package com.streamforge.core.player.pipeline

import com.streamforge.provider.api.StreamCandidate

/**
 * Ordine dei candidati, dal criterio più forte al più debole:
 * 1. fuori quarantena (>= 3 fallimenti consecutivi negli ultimi 30 min) prima di quelle in quarantena
 * 2. entro il limite di qualità prima di quelle oltre il limite
 * 3. qualità più alta (entro il limite)
 * 4. meno fallimenti consecutivi
 * 5. latenza più bassa (sconosciuta in fondo)
 * 6. ordine originale dei provider
 * Nessun candidato viene escluso: la quarantena sposta in fondo, non elimina.
 */
object CandidateRanker {
    const val QUARANTINE_FAILURES = 3
    const val QUARANTINE_MS = 30 * 60_000L

    fun rank(
        candidates: List<StreamCandidate>,
        health: Map<String, SourceHealth>,
        maxHeight: Int,
        now: Long,
    ): List<StreamCandidate> {
        if (candidates.size < 2) return candidates
        return candidates
            .withIndex()
            .sortedWith(
                compareBy<IndexedValue<StreamCandidate>> { isQuarantined(health[it.value.healthKey()], now) }
                    .thenBy { it.value.quality.height > maxHeight }
                    .thenByDescending { if (it.value.quality.height > maxHeight) 0 else it.value.quality.height }
                    .thenBy { health[it.value.healthKey()]?.consecutiveFailures ?: 0 }
                    .thenBy { health[it.value.healthKey()]?.lastLatencyMs?.takeIf { ms -> ms > 0 } ?: Long.MAX_VALUE }
                    .thenBy { it.index },
            )
            .map { it.value }
    }

    fun isQuarantined(health: SourceHealth?, now: Long): Boolean =
        health != null &&
            health.consecutiveFailures >= QUARANTINE_FAILURES &&
            now - health.lastFailureAt < QUARANTINE_MS
}
