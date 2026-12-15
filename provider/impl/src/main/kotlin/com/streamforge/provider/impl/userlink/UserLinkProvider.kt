package com.streamforge.provider.impl.userlink

import com.streamforge.core.db.dao.UserLinkDao
import com.streamforge.core.db.entity.UserLinkEntity
import com.streamforge.provider.api.MediaQuery
import com.streamforge.provider.api.MediaType
import com.streamforge.provider.api.StreamCandidate
import com.streamforge.provider.api.StreamFormat
import com.streamforge.provider.api.StreamProvider
import javax.inject.Inject

/** Restituisce il link salvato dall'utente per quel titolo o episodio. Nessuna richiesta di rete qui. */
class UserLinkProvider @Inject constructor(
    private val dao: UserLinkDao,
) : StreamProvider {

    override val id: String = "user-link"
    override val displayName: String = "Link personale"
    override val supportsMovies: Boolean = true
    override val supportsSeries: Boolean = true

    override suspend fun resolve(query: MediaQuery): List<StreamCandidate> {
        val link = when (query.type) {
            MediaType.MOVIE -> dao.get(query.tmdbId, UserLinkEntity.TYPE_MOVIE, 0, 0)
            MediaType.TV -> dao.get(
                tmdbId = query.tmdbId,
                mediaType = UserLinkEntity.TYPE_TV,
                season = query.season ?: return emptyList(),
                episode = query.episode ?: return emptyList(),
            )
        } ?: return emptyList()

        return listOf(
            StreamCandidate(
                url = link.url,
                format = if (link.format == UserLinkEntity.FORMAT_HLS) StreamFormat.HLS else StreamFormat.MP4,
                providerId = id,
                label = link.label?.takeIf { it.isNotBlank() } ?: displayName,
            ),
        )
    }
}
