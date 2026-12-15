package com.streamforge.provider.api

data class EmbedLink(
    val url: String,
    val sourceProviderId: String,
    val referer: String? = null,
    val label: String? = null,
)

interface EmbedExtractor {
    val id: String

    /** Match sull'host, non sull'URL completo: i domini cambiano spesso. */
    fun canHandle(url: String): Boolean

    suspend fun extract(link: EmbedLink): List<StreamCandidate>
}