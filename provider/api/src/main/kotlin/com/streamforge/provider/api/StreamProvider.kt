package com.streamforge.provider.api

interface StreamProvider {
    val id: String
    val displayName: String
    val supportsMovies: Boolean
    val supportsSeries: Boolean

    suspend fun resolve(query: MediaQuery): List<StreamCandidate>

    fun supports(query: MediaQuery): Boolean = when (query.type) {
        MediaType.MOVIE -> supportsMovies
        MediaType.TV -> supportsSeries
    }
}

sealed class ProviderException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class NotFound(providerId: String) : ProviderException("$providerId: not found")
    class Blocked(providerId: String, val httpCode: Int?) : ProviderException("$providerId: blocked ($httpCode)")
    class Parse(providerId: String, cause: Throwable? = null) : ProviderException("$providerId: parse failure", cause)
    class Network(providerId: String, cause: Throwable) : ProviderException("$providerId: network failure", cause)
}

