package com.streamforge.provider.impl.userlink

import com.streamforge.core.db.dao.UserLinkDao
import com.streamforge.core.db.entity.UserLinkEntity
import com.streamforge.provider.api.MediaQuery
import com.streamforge.provider.api.MediaType
import com.streamforge.provider.api.StreamFormat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UserLinkProviderTest {
    @Test
    fun filmUsesItsOwnProgressiveLinkAndLabel() = runBlocking {
        val link = UserLinkEntity(42, "movie", 0, 0, "https://example.test/film.mkv", "MP4", "Il mio film", 1L)
        val unrelated = link.copy(tmdbId = 43, url = "https://example.test/altro.mp4")
        val provider = UserLinkProvider(InMemoryLinks(unrelated, link))

        val candidate = provider.resolve(movie).single()
        assertEquals(link.url, candidate.url)
        assertEquals(StreamFormat.MP4, candidate.format)
        assertEquals("Il mio film", candidate.label)
        assertEquals("user-link", candidate.providerId)
    }

    @Test
    fun episodeUsesItsExactHlsLinkEvenWhenOtherLinksShareTheTmdbId() = runBlocking {
        val link = UserLinkEntity(42, "tv", 2, 1, "https://example.test/s2e1.m3u8", "HLS", null, 1L)
        val firstSeason = link.copy(season = 1, url = "https://example.test/s1e1.m3u8")
        val nextEpisode = link.copy(episode = 2, url = "https://example.test/s2e2.m3u8")
        val film = link.copy(mediaType = "movie", season = 0, episode = 0, url = "https://example.test/film.mp4")
        val provider = UserLinkProvider(InMemoryLinks(firstSeason, nextEpisode, film, link))

        val candidate = provider.resolve(episode).single()
        assertEquals(link.url, candidate.url)
        assertEquals(StreamFormat.HLS, candidate.format)
        assertEquals("Link personale", candidate.label)
    }

    @Test
    fun unlinkedEpisodeDoesNotFallBackToAnotherEpisodeOrSeason() = runBlocking {
        val adjacent = UserLinkEntity(42, "tv", 2, 2, "https://example.test/s2e2.mp4", "MP4", null, 1L)
        val provider = UserLinkProvider(InMemoryLinks(adjacent, adjacent.copy(season = 1, episode = 1)))

        assertTrue(provider.resolve(episode).isEmpty())
    }

    @Test
    fun unlinkedFilmDoesNotUseLinksFromOtherTitlesOrMediaTypes() = runBlocking {
        val anotherFilm = UserLinkEntity(43, "movie", 0, 0, "https://example.test/altro.mp4", "MP4", null, 1L)
        val special = anotherFilm.copy(tmdbId = 42, mediaType = "tv", episode = 1)
        val provider = UserLinkProvider(InMemoryLinks(anotherFilm, special))

        assertTrue(provider.resolve(movie).isEmpty())
    }

    @Test
    fun seasonZeroRemainsAValidTvTarget() = runBlocking {
        val special = UserLinkEntity(42, "tv", 0, 1, "https://example.test/speciale.mp4", "MP4", "   ", 1L)
        val provider = UserLinkProvider(InMemoryLinks(special))

        val candidate = provider.resolve(episode.copy(season = 0)).single()
        assertEquals(special.url, candidate.url)
        assertEquals("Link personale", candidate.label)
    }

    @Test
    fun deletingTheLinkLeavesNoCandidateOnTheNextLookup() = runBlocking {
        val dao = InMemoryLinks(UserLinkEntity(42, "movie", 0, 0, "https://example.test/film.mp4", "MP4", null, 1L))
        val provider = UserLinkProvider(dao)
        assertEquals("https://example.test/film.mp4", provider.resolve(movie).single().url)

        dao.delete(42, "movie", 0, 0)

        assertTrue(provider.resolve(movie).isEmpty())
    }

    private val movie = MediaQuery(42, MediaType.MOVIE, "Film")
    private val episode = MediaQuery(42, MediaType.TV, "Serie", season = 2, episode = 1)

    // Sostituisce solo Room: il provider reale decide quale chiave cercare e come costruire il candidato.
    private class InMemoryLinks(vararg initial: UserLinkEntity) : UserLinkDao {
        private data class Key(val tmdbId: Int, val mediaType: String, val season: Int, val episode: Int)

        private val rows = initial.associateBy { it.key() }.toMutableMap()

        override suspend fun get(tmdbId: Int, mediaType: String, season: Int, episode: Int): UserLinkEntity? =
            rows[Key(tmdbId, mediaType, season, episode)]

        override suspend fun upsert(link: UserLinkEntity) {
            rows[link.key()] = link
        }

        override suspend fun delete(tmdbId: Int, mediaType: String, season: Int, episode: Int) {
            rows.remove(Key(tmdbId, mediaType, season, episode))
        }

        override fun observeForTitle(tmdbId: Int, mediaType: String): Flow<List<UserLinkEntity>> =
            error("Il provider deve eseguire una ricerca puntuale")

        private fun UserLinkEntity.key() = Key(tmdbId, mediaType, season, episode)
    }
}
