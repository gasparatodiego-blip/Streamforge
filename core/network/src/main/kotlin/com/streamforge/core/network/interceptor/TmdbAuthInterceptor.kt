package com.streamforge.core.network.interceptor

import com.streamforge.core.network.ApiConfig
import okhttp3.Interceptor
import okhttp3.Response

class TmdbAuthInterceptor(private val config: ApiConfig) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val builder = request.newBuilder()
        when {
            config.tmdbReadToken.isNotBlank() ->
                builder.header("Authorization", "Bearer ${config.tmdbReadToken}")
            config.tmdbApiKey.isNotBlank() ->
                builder.url(request.url.newBuilder().addQueryParameter("api_key", config.tmdbApiKey).build())
        }
        builder.header("Accept", "application/json")
        return chain.proceed(builder.build())
    }
}

