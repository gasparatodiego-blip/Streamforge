package com.streamforge.feature.catalog.link

import com.streamforge.core.db.entity.UserLinkEntity
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

enum class LinkFormatChoice(val label: String) {
    AUTO("Automatico"),
    HLS("HLS (.m3u8)"),
    PROGRESSIVE("File video (.mp4, .mkv)"),
}

sealed interface LinkValidation {
    data class Valid(val url: String, val format: String) : LinkValidation
    data class Invalid(val message: String) : LinkValidation
}

/** Validazione del link inserito dall'utente. Nessuna dipendenza Android: testata in LinkValidatorTest. */
internal object LinkValidator {

    const val ERROR_URL = "URL non valido: deve iniziare con http:// o https://"
    const val ERROR_DASH = "DASH (.mpd) non è supportato: usa un link HLS o un file video"
    const val ERROR_FORMAT = "Non riesco a capire il formato dall'URL: scegli HLS o File video"

    private val PROGRESSIVE_EXTENSIONS = listOf(".mp4", ".m4v", ".mkv", ".webm", ".mov")

    fun validate(rawUrl: String, choice: LinkFormatChoice): LinkValidation {
        val url = rawUrl.trim()
        val parsed = url.toHttpUrlOrNull() ?: return LinkValidation.Invalid(ERROR_URL)
        // encodedPath esclude query string e frammento: "video.m3u8?token=…" resta riconoscibile.
        val path = parsed.encodedPath.lowercase()
        if (path.endsWith(".mpd")) return LinkValidation.Invalid(ERROR_DASH)

        val format = when (choice) {
            LinkFormatChoice.HLS -> UserLinkEntity.FORMAT_HLS
            LinkFormatChoice.PROGRESSIVE -> UserLinkEntity.FORMAT_PROGRESSIVE
            LinkFormatChoice.AUTO -> when {
                path.endsWith(".m3u8") -> UserLinkEntity.FORMAT_HLS
                PROGRESSIVE_EXTENSIONS.any { path.endsWith(it) } -> UserLinkEntity.FORMAT_PROGRESSIVE
                else -> null
            }
        } ?: return LinkValidation.Invalid(ERROR_FORMAT)

        return LinkValidation.Valid(url = url, format = format)
    }
}
