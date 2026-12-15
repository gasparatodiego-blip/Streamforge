package com.streamforge.core.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import kotlin.math.min
import kotlin.random.Random

class RetryInterceptor(
    private val maxRetries: Int = 2,
    private val baseDelayMs: Long = 400,
    private val maxDelayMs: Long = 3_000,
    private val isRetryableCode: (Int) -> Boolean = { it == 429 || it in 500..599 },
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.method != "GET" && request.method != "HEAD") return chain.proceed(request)

        var attempt = 0
        while (true) {
            var retryAfterMs: Long? = null
            try {
                val response = chain.proceed(request)
                if (!isRetryableCode(response.code) || attempt >= maxRetries) return response
                retryAfterMs = response.header("Retry-After")?.toLongOrNull()?.times(1_000)
                response.close()
            } catch (e: IOException) {
                if (attempt >= maxRetries || chain.call().isCanceled()) throw e
            }
            val backoff = min(maxDelayMs, baseDelayMs shl attempt) + Random.nextLong(0, 150)
            Thread.sleep(min(maxDelayMs, retryAfterMs ?: backoff))
            if (chain.call().isCanceled()) throw IOException("Canceled during retry backoff")
            attempt++
        }
    }
}