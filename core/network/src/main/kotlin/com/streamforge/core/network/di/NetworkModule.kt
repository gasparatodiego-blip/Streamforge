package com.streamforge.core.network.di

import com.streamforge.core.network.ApiConfig
import com.streamforge.core.network.ScraperHttpClient
import com.streamforge.core.network.TmdbHttpClient
import com.streamforge.core.network.TmdbRetrofit
import com.streamforge.core.network.interceptor.RetryInterceptor
import com.streamforge.core.network.interceptor.TmdbAuthInterceptor
import com.streamforge.core.network.interceptor.UserAgentInterceptor
import com.streamforge.core.network.tmdb.TmdbApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideBaseClient(config: ApiConfig): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(UserAgentInterceptor(config.userAgent))
            .addInterceptor(RetryInterceptor())
        if (config.debug) {
            val logging = HttpLoggingInterceptor()
            logging.level = HttpLoggingInterceptor.Level.BASIC
            builder.addInterceptor(logging)
        }
        return builder.build()
    }

    @Provides
    @Singleton
    @TmdbHttpClient
    fun provideTmdbClient(base: OkHttpClient, config: ApiConfig): OkHttpClient = base.newBuilder()
        .callTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(TmdbAuthInterceptor(config))
        .build()

    /**
     * Niente retry su 403/503: sono le risposte tipiche di Cloudflare.
     * Il provider fallisce subito e la pipeline passa al candidato successivo.
     */
    @Provides
    @Singleton
    @ScraperHttpClient
    fun provideScraperClient(base: OkHttpClient): OkHttpClient = base.newBuilder()
        .apply { interceptors().removeAll { it is RetryInterceptor } }
        .addInterceptor(RetryInterceptor(maxRetries = 1, isRetryableCode = { it == 429 || it == 502 || it == 504 }))
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Provides
    @Singleton
    @TmdbRetrofit
    fun provideTmdbRetrofit(@TmdbHttpClient client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(ApiConfig.TMDB_BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideTmdbApi(@TmdbRetrofit retrofit: Retrofit): TmdbApi = retrofit.create(TmdbApi::class.java)
}