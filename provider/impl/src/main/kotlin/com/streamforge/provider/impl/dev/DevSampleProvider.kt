package com.streamforge.provider.impl.dev

import com.streamforge.provider.api.MediaQuery
import com.streamforge.provider.api.Quality
import com.streamforge.provider.api.StreamCandidate
import com.streamforge.provider.api.StreamFormat
import com.streamforge.provider.api.StreamProvider
import javax.inject.Inject

/**
 * Provider di sviluppo: stream di test pubblici, uguali per ogni titolo.
 * Serve a verificare la catena player end-to-end prima del primo provider reale (fase 4).
 * Il primo candidato punta a un dominio .invalid (RFC 2606) e fallisce sempre: testa il failover.
 * DA RIMUOVERE o limitare ai build di debug nella fase 4.
 */
class DevSampleProvider @Inject constructor() : StreamProvider {
    override val id: String = "dev-sample"
    override val displayName: String = "Stream di test"
    override val supportsMovies: Boolean = true
    override val supportsSeries: Boolean = true

    override suspend fun resolve(query: MediaQuery): List<StreamCandidate> = listOf(
        StreamCandidate(
            url = "https://failover-test.invalid/master.m3u8",
            format = StreamFormat.HLS,
            providerId = id,
            quality = Quality.UHD_2160,
            label = "Test failover (rotto di proposito)",
        ),
        StreamCandidate(
            url = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
            format = StreamFormat.HLS,
            providerId = id,
            quality = Quality.FHD_1080,
            label = "Apple bipbop (sottotitoli EN)",
        ),
        StreamCandidate(
            url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            format = StreamFormat.HLS,
            providerId = id,
            quality = Quality.HD_720,
            label = "Mux Big Buck Bunny",
        ),
    )
}
