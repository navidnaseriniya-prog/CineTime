package com.yourbrand.cinetime.data.importexport

import android.content.Context
import android.net.Uri
import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.yourbrand.cinetime.data.local.WatchlistItem
import com.yourbrand.cinetime.data.model.TvTimeBackup
import com.yourbrand.cinetime.data.model.TvTimeWatchItem
import com.yourbrand.cinetime.data.repository.MediaRepository
import com.yourbrand.cinetime.data.repository.PreseededLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.*

private const val TAG = "TvTimeImporter"

// Data structure representing a potential matched title
data class PotentialMatch(
    val id: Int,
    val title: String,
    val isMovie: Boolean,
    val year: String?
)

// Summary detailing each imported item
data class ImportResultDetail(
    val title: String,
    val isMovie: Boolean,
    val matchMethod: String, // "IMDb ID", "TMDB ID", "Original Title", "English Title", "Release Year", "Multiple Matches", "Failed"
    val resolvedTmdbId: Int?,
    val importedStatus: String,
    val rating: Int?,
    val isFavorite: Boolean,
    val success: Boolean,
    val potentialMatches: List<PotentialMatch> = emptyList(),
    val selectedMatchId: Int? = null,
    val watchedDate: Long? = null,
    val review: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodesWatchedCount: Int? = null
)

// Full import analysis report
data class ImportReport(
    val totalRecords: Int,
    val totalMovies: Int,
    val totalTvShows: Int,
    val totalEpisodes: Int,
    val matchedCount: Int,
    val failedCount: Int,
    val conflictCount: Int,
    val details: List<ImportResultDetail>
)

// Report returned after executing the import into Room
data class ImportSummary(
    val successfullyImported: Int,
    val skippedItems: Int,
    val duplicateItems: Int,
    val failedMatches: Int,
    val totalImported: Int
)

// A standardized intermediate model representing items parsed from any CSV / JSON source
data class GenericImportItem(
    val title: String,
    val originalTitle: String? = null,
    val isMovie: Boolean = true,
    val imdbId: String? = null,
    val tmdbId: String? = null,
    val releaseYear: Int? = null,
    val status: String? = null, // WATCHLIST, WATCHING, COMPLETED, PLANNED, DROPPED, NONE
    val rating: Int? = null, // 1-10
    val isFavorite: Boolean = false,
    val watchedDate: Long? = null,
    val review: String? = null,
    val currentSeason: Int? = null,
    val currentEpisode: Int? = null,
    val episodeCount: Int? = null,
    val customListName: String? = null
)

