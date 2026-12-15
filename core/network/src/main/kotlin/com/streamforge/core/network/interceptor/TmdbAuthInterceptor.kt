package com.streamforge.core.network.interceptor

import com.streamforge.core.network.ApiConfig
import okhttp3.Interceptor
import okhttp3.Response

class TmdbAuthInterceptor(private val config: ApiConfig) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url.newBuilder().apply {
            if (request.url.queryParameter("language") == null) {
                addQueryParameter("language", config.tmdbLanguage)
            }
            if (config.tmdbReadToken.isBlank() && config.tmdbApiKey.isNotBlank()) {
                addQueryParameter("api_key", config.tmdbApiKey)
            }
        }.build()

        val builder = request.newBuilder()
            .url(url)
            .header("Accept", "application/json")
        if (config.tmdbReadToken.isNotBlank()) {
            builder.header("Authorization", "Bearer ${config.tmdbReadToken}")
        }
        return chain.proceed(builder.build())
    }
}