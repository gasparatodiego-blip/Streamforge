package com.streamforge.core.network

data class ApiConfig(
    val tmdbApiKey: String,
    val tmdbReadToken: String,
    val debug: Boolean,
    val userAgent: String = DEFAULT_USER_AGENT,
    val tmdbLanguage: String = "it-IT",
) {
    val hasTmdbCredentials: Boolean get() = tmdbApiKey.isNotBlank() || tmdbReadToken.isNotBlank()

    companion object {
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/131.0.0.0 Safari/537.36"
        const val TMDB_BASE_URL = "https://api.themoviedb.org/3/"
        const val TMDB_IMAGE_BASE_URL = "https://image.tmdb.org/t/p/"
    }
}