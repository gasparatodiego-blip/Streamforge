package com.streamforge.core.db.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class UserSettings(
    val maxQualityHeight: Int = 1080,
    val autoplayNext: Boolean = true,
    val audioLanguage: String = "it",
    val subtitleLanguage: String? = "it",
    val liveCountry: String = "IT",
)

@Singleton
class SettingsRepository @Inject constructor(
    private val store: DataStore<Preferences>,
) {
    val settings: Flow<UserSettings> = store.data.map { p ->
        UserSettings(
            maxQualityHeight = p[MAX_QUALITY] ?: 1080,
            autoplayNext = p[AUTOPLAY_NEXT] ?: true,
            audioLanguage = p[AUDIO_LANG] ?: "it",
            subtitleLanguage = p[SUB_LANG]?.takeIf { it.isNotBlank() },
            liveCountry = p[LIVE_COUNTRY] ?: "IT",
        )
    }.distinctUntilChanged()

    suspend fun setMaxQuality(height: Int) { store.edit { it[MAX_QUALITY] = height } }
    suspend fun setAutoplayNext(enabled: Boolean) { store.edit { it[AUTOPLAY_NEXT] = enabled } }
    suspend fun setAudioLanguage(lang: String) { store.edit { it[AUDIO_LANG] = lang } }
    suspend fun setSubtitleLanguage(lang: String?) { store.edit { it[SUB_LANG] = lang.orEmpty() } }
    suspend fun setLiveCountry(country: String) { store.edit { it[LIVE_COUNTRY] = country } }

    private companion object {
        val MAX_QUALITY = intPreferencesKey("max_quality_height")
        val AUTOPLAY_NEXT = booleanPreferencesKey("autoplay_next")
        val AUDIO_LANG = stringPreferencesKey("audio_language")
        val SUB_LANG = stringPreferencesKey("subtitle_language")
        val LIVE_COUNTRY = stringPreferencesKey("live_country")
    }
}

