package com.streamforge.feature.catalog.link

import com.streamforge.core.db.entity.UserLinkEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class LinkValidatorTest {

    private fun valid(url: String, choice: LinkFormatChoice = LinkFormatChoice.AUTO): LinkValidation.Valid =
        LinkValidator.validate(url, choice) as? LinkValidation.Valid
            ?: throw AssertionError("Atteso Valid per '$url' ($choice), ottenuto ${LinkValidator.validate(url, choice)}")

    private fun invalidMessage(url: String, choice: LinkFormatChoice = LinkFormatChoice.AUTO): String =
        (LinkValidator.validate(url, choice) as? LinkValidation.Invalid)?.message
            ?: throw AssertionError("Atteso Invalid per '$url' ($choice)")

    @Test
    fun `trailer W3C riconosciuto come file video`() {
        assertEquals(UserLinkEntity.FORMAT_PROGRESSIVE, valid("https://media.w3.org/2010/05/sintel/trailer.mp4").format)
    }

    @Test
    fun `m3u8 riconosciuto come HLS anche con query string`() {
        assertEquals(UserLinkEntity.FORMAT_HLS, valid("https://example.com/live/index.m3u8?token=abc&x=1").format)
    }

    @Test
    fun `estensioni progressive riconosciute senza distinzione di maiuscole`() {
        listOf("a.mp4", "a.MP4", "a.m4v", "a.mkv", "a.webm", "a.mov").forEach { name ->
            assertEquals(name, UserLinkEntity.FORMAT_PROGRESSIVE, valid("https://example.com/v/$name").format)
        }
    }

    @Test
    fun `spazi iniziali e finali rimossi dall'url salvato`() {
        assertEquals("https://example.com/v.mp4", valid("   https://example.com/v.mp4  ").url)
    }

    @Test
    fun `url senza schema o con schema non http rifiutati`() {
        assertEquals(LinkValidator.ERROR_URL, invalidMessage("example.com/v.mp4"))
        assertEquals(LinkValidator.ERROR_URL, invalidMessage("ftp://example.com/v.mp4"))
        assertEquals(LinkValidator.ERROR_URL, invalidMessage(""))
        assertEquals(LinkValidator.ERROR_URL, invalidMessage("https://"))
    }

    @Test
    fun `DASH rifiutato anche se l'utente sceglie HLS`() {
        assertEquals(LinkValidator.ERROR_DASH, invalidMessage("https://example.com/manifest.mpd"))
        assertEquals(LinkValidator.ERROR_DASH, invalidMessage("https://example.com/manifest.mpd", LinkFormatChoice.HLS))
    }

    @Test
    fun `estensione sconosciuta in automatico chiede il formato`() {
        assertEquals(LinkValidator.ERROR_FORMAT, invalidMessage("https://example.com/stream"))
    }

    @Test
    fun `scelta esplicita vince sull'estensione sconosciuta`() {
        assertEquals(UserLinkEntity.FORMAT_HLS, valid("https://example.com/stream", LinkFormatChoice.HLS).format)
        assertEquals(UserLinkEntity.FORMAT_PROGRESSIVE, valid("https://example.com/stream", LinkFormatChoice.PROGRESSIVE).format)
    }
}