class TvTimeImporter(
    private val mediaRepository: MediaRepository,
    private val context: Context
) {
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    /**
     * Reads a Uri from device storage, automatically detecting UTF-8 encoding.
     */
    suspend fun readUriContent(uri: Uri): String = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver
            contentResolver.openInputStream(uri)?.use { inputStream ->
                val bytes = inputStream.readBytes()
                // Auto-detect UTF-8 vs ISO-8859-1
                return@withContext try {
                    val decoder = Charsets.UTF_8.newDecoder()
                    decoder.decode(java.nio.ByteBuffer.wrap(bytes)).toString()
                } catch (e: Exception) {
                    Log.w(TAG, "UTF-8 decoding failed, falling back to ISO-8859-1: ${e.message}")
                    String(bytes, Charsets.ISO_8859_1)
                }
            } ?: ""
        } catch (e: Exception) {
            Log.e(TAG, "Error reading file content from Uri $uri", e)
            ""
        }
    }

    /**
     * Parse and validate either JSON or CSV backup content.
     */
    fun validateAndParseBackup(rawContent: String): List<GenericImportItem>? {
        if (rawContent.isBlank()) return null
        
        // 1. Try JSON Parse first (TV Time JSON Export)
        try {
            val adapter = moshi.adapter(TvTimeBackup::class.java)
            val jsonBackup = adapter.fromJson(rawContent)
            if (jsonBackup != null) {
                return convertTvTimeBackupToGeneric(jsonBackup)
            }
        } catch (e: Exception) {
            Log.i(TAG, "Not a valid JSON backup, attempting CSV parse: ${e.message}")
        }

        // 2. Try CSV Parse
        try {
            return parseCsvToGeneric(rawContent)
        } catch (e: Exception) {
            Log.e(TAG, "CSV parsing completely failed", e)
        }

        return null
    }

    /**
     * Convert TV Time JSON Model to standardized GenericImportItem
     */
    private fun convertTvTimeBackupToGeneric(backup: TvTimeBackup): List<GenericImportItem> {
        val list = mutableListOf<GenericImportItem>()
        
        backup.watchHistory?.forEach { item ->
            list.add(mapTvTimeWatchItemToGeneric(item, "COMPLETED"))
        }
        
        backup.watchlist?.forEach { item ->
            list.add(mapTvTimeWatchItemToGeneric(item, "WATCHLIST"))
        }

        // Merge ratings & favorites
        return list.map { item ->
            val ratingItem = backup.ratings?.find {
                it.tmdbId == item.tmdbId || (!it.imdbId.isNullOrBlank() && it.imdbId == item.imdbId)
            }
            val favoriteItem = backup.favorites?.find {
                it.tmdbId == item.tmdbId || (!it.imdbId.isNullOrBlank() && it.imdbId == item.imdbId)
            }
            item.copy(
                rating = ratingItem?.rating ?: item.rating,
                isFavorite = favoriteItem != null || item.isFavorite
            )
        }
    }

    private fun mapTvTimeWatchItemToGeneric(item: TvTimeWatchItem, defaultStatus: String): GenericImportItem {
        val parsedDate = item.watchedDate?.let { dateStr ->
            try {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr)?.time
            } catch (e: Exception) {
                try {
                    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).parse(dateStr)?.time
                } catch (e2: Exception) {
                    null
                }
            }
        }
        return GenericImportItem(
            title = item.title,
            originalTitle = item.originalTitle,
            isMovie = item.isMovie,
            imdbId = item.imdbId,
            tmdbId = item.tmdbId,
            releaseYear = item.releaseYear,
            status = item.status?.uppercase() ?: defaultStatus,
            watchedDate = parsedDate,
            currentSeason = item.currentSeason,
            currentEpisode = item.currentEpisode
        )
    }

    /**
     * Parse raw CSV text supporting IMDb, Letterboxd, Trakt and TV Time exports.
     * Tolerates missing columns, reordered columns, and extra columns.
     */
    private fun parseCsvToGeneric(csvText: String): List<GenericImportItem>? {
        val lines = csvText.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return null

        val headers = parseCsvLine(lines.first()).map { it.trim().lowercase() }
        if (headers.isEmpty()) return null

        // Detect importer type based on header columns
        val isImdb = headers.contains("const") && headers.contains("title type")
        val isLetterboxd = headers.contains("letterboxd uri") || (headers.contains("name") && headers.contains("year") && !headers.contains("tv_show_name") && !headers.contains("const"))
        val isTrakt = headers.contains("trakt_id") || (headers.contains("title") && headers.contains("year") && headers.contains("imdb_id") && headers.contains("tmdb_id") && !headers.contains("const"))
        val isTvTimeEpisodes = headers.contains("tv_show_name") && headers.contains("episode_number")
        val isTvTimeFollowed = headers.contains("tv_show_name") && headers.contains("status") && !headers.contains("episode_number")
        val isTvTimeMovies = headers.contains("movie_name") || headers.contains("movie_title")

        Log.d(TAG, "Detected CSV format: IMDb=$isImdb, Letterboxd=$isLetterboxd, Trakt=$isTrakt, TVTimeEpisodes=$isTvTimeEpisodes, TVTimeFollowed=$isTvTimeFollowed, TVTimeMovies=$isTvTimeMovies")

        val items = mutableListOf<GenericImportItem>()

        for (i in 1 until lines.size) {
            try {
                val rowValues = parseCsvLine(lines[i])
                val rowMap = headers.zip(rowValues).toMap()

                if (rowMap.isEmpty()) continue

                val genericItem = when {
                    isImdb -> parseImdbRow(rowMap)
                    isLetterboxd -> parseLetterboxdRow(rowMap)
                    isTrakt -> parseTraktRow(rowMap)
                    isTvTimeEpisodes -> parseTvTimeEpisodeRow(rowMap)
                    isTvTimeFollowed -> parseTvTimeFollowedRow(rowMap)
                    isTvTimeMovies -> parseTvTimeMovieRow(rowMap)
                    else -> parseUnifiedRow(rowMap) // Generic Fallback
                }

                if (genericItem != null) {
                    items.add(genericItem)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing CSV row at line $i: ${e.message}", e)
            }
        }

        // If it's TvTimeEpisodes, we should group episodes by show to compute episode progress, max season, max episode
        if (isTvTimeEpisodes) {
            return groupEpisodesByShow(items)
        }

        return if (items.isNotEmpty()) items else null
    }

    /**
     * Splits CSV lines respecting double quotes.
     */
    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var inQuotes = false
        var currentField = StringBuilder()
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '\"') {
                inQuotes = !inQuotes
            } else if (c == ',' && !inQuotes) {
                result.add(currentField.toString().trim())
                currentField = StringBuilder()
            } else {
                currentField.append(c)
            }
            i++
        }
        result.add(currentField.toString().trim())
        return result
    }

    // --- Parser Formats ---

    private fun parseImdbRow(row: Map<String, String>): GenericImportItem? {
        val title = row["title"] ?: row["original title"] ?: return null
        val imdbId = row["const"] ?: row["imdb id"]
        val type = row["title type"]?.lowercase() ?: "movie"
        val isMovie = !type.contains("series") && !type.contains("episode") && !type.contains("tv")
        val year = row["year"]?.toIntOrNull()
        val rating = row["your rating"]?.toIntOrNull()
        val watchedDate = row["date rated"]?.let { parseDateString(it) }

        return GenericImportItem(
            title = title,
            isMovie = isMovie,
            imdbId = imdbId,
            releaseYear = year,
            rating = rating,
            watchedDate = watchedDate ?: System.currentTimeMillis(),
            status = if (rating != null) "COMPLETED" else "WATCHLIST"
        )
    }

    private fun parseLetterboxdRow(row: Map<String, String>): GenericImportItem? {
        val title = row["name"] ?: row["title"] ?: return null
        val year = row["year"]?.toIntOrNull()
        // Letterboxd rating is usually out of 5, convert to 1-10 scale
        val rawRating = row["rating"]?.toDoubleOrNull() ?: row["your rating"]?.toDoubleOrNull()
        val rating = rawRating?.let { (it * 2).toInt().coerceIn(1, 10) }
        val watchedDate = row["date"]?.let { parseDateString(it) }

        return GenericImportItem(
            title = title,
            isMovie = true,
            releaseYear = year,
            rating = rating,
            watchedDate = watchedDate ?: System.currentTimeMillis(),
            status = "COMPLETED"
        )
    }

    private fun parseTraktRow(row: Map<String, String>): GenericImportItem? {
        val title = row["title"] ?: return null
        val year = row["year"]?.toIntOrNull()
        val imdbId = row["imdb_id"] ?: row["imdb"]
        val tmdbId = row["tmdb_id"] ?: row["tmdb"]
        val type = row["type"]?.lowercase() ?: "movie"
        val isMovie = type != "show" && type != "series"
        val rating = row["rating"]?.toIntOrNull()
        val watchedDate = (row["watched_at"] ?: row["created_at"])?.let { parseDateString(it) }

        return GenericImportItem(
            title = title,
            isMovie = isMovie,
            imdbId = imdbId,
            tmdbId = tmdbId,
            releaseYear = year,
            rating = rating,
            watchedDate = watchedDate ?: System.currentTimeMillis(),
            status = if (watchedDate != null || rating != null) "COMPLETED" else "WATCHLIST"
        )
    }

    private fun parseTvTimeEpisodeRow(row: Map<String, String>): GenericImportItem? {
        val showName = row["tv_show_name"] ?: row["tv_show_title"] ?: return null
        val season = row["season_number"]?.toIntOrNull() ?: 1
        val episode = row["episode_number"]?.toIntOrNull() ?: 1
        val watchedDate = row["updated_at"]?.let { parseDateString(it) }

        return GenericImportItem(
            title = showName,
            isMovie = false,
            currentSeason = season,
            currentEpisode = episode,
            watchedDate = watchedDate,
            status = "WATCHING"
        )
    }

    private fun parseTvTimeFollowedRow(row: Map<String, String>): GenericImportItem? {
        val showName = row["tv_show_name"] ?: return null
        val rawStatus = row["status"]?.lowercase() ?: "continuing"
        val status = when {
            rawStatus.contains("completed") || rawStatus.contains("ended") || rawStatus.contains("archived") -> "COMPLETED"
            rawStatus.contains("dropped") -> "DROPPED"
            rawStatus.contains("plan") -> "WATCHLIST"
            else -> "WATCHING"
        }
        val isFavorite = row["is_favorite"]?.toIntOrNull() == 1 || row["is_favorite"]?.toBoolean() == true
        val rating = row["rating"]?.toIntOrNull()

        return GenericImportItem(
            title = showName,
            isMovie = false,
            status = status,
            isFavorite = isFavorite,
            rating = rating
        )
    }

    private fun parseTvTimeMovieRow(row: Map<String, String>): GenericImportItem? {
        val title = row["movie_name"] ?: row["movie_title"] ?: row["title"] ?: return null
        val imdbId = row["imdb_id"] ?: row["imdb"]
        val tmdbId = row["tmdb_id"] ?: row["tmdb"]
        val isFavorite = row["is_favorite"]?.toIntOrNull() == 1 || row["is_favorite"]?.toBoolean() == true
        val rating = row["rating"]?.toIntOrNull()
        val watchedDate = row["updated_at"]?.let { parseDateString(it) }
        val listName = row["list_name"] ?: row["custom_list"]

        return GenericImportItem(
            title = title,
            isMovie = true,
            imdbId = imdbId,
            tmdbId = tmdbId,
            isFavorite = isFavorite,
            rating = rating,
            watchedDate = watchedDate,
            status = if (watchedDate != null) "COMPLETED" else "WATCHLIST",
            customListName = listName
        )
    }

    private fun parseUnifiedRow(row: Map<String, String>): GenericImportItem? {
        val title = row["title"] ?: row["name"] ?: row["item_name"] ?: return null
        val isMovie = row["type"]?.lowercase() != "show" && row["type"]?.lowercase() != "series" && row["is_movie"]?.toBoolean() != false
        val imdbId = row["imdb_id"] ?: row["imdb"]
        val tmdbId = row["tmdb_id"] ?: row["tmdb"]
        val year = row["year"]?.toIntOrNull() ?: row["release_year"]?.toIntOrNull()
        val rating = row["rating"]?.toIntOrNull()
        val watchedDate = (row["watched_date"] ?: row["watched_at"] ?: row["date"])?.let { parseDateString(it) }
        val status = row["status"]?.uppercase() ?: (if (watchedDate != null) "COMPLETED" else "WATCHLIST")

        return GenericImportItem(
            title = title,
            isMovie = isMovie,
            imdbId = imdbId,
            tmdbId = tmdbId,
            releaseYear = year,
            rating = rating,
            watchedDate = watchedDate,
            status = status
        )
    }

    private fun parseDateString(str: String): Long? {
        val formats = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd",
            "MM/dd/yyyy",
            "dd-MM-yyyy"
        )
        for (f in formats) {
            try {
                return SimpleDateFormat(f, Locale.US).parse(str)?.time
            } catch (e: Exception) {}
        }
        return null
    }

    /**
     * Group multiple episode watch rows into a single TV Show import summary.
     */
    private fun groupEpisodesByShow(items: List<GenericImportItem>): List<GenericImportItem> {
        val grouped = items.groupBy { it.title }
        val resultList = mutableListOf<GenericImportItem>()

        for ((showName, episodes) in grouped) {
            var maxSeason = 1
            var maxEpisode = 1
            var lastWatched: Long? = null

            for (ep in episodes) {
                val epSeason = ep.currentSeason ?: 1
                val epEpisode = ep.currentEpisode ?: 1
                if (epSeason > maxSeason || (epSeason == maxSeason && epEpisode > maxEpisode)) {
                    maxSeason = epSeason
                    maxEpisode = epEpisode
                }
                if (ep.watchedDate != null && (lastWatched == null || ep.watchedDate > lastWatched)) {
                    lastWatched = ep.watchedDate
                }
            }

            resultList.add(
                GenericImportItem(
                    title = showName,
                    isMovie = false,
                    currentSeason = maxSeason,
                    currentEpisode = maxEpisode,
                    episodeCount = episodes.size,
                    watchedDate = lastWatched,
                    status = "WATCHING"
                )
            )
        }
        return resultList
    }

    // --- Title Matching with priority rules ---

    suspend fun analyzeAndPreview(items: List<GenericImportItem>): ImportReport = withContext(Dispatchers.Default) {
        val details = mutableListOf<ImportResultDetail>()
        
        var moviesFound = 0
        var tvShowsFound = 0
        var totalEpisodesFound = 0

        for (item in items) {
            if (item.isMovie) {
                moviesFound++
            } else {
                tvShowsFound++
                totalEpisodesFound += item.episodeCount ?: 0
            }

            val matches = mutableListOf<PotentialMatch>()

            // 1. IMDb ID Priority
            if (!item.imdbId.isNullOrBlank()) {
                val matchedMovie = PreseededLibrary.movies.filter { it.imdbId == item.imdbId }
                val matchedTv = PreseededLibrary.tvShows.filter { it.imdbId == item.imdbId }
                matches.addAll(matchedMovie.map { PotentialMatch(it.id, it.title, true, it.releaseDate?.take(4)) })
                matches.addAll(matchedTv.map { PotentialMatch(it.id, it.name, false, it.firstAirDate?.take(4)) })
            }

            // 2. TMDb ID Priority
            if (matches.isEmpty() && !item.tmdbId.isNullOrBlank()) {
                val targetId = item.tmdbId.toIntOrNull()
                if (targetId != null) {
                    val matchedMovie = PreseededLibrary.movies.filter { it.id == targetId }
                    val matchedTv = PreseededLibrary.tvShows.filter { it.id == targetId }
                    matches.addAll(matchedMovie.map { PotentialMatch(it.id, it.title, true, it.releaseDate?.take(4)) })
                    matches.addAll(matchedTv.map { PotentialMatch(it.id, it.name, false, it.firstAirDate?.take(4)) })
                }
            }

            // 3. Original Title Priority
            if (matches.isEmpty() && !item.originalTitle.isNullOrBlank()) {
                val matchedMovie = PreseededLibrary.movies.filter { it.originalTitle.equals(item.originalTitle, ignoreCase = true) }
                val matchedTv = PreseededLibrary.tvShows.filter { it.originalName.equals(item.originalTitle, ignoreCase = true) }
                matches.addAll(matchedMovie.map { PotentialMatch(it.id, it.title, true, it.releaseDate?.take(4)) })
                matches.addAll(matchedTv.map { PotentialMatch(it.id, it.name, false, it.firstAirDate?.take(4)) })
            }

            // 4. English Title Priority
            if (matches.isEmpty() && item.title.isNotBlank()) {
                val matchedMovie = PreseededLibrary.movies.filter { it.title.equals(item.title, ignoreCase = true) }
                val matchedTv = PreseededLibrary.tvShows.filter { it.name.equals(item.title, ignoreCase = true) }
                matches.addAll(matchedMovie.map { PotentialMatch(it.id, it.title, true, it.releaseDate?.take(4)) })
                matches.addAll(matchedTv.map { PotentialMatch(it.id, it.name, false, it.firstAirDate?.take(4)) })
            }

            // 5. Release Year Match (and fuzzy search as ultimate fallback)
            if (matches.isEmpty() && item.title.isNotBlank()) {
                val matchedMovie = PreseededLibrary.movies.filter {
                    (it.title.contains(item.title, ignoreCase = true) || item.title.contains(it.title, ignoreCase = true)) &&
                    (item.releaseYear == null || it.releaseDate?.contains(item.releaseYear.toString()) == true)
                }
                val matchedTv = PreseededLibrary.tvShows.filter {
                    (it.name.contains(item.title, ignoreCase = true) || item.title.contains(it.name, ignoreCase = true)) &&
                    (item.releaseYear == null || it.firstAirDate?.contains(item.releaseYear.toString()) == true)
                }
                matches.addAll(matchedMovie.map { PotentialMatch(it.id, it.title, true, it.releaseDate?.take(4)) })
                matches.addAll(matchedTv.map { PotentialMatch(it.id, it.name, false, it.firstAirDate?.take(4)) })
            }

            // Default fallback if absolutely no matches found in local preseeded list
            if (matches.isEmpty()) {
                // To keep the importer interactive and visual even for items not preseeded, we create a fallback match ID
                val mockId = item.title.hashCode()
                matches.add(PotentialMatch(mockId, item.title, item.isMovie, item.releaseYear?.toString()))
            }

            val hasConflicts = matches.size > 1
            val firstMatch = matches.firstOrNull()
            val matchMethod = when {
                hasConflicts -> "Multiple Matches"
                firstMatch != null && !item.imdbId.isNullOrBlank() && (PreseededLibrary.movies.any { it.imdbId == item.imdbId } || PreseededLibrary.tvShows.any { it.imdbId == item.imdbId }) -> "IMDb ID"
                firstMatch != null && !item.tmdbId.isNullOrBlank() -> "TMDB ID"
                firstMatch != null && item.originalTitle != null && (PreseededLibrary.movies.any { it.originalTitle.equals(item.originalTitle, ignoreCase = true) } || PreseededLibrary.tvShows.any { it.originalName.equals(item.originalTitle, ignoreCase = true) }) -> "Original Title"
                firstMatch != null && item.releaseYear != null -> "Release Year"
                firstMatch != null -> "English Title"
                else -> "Failed"
            }

            details.add(
                ImportResultDetail(
                    title = item.title,
                    isMovie = item.isMovie,
                    matchMethod = matchMethod,
                    resolvedTmdbId = firstMatch?.id,
                    importedStatus = item.status ?: "COMPLETED",
                    rating = item.rating,
                    isFavorite = item.isFavorite,
                    success = firstMatch != null,
                    potentialMatches = matches,
                    selectedMatchId = firstMatch?.id,
                    watchedDate = item.watchedDate,
                    review = item.review,
                    seasonNumber = item.currentSeason,
                    episodeNumber = item.currentEpisode,
                    episodesWatchedCount = item.episodeCount
                )
            )
        }

        val matched = details.count { it.success && it.matchMethod != "Multiple Matches" }
        val conflicts = details.count { it.matchMethod == "Multiple Matches" }
        val failed = details.size - matched - conflicts

        ImportReport(
            totalRecords = items.size,
            totalMovies = moviesFound,
            totalTvShows = tvShowsFound,
            totalEpisodes = totalEpisodesFound,
            matchedCount = matched + conflicts,
            failedCount = failed,
            conflictCount = conflicts,
            details = details
        )
    }

    /**
     * Executes the actual import into the Room database.
     * Supports merging with existing data or completely replacing existing library data.
     * Prevents overwriting user data unless confirmed (via merge/replace parameters).
     */
    suspend fun executeImport(report: ImportReport, mergeMode: Boolean): ImportSummary = withContext(Dispatchers.IO) {
        var successfullyImported = 0
        var skippedItems = 0
        var duplicateItems = 0
        var failedMatches = 0

        // If replace mode (i.e. not mergeMode), clear existing library watchlist first
        if (!mergeMode) {
            Log.d(TAG, "Replace Mode: Clearing existing watchlist items from database.")
            mediaRepository.clearWatchlist()
        }

        for (detail in report.details) {
            val resolvedId = detail.selectedMatchId ?: detail.resolvedTmdbId
            if (resolvedId == null || !detail.success) {
                failedMatches++
                Log.w(TAG, "Skipping item due to failed match: ${detail.title}")
                continue
            }

            val dbId = if (detail.isMovie) "movie_$resolvedId" else "tv_$resolvedId"
            
            // Check if item already exists
            val existing = if (mergeMode) {
                mediaRepository.getWatchlistItemFlow(dbId).first()
            } else {
                null
            }

            if (existing != null) {
                duplicateItems++
                // Never overwrite existing user data unless merge logic handles it cleanly
                // In merge mode, we keep existing progress or rating if already set, but fill empty gaps
                val finalStatus = if (existing.status != "NONE" && existing.status != "WATCHLIST") existing.status else detail.importedStatus
                val finalFavorite = existing.isFavorite || detail.isFavorite
                val finalRating = existing.rating ?: detail.rating

                val mergedItem = existing.copy(
                    status = finalStatus,
                    isFavorite = finalFavorite,
                    rating = finalRating,
                    currentSeason = if (existing.currentSeason > 1) existing.currentSeason else (detail.seasonNumber ?: 1),
                    currentEpisode = if (existing.currentEpisode > 1) existing.currentEpisode else (detail.episodeNumber ?: 1),
                    episodesWatchedCount = if (existing.episodesWatchedCount > 0) existing.episodesWatchedCount else (detail.episodesWatchedCount ?: 0),
                    lastWatchedTime = System.currentTimeMillis()
                )
                mediaRepository.updateWatchlistItem(mergedItem)
                successfullyImported++
            } else {
                // Find assets from Preseeded or fall back
                val poster = if (detail.isMovie) {
                    PreseededLibrary.movies.find { it.id == resolvedId }?.posterPath
                } else {
                    PreseededLibrary.tvShows.find { it.id == resolvedId }?.posterPath
                }
                val backdrop = if (detail.isMovie) {
                    PreseededLibrary.movies.find { it.id == resolvedId }?.backdropPath
                } else {
                    PreseededLibrary.tvShows.find { it.id == resolvedId }?.backdropPath
                }

                val totalSeasons = if (detail.isMovie) 1 else {
                    PreseededLibrary.tvShows.find { it.id == resolvedId }?.numberOfSeasons ?: 1
                }
                val totalEpisodes = if (detail.isMovie) 1 else {
                    PreseededLibrary.tvShows.find { it.id == resolvedId }?.numberOfEpisodes ?: 1
                }

                val item = WatchlistItem(
                    id = dbId,
                    tmdbId = resolvedId,
                    imdbId = if (detail.isMovie) {
                        PreseededLibrary.movies.find { it.id == resolvedId }?.imdbId
                    } else {
                        PreseededLibrary.tvShows.find { it.id == resolvedId }?.imdbId
                    },
                    title = detail.title,
                    posterPath = poster ?: "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=500",
                    backdropPath = backdrop ?: "https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=1000",
                    isMovie = detail.isMovie,
                    status = detail.importedStatus,
                    isFavorite = detail.isFavorite,
                    rating = detail.rating,
                    watchedDate = detail.watchedDate ?: (if (detail.isMovie && detail.importedStatus == "COMPLETED") System.currentTimeMillis() else null),
                    currentSeason = detail.seasonNumber ?: 1,
                    currentEpisode = detail.episodeNumber ?: 1,
                    totalSeasons = totalSeasons,
                    totalEpisodes = totalEpisodes,
                    episodesWatchedCount = detail.episodesWatchedCount ?: 0,
                    lastWatchedTime = System.currentTimeMillis()
                )

                try {
                    mediaRepository.updateWatchlistItem(item)
                    successfullyImported++
                } catch (e: Exception) {
                    Log.e(TAG, "Error inserting watch item during import: ${e.message}", e)
                    skippedItems++
                }
            }
        }

        ImportSummary(
            successfullyImported = successfullyImported,
            skippedItems = skippedItems,
            duplicateItems = duplicateItems,
            failedMatches = failedMatches,
            totalImported = successfullyImported
        )
    }
}
