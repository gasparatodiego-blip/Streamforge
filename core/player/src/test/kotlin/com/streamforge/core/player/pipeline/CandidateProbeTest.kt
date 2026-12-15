package com.streamforge.core.player.pipeline

import com.streamforge.provider.api.StreamCandidate
import com.streamforge.provider.api.StreamFormat
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CandidateProbeTest {

    private lateinit var server: MockWebServer
    private val probe = CandidateProbe(OkHttpClient(), "StreamForgeTest/1.0")

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun candidate(path: String, format: StreamFormat, headers: Map<String, String> = emptyMap()) =
        StreamCandidate(url = server.url(path).toString(), format = format, providerId = "test", headers = headers)

    @Test
    fun `playlist HLS valida`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("#EXTM3U\n#EXT-X-VERSION:3\n"))
        assertTrue(probe.check(candidate("/master.m3u8", StreamFormat.HLS)) is ProbeResult.Ok)
    }

    @Test
    fun `playlist HLS con BOM e righe vuote iniziali`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("\uFEFF\n\n#EXTM3U\n"))
        assertTrue(probe.check(candidate("/master.m3u8", StreamFormat.HLS)) is ProbeResult.Ok)
    }

    @Test
    fun `HLS che restituisce una pagina HTML fallisce`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "text/html").setBody("<html>blocked</html>"))
        val result = probe.check(candidate("/master.m3u8", StreamFormat.HLS))
        assertTrue(result is ProbeResult.Failed)
    }

    @Test
    fun `file video con 206 supporta range e invia Range, header e User-Agent`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(206)
                .setHeader("Content-Type", "video/mp4")
                .setHeader("Content-Range", "bytes 0-1/1000")
                .setBody("ab"),
        )
        val result = probe.check(candidate("/v.mp4", StreamFormat.MP4, mapOf("Referer" to "https://example.test/")))
        val ok = result as ProbeResult.Ok
        assertTrue(ok.supportsRange)

        val recorded = server.takeRequest()
        assertEquals("bytes=0-1", recorded.getHeader("Range"))
        assertEquals("https://example.test/", recorded.getHeader("Referer"))
        assertEquals("StreamForgeTest/1.0", recorded.getHeader("User-Agent"))
    }

    @Test
    fun `file video con 200 valido ma senza range`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "video/mp4").setBody("abcdef"))
        val ok = probe.check(candidate("/v.mp4", StreamFormat.MP4)) as ProbeResult.Ok
        assertFalse(ok.supportsRange)
    }

    @Test
    fun `file video che restituisce HTML fallisce`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "text/html; charset=utf-8").setBody("<html/>"))
        assertTrue(probe.check(candidate("/v.mp4", StreamFormat.MP4)) is ProbeResult.Failed)
    }

    @Test
    fun `404 fallisce con codice HTTP`() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))
        val failed = probe.check(candidate("/missing.mp4", StreamFormat.MP4)) as ProbeResult.Failed
        assertEquals(404, failed.httpCode)
    }

    @Test
    fun `server irraggiungibile fallisce senza eccezioni`() = runTest {
        val unreachable = StreamCandidate(url = "http://127.0.0.1:1/x.mp4", format = StreamFormat.MP4, providerId = "test")
        assertTrue(probe.check(unreachable) is ProbeResult.Failed)
    }
}
