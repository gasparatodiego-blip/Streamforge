package com.streamforge.core.player.pipeline

import com.streamforge.provider.api.StreamCandidate
import com.streamforge.provider.api.StreamFormat
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceSelectorTest {

    private class FakeChecker(private val results: Map<String, ProbeResult>) : CandidateChecker {
        val checked = mutableListOf<String>()
        override suspend fun check(candidate: StreamCandidate): ProbeResult {
            checked += candidate.url
            return results[candidate.url] ?: ProbeResult.Failed("sconosciuto")
        }
    }

    private class FakeHealth : HealthStore {
        val successes = mutableListOf<String>()
        val failures = mutableListOf<String>()
        override suspend fun snapshot(): Map<String, SourceHealth> = emptyMap()
        override suspend fun recordSuccess(key: String, latencyMs: Long) { successes += key }
        override suspend fun recordFailure(key: String, reason: String) { failures += key }
    }

    private fun c(url: String) = StreamCandidate(url = url, format = StreamFormat.MP4, providerId = "user-link")

    private val a = c("https://a.test/1.mp4")
    private val b = c("https://b.test/2.mp4")
    private val d = c("https://d.test/3.mp4")
    private val ok = ProbeResult.Ok(latencyMs = 120, supportsRange = true)
    private val ko = ProbeResult.Failed("HTTP 404", 404)

    @Test
    fun `prima sorgente valida scelta senza provare le altre`() = runTest {
        val checker = FakeChecker(mapOf(a.url to ok, b.url to ok))
        val health = FakeHealth()
        val selection = SourceSelector(checker, health).selectFrom(listOf(a, b), 0)
        assertEquals(0, selection?.index)
        assertEquals(listOf(a.url), checker.checked)
        assertEquals(listOf("user-link@a.test"), health.successes)
    }

    @Test
    fun `sorgente irraggiungibile saltata e registrata come fallita`() = runTest {
        val checker = FakeChecker(mapOf(a.url to ko, b.url to ok))
        val health = FakeHealth()
        val selection = SourceSelector(checker, health).selectFrom(listOf(a, b), 0)
        assertEquals(1, selection?.index)
        assertEquals(listOf("user-link@a.test"), health.failures)
        assertEquals(listOf("user-link@b.test"), health.successes)
    }

    @Test
    fun `tutte fallite restituisce null e registra ogni fallimento`() = runTest {
        val checker = FakeChecker(mapOf(a.url to ko, b.url to ko, d.url to ko))
        val health = FakeHealth()
        assertNull(SourceSelector(checker, health).selectFrom(listOf(a, b, d), 0))
        assertEquals(listOf("user-link@a.test", "user-link@b.test", "user-link@d.test"), health.failures)
        assertTrue(health.successes.isEmpty())
    }

    @Test
    fun `startIndex salta le sorgenti precedenti`() = runTest {
        val checker = FakeChecker(mapOf(a.url to ok, b.url to ok))
        val selection = SourceSelector(checker, FakeHealth()).selectFrom(listOf(a, b), 1)
        assertEquals(1, selection?.index)
        assertEquals(listOf(b.url), checker.checked)
    }

    @Test
    fun `startIndex oltre la fine non prova nulla`() = runTest {
        val checker = FakeChecker(mapOf(a.url to ok))
        assertNull(SourceSelector(checker, FakeHealth()).selectFrom(listOf(a), 1))
        assertTrue(checker.checked.isEmpty())
    }
}
