package com.streamforge.core.player.pipeline

import com.streamforge.provider.api.Quality
import com.streamforge.provider.api.StreamCandidate
import com.streamforge.provider.api.StreamFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class CandidateRankerTest {

    private val now = 10_000_000_000L

    private fun c(url: String, quality: Quality = Quality.UNKNOWN) =
        StreamCandidate(url = url, format = StreamFormat.HLS, providerId = "p", quality = quality)

    private fun rank(
        list: List<StreamCandidate>,
        health: Map<String, SourceHealth> = emptyMap(),
        maxHeight: Int = 1080,
    ): List<String> = CandidateRanker.rank(list, health, maxHeight, now).map { it.url }

    @Test
    fun `qualita piu alta entro il limite prima, sconosciuta dopo`() {
        val q720 = c("https://a.test/720", Quality.HD_720)
        val q1080 = c("https://b.test/1080", Quality.FHD_1080)
        val unknown = c("https://c.test/u")
        assertEquals(listOf(q1080.url, q720.url, unknown.url), rank(listOf(q720, unknown, q1080)))
    }

    @Test
    fun `oltre il limite dopo quelle entro il limite`() {
        val q2160 = c("https://a.test/2160", Quality.UHD_2160)
        val q720 = c("https://b.test/720", Quality.HD_720)
        assertEquals(listOf(q720.url, q2160.url), rank(listOf(q2160, q720), maxHeight = 1080))
    }

    @Test
    fun `sorgente in quarantena in fondo anche se migliore`() {
        val bad = c("https://bad.test/x", Quality.FHD_1080)
        val good = c("https://good.test/x", Quality.SD_480)
        val health = mapOf(bad.healthKey() to SourceHealth(consecutiveFailures = 3, lastFailureAt = now - 60_000))
        assertEquals(listOf(good.url, bad.url), rank(listOf(bad, good), health))
    }

    @Test
    fun `la quarantena scade dopo 30 minuti`() {
        val bad = c("https://bad.test/x", Quality.FHD_1080)
        val good = c("https://good.test/x", Quality.SD_480)
        val health = mapOf(
            bad.healthKey() to SourceHealth(consecutiveFailures = 3, lastFailureAt = now - CandidateRanker.QUARANTINE_MS - 1),
        )
        assertEquals(listOf(bad.url, good.url), rank(listOf(good, bad), health))
    }

    @Test
    fun `a parita di qualita meno fallimenti consecutivi prima`() {
        val flaky = c("https://flaky.test/x", Quality.HD_720)
        val solid = c("https://solid.test/x", Quality.HD_720)
        val health = mapOf(flaky.healthKey() to SourceHealth(consecutiveFailures = 2, lastFailureAt = now))
        assertEquals(listOf(solid.url, flaky.url), rank(listOf(flaky, solid), health))
    }

    @Test
    fun `a parita di tutto latenza piu bassa prima, sconosciuta in fondo`() {
        val slow = c("https://slow.test/x")
        val fast = c("https://fast.test/x")
        val unknown = c("https://new.test/x")
        val health = mapOf(
            slow.healthKey() to SourceHealth(lastLatencyMs = 800),
            fast.healthKey() to SourceHealth(lastLatencyMs = 200),
        )
        assertEquals(listOf(fast.url, slow.url, unknown.url), rank(listOf(slow, unknown, fast), health))
    }

    @Test
    fun `ordine originale come ultimo criterio e healthKey con host senza porta`() {
        val list = listOf(c("https://a.test/1"), c("https://b.test/2"), c("https://c.test/3"))
        assertEquals(list.map { it.url }, rank(list))
        assertEquals("p@a.test", c("https://a.test:8443/path?x=1").healthKey())
        assertEquals("p@?", c("non-un-url").healthKey())
    }
}
