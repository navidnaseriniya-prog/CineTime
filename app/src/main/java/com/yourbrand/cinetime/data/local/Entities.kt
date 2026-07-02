package com.yourbrand.cinetime.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watchlist_items")
data class WatchlistItem(
    @PrimaryKey val id: String, // format: "movie_{tmdbId}" or "tv_{tmdbId}"
    val tmdbId: Int,
    val imdbId: String?,
    val title: String,
    val posterPath: String?,
    val backdropPath: String?,
    val isMovie: Boolean,
    val status: String, // WATCHLIST, WATCHING, COMPLETED, PLANNED, DROPPED, NONE
    val isFavorite: Boolean,
    val rating: Int?, // 1-10
    val watchedDate: Long?, // Movie watched timestamp
    val currentSeason: Int, // TV Show current season
    val currentEpisode: Int, // TV Show current episode
    val totalSeasons: Int, // For TV show progress calculation
    val totalEpisodes: Int, // For TV show progress calculation
    val episodesWatchedCount: Int, // Computed progress count
    val lastWatchedTime: Long // timestamp for Continue Watching and Recently Viewed
)

@Entity(tableName = "cached_content")
data class CachedContent(
    @PrimaryKey val id: String, // tmdbId as string
    val type: String, // "MOVIE" or "TV"
    val json: String, // Moshi serialized details
    val timestamp: Long
)

@Entity(tableName = "recent_searches")
data class RecentSearch(
    @PrimaryKey val query: String,
    val timestamp: Long
)
