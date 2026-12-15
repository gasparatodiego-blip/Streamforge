package com.streamforge.provider.api

enum class StreamFormat { HLS, MP4, DASH }

enum class Quality(val height: Int) {
    UHD_2160(2160), QHD_1440(1440), FHD_1080(1080), HD_720(720), SD_480(480), SD_360(360), UNKNOWN(0);

    companion object {
        fun fromHeight(height: Int?): Quality =
            if (height == null) UNKNOWN else entries.firstOrNull { it != UNKNOWN && height >= it.height } ?: UNKNOWN

        fun fromLabel(label: String?): Quality {
            if (label == null) return UNKNOWN
            if (label.contains("4k", ignoreCase = true)) return UHD_2160
            val digits = Regex("""(\d{3,4})p?""").find(label)?.groupValues?.get(1)
            return fromHeight(digits?.toIntOrNull())
        }
    }
}

enum class SubtitleFormat { VTT, SRT, ASS }

data class SubtitleTrack(
    val url: String,
    val language: String,
    val label: String? = null,
    val format: SubtitleFormat = SubtitleFormat.VTT,
)

data class StreamCandidate(
    val url: String,
    val format: StreamFormat,
    val providerId: String,
    val quality: Quality = Quality.UNKNOWN,
    val headers: Map<String, String> = emptyMap(),
    val audioLanguages: List<String> = emptyList(),
    val subtitles: List<SubtitleTrack> = emptyList(),
    val label: String? = null,
)

