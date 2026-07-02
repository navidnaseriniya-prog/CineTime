package com.yourbrand.cinetime.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Movie(
    val id: Int,
    val title: String,
    @Json(name = "original_title") val originalTitle: String?,
    @Json(name = "poster_path") val posterPath: String?,
    @Json(name = "backdrop_path") val backdropPath: String?,
    val overview: String,
    val genres: List<Genre>?,
    val runtime: Int?,
    @Json(name = "release_date") val releaseDate: String?,
    val status: String?,
    @Json(name = "vote_average") val voteAverage: Double?,
    @Json(name = "vote_count") val voteCount: Int?,
    val popularity: Double?,
    @Json(name = "imdb_id") val imdbId: String?,
    val homepage: String?,
    @Json(name = "production_companies") val productionCompanies: List<ProductionCompany>?,
    @Json(name = "spoken_languages") val spokenLanguages: List<SpokenLanguage>?,
    @Json(name = "production_countries") val productionCountries: List<ProductionCountry>?,
    val tagline: String? = null,
    val budget: Long? = 0L,
    val revenue: Long? = 0L
)

@JsonClass(generateAdapter = true)
data class TVShow(
    val id: Int,
    val name: String,
    @Json(name = "original_name") val originalName: String?,
    @Json(name = "poster_path") val posterPath: String?,
    @Json(name = "backdrop_path") val backdropPath: String?,
    val overview: String,
    val genres: List<Genre>?,
    @Json(name = "first_air_date") val firstAirDate: String?,
    val status: String?,
    @Json(name = "vote_average") val voteAverage: Double?,
    @Json(name = "vote_count") val voteCount: Int?,
    val popularity: Double?,
    @Json(name = "imdb_id") val imdbId: String? = null,
    val seasons: List<Season>?,
    @Json(name = "number_of_seasons") val numberOfSeasons: Int?,
    @Json(name = "number_of_episodes") val numberOfEpisodes: Int?,
    val homepage: String? = null
)

@JsonClass(generateAdapter = true)
data class Season(
    val id: Int,
    val name: String,
    @Json(name = "season_number") val seasonNumber: Int,
    @Json(name = "episode_count") val episodeCount: Int?,
    @Json(name = "air_date") val airDate: String?,
    @Json(name = "poster_path") val posterPath: String?,
    val episodes: List<Episode>? = null
)

@JsonClass(generateAdapter = true)
data class Episode(
    val id: Int,
    val name: String,
    val overview: String,
    @Json(name = "episode_number") val episodeNumber: Int,
    @Json(name = "season_number") val seasonNumber: Int,
    @Json(name = "air_date") val airDate: String?,
    @Json(name = "still_path") val stillPath: String?,
    @Json(name = "vote_average") val voteAverage: Double? = 0.0
)

@JsonClass(generateAdapter = true)
data class Genre(
    val id: Int,
    val name: String
)

@JsonClass(generateAdapter = true)
data class ProductionCompany(
    val id: Int,
    val name: String,
    @Json(name = "logo_path") val logoPath: String?,
    @Json(name = "origin_country") val originCountry: String?
)

@JsonClass(generateAdapter = true)
data class SpokenLanguage(
    @Json(name = "english_name") val englishName: String,
    val name: String
)

@JsonClass(generateAdapter = true)
data class ProductionCountry(
    @Json(name = "iso_3166_1") val iso: String,
    val name: String
)

@JsonClass(generateAdapter = true)
data class Credits(
    val cast: List<CastMember>,
    val crew: List<CrewMember>
)

@JsonClass(generateAdapter = true)
data class CastMember(
    val id: Int,
    val name: String,
    val character: String,
    @Json(name = "profile_path") val profilePath: String?,
    val popularity: Double?
)

@JsonClass(generateAdapter = true)
data class CrewMember(
    val id: Int,
    val name: String,
    val job: String,
    val department: String,
    @Json(name = "profile_path") val profilePath: String?
)

@JsonClass(generateAdapter = true)
data class VideoResults(
    val results: List<Video>
)

@JsonClass(generateAdapter = true)
data class Video(
    val id: String,
    val key: String, // YouTube Key
    val name: String,
    val site: String,
    val type: String
)

@JsonClass(generateAdapter = true)
data class ImageResults(
    val backdrops: List<ImageItem>,
    val posters: List<ImageItem>
)

@JsonClass(generateAdapter = true)
data class ImageItem(
    @Json(name = "file_path") val filePath: String,
    val width: Int,
    val height: Int
)

@JsonClass(generateAdapter = true)
data class TMDBPageResponse<T>(
    val page: Int,
    val results: List<T>,
    @Json(name = "total_pages") val totalPages: Int,
    @Json(name = "total_results") val totalResults: Int
)

// Search Suggestion & Search Categories Model
enum class SearchCategory {
    ALL, MOVIE, TV, ACTOR, STUDIO, COLLECTION
}

data class SearchSuggestion(
    val id: String,
    val text: String,
    val category: SearchCategory,
    val imageUrl: String? = null
)

// Import structures for TV Time backups
@JsonClass(generateAdapter = true)
data class TvTimeBackup(
    @Json(name = "watch_history") val watchHistory: List<TvTimeWatchItem>?,
    val watchlist: List<TvTimeWatchItem>?,
    val ratings: List<TvTimeRatingItem>?,
    val favorites: List<TvTimeFavoriteItem>?
)

@JsonClass(generateAdapter = true)
data class TvTimeWatchItem(
    @Json(name = "imdb_id") val imdbId: String?,
    @Json(name = "tmdb_id") val tmdbId: String?,
    @Json(name = "original_title") val originalTitle: String?,
    val title: String,
    @Json(name = "release_year") val releaseYear: Int?,
    @Json(name = "is_movie") val isMovie: Boolean,
    @Json(name = "watched_date") val watchedDate: String?,
    @Json(name = "current_season") val currentSeason: Int? = null,
    @Json(name = "current_episode") val currentEpisode: Int? = null,
    val status: String? = null // WATCHING, COMPLETED, PLANNED, DROPPED
)

@JsonClass(generateAdapter = true)
data class TvTimeRatingItem(
    @Json(name = "imdb_id") val imdbId: String?,
    @Json(name = "tmdb_id") val tmdbId: String?,
    val rating: Int // 1-10
)

@JsonClass(generateAdapter = true)
data class TvTimeFavoriteItem(
    @Json(name = "imdb_id") val imdbId: String?,
    @Json(name = "tmdb_id") val tmdbId: String?,
    val title: String
)
