package com.yourbrand.cinetime.data.remote

import com.squareup.moshi.Json
import com.yourbrand.cinetime.data.model.*
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApiService {
    @GET("3/trending/movie/day")
    suspend fun getTrendingMovies(
        @Query("api_key") apiKey: String,
        @Query("page") page: Int = 1
    ): TMDBPageResponse<Movie>

    @GET("3/trending/tv/day")
    suspend fun getTrendingTV(
        @Query("api_key") apiKey: String,
        @Query("page") page: Int = 1
    ): TMDBPageResponse<TVShow>

    @GET("3/movie/popular")
    suspend fun getPopularMovies(
        @Query("api_key") apiKey: String,
        @Query("page") page: Int = 1
    ): TMDBPageResponse<Movie>

    @GET("3/tv/popular")
    suspend fun getPopularTVShows(
        @Query("api_key") apiKey: String,
        @Query("page") page: Int = 1
    ): TMDBPageResponse<TVShow>

    @GET("3/movie/top_rated")
    suspend fun getTopRatedMovies(
        @Query("api_key") apiKey: String,
        @Query("page") page: Int = 1
    ): TMDBPageResponse<Movie>

    @GET("3/tv/top_rated")
    suspend fun getTopRatedTVShows(
        @Query("api_key") apiKey: String,
        @Query("page") page: Int = 1
    ): TMDBPageResponse<TVShow>

    @GET("3/movie/upcoming")
    suspend fun getUpcomingMovies(
        @Query("api_key") apiKey: String,
        @Query("page") page: Int = 1
    ): TMDBPageResponse<Movie>

    @GET("3/movie/now_playing")
    suspend fun getNowPlayingMovies(
        @Query("api_key") apiKey: String,
        @Query("page") page: Int = 1
    ): TMDBPageResponse<Movie>

    @GET("3/search/multi")
    suspend fun searchMulti(
        @Query("api_key") apiKey: String,
        @Query("query") query: String,
        @Query("page") page: Int = 1
    ): TMDBPageResponse<SearchResultItem>

    @GET("3/movie/{movie_id}")
    suspend fun getMovieDetails(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String
    ): Movie

    @GET("3/movie/{movie_id}/credits")
    suspend fun getMovieCredits(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String
    ): Credits

    @GET("3/movie/{movie_id}/videos")
    suspend fun getMovieVideos(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String
    ): VideoResults

    @GET("3/movie/{movie_id}/recommendations")
    suspend fun getMovieRecommendations(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String
    ): TMDBPageResponse<Movie>

    @GET("3/movie/{movie_id}/similar")
    suspend fun getMovieSimilar(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String
    ): TMDBPageResponse<Movie>

    @GET("3/tv/{tv_id}")
    suspend fun getTVShowDetails(
        @Path("tv_id") tvId: Int,
        @Query("api_key") apiKey: String
    ): TVShow

    @GET("3/tv/{tv_id}/credits")
    suspend fun getTVShowCredits(
        @Path("tv_id") tvId: Int,
        @Query("api_key") apiKey: String
    ): Credits

    @GET("3/tv/{tv_id}/videos")
    suspend fun getTVShowVideos(
        @Path("tv_id") tvId: Int,
        @Query("api_key") apiKey: String
    ): VideoResults

    @GET("3/tv/{tv_id}/season/{season_number}")
    suspend fun getSeasonDetails(
        @Path("tv_id") tvId: Int,
        @Path("season_number") seasonNumber: Int,
        @Query("api_key") apiKey: String
    ): Season

    @GET("3/tv/{tv_id}/recommendations")
    suspend fun getTVShowRecommendations(
        @Path("tv_id") tvId: Int,
        @Query("api_key") apiKey: String
    ): TMDBPageResponse<TVShow>
}

// Custom structure to decode TMDB search result types
@com.squareup.moshi.JsonClass(generateAdapter = true)
data class SearchResultItem(
    val id: Int,
    @Json(name = "media_type") val mediaType: String?, // "movie", "tv", "person"
    val name: String?,
    val title: String?,
    @Json(name = "poster_path") val posterPath: String?,
    @Json(name = "profile_path") val profilePath: String?,
    @Json(name = "known_for_department") val knownForDepartment: String?,
    val overview: String?
)
