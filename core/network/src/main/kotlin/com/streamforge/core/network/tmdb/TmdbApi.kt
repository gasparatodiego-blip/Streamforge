package com.streamforge.core.network.tmdb

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApi {

    @GET("trending/{mediaType}/{window}")
    suspend fun trending(
        @Path("mediaType") mediaType: String,
        @Path("window") window: String,
        @Query("page") page: Int,
    ): PagedResponse<MediaItemDto>

    @GET("{type}/popular")
    suspend fun popular(
        @Path("type") type: String,
        @Query("page") page: Int,
    ): PagedResponse<MediaItemDto>

    @GET("{type}/top_rated")
    suspend fun topRated(
        @Path("type") type: String,
        @Query("page") page: Int,
    ): PagedResponse<MediaItemDto>

    @GET("discover/{type}")
    suspend fun discover(
        @Path("type") type: String,
        @Query("page") page: Int,
        @Query("sort_by") sortBy: String,
        @Query("with_genres") withGenres: String?,
        @Query("vote_count.gte") minVotes: Int?,
        @Query("primary_release_date.lte") releaseDateLte: String?,
        @Query("first_air_date.lte") firstAirDateLte: String?,
    ): PagedResponse<MediaItemDto>

    @GET("search/multi")
    suspend fun searchMulti(
        @Query("query") query: String,
        @Query("page") page: Int,
        @Query("include_adult") includeAdult: Boolean,
    ): PagedResponse<MediaItemDto>

    @GET("movie/{id}")
    suspend fun movieDetail(
        @Path("id") id: Int,
        @Query("append_to_response") append: String,
    ): MovieDetailDto

    @GET("tv/{id}")
    suspend fun tvDetail(
        @Path("id") id: Int,
        @Query("append_to_response") append: String,
    ): TvDetailDto

    @GET("tv/{id}/season/{season}")
    suspend fun season(
        @Path("id") id: Int,
        @Path("season") season: Int,
    ): SeasonDetailDto

    @GET("genre/{type}/list")
    suspend fun genres(@Path("type") type: String): GenreListDto
}