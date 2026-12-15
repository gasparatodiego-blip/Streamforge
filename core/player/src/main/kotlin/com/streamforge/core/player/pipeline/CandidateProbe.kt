package com.streamforge.core.player.pipeline

import com.streamforge.core.network.ApiConfig
import com.streamforge.core.network.interceptor.RetryInterceptor
import com.streamforge.provider.api.StreamCandidate
import com.streamforge.provider.api.StreamFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ProbeResult {
    data class Ok(val latencyMs: Long, val supportsRange: Boolean) : ProbeResult
    data class Failed(val reason: String, val httpCode: Int? = null) : ProbeResult
}

interface CandidateChecker {
    suspend fun check(candidate: StreamCandidate): ProbeResult
}

/**
 * Verifica un candidato prima di passarlo al player.
 * HLS: GET del manifest, i primi byte devono essere #EXTM3U.
 * File video: GET con Range: bytes=0-1 (più affidabile di HEAD), rifiuta pagine HTML.
 */
@Singleton
class CandidateProbe internal constructor(
    private val client: OkHttpClient,
    private val defaultUserAgent: String,
) : CandidateChecker {

    @Inject
    constructor(baseClient: OkHttpClient, apiConfig: ApiConfig) : this(probeClient(baseClient), apiConfig.userAgent)

    override suspend fun check(candidate: StreamCandidate): ProbeResult = withContext(Dispatchers.IO) {
        val request = try {
            Request.Builder()
                .url(candidate.url)
                .apply {
                    candidate.headers.forEach { (name, value) -> header(name, value) }
                    if (candidate.headers.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
                        header("User-Agent", defaultUserAgent)
                    }
                    if (candidate.format != StreamFormat.HLS) header("Range", "bytes=0-1")
                }
                .build()
        } catch (e: IllegalArgumentException) {
            return@withContext ProbeResult.Failed("URL non valido")
        }

        val started = System.nanoTime()
        try {
            client.newCall(request).execute().use { response ->
                val latencyMs = (System.nanoTime() - started) / 1_000_000
                when {
                    !response.isSuccessful -> ProbeResult.Failed("HTTP ${response.code}", response.code)
                    candidate.format == StreamFormat.HLS -> {
                        val head = response.peekBody(64).string().trimStart('\uFEFF', ' ', '\t', '\r', '\n')
                        if (head.startsWith("#EXTM3U")) {
                            ProbeResult.Ok(latencyMs, supportsRange = true)
                        } else {
                            ProbeResult.Failed("La risposta non è una playlist HLS", response.code)
                        }
                    }
                    response.header("Content-Type").orEmpty().lowercase().startsWith("text/html") ->
                        ProbeResult.Failed("Il server restituisce una pagina HTML, non un video", response.code)
                    else -> ProbeResult.Ok(latencyMs, supportsRange = response.code == 206)
                }
            }
        } catch (e: IOException) {
            ProbeResult.Failed("Errore di rete: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private companion object {
        /** Niente retry (lo fa la pipeline passando al candidato successivo) e niente logging. */
        fun probeClient(base: OkHttpClient): OkHttpClient = base.newBuilder()
            .apply {
                interceptors().removeAll {
                    it is RetryInterceptor || it.javaClass.simpleName == "HttpLoggingInterceptor"
                }
            }
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .build()
    }
}
