package com.streamforge.feature.catalog.data

import retrofit2.HttpException
import java.io.IOException

internal fun Throwable.toUserMessage(): String = when (this) {
    is HttpException -> when (code()) {
        401 -> "Chiave TMDB non valida: controlla local.properties"
        404 -> "Contenuto non trovato su TMDB"
        429 -> "Troppe richieste a TMDB, riprova tra poco"
        else -> "Errore TMDB (${code()})"
    }
    is IOException -> "Connessione assente o TMDB non raggiungibile"
    else -> message ?: "Errore imprevisto"
}